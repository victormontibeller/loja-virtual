import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { convertToParamMap, provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { API } from '../../store/api';
import { CatalogoState } from '../../store/catalogo-state';
import { Catalogo, filtrosCatalogo } from './catalogo';

const vazia = { content: [], number: 0, size: 12, totalElements: 0, totalPages: 0 };

describe('Catálogo por URL', () => {
  let http: HttpTestingController;
  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([{ path: '', component: Catalogo }]),
      ],
    });
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => http.verify());

  it('restaura busca, família e página da URL e reutiliza famílias ativas', async () => {
    const state = TestBed.inject(CatalogoState);
    state.carregarFamilias();
    const familias = http.expectOne(API + '/familias');
    const harness = await RouterTestingHarness.create('/?busca=vaso&familiaId=3&page=2');
    http.expectNone(API + '/familias');
    familias.flush([
      { id: 3, descricao: 'Decoração', ativo: true },
      { id: 4, descricao: 'Inativa', ativo: false },
    ]);
    http
      .expectOne(API + '/produtos?page=2&size=12&busca=vaso&familiaId=3')
      .flush({ ...vazia, number: 2 });
    harness.detectChanges();
    expect(state.familias().map((familia) => familia.id)).toEqual([3]);
    expect(state.familiaSelecionada()).toBe(3);
    expect(harness.routeNativeElement?.textContent).toContain('Busca: vaso');
    expect(harness.routeNativeElement?.textContent).toContain('Nenhuma peça encontrada');
  });

  it('cancela a consulta anterior quando o filtro muda e preserva apenas o resultado atual', async () => {
    const harness = await RouterTestingHarness.create('/?busca=antiga');
    http.expectOne(API + '/familias').flush([]);
    const anterior = http.expectOne(API + '/produtos?page=0&size=12&busca=antiga');
    await harness.navigateByUrl('/?busca=nova&familiaId=8', Catalogo);
    expect(anterior.cancelled).toBe(true);
    http.expectOne(API + '/produtos?page=0&size=12&busca=nova&familiaId=8').flush(vazia);
    harness.detectChanges();
    expect(harness.routeNativeElement?.textContent).toContain('Busca: nova');
    expect(harness.routeNativeElement?.textContent).not.toContain('Busca: antiga');
    expect(TestBed.inject(CatalogoState).familiaSelecionada()).toBe(8);
  });

  it('mantém os filtros ao paginar e reconsulta ao restaurar uma URL anterior', async () => {
    const harness = await RouterTestingHarness.create('/?busca=vaso&familiaId=3');
    http.expectOne(API + '/familias').flush([]);
    http
      .expectOne(API + '/produtos?page=0&size=12&busca=vaso&familiaId=3')
      .flush({ ...vazia, totalPages: 3, totalElements: 25 });
    const component = harness.routeDebugElement!.componentInstance as Catalogo;
    await component.irPagina(1);
    expect(TestBed.inject(Router).url).toBe('/?busca=vaso&familiaId=3&page=1');
    http
      .expectOne(API + '/produtos?page=1&size=12&busca=vaso&familiaId=3')
      .flush({ ...vazia, number: 1, totalPages: 3 });
    await harness.navigateByUrl('/?busca=vaso&familiaId=3');
    http.expectOne(API + '/produtos?page=0&size=12&busca=vaso&familiaId=3').flush(vazia);
    expect(component.pagina()).toBe(0);
  });

  it('permite recuperar falha de catálogo e continua reagindo a mudanças de URL', async () => {
    const harness = await RouterTestingHarness.create('/');
    http.expectOne(API + '/familias').flush([]);
    http
      .expectOne(API + '/produtos?page=0&size=12')
      .flush({}, { status: 503, statusText: 'Unavailable' });
    const component = harness.routeDebugElement!.componentInstance as Catalogo;
    expect(component.error()).toBeTruthy();
    expect(component.loading()).toBe(false);
    component.tentarNovamente();
    http.expectOne(API + '/produtos?page=0&size=12').flush(vazia);
    expect(component.error()).toBe('');
    await harness.navigateByUrl('/?familiaId=4');
    http.expectOne(API + '/produtos?page=0&size=12&familiaId=4').flush(vazia);
    expect(component.filtros().familiaId).toBe(4);
  });

  it('normaliza parâmetros numéricos inválidos e espaços na busca', () => {
    expect(
      filtrosCatalogo(convertToParamMap({ page: '-1', familiaId: 'NaN', busca: '  vaso  ' })),
    ).toMatchObject({ page: 0, familiaId: null, busca: 'vaso' });
    expect(
      filtrosCatalogo(
        convertToParamMap({
          page: '1.5',
          familiaId: '0',
          modalidade: 'OUTRA',
          sort: 'estoque',
          disponivel: 'não',
        }),
      ),
    ).toEqual({
      page: 0,
      familiaId: null,
      busca: '',
      modalidade: null,
      disponivel: false,
      sort: 'nome,asc',
    });
  });

  it('envia modalidade, disponibilidade e ordenação antes de paginar e preserva filtros na remoção individual', async () => {
    const harness = await RouterTestingHarness.create(
      '/?familiaId=3&modalidade=ENCOMENDA&disponivel=true&sort=nome,desc&page=2',
    );
    http.expectOne(API + '/familias').flush([{ id: 3, descricao: 'Decoração', ativo: true }]);
    http
      .expectOne(
        API +
          '/produtos?page=2&size=12&familiaId=3&modalidade=ENCOMENDA&disponivel=true&sort=nome%2Cdesc',
      )
      .flush({ ...vazia, number: 2 });
    harness.detectChanges();
    const tela = harness.routeNativeElement!;
    expect(tela.querySelector('.collection-intro')).toBeNull();
    expect(tela.querySelector<HTMLInputElement>('input[type=checkbox]')?.checked).toBe(true);
    tela.querySelector<HTMLButtonElement>('[aria-label="Remover filtro de modalidade"]')!.click();
    await harness.fixture.whenStable();
    http
      .expectOne(API + '/produtos?page=0&size=12&familiaId=3&disponivel=true&sort=nome%2Cdesc')
      .flush(vazia);
    const url = TestBed.inject(Router).parseUrl(TestBed.inject(Router).url);
    expect(url.queryParams).toEqual({ familiaId: '3', disponivel: 'true', sort: 'nome,desc' });
  });

  it('diferencia catálogo sem peças de resultado vazio com filtros', async () => {
    const harness = await RouterTestingHarness.create('/');
    http.expectOne(API + '/familias').flush([]);
    http.expectOne(API + '/produtos?page=0&size=12').flush(vazia);
    harness.detectChanges();
    expect(harness.routeNativeElement?.textContent).toContain('O catálogo ainda está vazio');
    await harness.navigateByUrl('/?disponivel=true');
    http.expectOne(API + '/produtos?page=0&size=12&disponivel=true').flush(vazia);
    harness.detectChanges();
    expect(harness.routeNativeElement?.textContent).toContain('Nenhuma peça encontrada');
  });
});

describe('Famílias compartilhadas', () => {
  it('deduplica requisições, permite repetir uma falha e atualizar após edição administrativa', () => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    const http = TestBed.inject(HttpTestingController);
    const state = TestBed.inject(CatalogoState);
    state.carregarFamilias();
    state.carregarFamilias();
    http.expectOne(API + '/familias').flush({}, { status: 503, statusText: 'Unavailable' });
    expect(state.familiasError()).toBeTruthy();
    state.tentarFamilias();
    http.expectOne(API + '/familias').flush([{ id: 1, ativo: true }]);
    expect(state.familiasError()).toBe('');
    state.carregarFamilias();
    http.expectNone(API + '/familias');
    state.tentarFamilias();
    http.expectOne(API + '/familias').flush([]);
    expect(state.familias()).toEqual([]);
    http.verify();
  });
});
