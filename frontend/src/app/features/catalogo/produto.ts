import { Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { CurrencyPipe, DecimalPipe } from '@angular/common';
import { Dialog, DialogRef } from '@angular/cdk/dialog';
import { FormsModule } from '@angular/forms';
import { Title } from '@angular/platform-browser';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import {
  catchError,
  distinctUntilChanged,
  map,
  of,
  startWith,
  Subject,
  switchMap,
  combineLatest,
} from 'rxjs';
import { API, Api, Carrinho, erro } from '../../store/api';
import { CatalogoState } from '../../store/catalogo-state';
import { Produto, Sku } from '../../store/models';
import { EstimativaFrete } from './estimativa-frete';
import { FotosAmpliadas, GaleriaAmpliada } from './galeria-ampliada';
import { Icon } from '../../shared/ui/icon';

@Component({
  selector: 'app-produto',
  imports: [CurrencyPipe, DecimalPipe, FormsModule, RouterLink, Icon, EstimativaFrete],
  templateUrl: './produto.html',
  styleUrls: ['../../shared/ui/forms.scss', './produto.scss'],
})
export class ProdutoDetalhe {
  readonly api = inject(Api);
  private readonly cart = inject(Carrinho);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly destroyRef = inject(DestroyRef);
  private readonly title = inject(Title);
  private readonly estado = inject(CatalogoState);
  private readonly dialog = inject(Dialog);
  private galeria?: DialogRef<number, GaleriaAmpliada>;
  private readonly atualizar = new Subject<void>();
  readonly produto = signal<Produto | null>(null);
  readonly opcoes = computed(() => this.produto()?.skus.filter((sku) => sku.ativo) || []);
  readonly sku = signal<Sku | null>(null);
  readonly imagens = computed(() => {
    const fotos = this.sku()?.imagens;
    return fotos?.length ? fotos : this.produto()?.imagens || [];
  });
  readonly opcaoAusente = signal(false);
  readonly podeCompartilhar = typeof navigator.share === 'function';
  readonly avisoLink = signal('');
  readonly linkManual = signal('');
  readonly foto = signal(0);
  readonly imagemFalhou = signal('');
  readonly error = signal('');
  readonly mensagem = signal('');
  readonly adicionado = signal(false);
  readonly limite = computed(() =>
    Math.min(this.sku()?.disponivel || 0, this.sku()?.limitePorPedido || 0),
  );
  quantidade = 1;

  constructor() {
    this.estado.carregarFamilias();
    this.route.queryParamMap
      .pipe(
        map((params) => params.get('sku')),
        distinctUntilChanged(),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((sku) => {
        if (this.produto()) this.aplicarOpcaoDaUrl(sku);
      });
    combineLatest([
      this.route.paramMap.pipe(
        map((params) => params.get('slug') || ''),
        distinctUntilChanged(),
      ),
      this.atualizar.pipe(startWith(undefined)),
    ])
      .pipe(
        switchMap(([slug]) => {
          this.galeria?.close();
          this.produto.set(null);
          this.sku.set(null);
          this.error.set('');
          this.mensagem.set('');
          this.adicionado.set(false);
          this.imagemFalhou.set('');
          this.foto.set(0);
          this.quantidade = 1;
          this.estado.familiaSelecionada.set(null);
          return this.api.get<Produto>('/produtos/' + encodeURIComponent(slug)).pipe(
            map((produto) => ({ produto, erro: '' })),
            catchError((error) => of({ produto: null, erro: erro(error) })),
          );
        }),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((resultado) => {
        this.error.set(resultado.erro);
        this.produto.set(resultado.produto);
        if (resultado.produto) {
          this.aplicarOpcaoDaUrl(this.route.snapshot.queryParamMap.get('sku'));
          this.estado.familiaSelecionada.set(resultado.produto.familiaId);
          this.title.setTitle(resultado.produto.nome + ' | Loja 3D');
        }
      });
    this.destroyRef.onDestroy(() => {
      this.galeria?.close();
      this.estado.familiaSelecionada.set(null);
    });
  }

  private aplicarOpcaoDaUrl(id: string | null) {
    const opcao =
      id === null
        ? this.opcoes().find((s) => s.disponivel > 0 && s.limitePorPedido > 0) || this.opcoes()[0]
        : this.opcoes().find((s) => String(s.id) === id);
    this.opcaoAusente.set(id !== null && !opcao);
    this.exibirOpcao(opcao || null);
  }

  selecionar(id: number) {
    this.opcaoAusente.set(false);
    this.exibirOpcao(this.opcoes().find((s) => s.id === id) || null);
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { sku: id },
      queryParamsHandling: 'merge',
      replaceUrl: true,
    });
  }

  private exibirOpcao(opcao: Sku | null) {
    this.galeria?.close();
    this.sku.set(opcao);
    this.foto.set(0);
    this.imagemFalhou.set('');
    this.avisoLink.set('');
    this.linkManual.set('');
    this.quantidade = 1;
    this.mensagem.set('');
    this.adicionado.set(false);
  }
  ampliarFoto() {
    const nome = this.produto()?.nome;
    const fotos = this.imagens();
    if (!nome || !fotos.length || this.galeria) return;
    this.galeria = this.dialog.open<number, FotosAmpliadas, GaleriaAmpliada>(GaleriaAmpliada, {
      data: { nome, fotos, inicial: this.foto() },
      ariaLabelledBy: 'galeria-titulo',
      ariaModal: true,
      autoFocus: '.fechar',
      width: 'min(92vw, 1080px)',
      maxWidth: '100vw',
    });
    this.galeria.closed.subscribe((indice) => {
      this.galeria = undefined;
      if (indice !== undefined) this.foto.set(indice);
    });
  }
  async compartilhar(nativo: boolean) {
    const produto = this.produto();
    const sku = this.sku();
    if (!produto || !sku) return;
    const url =
      API + '/produtos/' + encodeURIComponent(produto.slug) + '/compartilhar?sku=' + sku.id;
    this.avisoLink.set('');
    this.linkManual.set('');
    try {
      if (nativo && this.podeCompartilhar) {
        await navigator.share({ title: produto.nome, url });
      } else {
        await navigator.clipboard.writeText(url);
        if (this.sku() === sku) this.avisoLink.set('Link da opção copiado.');
      }
    } catch (e) {
      if (e instanceof DOMException && e.name === 'AbortError') return;
      if (this.sku() === sku) this.linkManual.set(url);
    }
  }

  adicionar() {
    const produto = this.produto();
    const sku = this.sku();
    if (!produto || !sku?.ativo || this.limite() < 1) return;
    if (this.cart.atingiuLimiteDeLinhas(sku.id)) {
      this.adicionado.set(false);
      this.mensagem.set(
        'O carrinho comporta até 30 opções diferentes. Remova uma opção antes de adicionar outra.',
      );
      return;
    }
    const adicionou = this.cart.adicionar(produto, sku, this.quantidade);
    this.adicionado.set(adicionou);
    this.mensagem.set(
      adicionou
        ? 'Peça adicionada ao carrinho.'
        : 'Informe uma quantidade inteira dentro do limite disponível. Considere também as peças que já estão no carrinho.',
    );
  }
  tentarNovamente() {
    this.atualizar.next();
  }
}
