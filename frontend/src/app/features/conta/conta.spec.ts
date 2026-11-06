import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { Auth } from './conta';
import { API } from '../../store/api';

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
        ]),
      ],
    });
  });
  for (const [retorno, esperado] of [
    ['/carrinho', '/carrinho'],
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
