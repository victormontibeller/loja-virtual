import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { Pedidos } from './pedidos';
import { API } from '../../store/api';
import { Pedido } from '../../store/models';
import { proximaEtapaPedido } from './etapa-pedido';

const pedido = (id: number): Pedido => ({
  id,
  codigo: 'PED-' + id,
  enderecoSnapshot: '{}',
  subtotal: 50,
  frete: 15,
  total: 65,
  servicoFrete: 'PAC',
  prazoPreparacao: 5,
  prazoTransito: 3,
  entregaEstimada: '2026-11-01',
  criadoEm: '2026-10-20T12:00:00Z',
  expiraEm: '2026-10-20T12:30:00Z',
  reservaAtiva: false,
  pagamento: 'APROVADO',
  producao: 'EM_PRODUCAO',
  entrega: 'AGUARDANDO',
  cancelado: false,
  cancelamentoSolicitado: false,
  rastreamento: null,
  checkoutUrl: 'https://pagamento.example.test',
  itens: [],
  historico: [],
});

describe('Pedidos: navegação e etapas independentes', () => {
  let http: HttpTestingController;
  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([
          { path: 'conta/pedidos', component: Pedidos },
          { path: 'conta/pedidos/:id', component: Pedidos },
          { path: 'admin/producao', component: Pedidos, data: { admin: true, fila: true } },
          { path: 'admin/pedidos', component: Pedidos, data: { admin: true } },
          { path: 'admin/pedidos/:id', component: Pedidos, data: { admin: true } },
        ]),
      ],
    });
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => http.verify());

  it('atualiza o pedido quando o id muda na mesma rota e cancela a leitura antiga', async () => {
    const harness = await RouterTestingHarness.create();
    await harness.navigateByUrl('/conta/pedidos/1', Pedidos);
    const antigo = http.expectOne(API + '/me/pedidos/1');
    await harness.navigateByUrl('/conta/pedidos/2', Pedidos);
    expect(antigo.cancelled).toBe(true);
    http.expectOne(API + '/me/pedidos/2').flush(pedido(2));
    harness.detectChanges();
    expect(harness.routeNativeElement?.textContent).toContain('PED-2');
    expect(harness.routeNativeElement?.textContent).not.toContain('PED-1');
  });

  it('mostra pagamento, produção e entrega sem oferecer pagamento já aprovado', async () => {
    const harness = await RouterTestingHarness.create();
    await harness.navigateByUrl('/conta/pedidos/1', Pedidos);
    http.expectOne(API + '/me/pedidos/1').flush(pedido(1));
    harness.detectChanges();
    const tela = harness.routeNativeElement!;
    expect(tela.textContent).toContain('Aprovado');
    expect(tela.textContent).toContain('Em produção');
    expect(tela.textContent).toContain('Aguardando');
    expect(tela.textContent).toContain('5 dias úteis e transporte de 3 dias corridos.');
    expect(tela.textContent).not.toContain('Continuar pagamento');
  });

  it('não exibe expedição antes de concluir a produção', async () => {
    const harness = await RouterTestingHarness.create();
    await harness.navigateByUrl('/admin/pedidos/1', Pedidos);
    http.expectOne(API + '/admin/pedidos/1').flush(pedido(1));
    harness.detectChanges();
    expect(harness.routeNativeElement?.textContent).toContain('Concluir produção');
    expect(harness.routeNativeElement?.textContent).not.toContain('Registrar envio');
  });

  for (const [url, consulta] of [
    ['/admin/producao?page=2', '/admin/producao?page=2'],
    ['/admin/pedidos?page=2&fila=EXPEDICAO', '/admin/pedidos?page=2&fila=EXPEDICAO'],
    ['/admin/pedidos?page=2&fila=ANALISE', '/admin/pedidos?page=2&fila=ANALISE'],
    ['/conta/pedidos?page=2', '/me/pedidos?page=2'],
  ]) {
    it('conserva a origem da lista no detalhe em ' + url, async () => {
      const h = await RouterTestingHarness.create();
      await h.navigateByUrl(url, Pedidos);
      http
        .expectOne(API + consulta)
        .flush({ content: [pedido(7)], number: 2, size: 1, totalPages: 4, totalElements: 4 });
      h.detectChanges();
      const link = h
        .routeNativeElement!.querySelector('.order-details-link')!
        .getAttribute('href')!;
      await h.navigateByUrl(link, Pedidos);
      http
        .expectOne(API + (url.startsWith('/conta') ? '/me' : '/admin') + '/pedidos/7')
        .flush(pedido(7));
      h.detectChanges();
      expect(h.routeNativeElement!.querySelector('.back-link')!.getAttribute('href')).toBe(url);
    });
  }

  it('prioriza a situação financeira durante revisão, solicitação e reembolso', () => {
    const p = { ...pedido(1), pagamento: 'REVISAO' };
    expect(proximaEtapaPedido(p)).toContain('revisando');
    expect(proximaEtapaPedido({ ...p, cancelamentoSolicitado: true })).toContain('cancelamento');
    expect(
      proximaEtapaPedido({
        ...p,
        cancelado: true,
        cancelamentoSolicitado: true,
        pagamento: 'REEMBOLSANDO',
      }),
    ).toContain('confirmação do reembolso');
    expect(proximaEtapaPedido({ ...p, cancelado: true, pagamento: 'ESTORNADO' })).toContain(
      'Reembolso integral confirmado',
    );
  });

  it('mantém o rastreamento disponível para cópia manual quando a área de transferência falha', async () => {
    const codigo = 'AA123456789BR';
    const h = await RouterTestingHarness.create();
    const tela = await h.navigateByUrl('/conta/pedidos/1', Pedidos);
    http
      .expectOne(API + '/me/pedidos/1')
      .flush({ ...pedido(1), entrega: 'ENVIADO', rastreamento: codigo });
    vi.stubGlobal('navigator', {
      clipboard: { writeText: () => Promise.reject(new Error('Acesso negado')) },
    });
    try {
      await tela.copiarRastreio(codigo);
      h.detectChanges();
      expect(h.routeNativeElement!.querySelector('.tracking')?.textContent).toContain(codigo);
      expect(tela.mensagemRastreio()).toContain('Selecione o código');
    } finally {
      vi.unstubAllGlobals();
    }
  });
  for (const [estado, ativa, futuro, mostraPrazo] of [
    ['PENDENTE', true, true, true],
    ['PENDENTE', false, true, false],
    ['PENDENTE', true, false, false],
    ['APROVADO', true, true, false],
    ['EXPIRADO', false, false, false],
  ] as const) {
    it(`exibe prazo real somente para reserva vigente: ${estado}, ativa=${ativa}, futuro=${futuro}`, async () => {
      const harness = await RouterTestingHarness.create();
      await harness.navigateByUrl('/conta/pedidos/1', Pedidos);
      http.expectOne(API + '/me/pedidos/1').flush({
        ...pedido(1),
        pagamento: estado,
        reservaAtiva: ativa,
        expiraEm: new Date(Date.now() + (futuro ? 60_000 : -60_000)).toISOString(),
      });
      harness.detectChanges();
      expect(harness.routeNativeElement?.textContent?.includes('Reserva dos itens até')).toBe(
        mostraPrazo,
      );
      expect(harness.routeNativeElement?.textContent?.includes('Continuar pagamento')).toBe(
        mostraPrazo,
      );
    });
  }
});
