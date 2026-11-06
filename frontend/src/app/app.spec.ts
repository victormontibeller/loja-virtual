import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { App } from './app';
describe('Loja 3D', () => {
  it('oferece navegação acessível para a loja e carrinho', async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    expect(fixture.nativeElement.querySelector('nav').getAttribute('aria-label')).toBe(
      'Navegação principal',
    );
    expect(fixture.nativeElement.textContent).toContain('Carrinho');
    expect(fixture.nativeElement.querySelector('.skip').getAttribute('href')).toBe('/#conteudo');
    for (const [url, href] of [
      ['/redefinir-senha#token=exemplo', '/redefinir-senha#conteudo'],
      ['/?familiaId=2&busca=peca#anterior', '/?familiaId=2&busca=peca#conteudo'],
    ]) {
      fixture.componentInstance.url.set(url);
      fixture.detectChanges();
      expect(fixture.nativeElement.querySelector('.skip').getAttribute('href')).toBe(href);
    }
  });
});
