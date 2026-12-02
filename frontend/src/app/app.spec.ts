import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { App } from './app';
describe('Loja 3D', () => {
  beforeEach(async () => {
    window.localStorage.removeItem('loja-tema');
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
  });

  it('oferece navegação acessível para a loja e carrinho', async () => {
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

  it('oferece o mesmo controle de tema na loja e na administração', async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const botao = fixture.nativeElement.querySelector('.theme-toggle') as HTMLButtonElement;
    expect(botao.getAttribute('aria-label')).toBe('Ativar modo escuro');
    botao.click();
    await fixture.whenStable();
    expect(botao.title).toBe('Ativar modo claro');
    expect(document.documentElement.dataset['tema']).toBe('escuro');
    fixture.componentInstance.url.set('/admin');
    fixture.detectChanges();
    const controleAdmin = fixture.nativeElement.querySelector('.theme-toggle') as HTMLButtonElement;
    expect(controleAdmin.getAttribute('aria-label')).toBe('Ativar modo claro');
    controleAdmin.click();
    await fixture.whenStable();
    expect(document.documentElement.dataset['tema']).toBe('claro');
  });
});
