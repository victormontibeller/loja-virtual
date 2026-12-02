import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Router, provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { Title } from '@angular/platform-browser';
import { API, Carrinho } from '../../store/api';
import { CatalogoState } from '../../store/catalogo-state';
import { Produto, Sku } from '../../store/models';
import { By } from '@angular/platform-browser';
import { EstimativaFrete } from './estimativa-frete';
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

  it('abre a opção compartilhada mesmo esgotada, com as suas fotos e medidas', async () => {
    const harness = await RouterTestingHarness.create('/produto/vaso?sku=2');
    http.expectOne(API + '/familias').flush([]);
    http.expectOne(API + '/produtos/vaso').flush({
      ...produto,
      imagens: ['/api/media/aa.png'],
      skus: [
        sku,
        {
          ...sku,
          id: 2,
          disponivel: 0,
          cor: 'Verde',
          imagens: ['/api/media/bb.png'],
          comprimentoPecaCm: 10,
          larguraPecaCm: 6,
          alturaPecaCm: 2,
        },
      ],
    });
    harness.detectChanges();
    expect(
      harness.routeNativeElement?.querySelector('.product-image img')?.getAttribute('src'),
    ).toContain('/bb.png');
    expect(harness.routeNativeElement?.textContent).toContain('10 × 6 × 2 cm');
    expect(harness.routeNativeElement?.textContent).toContain('Indisponível no momento');
    const component = await harness.navigateByUrl('/produto/vaso?sku=99', ProdutoDetalhe);
    expect(component.sku()).toBeNull();
    expect(harness.routeNativeElement?.textContent).toContain(
      'A opção deste link não está mais disponível.',
    );
    await harness.navigateByUrl('/produto/vaso?sku=1', ProdutoDetalhe);
    expect(
      harness.routeNativeElement?.querySelector('.product-image img')?.getAttribute('src'),
    ).toContain('/aa.png');
    expect(harness.routeNativeElement?.textContent).toContain('Fotos do produto');
  });

  it('atualiza a URL e copia o link público específico da opção escolhida', async () => {
    const harness = await RouterTestingHarness.create('/produto/vaso');
    http.expectOne(API + '/familias').flush([]);
    http.expectOne(API + '/produtos/vaso').flush({
      ...produto,
      skus: [sku, { ...sku, id: 2, cor: 'Verde' }],
    });
    const component = harness.routeDebugElement!.componentInstance as ProdutoDetalhe;
    component.selecionar(2);
    await harness.fixture.whenStable();
    expect(TestBed.inject(Router).url).toBe('/produto/vaso?sku=2');
    const anterior = Object.getOwnPropertyDescriptor(navigator, 'clipboard');
    const copiar = vi.fn().mockResolvedValue(undefined);
    Object.defineProperty(navigator, 'clipboard', {
      configurable: true,
      value: { writeText: copiar },
    });
    try {
      await component.compartilhar(false);
      expect(copiar).toHaveBeenCalledWith(API + '/produtos/vaso/compartilhar?sku=2');
      expect(component.avisoLink()).toContain('copiado');
      copiar.mockRejectedValueOnce(new Error('Clipboard indisponível'));
      await component.compartilhar(false);
      expect(component.linkManual()).toBe(API + '/produtos/vaso/compartilhar?sku=2');
    } finally {
      if (anterior) Object.defineProperty(navigator, 'clipboard', anterior);
      else Reflect.deleteProperty(navigator, 'clipboard');
    }
  });

  it('permite escolher uma variação real e percorrer sua galeria ampliada com teclado', async () => {
    const harness = await RouterTestingHarness.create('/produto/vaso');
    http.expectOne(API + '/familias').flush([]);
    http.expectOne(API + '/produtos/vaso').flush({
      ...produto,
      skus: [
        sku,
        { ...sku, id: 2, cor: 'Verde', imagens: ['/api/media/a.png', '/api/media/b.png'] },
      ],
    });
    harness.detectChanges();
    const tela = harness.routeNativeElement!;
    tela.querySelector<HTMLInputElement>('input[type=radio][value="2"]')!.click();
    await harness.fixture.whenStable();
    expect(TestBed.inject(Router).url).toBe('/produto/vaso?sku=2');
    const abrir = tela.querySelector<HTMLButtonElement>('[aria-label="Ampliar foto"]')!;
    abrir.focus();
    abrir.click();
    await harness.fixture.whenStable();
    const modal = document.querySelector<HTMLElement>('[role=dialog]')!;
    expect(modal.getAttribute('aria-labelledby')).toBe('galeria-titulo');
    const fechar = modal.querySelector<HTMLButtonElement>('[aria-label="Fechar galeria"]')!;
    fechar.dispatchEvent(new KeyboardEvent('keydown', { key: 'ArrowRight', bubbles: true }));
    await harness.fixture.whenStable();
    expect(modal.querySelector('img')?.getAttribute('src')).toContain('/b.png');
    fechar.click();
    await harness.fixture.whenStable();
    expect(document.querySelector('[role=dialog]')).toBeNull();
    expect(tela.querySelector('.product-image img')?.getAttribute('src')).toContain('/b.png');
  });

  it('invalida estimativas ao trocar quantidade ou CEP e permite repetir após falha', async () => {
    const harness = await RouterTestingHarness.create('/produto/vaso');
    http.expectOne(API + '/familias').flush([]);
    http.expectOne(API + '/produtos/vaso').flush(produto);
    harness.detectChanges();
    const estimativa = harness.routeDebugElement!.query(By.directive(EstimativaFrete))
      .componentInstance as EstimativaFrete;
    estimativa.alterarCep('01001-000');
    estimativa.consultar();
    const anterior = http.expectOne(API + '/fretes/estimativas');
    expect(anterior.request.body).toEqual({ cep: '01001000', skuId: sku.id, quantidade: 1 });
    const quantidade =
      harness.routeNativeElement!.querySelector<HTMLInputElement>('#produto-quantidade')!;
    quantidade.value = '2';
    quantidade.dispatchEvent(new Event('input'));
    harness.detectChanges();
    expect(anterior.cancelled).toBe(true);
    estimativa.consultar();
    http
      .expectOne(API + '/fretes/estimativas')
      .flush({ message: 'Frete indisponível.' }, { status: 503, statusText: 'Indisponível' });
    expect(estimativa.mensagem()).toContain('Frete indisponível.');
    estimativa.consultar();
    http.expectOne(API + '/fretes/estimativas').flush([
      {
        servico: 'PAC',
        valor: 18,
        prazoDias: 3,
        prazoPreparacao: 0,
        entregaEstimada: '2026-12-09',
      },
    ]);
    expect(estimativa.opcoes()).toHaveLength(1);
    estimativa.alterarCep('01001-001');
    expect(estimativa.opcoes()).toHaveLength(0);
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

  it('orienta o comprador quando a peça seria a 31ª variação distinta', async () => {
    const carrinho = TestBed.inject(Carrinho);
    for (let id = 2; id <= 31; id++) {
      expect(carrinho.adicionar(produto, { ...sku, id }, 1)).toBe(true);
    }
    const harness = await RouterTestingHarness.create('/produto/vaso');
    http.expectOne(API + '/familias').flush([]);
    http.expectOne(API + '/produtos/vaso').flush(produto);
    const componente = harness.routeDebugElement!.componentInstance as ProdutoDetalhe;
    componente.adicionar();
    harness.detectChanges();
    expect(harness.routeNativeElement?.textContent).toContain('até 30 opções diferentes');
    expect(carrinho.linhas()).toHaveLength(30);
  });
});

describe('Cartão do produto', () => {
  it('abre a opção anunciada e escolhe preço e fotografia compatíveis com o filtro e saldo', () => {
    TestBed.configureTestingModule({
      imports: [ProductCard],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    const fixture = TestBed.createComponent(ProductCard);
    fixture.componentRef.setInput('modalidade', 'ENCOMENDA');
    fixture.componentRef.setInput('produto', {
      ...produto,
      imagens: ['/api/media/geral.png'],
      skus: [
        { ...sku, preco: 5, imagens: ['/api/media/pronta.png'] },
        {
          ...sku,
          id: 2,
          modalidade: 'ENCOMENDA',
          preco: 9,
          disponivel: 0,
          imagens: ['/api/media/esgotada.png'],
        },
        { ...sku, id: 3, modalidade: 'ENCOMENDA', preco: 29, imagens: [] },
        {
          ...sku,
          id: 4,
          cor: 'Verde',
          modalidade: 'ENCOMENDA',
          preco: 40,
          imagens: ['/api/media/verde.png'],
        },
      ],
    });
    fixture.detectChanges();
    const tela: HTMLElement = fixture.nativeElement;
    expect(fixture.componentInstance.preco()).toBe(29);
    expect(tela.textContent).toContain('A partir de');
    expect(tela.textContent).not.toContain('Pronta entrega');
    expect(tela.querySelector('a')?.getAttribute('href')).toBe('/produto/vaso?sku=3');
    const foto = tela.querySelector('img')!;
    expect(foto.src).toContain('geral.png?tamanho=miniatura');
    foto.dispatchEvent(new Event('error'));
    fixture.detectChanges();
    expect(tela.querySelector('img')?.src).toContain('verde.png?tamanho=miniatura');
    expect(tela.textContent).toContain('Na foto · Verde');
    expect(tela.querySelector('a')?.getAttribute('href')).toBe('/produto/vaso?sku=4');
    expect(fixture.componentInstance.preco()).toBe(29);
    tela.querySelector('img')!.dispatchEvent(new Event('error'));
    fixture.detectChanges();
    expect(tela.textContent).toContain('Imagem não disponível');
    expect(tela.querySelector('a')?.getAttribute('href')).toBe('/produto/vaso?sku=3');
  });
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
