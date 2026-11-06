import { TestBed } from '@angular/core/testing';
import { provideHttpClient, withInterceptors, HttpClient } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { API, Sessao, authInterceptor, Carrinho } from './api';
import { Produto, Sku, Token } from './models';
describe('Proteção do token e carrinho', () => {
  beforeEach(() => {
    sessionStorage.clear();
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
      ],
    });
  });
  it('envia Bearer apenas à API da loja', () => {
    TestBed.inject(Sessao).salvar({
      accessToken: 'fake-test-token',
      tokenType: 'Bearer',
      expiresIn: 1000,
      role: 'USER',
      clienteId: 1,
    });
    const http = TestBed.inject(HttpClient),
      mock = TestBed.inject(HttpTestingController);
    for (const url of [API + '/me', 'https://terceiro.example/api', API + '-outro/me']) {
      http.get(url).subscribe();
      const req = mock.expectOne(url);
      expect(req.request.headers.has('Authorization')).toBe(url === API + '/me');
      req.flush({});
    }
    mock.verify();
    expect(localStorage.getItem('loja-sessao')).toBeNull();
  });
  it('descarta sessão expirada', () => {
    sessionStorage.setItem(
      'loja-sessao',
      JSON.stringify({ expira: 0, token: { accessToken: 'expired' } }),
    );
    expect(TestBed.inject(Sessao).valido()).toBeNull();
  });
  it('não envia Bearer aos endpoints públicos de autenticação', () => {
    const sessao = TestBed.inject(Sessao);
    sessao.salvar({
      accessToken: 'token-atual',
      tokenType: 'Bearer',
      expiresIn: 1000,
      role: 'USER',
      clienteId: 1,
    });
    const http = TestBed.inject(HttpClient),
      mock = TestBed.inject(HttpTestingController);
    for (const path of ['login', 'register', 'recuperacao-senha', 'redefinicao-senha']) {
      http.post(API + '/auth/' + path, {}).subscribe({ error: () => {} });
      const req = mock.expectOne(API + '/auth/' + path);
      expect(req.request.headers.has('Authorization')).toBe(false);
      req.flush({}, { status: 401, statusText: 'Unauthorized' });
      expect(sessao.valido()?.accessToken).toBe('token-atual');
    }
    mock.verify();
  });
  it('401 autenticado limpa somente a sessão, preservando checkout e carrinho', () => {
    const sessao = TestBed.inject(Sessao);
    sessao.salvar({
      accessToken: 'revogado',
      tokenType: 'Bearer',
      expiresIn: 1000,
      role: 'USER',
      clienteId: 1,
    });
    sessionStorage.setItem('loja-checkout:1', 'pendente');
    localStorage.setItem('loja-carrinho', 'itens');
    const http = TestBed.inject(HttpClient),
      mock = TestBed.inject(HttpTestingController);
    http.get(API + '/me').subscribe({ error: () => {} });
    mock.expectOne(API + '/me').flush({}, { status: 401, statusText: 'Unauthorized' });
    expect(sessao.token()).toBeNull();
    expect(sessionStorage.getItem('loja-sessao')).toBeNull();
    expect(sessionStorage.getItem('loja-checkout:1')).toBe('pendente');
    expect(localStorage.getItem('loja-carrinho')).toBe('itens');
    mock.verify();
  });
  it('401 antigo, externo e 403 não apagam a sessão atual', () => {
    const sessao = TestBed.inject(Sessao);
    const token: Token = {
      accessToken: 'antigo',
      tokenType: 'Bearer',
      expiresIn: 1000,
      role: 'USER',
      clienteId: 1,
    };
    sessao.salvar(token);
    const http = TestBed.inject(HttpClient),
      mock = TestBed.inject(HttpTestingController);
    http.get(API + '/me').subscribe({ error: () => {} });
    const antiga = mock.expectOne(API + '/me');
    sessao.salvar({ ...token, accessToken: 'atual' });
    antiga.flush({}, { status: 401, statusText: 'Unauthorized' });
    for (const [url, status] of [
      ['https://externo.example/api', 401],
      [API + '/admin/pedidos', 403],
    ] as const) {
      http.get(url).subscribe({ error: () => {} });
      mock.expectOne(url).flush({}, { status, statusText: 'Denied' });
      expect(sessao.valido()?.accessToken).toBe('atual');
    }
    mock.verify();
  });
  it('limita quantidades e mantém pronta entrega e encomenda distintas', () => {
    const c = TestBed.inject(Carrinho);
    const p = { slug: 'peca', nome: 'Peça' } as Produto;
    const s = {
      id: 1,
      preco: 10,
      material: 'PLA',
      cor: 'Azul',
      tamanho: '10cm',
      modalidade: 'PRONTA_ENTREGA',
      disponivel: 1,
      limitePorPedido: 3,
    } as Sku;
    expect(c.adicionar(p, s, 1)).toBe(true);
    expect(c.adicionar(p, s, 1)).toBe(false);
    expect(c.adicionar(p, { ...s, id: 2, modalidade: 'ENCOMENDA' }, 1)).toBe(true);
    expect(c.linhas().length).toBe(2);
    expect(c.total()).toBe(20);
  });
});
