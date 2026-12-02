import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, Router } from '@angular/router';
import { Checkout } from './checkout';
import { API, Carrinho, Sessao } from '../../store/api';
import { Cotacao, Produto, Sku } from '../../store/models';
import { CheckoutTentativas } from '../../store/checkout-tentativa';
import { vi } from 'vitest';
import { By } from '@angular/platform-browser';
import { FormEndereco, FormPerfil } from '../conta/dados-compra';

describe('Checkout: cotação e recuperação de tentativas', () => {
  let fixture: ComponentFixture<Checkout>;
  let checkout: Checkout;
  let http: HttpTestingController;
  const perfil = {
    id: 1,
    nome: 'Comprador',
    email: 'teste@example.test',
    cpf: '52998224725',
    telefone: '11999999999',
  };
  const endereco = {
    id: 3,
    cep: '01001000',
    logradouro: 'Praça da Sé',
    numero: '20',
    complemento: '',
    bairro: 'Sé',
    cidade: 'São Paulo',
    estado: 'SP',
  };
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
    http.expectOne(API + '/me').flush(perfil);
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

  it('oculta dados pessoais após expiração em repouso e mantém o carrinho para o visitante', async () => {
    checkout.perfil.set({ ...perfil, telefone: null });
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('app-form-perfil')).toBeTruthy();
    expect(fixture.nativeElement.textContent).toContain('Rua das Peças');
    const carrinhoSalvo = localStorage.getItem('loja-carrinho');
    const relogio = vi.spyOn(Date, 'now').mockReturnValue(Date.now() + 1_001_000);
    try {
      await vi.waitFor(
        () => {
          fixture.detectChanges();
          expect(checkout.session.token()).toBeNull();
          expect(fixture.nativeElement.querySelector('app-form-perfil')).toBeNull();
          expect(fixture.nativeElement.textContent).not.toContain('Rua das Peças');
        },
        { timeout: 3000 },
      );
      expect(fixture.nativeElement.textContent).toContain('Entrar para continuar');
      expect(fixture.nativeElement.querySelectorAll('.cart-line')).toHaveLength(1);
      expect(localStorage.getItem('loja-carrinho')).toBe(carrinhoSalvo);
      expect(checkout.podeFinalizar()).toBe(false);
    } finally {
      relogio.mockRestore();
    }
  });

  it('preserva a tentativa incerta se a sessão vencer antes do clique para recuperar', () => {
    const token = checkout.session.token()!;
    cotar();
    checkout.finalizar();
    http.expectOne(API + '/checkouts').flush({}, { status: 503, statusText: 'Indisponível' });
    const tentativa = checkout.tentativaAnterior();
    expect(tentativa?.chave).toBeTruthy();
    const relogio = vi.spyOn(Date, 'now').mockReturnValue(Date.now() + 1_001_000);
    try {
      checkout.finalizar();
      http.expectNone(API + '/checkouts');
      expect(checkout.session.token()).toBeNull();
      expect(checkout.tentativaAnterior()).toBeNull();
      checkout.session.salvar(token);
      expect(checkout.tentativaAnterior()).toEqual(tentativa);
    } finally {
      relogio.mockRestore();
    }
  });

  it('mantém preços de linha identificados como estimativas e destaca a diferença da cotação', () => {
    checkout.cotar();
    http.expectOne(API + '/fretes/cotacoes').flush([{ ...cotacao(), subtotal: 60, total: 75 }]);
    fixture.detectChanges();
    const tela: HTMLElement = fixture.nativeElement;
    const obterAviso = () => tela.querySelector('.order-summary [role=status]');
    expect(tela.querySelector('.cart-line-description')?.textContent).toContain(
      'por unidade (estimativa)',
    );
    expect(tela.querySelector('.cart-line-price')?.textContent).toContain('Total estimado do item');
    expect(obterAviso()?.textContent).toMatch(/subtotal dos produtos mudou de.*50.*para.*60/);
    expect(tela.querySelector('.summary-total dd')?.textContent).toContain('75');
    checkout.alterar(1, 2);
    fixture.detectChanges();
    expect(obterAviso()).toBeNull();
    checkout.cotar();
    http.expectOne(API + '/fretes/cotacoes').flush([{ ...cotacao(), subtotal: 100, total: 115 }]);
    fixture.detectChanges();
    expect(obterAviso()).toBeNull();
  });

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
    http.expectOne(API + '/me').flush(perfil);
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
    http.expectOne(API + '/me').flush(perfil);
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

  it('preserva a cotação ao completar CPF/telefone sem sobrescrever o nome do perfil', () => {
    checkout.perfil.set({ ...perfil, cpf: null, telefone: null });
    cotar();
    expect(checkout.podeFinalizar()).toBe(false);
    fixture.detectChanges();
    const form: FormPerfil = fixture.debugElement.query(By.directive(FormPerfil)).componentInstance;
    Object.assign(form.campos(), { cpf: '529.982.247-25', telefone: '(11) 99999-9999' });
    form.salvar();
    const perfilPut = http.expectOne(API + '/me/dados-compra');
    expect(perfilPut.request.method).toBe('PUT');
    expect(perfilPut.request.body).toEqual({
      cpf: perfil.cpf,
      telefone: perfil.telefone,
    });
    perfilPut.flush(perfil);
    expect(checkout.cotacao()?.referencia).toBe('cotacao-1');
    expect(checkout.podeFinalizar()).toBe(true);
  });

  it('preserva o endereço original após erro e usa o endereço devolvido ao salvar', () => {
    cotar();
    checkout.editarEndereco.set(checkout.enderecoSelecionado()!);
    fixture.detectChanges();
    const form: FormEndereco = fixture.debugElement.query(
      By.directive(FormEndereco),
    ).componentInstance;
    form.campos().numero = '20';
    expect(checkout.enderecoSelecionado()?.numero).toBe('10');
    expect(checkout.podeFinalizar()).toBe(false);
    form.salvar();
    const tentativa = http.expectOne(API + '/me/enderecos/1');
    expect(tentativa.request.method).toBe('PUT');
    expect(tentativa.request.body.id).toBeUndefined();
    tentativa.flush({ message: 'Confira o endereço.' }, { status: 400, statusText: 'Bad Request' });
    expect(form.campos().numero).toBe('20');
    expect(checkout.enderecoSelecionado()?.numero).toBe('10');
    form.salvar();
    http.expectOne(API + '/me/enderecos/1').flush({ ...endereco, id: 1 });
    expect(checkout.enderecoSelecionado()).toEqual({ ...endereco, id: 1 });
    expect(checkout.cotacao()).toBeUndefined();
    expect(checkout.podeFinalizar()).toBe(false);
  });

  it('seleciona o novo endereço no carrinho e exige nova cotação', () => {
    cotar();
    checkout.editarEndereco.set(null);
    fixture.detectChanges();
    const form: FormEndereco = fixture.debugElement.query(
      By.directive(FormEndereco),
    ).componentInstance;
    const { id, ...campos } = endereco;
    form.campos.set({ ...campos, cep: '01001-000' });
    form.salvar();
    const criacao = http.expectOne(API + '/me/enderecos');
    expect(criacao.request.method).toBe('POST');
    expect(criacao.request.body).toEqual(campos);
    criacao.flush(endereco);
    expect(checkout.enderecoId).toBe(id);
    expect(checkout.enderecos()).toHaveLength(2);
    expect(checkout.cotacao()).toBeUndefined();
    expect(checkout.avisoDados()).toContain('Endereço salvo e selecionado.');
    checkout.cotar();
    expect(checkout.avisoDados()).toBe('');
    const frete = http.expectOne(API + '/fretes/cotacoes');
    expect(frete.request.body.enderecoId).toBe(id);
    frete.flush([cotacao()]);
  });

  it('descarta dados pessoais, seleção e cotação ao trocar o comprador na mesma rota', () => {
    fixture.detectChanges();
    checkout.cotar();
    const freteAntigo = http.expectOne(API + '/fretes/cotacoes');
    const sessao = TestBed.inject(Sessao);
    sessao.salvar({ ...sessao.token()!, clienteId: 2 });
    fixture.detectChanges();
    expect(checkout.perfil()).toBeNull();
    expect(checkout.enderecos()).toEqual([]);
    expect(checkout.enderecoId).toBeNull();
    http.expectOne(API + '/me').flush({ ...perfil, id: 2, cpf: null, telefone: null });
    http.expectOne(API + '/me/enderecos').flush([]);
    freteAntigo.flush([cotacao()]);
    expect(checkout.cotacao()).toBeUndefined();
    expect(checkout.podeFinalizar()).toBe(false);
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
  it('encaminha uma tentativa recuperada ao detalhe quando a reserva venceu antes da resposta', () => {
    const navegar = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    cotar();
    checkout.finalizar();
    const primeira = http.expectOne(API + '/checkouts');
    primeira.flush({}, { status: 503, statusText: 'Unavailable' });
    checkout.finalizar();
    const repeticao = http.expectOne(API + '/checkouts');
    expect(repeticao.request.headers.get('Idempotency-Key')).toBe(
      primeira.request.headers.get('Idempotency-Key'),
    );
    repeticao.flush({
      id: 8,
      checkoutUrl: 'https://pagamento.example.test',
      pagamento: 'PENDENTE',
      cancelado: false,
      cancelamentoSolicitado: false,
      reservaAtiva: true,
      expiraEm: new Date(Date.now() - 1000).toISOString(),
    });
    expect(navegar).toHaveBeenCalledWith(['/conta/pedidos', 8]);
  });
  it('permite repetir a verificação do endereço legado após falha sem trocar corpo nem chave', () => {
    const corpo = {
      cotacaoId: 'cotacao-antiga',
      enderecoId: 7,
      itens: [{ skuId: 1, quantidade: 2 }],
    };
    const chave = 'chave-antiga-123456789';
    const registro = JSON.stringify({ texto: JSON.stringify(corpo), chave });
    sessionStorage.setItem('loja-checkout', registro);
    fixture.destroy();
    fixture = TestBed.createComponent(Checkout);
    checkout = fixture.componentInstance;
    http.expectOne(API + '/me').flush(perfil);
    http
      .expectOne(API + '/integracoes/status')
      .flush({ pagamentoConfigurado: true, freteConfigurado: true });
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Verificando o endereço');
    http
      .expectOne(API + '/me/enderecos')
      .flush(
        { message: 'Consulta temporariamente indisponível.' },
        { status: 503, statusText: 'Unavailable' },
      );
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Consulta temporariamente indisponível.');
    expect(sessionStorage.getItem('loja-checkout')).toBe(registro);
    const repetir = fixture.nativeElement.querySelector('button') as HTMLButtonElement;
    repetir.click();
    repetir.click();
    checkout.finalizar();
    http.expectNone(API + '/checkouts');
    http.expectOne(API + '/me/enderecos').flush([{ ...endereco, id: 7 }]);
    checkout.finalizar();
    const req = http.expectOne(API + '/checkouts');
    expect(req.request.body).toEqual(corpo);
    expect(req.request.headers.get('Idempotency-Key')).toBe(chave);
    req.flush({}, { status: 503, statusText: 'Unavailable' });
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
      http.expectOne(API + '/me').flush(perfil);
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
