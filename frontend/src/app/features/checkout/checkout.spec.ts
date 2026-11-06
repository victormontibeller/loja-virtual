import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, Router } from '@angular/router';
import { Checkout } from './checkout';
import { API, Carrinho, Sessao } from '../../store/api';
import { Cotacao, Produto, Sku } from '../../store/models';
import { CheckoutTentativas } from '../../store/checkout-tentativa';
import { vi } from 'vitest';

describe('Checkout: cotação e recuperação de tentativas', () => {
  let fixture: ComponentFixture<Checkout>;
  let checkout: Checkout;
  let http: HttpTestingController;
  const cotacao = (expiraEm = new Date(Date.now() + 15 * 60_000).toISOString()): Cotacao => ({
    referencia: 'cotacao-1',
    subtotal: 50,
    total: 65,
    servico: 'PAC',
    valor: 15,
    prazoDias: 5,
    prazoPreparacao: 0,
    entregaEstimada: '2026-11-01',
    expiraEm,
  });

  beforeEach(() => {
    localStorage.clear();
    sessionStorage.clear();
    TestBed.configureTestingModule({
      imports: [Checkout],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    TestBed.inject(Sessao).salvar({
      accessToken: 'teste',
      tokenType: 'Bearer',
      expiresIn: 1000,
      role: 'USER',
      clienteId: 1,
    });
    TestBed.inject(Carrinho).adicionar(
      { slug: 'peca', nome: 'Peça' } as Produto,
      {
        id: 1,
        preco: 50,
        material: 'PLA',
        cor: 'Azul',
        tamanho: '10cm',
        modalidade: 'PRONTA_ENTREGA',
        disponivel: 5,
        limitePorPedido: 5,
      } as Sku,
      1,
    );
    fixture = TestBed.createComponent(Checkout);
    checkout = fixture.componentInstance;
    http = TestBed.inject(HttpTestingController);
    http.expectOne(API + '/me/enderecos').flush([
      {
        id: 1,
        logradouro: 'Rua das Peças',
        numero: '10',
        cidade: 'São Paulo',
        estado: 'SP',
        cep: '01001000',
      },
    ]);
    http
      .expectOne(API + '/integracoes/status')
      .flush({ pagamentoConfigurado: true, freteConfigurado: true });
    checkout.enderecoId = 1;
  });
  afterEach(() => {
    http.verify();
    fixture.destroy();
  });

  function cotar() {
    checkout.cotar();
    http.expectOne(API + '/fretes/cotacoes').flush([cotacao()]);
  }

  it('impede checkout de cotação expirada e orienta recalcular sem enviar pedido', () => {
    checkout.cotacoes.set([cotacao(new Date(Date.now() - 1000).toISOString())]);
    checkout.selecionada = 'cotacao-1';
    checkout.finalizar();
    expect(checkout.podeFinalizar()).toBe(false);
    expect(checkout.error()).toContain('Recalcule');
    http.expectNone(API + '/checkouts');
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Esta cotação expirou');
  });

  it('mantém a mesma chave em uma repetição após falha e bloqueia cliques simultâneos', () => {
    cotar();
    checkout.finalizar();
    const primeira = http.expectOne(API + '/checkouts');
    const chave = primeira.request.headers.get('Idempotency-Key');
    expect(chave).toBeTruthy();
    checkout.finalizar();
    http.expectNone(API + '/checkouts');
    primeira.flush({ message: 'Tente novamente.' }, { status: 503, statusText: 'Unavailable' });
    checkout.finalizar();
    const repeticao = http.expectOne(API + '/checkouts');
    expect(repeticao.request.headers.get('Idempotency-Key')).toBe(chave);
    expect(repeticao.request.body).toEqual({
      cotacaoId: 'cotacao-1',
      enderecoId: 1,
      itens: [{ skuId: 1, quantidade: 1 }],
    });
    repeticao.flush({ message: 'Tente novamente.' }, { status: 503, statusText: 'Unavailable' });
  });

  it('recupera a mesma tentativa após a cotação expirar, sem criar nova chave', () => {
    cotar();
    checkout.finalizar();
    const primeira = http.expectOne(API + '/checkouts');
    const chave = primeira.request.headers.get('Idempotency-Key');
    primeira.flush({ message: 'Tente novamente.' }, { status: 503, statusText: 'Unavailable' });
    checkout.cotacoes.set([cotacao(new Date(Date.now() - 1000).toISOString())]);
    checkout.finalizar();
    const recuperacao = http.expectOne(API + '/checkouts');
    expect(recuperacao.request.headers.get('Idempotency-Key')).toBe(chave);
    recuperacao.flush(
      { code: 'COTACAO_INVALIDA', message: 'Calcule novamente.' },
      { status: 409, statusText: 'Conflict' },
    );
    expect(checkout.cotacao()).toBeUndefined();
    expect(sessionStorage.getItem('loja-checkout-v2:1')).toBeNull();
  });

  for (const code of ['SALDO_INSUFICIENTE', 'ITEM_INDISPONIVEL']) {
    it(`libera alteração do carrinho e nova cotação após recusa definitiva ${code}`, () => {
      cotar();
      checkout.finalizar();
      const recusada = http.expectOne(API + '/checkouts');
      const chaveAnterior = recusada.request.headers.get('Idempotency-Key');
      recusada.flush(
        { code, message: 'Confira os itens.' },
        { status: 409, statusText: 'Conflict' },
      );
      expect(checkout.tentativaAnterior()).toBeNull();
      expect(sessionStorage.getItem('loja-checkout-v2:1')).toBeNull();
      expect(checkout.cotacao()).toBeUndefined();
      checkout.alterar(1, 2);
      expect(checkout.cart.itens()).toEqual([{ skuId: 1, quantidade: 2 }]);
      cotar();
      expect(checkout.podeFinalizar()).toBe(true);
      checkout.finalizar();
      const nova = http.expectOne(API + '/checkouts');
      expect(nova.request.headers.get('Idempotency-Key')).not.toBe(chaveAnterior);
      nova.flush({}, { status: 503, statusText: 'Unavailable' });
      expect(checkout.tentativaAnterior()?.chave).toBe(nova.request.headers.get('Idempotency-Key'));
    });
  }

  it('preserva corpo e chave quando um conflito desconhecido não prova rejeição da reserva', () => {
    cotar();
    checkout.finalizar();
    const inicial = http.expectOne(API + '/checkouts');
    const chave = inicial.request.headers.get('Idempotency-Key');
    const corpo = inicial.request.body;
    inicial.flush({ code: 'CONFLITO' }, { status: 409, statusText: 'Conflict' });
    checkout.alterar(1, 2);
    checkout.cotar();
    http.expectNone(API + '/fretes/cotacoes');
    expect(checkout.cart.itens()).toEqual([{ skuId: 1, quantidade: 1 }]);
    checkout.finalizar();
    const recuperacao = http.expectOne(API + '/checkouts');
    expect(recuperacao.request.headers.get('Idempotency-Key')).toBe(chave);
    expect(recuperacao.request.body).toEqual(corpo);
    recuperacao.flush({}, { status: 503, statusText: 'Unavailable' });
    expect(checkout.tentativaAnterior()?.chave).toBe(chave);
  });

  it('não abandona a tentativa pendente ao editar, remover ou recalcular', () => {
    cotar();
    checkout.finalizar();
    http.expectOne(API + '/checkouts').flush({}, { status: 503, statusText: 'Unavailable' });
    const salvo = sessionStorage.getItem('loja-checkout-v2:1');
    checkout.alterar(1, 2);
    checkout.remover(1);
    checkout.cotar();
    expect(checkout.cart.itens()).toEqual([{ skuId: 1, quantidade: 1 }]);
    expect(sessionStorage.getItem('loja-checkout-v2:1')).toBe(salvo);
    http.expectNone(API + '/fretes/cotacoes');
  });

  it('restaura corpo e chave após recarga sem exigir cotação, endereço ou provedores disponíveis', () => {
    cotar();
    checkout.finalizar();
    const inicial = http.expectOne(API + '/checkouts');
    const chave = inicial.request.headers.get('Idempotency-Key');
    const corpo = inicial.request.body;
    inicial.flush({}, { status: 503, statusText: 'Unavailable' });
    fixture.destroy();
    checkout.cart.limpar();
    fixture = TestBed.createComponent(Checkout);
    checkout = fixture.componentInstance;
    http.expectOne(API + '/me/enderecos').flush({}, { status: 503, statusText: 'Unavailable' });
    http
      .expectOne(API + '/integracoes/status')
      .flush({}, { status: 503, statusText: 'Unavailable' });
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Retome sua tentativa de compra');
    expect(checkout.podeFinalizar()).toBe(true);
    expect(checkout.enderecoId).toBeNull();
    checkout.finalizar();
    const recuperacao = http.expectOne(API + '/checkouts');
    expect(recuperacao.request.headers.get('Idempotency-Key')).toBe(chave);
    expect(recuperacao.request.body).toEqual(corpo);
    recuperacao.flush({}, { status: 503, statusText: 'Unavailable' });
  });

  it('mantém a tentativa ao sair da rota enquanto a resposta está pendente', () => {
    cotar();
    checkout.finalizar();
    const inicial = http.expectOne(API + '/checkouts');
    const original = inicial.request;
    fixture.destroy();
    expect(inicial.cancelled).toBe(true);
    fixture = TestBed.createComponent(Checkout);
    checkout = fixture.componentInstance;
    http.expectOne(API + '/me/enderecos').flush([]);
    http
      .expectOne(API + '/integracoes/status')
      .flush({ pagamentoConfigurado: false, freteConfigurado: false });
    checkout.finalizar();
    const recuperacao = http.expectOne(API + '/checkouts');
    expect(recuperacao.request.body).toEqual(original.body);
    expect(recuperacao.request.headers.get('Idempotency-Key')).toBe(
      original.headers.get('Idempotency-Key'),
    );
    recuperacao.flush({ code: 'COTACAO_INVALIDA' }, { status: 409, statusText: 'Conflict' });
    expect(checkout.tentativaAnterior()).toBeNull();
  });

  it('isola tentativa por comprador e ignora resposta após troca de conta', () => {
    const sessao = TestBed.inject(Sessao);
    const navegar = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    const token = sessao.token()!;
    cotar();
    checkout.finalizar();
    const pendente = http.expectOne(API + '/checkouts');
    sessao.salvar({ ...token, clienteId: 2 });
    expect(checkout.tentativaAnterior()).toBeNull();
    pendente.flush({ id: 99, checkoutUrl: null });
    expect(navegar).not.toHaveBeenCalled();
    expect(checkout.cart.quantidade()).toBe(1);
    expect(sessionStorage.getItem('loja-checkout-v2:1')).toBeNull();
  });

  it('recupera somente a própria tentativa ao entrar de novo e não a apaga ao mudar o carrinho', () => {
    const sessao = TestBed.inject(Sessao);
    const token = sessao.token()!;
    cotar();
    checkout.finalizar();
    http.expectOne(API + '/checkouts').flush({}, { status: 503, statusText: 'Unavailable' });
    const tentativa = checkout.tentativaAnterior();
    sessao.token.set(null);
    expect(checkout.tentativaAnterior()).toBeNull();
    sessao.salvar({ ...token, clienteId: 2 });
    expect(checkout.tentativaAnterior()).toBeNull();
    checkout.cart.alterar(1, 2);
    sessao.salvar(token);
    expect(checkout.tentativaAnterior()).toEqual(tentativa);
    expect(checkout.tentativaAnterior()?.corpo.itens).toEqual([{ skuId: 1, quantidade: 1 }]);
  });

  it('não envia compra se o navegador não consegue persistir a tentativa', () => {
    cotar();
    const salvar = vi.spyOn(TestBed.inject(CheckoutTentativas), 'salvar').mockImplementation(() => {
      throw new Error('quota');
    });
    checkout.finalizar();
    http.expectNone(API + '/checkouts');
    expect(checkout.error()).toContain('armazenamento');
    expect(checkout.busy()).toBe(false);
    salvar.mockRestore();
  });

  it('descarta uma resposta de frete cujo endereço foi invalidado', () => {
    checkout.cotar();
    const frete = http.expectOne(API + '/fretes/cotacoes');
    checkout.enderecoId = 2;
    checkout.invalidar();
    frete.flush([cotacao()]);
    expect(checkout.cotacoes()).toEqual([]);
    expect(checkout.selecionada).toBe('');
  });

  it('bloqueia o pagamento quando o provedor fica indisponível', () => {
    cotar();
    checkout.pagamentoDisponivel.set(false);
    checkout.finalizar();
    http.expectNone(API + '/checkouts');
    expect(checkout.podeFinalizar()).toBe(false);
  });
  for (const enderecoProprio of [true, false]) {
    it(`migra tentativa antiga apenas quando a API comprova propriedade do endereço: ${enderecoProprio}`, () => {
      const corpo = {
        cotacaoId: 'cotacao-antiga',
        enderecoId: 7,
        itens: [{ skuId: 1, quantidade: 1 }],
      };
      const chave = 'chave-antiga-123456789';
      const registro = JSON.stringify({ texto: JSON.stringify(corpo), chave });
      sessionStorage.setItem('loja-checkout', registro);
      fixture.destroy();
      fixture = TestBed.createComponent(Checkout);
      checkout = fixture.componentInstance;
      http.expectOne(API + '/me/enderecos').flush([{ id: enderecoProprio ? 7 : 8 }]);
      http
        .expectOne(API + '/integracoes/status')
        .flush({ pagamentoConfigurado: false, freteConfigurado: false });
      fixture.detectChanges();
      checkout.finalizar();
      if (enderecoProprio) {
        const req = http.expectOne(API + '/checkouts');
        expect(req.request.body).toEqual(corpo);
        expect(req.request.headers.get('Idempotency-Key')).toBe(chave);
        req.flush({}, { status: 503, statusText: 'Unavailable' });
        expect(sessionStorage.getItem('loja-checkout')).toBeNull();
      } else {
        expect(fixture.nativeElement.textContent).toContain('Confira sua tentativa anterior');
        http.expectNone(API + '/checkouts');
        expect(sessionStorage.getItem('loja-checkout')).toBe(registro);
        expect(checkout.tentativaAnterior()).toBeNull();
        expect(checkout.podeFinalizar()).toBe(false);
      }
    });
  }
});
