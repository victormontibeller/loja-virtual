import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { API, Api } from './api';

describe('Variantes de imagem', () => {
  it('mantém a URL de detalhe e solicita miniatura sem duplicar parâmetros', () => {
    TestBed.configureTestingModule({ providers: [provideHttpClient()] });
    const api = TestBed.inject(Api);
    const path = '/api/media/12345678-1234-1234-1234-123456789abc.png';
    expect(api.image(path)).toBe(new URL(path, API).href);
    expect(api.image(path, 'miniatura')).toBe(new URL(path, API).href + '?tamanho=miniatura');
    expect(api.image(path + '?tamanho=detalhe', 'miniatura'))
      .toBe(new URL(path, API).href + '?tamanho=miniatura');
  });
});
