import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { Title } from '@angular/platform-browser';
import { API, Carrinho } from '../../store/api';
import { CatalogoState } from '../../store/catalogo-state';
import { Produto, Sku } from '../../store/models';
import { ProductCard } from '../../shared/components/product-card';
import { ProdutoDetalhe } from './produto';

const sku = {
  id: 1,
  ativo: true,
  preco: 20,
  material: 'PLA',
  cor: 'Azul',
  tamanho: '10 cm',
  modalidade: 'PRONTA_ENTREGA',
  disponivel: 2,
  limitePorPedido: 5,
  prazoProducao: 0,
} as Sku;
const produto = {
  versao: 0,
  id: 1,
  codigo: 'VASO',
  nome: 'Vaso',
  slug: 'vaso',
  familiaId: 3,
  familia: 'Decoração',
  descricao: 'Uma peça.',
  acabamento: 'Fosco',
  cuidados: 'Limpeza suave.',
  ativo: true,
  imagens: [],
  skus: [sku],
} as Produto;

describe('Detalhe de produto', () => {
  let http: HttpTestingController;
  beforeEach(() => {
    localStorage.clear();
    sessionStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([{ path: 'produto/:slug', component: ProdutoDetalhe }]),
      ],
    });
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => http.verify());

  it('cancela produto anterior ao mudar slug e escolhe uma opção ativa vendável', async () => {
    const harness = await RouterTestingHarness.create('/produto/antigo');
    http.expectOne(API + '/familias').flush([]);
    const antigo = http.expectOne(API + '/produtos/antigo');
    const component = await harness.navigateByUrl('/produto/vaso', ProdutoDetalhe);
    expect(antigo.cancelled).toBe(true);
    http.expectOne(API + '/produtos/vaso').flush({
      ...produto,
      skus: [{ ...sku, id: 2, ativo: false }, { ...sku, id: 3, disponivel: 0 }, sku],
    });
    harness.detectChanges();
    expect(component.sku()?.id).toBe(1);
    expect(component.opcoes().length).toBe(2);
    expect(TestBed.inject(CatalogoState).familiaSelecionada()).toBe(3);
    expect(TestBed.inject(Title).getTitle()).toBe('Vaso | Loja 3D');
    expect(harness.routeNativeElement?.textContent).toContain('Imagem não disponível');
    expect(component.limite()).toBe(2);
  });

  it('explica ausência de opções vendáveis sem preço infinito nem botão de compra', async () => {
    const harness = await RouterTestingHarness.create('/produto/vaso');
    http.expectOne(API + '/familias').flush([]);
    http.expectOne(API + '/produtos/vaso').flush({ ...produto, skus: [{ ...sku, ativo: false }] });
    harness.detectChanges();
    expect(harness.routeNativeElement?.textContent).toContain('sem opções disponíveis para compra');
    expect(harness.routeNativeElement?.textContent).not.toContain('Adicionar ao carrinho');
    expect(harness.routeNativeElement?.textContent).not.toContain('Infinity');
  });

  it('rejeita quantidade inválida e preserva disponibilidade e modalidade no carrinho', async () => {
    const harness = await RouterTestingHarness.create('/produto/vaso');
    http.expectOne(API + '/familias').flush([]);
    http.expectOne(API + '/produtos/vaso').flush(produto);
    const component = harness.routeDebugElement!.componentInstance as ProdutoDetalhe;
    component.quantidade = 3;
    component.adicionar();
    expect(component.adicionado()).toBe(false);
    expect(TestBed.inject(Carrinho).quantidade()).toBe(0);
    component.quantidade = 1;
    component.adicionar();
    expect(component.adicionado()).toBe(true);
    expect(TestBed.inject(Carrinho).linhas()[0].modalidade).toBe('PRONTA_ENTREGA');
    component.selecionar(1);
    expect(component.adicionado()).toBe(false);
    expect(component.quantidade).toBe(1);
  });
});

describe('Cartão do produto', () => {
  it('exibe A partir de apenas quando preços ativos variam e trata lista de SKUs vazia', () => {
    TestBed.configureTestingModule({
      imports: [ProductCard],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    const fixture = TestBed.createComponent(ProductCard);
    fixture.componentRef.setInput('produto', produto);
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).not.toContain('A partir de');
    fixture.componentRef.setInput('produto', {
      ...produto,
      skus: [sku, { ...sku, id: 2, preco: 30 }, { ...sku, id: 3, preco: 1, ativo: false }],
    });
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('A partir de');
    expect(fixture.componentInstance.preco()).toBe(20);
    fixture.componentRef.setInput('produto', { ...produto, skus: [] });
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Sem opções disponíveis');
    expect(fixture.nativeElement.textContent).not.toContain('Infinity');
    expect(fixture.nativeElement.textContent).not.toContain('Imagem ilustrativa');
  });
});
