import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { Auth, Conta } from './conta';
import { FormEndereco } from './dados-compra';
import { By } from '@angular/platform-browser';
import { API, Sessao } from '../../store/api';

@Component({ template: '<p>Carrinho</p>' })
class Destino {}

describe('Retorno seguro após autenticação', () => {
  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([
          { path: 'entrar', component: Auth },
          { path: 'cadastro', component: Auth, data: { cadastro: true } },
          { path: 'carrinho', component: Destino },
          { path: 'conta', component: Destino },
          { path: 'conta/pedidos', component: Destino },
          { path: 'conta/pedidos/:id', component: Destino },
        ]),
      ],
    });
  });
  for (const [retorno, esperado] of [
    ['/carrinho', '/carrinho'],
    ['/conta/pedidos?page=2', '/conta/pedidos?page=2'],
    ['/conta/pedidos/7?page=2', '/conta/pedidos/7?page=2'],
    ['/conta/pedidos?page=-1', '/conta'],
    ['/conta/pedidos?page=1&destino=externo', '/conta'],
    ['/conta/pedidos?page=999999999999999999999999', '/conta'],
    ['//externo.example', '/conta'],
    ['https://externo.example', '/conta'],
  ]) {
    it(`após login, retorno ${retorno} termina em ${esperado}`, async () => {
      const harness = await RouterTestingHarness.create();
      const auth = await harness.navigateByUrl(
        '/entrar?retorno=' + encodeURIComponent(retorno),
        Auth,
      );
      auth.email = 'cliente@example.test';
      auth.password = 'senha-valida';
      auth.enviar();
      const http = TestBed.inject(HttpTestingController);
      http.expectOne(API + '/auth/login').flush({
        accessToken: 'teste',
        tokenType: 'Bearer',
        expiresIn: 1000,
        role: 'USER',
        clienteId: 1,
      });
      await harness.fixture.whenStable();
      expect(TestBed.inject(Router).url).toBe(esperado);
      http.verify();
    });
  }
  for (const rota of ['cadastro', 'entrar']) {
    it(`rejeita senha acima de 72 bytes no ${rota}, sem enviar nem truncar`, async () => {
      const harness = await RouterTestingHarness.create();
      const auth = await harness.navigateByUrl('/' + rota, Auth);
      auth.nome = 'Comprador';
      auth.email = 'cliente@example.test';
      auth.password = 'á'.repeat(40);
      auth.enviar();
      harness.detectChanges();
      const http = TestBed.inject(HttpTestingController);
      http.expectNone(API + '/auth/' + (rota === 'cadastro' ? 'register' : 'login'));
      expect(auth.error()).toContain('72 bytes');
      expect(auth.password).toBe('á'.repeat(40));
      expect(harness.routeNativeElement?.querySelector('button')?.disabled).toBe(true);
      http.verify();
    });
  }
  it('permite 36 caracteres acentuados, exatamente 72 bytes, sem modificar a senha', async () => {
    const harness = await RouterTestingHarness.create();
    const auth = await harness.navigateByUrl('/cadastro', Auth);
    auth.nome = 'Comprador';
    auth.email = 'cliente@example.test';
    auth.password = 'á'.repeat(36);
    auth.enviar();
    const http = TestBed.inject(HttpTestingController);
    const req = http.expectOne(API + '/auth/register');
    expect(req.request.body.password).toBe('á'.repeat(36));
    req.flush({ message: 'Erro controlado' }, { status: 503, statusText: 'Unavailable' });
    http.verify();
  });
});

describe('Minha conta', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([{ path: 'conta', component: Conta }]),
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    });
    TestBed.inject(Sessao).salvar({
      accessToken: 'sessao-de-teste',
      tokenType: 'Bearer',
      expiresIn: 3600,
      role: 'USER',
      clienteId: 1,
    });
  });

  it('aguarda a lista após falha e nova tentativa antes de permitir gravar um endereço', async () => {
    const harness = await RouterTestingHarness.create();
    const conta = await harness.navigateByUrl('/conta', Conta);
    const http = TestBed.inject(HttpTestingController);
    http
      .expectOne(API + '/me')
      .flush({ id: 1, nome: 'Comprador', email: 'teste@example.test', cpf: null, telefone: null });
    http.expectOne(API + '/me/pedidos?size=1').flush({ content: [] });
    const enderecoForm = () => harness.routeDebugElement!.query(By.directive(FormEndereco));
    expect(enderecoForm()).toBeNull();
    const primeiros = http.expectOne(API + '/me/enderecos');
    primeiros.flush({ message: 'Falha temporária.' }, { status: 503, statusText: 'Unavailable' });
    harness.detectChanges();
    expect(harness.routeNativeElement!.textContent).toContain('Falha temporária.');
    expect(enderecoForm()).toBeNull();
    const retry = [...harness.routeNativeElement!.querySelectorAll('button')].find((b) =>
      b.textContent.includes('Tentar carregar endereços'),
    )!;
    retry.click();
    retry.click();
    harness.detectChanges();
    expect(enderecoForm()).toBeNull();
    const existente = {
      id: 1,
      cep: '01001000',
      logradouro: 'Praça da Sé',
      numero: '10',
      complemento: '',
      bairro: 'Sé',
      cidade: 'São Paulo',
      estado: 'SP',
    };
    http.expectOne(API + '/me/enderecos').flush([existente]);
    harness.detectChanges();
    const form: FormEndereco = enderecoForm().componentInstance;
    const { id, ...campos } = existente;
    form.campos.set({ ...campos, numero: '20' });
    form.salvar();
    const salvar = http.expectOne(API + '/me/enderecos');
    expect(salvar.request.method).toBe('POST');
    salvar.flush({ ...form.campos(), id: 2 });
    expect(conta.enderecos().map((e) => e.id)).toEqual([id, 2]);
    http.verify();
  });

  it('atualiza o prazo da reserva e esconde os dados quando a sessão expira na página aberta', async () => {
    const h = await RouterTestingHarness.create();
    await h.navigateByUrl('/conta', Conta);
    const http = TestBed.inject(HttpTestingController);
    http
      .expectOne(API + '/me')
      .flush({ id: 1, nome: 'Cliente', email: 'pessoa@example.test', cpf: null, telefone: null });
    http.expectOne(API + '/me/enderecos').flush([]);
    const inicio = Date.now();
    http.expectOne(API + '/me/pedidos?size=1').flush({
      content: [
        {
          id: 3,
          codigo: 'PED-3',
          criadoEm: new Date(inicio).toISOString(),
          total: 55,
          pagamento: 'PENDENTE',
          reservaAtiva: true,
          expiraEm: new Date(inicio + 60_000).toISOString(),
          checkoutUrl: 'https://pagamento.example.test',
        },
      ],
    });
    h.detectChanges();
    expect(h.routeNativeElement!.textContent).toContain('Conclua o pagamento');
    const relogio = vi.spyOn(Date, 'now').mockReturnValue(inicio + 61_000);
    try {
      await vi.waitFor(
        () => {
          h.detectChanges();
          expect(h.routeNativeElement!.textContent).toContain('A reserva terminou');
        },
        { timeout: 3000 },
      );
      relogio.mockReturnValue(inicio + 3_700_000);
      await vi.waitFor(
        () => {
          h.detectChanges();
          expect(h.routeNativeElement!.querySelector('a[href^="/entrar"]')).toBeTruthy();
        },
        { timeout: 3000 },
      );
      expect(h.routeNativeElement!.textContent).not.toContain('PED-3');
      expect(h.routeNativeElement!.querySelector('app-form-perfil')).toBeNull();
    } finally {
      relogio.mockRestore();
    }
    http.verify();
  });
});
