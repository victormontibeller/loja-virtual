import { Location } from '@angular/common';
import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { API, Sessao, authInterceptor } from '../../store/api';
import { RecuperacaoSenha, MENSAGEM_RECUPERACAO } from './recuperacao-senha';
import { RedefinicaoSenha } from './redefinicao-senha';

@Component({ template: '<p>Entrar</p>' })
class Destino {}

const tokenRecuperacao = 'r'.repeat(43);
const senha = 'Minha-nova-senha-2026';

describe('Recuperação de senha', () => {
  let http: HttpTestingController;
  beforeEach(() => {
    sessionStorage.clear();
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        provideRouter([
          { path: 'esqueci-senha', component: RecuperacaoSenha },
          { path: 'redefinir-senha', component: RedefinicaoSenha },
          { path: 'entrar', component: Destino },
        ]),
      ],
    });
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => http.verify());

  function autenticar(accessToken = 'sessao-anterior') {
    TestBed.inject(Sessao).salvar({
      accessToken,
      tokenType: 'Bearer',
      expiresIn: 1000,
      role: 'USER',
      clienteId: 7,
    });
  }

  async function abrirRedefinicao(fragmento = 'token=' + tokenRecuperacao) {
    const harness = await RouterTestingHarness.create();
    const tela = await harness.navigateByUrl('/redefinir-senha#' + fragmento, RedefinicaoSenha);
    return { harness, tela };
  }

  it('mostra a mesma resposta neutra para qualquer e-mail e bloqueia envio duplicado', async () => {
    const harness = await RouterTestingHarness.create();
    const tela = await harness.navigateByUrl('/esqueci-senha', RecuperacaoSenha);
    tela.email = '  Pessoa@Example.test  ';
    tela.enviar();
    tela.enviar();
    const req = http.expectOne(API + '/auth/recuperacao-senha');
    expect(req.request.body).toEqual({ email: 'Pessoa@Example.test' });
    req.flush(
      { message: 'resposta que não deve ser refletida' },
      { status: 202, statusText: 'Accepted' },
    );
    harness.detectChanges();
    expect(harness.routeNativeElement?.textContent).toContain(MENSAGEM_RECUPERACAO);
    expect(harness.routeNativeElement?.textContent).not.toContain(
      'resposta que não deve ser refletida',
    );
    expect(tela.email).toBe('');
    expect(harness.routeNativeElement?.querySelector('form')).toBeNull();
  });

  for (const status of [429, 503]) {
    it(`permite tentar novamente após recuperação com ${status}`, async () => {
      const harness = await RouterTestingHarness.create();
      const tela = await harness.navigateByUrl('/esqueci-senha', RecuperacaoSenha);
      tela.email = 'pessoa@example.test';
      tela.enviar();
      http
        .expectOne(API + '/auth/recuperacao-senha')
        .flush({ message: 'interno' }, { status, statusText: 'Error' });
      expect(tela.loading()).toBe(false);
      expect(tela.enviado()).toBe(false);
      expect(tela.error()).not.toContain('interno');
      expect(tela.error()).toContain(status === 429 ? 'Aguarde' : 'indisponível');
    });
  }

  it('retira token da URL sem gravar em storage e preserva formulário após o atalho de conteúdo', async () => {
    const { harness, tela } = await abrirRedefinicao();
    expect(TestBed.inject(Location).path(true)).toBe('/redefinir-senha');
    expect(JSON.stringify(sessionStorage)).not.toContain(tokenRecuperacao);
    expect(JSON.stringify(localStorage)).not.toContain(tokenRecuperacao);
    http.expectNone(API + '/auth/redefinicao-senha');
    await harness.navigateByUrl('/redefinir-senha#conteudo', RedefinicaoSenha);
    tela.password = senha;
    tela.confirmacao = senha;
    tela.enviar();
    const req = http.expectOne(API + '/auth/redefinicao-senha');
    expect(req.request.body).toEqual({
      token: tokenRecuperacao,
      password: senha,
    });
    req.flush(null, { status: 204, statusText: 'No Content' });
  });

  for (const fragmento of [
    '',
    'conteudo',
    'token=',
    'token=a&token=b',
    'token=' + 'x'.repeat(513),
  ]) {
    it(`não envia token ausente, duplicado ou excessivo (fragmento com ${fragmento.length} caracteres)`, async () => {
      const { tela } = await abrirRedefinicao(fragmento);
      expect(tela.invalido()).toBe(true);
      tela.password = senha;
      tela.confirmacao = senha;
      tela.enviar();
      http.expectNone(API + '/auth/redefinicao-senha');
    });
  }

  it('não aceita token pela querystring', async () => {
    const harness = await RouterTestingHarness.create();
    const tela = await harness.navigateByUrl(
      '/redefinir-senha?token=' + tokenRecuperacao,
      RedefinicaoSenha,
    );
    expect(tela.invalido()).toBe(true);
    expect(TestBed.inject(Location).path(true)).toBe('/redefinir-senha');
  });

  it('rejeita senha divergente, curta ou acima de 72 bytes sem truncar', async () => {
    const { tela } = await abrirRedefinicao();
    for (const [password, confirmacao] of [
      [senha, 'diferente'],
      ['curta', 'curta'],
      ['á'.repeat(40), 'á'.repeat(40)],
    ]) {
      tela.password = password;
      tela.confirmacao = confirmacao;
      tela.enviar();
      http.expectNone(API + '/auth/redefinicao-senha');
      expect(tela.password).toBe(password);
    }
    expect(tela.error()).toContain('72 bytes');
  });

  it('aceita 72 bytes, encerra sessão sem apagar checkout/carrinho e não faz login automático', async () => {
    autenticar();
    sessionStorage.setItem('loja-checkout:7', 'tentativa-pendente');
    localStorage.setItem('loja-carrinho', 'carrinho-preservado');
    const { harness, tela } = await abrirRedefinicao();
    tela.password = 'á'.repeat(36);
    tela.confirmacao = tela.password;
    tela.enviar();
    const req = http.expectOne(API + '/auth/redefinicao-senha');
    expect(req.request.headers.has('Authorization')).toBe(false);
    expect(req.request.body.password).toBe('á'.repeat(36));
    req.flush(null, { status: 204, statusText: 'No Content' });
    harness.detectChanges();
    expect(TestBed.inject(Sessao).valido()).toBeNull();
    expect(sessionStorage.getItem('loja-sessao')).toBeNull();
    expect(sessionStorage.getItem('loja-checkout:7')).toBe('tentativa-pendente');
    expect(localStorage.getItem('loja-carrinho')).toBe('carrinho-preservado');
    expect(tela.password).toBe('');
    expect(tela.confirmacao).toBe('');
    expect(harness.routeNativeElement?.textContent).toContain('Senha redefinida');
    expect(TestBed.inject(Router).url).not.toBe('/entrar');
    tela.enviar();
    http.expectNone(API + '/auth/redefinicao-senha');
  });

  it('não apaga sessão iniciada enquanto a redefinição estava pendente', async () => {
    autenticar();
    const { tela } = await abrirRedefinicao();
    tela.password = tela.confirmacao = senha;
    tela.enviar();
    const req = http.expectOne(API + '/auth/redefinicao-senha');
    autenticar('sessao-nova');
    req.flush(null, { status: 204, statusText: 'No Content' });
    expect(TestBed.inject(Sessao).valido()?.accessToken).toBe('sessao-nova');
  });

  it('mantém token após validação de senha administrativa para permitir corrigir', async () => {
    const { tela } = await abrirRedefinicao();
    tela.password = tela.confirmacao = '1234567890';
    tela.enviar();
    http
      .expectOne(API + '/auth/redefinicao-senha')
      .flush({ code: 'VALIDACAO', message: 'interno' }, { status: 400, statusText: 'Bad Request' });
    expect(tela.invalido()).toBe(false);
    expect(tela.error()).toContain('12 para administradores');
    tela.password = tela.confirmacao = senha;
    tela.enviar();
    const req = http.expectOne(API + '/auth/redefinicao-senha');
    expect(req.request.body.token).toBe(tokenRecuperacao);
    req.flush(null, { status: 204, statusText: 'No Content' });
  });

  it('desativa formulário para link inválido, expirado ou usado e limpa senha', async () => {
    const { harness, tela } = await abrirRedefinicao();
    tela.password = tela.confirmacao = senha;
    tela.enviar();
    http
      .expectOne(API + '/auth/redefinicao-senha')
      .flush({ code: 'RECUPERACAO_INVALIDA' }, { status: 400, statusText: 'Bad Request' });
    harness.detectChanges();
    expect(tela.invalido()).toBe(true);
    expect(tela.password).toBe('');
    expect(harness.routeNativeElement?.querySelector('form')).toBeNull();
    expect(harness.routeNativeElement?.textContent).toContain('Solicitar novo link');
  });
});
