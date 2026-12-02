import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { MatDialog, MatDialogRef, MatDialogState } from '@angular/material/dialog';
import { firstValueFrom } from 'rxjs';
import { Admin } from './admin';
import { Pendencias } from './pendencias';
import { ProdutoFormDialogComponent } from '../catalogo/produtos/produto-form-dialog.component';
import { API } from '../../store/api';
import { Produto } from '../../store/models';

const produto: Produto = {
  id: 1,
  versao: 4,
  codigo: 'P1',
  slug: 'peca',
  nome: 'Peça',
  descricao: 'Descrição',
  familiaId: 1,
  familia: 'Decoração',
  ativo: true,
  imagens: [],
  acabamento: '',
  cuidados: '',
  skus: [
    {
      id: 10,
      versao: 7,
      codigo: 'S1',
      material: 'PLA',
      cor: 'Azul',
      tamanho: '10cm',
      preco: 20,
      modalidade: 'PRONTA_ENTREGA',
      ativo: true,
      estoque: 10,
      reservado: 0,
      pendentes: 0,
      disponivel: 10,
      limitePendentes: 20,
      limitePorPedido: 5,
      prazoProducao: 0,
      pesoGramas: 200,
      comprimentoCm: 18,
      larguraCm: 18,
      alturaCm: 15,
      imagens: [],
      comprimentoPecaCm: null,
      larguraPecaCm: null,
      alturaPecaCm: null,
    },
  ],
};
const familias = [{ id: 1, codigo: 'F1', descricao: 'Decoração', ativo: true }];
const pagina = { content: [produto], number: 0, size: 20, totalElements: 1, totalPages: 1 };

describe('Administração: gravação atômica do diálogo e versões recebidas', () => {
  let fixture: ComponentFixture<Admin>;
  let http: HttpTestingController;
  let dialog: MatDialog;
  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [Admin],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    fixture = TestBed.createComponent(Admin);
    http = TestBed.inject(HttpTestingController);
    dialog = TestBed.inject(MatDialog);
    http.expectOne(API + '/admin/produtos?page=0&busca=').flush(pagina);
    http.expectOne(API + '/admin/familias').flush(familias);
    fixture.detectChanges();
  });
  afterEach(() => {
    dialog.closeAll();
    fixture.destroy();
    http.verify();
  });
  function abrir() {
    fixture.componentInstance.editar(structuredClone(produto));
    http.expectOne(API + '/admin/familias').flush(familias);
    TestBed.tick();
    return dialog.openDialogs[0] as MatDialogRef<ProdutoFormDialogComponent>;
  }
  it('bloqueia Cancelar, Escape e backdrop durante PUT e recarrega a lista após sucesso', async () => {
    const ref = abrir();
    ref.componentInstance.form.controls.nome.setValue('Peça alterada');
    ref.componentInstance.salvar();
    const req = http.expectOne(API + '/admin/produtos/1');
    expect(req.request.body.versao).toBe(4);
    expect(req.request.body.skus[0].versao).toBe(7);
    TestBed.tick();
    const cancel = Array.from(document.querySelectorAll('mat-dialog-actions button')).find((b) =>
      b.textContent?.includes('Cancelar'),
    ) as HTMLButtonElement;
    expect(cancel.disabled).toBe(true);
    expect(ref.disableClose).toBe(true);
    cancel.click();
    document.body.dispatchEvent(
      new KeyboardEvent('keydown', { key: 'Escape', keyCode: 27, bubbles: true }),
    );
    (document.querySelector('.cdk-overlay-backdrop') as HTMLElement).click();
    expect(ref.getState()).toBe(MatDialogState.OPEN);
    expect(req.cancelled).toBe(false);
    const fechado = firstValueFrom(ref.afterClosed());
    req.flush({ id: 1 });
    expect(await fechado).toBe(true);
    http
      .expectOne(API + '/admin/produtos?page=0&busca=')
      .flush({ ...pagina, content: [{ ...produto, versao: 5, nome: 'Peça alterada' }] });
    expect(fixture.componentInstance.produtos()[0].nome).toBe('Peça alterada');
  });
  it('libera fechamento após conflito, preserva versão e orienta recarregar sem repetir automaticamente', async () => {
    const ref = abrir();
    ref.componentInstance.salvar();
    http
      .expectOne(API + '/admin/produtos/1')
      .flush({ code: 'EDICAO_DESATUALIZADA' }, { status: 409, statusText: 'Conflict' });
    expect(ref.disableClose).toBe(false);
    expect(ref.componentInstance.busy()).toBe(false);
    expect(ref.componentInstance.error()).toContain('atualize a lista');
    expect(ref.componentInstance.form.controls.versao.value).toBe(4);
    ref.componentInstance.salvar();
    http.expectNone(API + '/admin/produtos/1');
    TestBed.tick();
    const fechado = firstValueFrom(ref.afterClosed());
    (
      Array.from(document.querySelectorAll('mat-dialog-actions button')).find((b) =>
        b.textContent?.includes('Cancelar'),
      ) as HTMLButtonElement
    ).click();
    await fechado;
    http.expectNone(API + '/admin/produtos/1');
  });
  it('valida medidas em conjunto e mantém galerias ordenadas independentes da embalagem', () => {
    const editor = abrir().componentInstance;
    const fotos = editor.skus.at(0).controls.imagens;
    editor.form.controls.imagens.setValue(['/api/media/aa.png']);
    fotos.setValue(['/api/media/bb.png', '/api/media/cc.png']);
    editor.skus.at(0).patchValue({ comprimentoPecaCm: 4.25 });
    expect(editor.form.invalid).toBe(true);
    editor.salvar();
    http.expectNone(API + '/admin/produtos/1');
    editor.skus.at(0).patchValue({ larguraPecaCm: 2, alturaPecaCm: 1.5 });
    editor.adiantarImagem(fotos, 1);
    editor.salvar();
    const req = http.expectOne(API + '/admin/produtos/1');
    expect(req.request.body.imagens).toEqual(['/api/media/aa.png']);
    expect(req.request.body.skus[0]).toMatchObject({
      imagens: ['/api/media/cc.png', '/api/media/bb.png'],
      comprimentoPecaCm: 4.25,
      larguraPecaCm: 2,
      alturaPecaCm: 1.5,
      comprimentoCm: 18,
      larguraCm: 18,
      alturaCm: 15,
    });
    req.flush({ message: 'Erro controlado' }, { status: 503, statusText: 'Unavailable' });
  });
  it('envia ao ajuste de saldo a versão original do SKU, sem inventar a próxima versão', () => {
    const sku = { ...produto.skus[0], estoque: 8 };
    fixture.componentInstance.estoque(sku);
    const req = http.expectOne(API + '/admin/skus/10/estoque');
    expect(req.request.body).toEqual({ estoque: 8, versao: 7 });
    req.flush(
      { code: 'EDICAO_DESATUALIZADA', message: 'Recarregue antes de editar.' },
      { status: 409, statusText: 'Conflict' },
    );
    expect(fixture.componentInstance.error()).toContain('Recarregue');
    expect(sku.versao).toBe(7);
    fixture.componentInstance.estoque(sku);
    http.expectNone(API + '/admin/skus/10/estoque');
  });
  it('não fabrica versão para SKU novo dentro de um produto existente', () => {
    const ref = abrir();
    ref.componentInstance.adicionar();
    ref.componentInstance.skus.at(1).patchValue({ codigo: 'S2', cor: 'Verde', tamanho: '12cm' });
    ref.componentInstance.salvar();
    const req = http.expectOne(API + '/admin/produtos/1');
    expect(req.request.body.skus[0].versao).toBe(7);
    expect(req.request.body.skus[1]).not.toHaveProperty('versao');
    req.flush({ message: 'Erro controlado' }, { status: 503, statusText: 'Unavailable' });
  });
});

describe('Navegação administrativa', () => {
  let http: HttpTestingController;
  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([
          { path: 'admin', component: Pendencias },
          { path: 'admin/catalogo', component: Admin },
        ]),
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    });
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => http.verify());

  it('mostra as contagens do servidor e destina cada cartão à sua fila', async () => {
    const harness = await RouterTestingHarness.create();
    const tela = await harness.navigateByUrl('/admin', Pendencias);
    const root = harness.routeNativeElement!;
    http
      .expectOne(API + '/admin/pedidos/resumo')
      .flush({}, { status: 503, statusText: 'Unavailable' });
    harness.detectChanges();
    expect(root.querySelector('.queues')).toBeNull();
    expect(root.querySelector('a[href="/admin/catalogo"]')).toBeTruthy();
    tela.atualizar();
    http.expectOne(API + '/admin/pedidos/resumo').flush({ producao: 23, expedicao: 2, analise: 0 });
    harness.detectChanges();
    const cards = [...root.querySelectorAll('.queues a')];
    expect(
      cards.map((a) => [a.getAttribute('href'), a.querySelector('strong')?.textContent]),
    ).toEqual([
      ['/admin/producao', '23'],
      ['/admin/pedidos?fila=EXPEDICAO', '2'],
      ['/admin/pedidos?fila=ANALISE', '0'],
    ]);
  });

  it('restaura busca, família e página do catálogo; trocar a busca começa na primeira página', async () => {
    const harness = await RouterTestingHarness.create();
    const tela = await harness.navigateByUrl(
      '/admin/catalogo?busca=pe%C3%A7a&familiaId=1&page=2',
      Admin,
    );
    http.expectOne(API + '/admin/familias').flush(familias);
    const antigo = http.expectOne(API + '/admin/produtos?page=2&busca=pe%C3%A7a&familiaId=1');
    expect(tela.busca).toBe('peça');
    expect(tela.familiaFiltro).toBe(1);
    tela.busca = 'nova';
    await tela.filtrar();
    await harness.fixture.whenStable();
    expect(antigo.cancelled).toBe(true);
    expect(TestBed.inject(Router).url).toBe('/admin/catalogo?busca=nova&familiaId=1');
    http.expectOne(API + '/admin/produtos?page=0&busca=nova&familiaId=1').flush(pagina);
    harness.detectChanges();
    const variacoes = harness.routeNativeElement!.querySelector('details')!;
    expect(variacoes.open).toBe(false);
    variacoes.querySelector('summary')!.click();
    expect(variacoes.open).toBe(true);
    expect(variacoes.textContent).toContain('S1');
  });
});
