import { TestBed } from '@angular/core/testing';
import { PreferenciaTema } from './tema';

describe('Preferência de tema', () => {
  beforeEach(() => {
    localStorage.removeItem('loja-tema');
    TestBed.configureTestingModule({});
  });

  afterEach(() => {
    vi.restoreAllMocks();
    localStorage.removeItem('loja-tema');
    document.documentElement.removeAttribute('data-tema');
  });

  it('restaura o modo escuro salvo e persiste a próxima escolha', () => {
    localStorage.setItem('loja-tema', 'escuro');
    const tema = TestBed.inject(PreferenciaTema);
    expect(tema.atual()).toBe('escuro');
    expect(document.documentElement.dataset['tema']).toBe('escuro');
    tema.alternar();
    expect(localStorage.getItem('loja-tema')).toBe('claro');
    expect(document.documentElement.dataset['tema']).toBe('claro');
  });

  it('usa o modo claro quando o valor salvo é desconhecido', () => {
    localStorage.setItem('loja-tema', 'inválido');
    expect(TestBed.inject(PreferenciaTema).atual()).toBe('claro');
  });

  it('acompanha a preferência de outra aba e a limpeza do armazenamento local', () => {
    const tema = TestBed.inject(PreferenciaTema);
    localStorage.setItem('loja-tema', 'escuro');
    const evento = (key: string | null, storageArea: Storage) =>
      window.dispatchEvent(new StorageEvent('storage', { key, storageArea }));
    evento('loja-tema', sessionStorage);
    evento('loja-carrinho', localStorage);
    expect(tema.atual()).toBe('claro');
    evento('loja-tema', localStorage);
    expect(tema.atual()).toBe('escuro');
    localStorage.removeItem('loja-tema');
    evento(null, localStorage);
    expect(tema.atual()).toBe('claro');
  });

  it('mantém a alternância em memória se o navegador bloquear o armazenamento', () => {
    vi.spyOn(window, 'localStorage', 'get').mockImplementation(() => {
      throw new DOMException('Armazenamento indisponível', 'SecurityError');
    });
    const tema = TestBed.inject(PreferenciaTema);
    expect(tema.atual()).toBe('claro');
    tema.alternar();
    expect(document.documentElement.dataset['tema']).toBe('escuro');
  });

  it('aplica a escolha mesmo quando a gravação falha', () => {
    const tema = TestBed.inject(PreferenciaTema);
    vi.spyOn(Storage.prototype, 'setItem').mockImplementation(() => {
      throw new DOMException('Armazenamento cheio', 'QuotaExceededError');
    });
    tema.alternar();
    expect(tema.atual()).toBe('escuro');
    expect(document.documentElement.dataset['tema']).toBe('escuro');
  });
});
