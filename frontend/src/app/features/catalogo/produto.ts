import { Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { CurrencyPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Title } from '@angular/platform-browser';
import { ActivatedRoute, RouterLink } from '@angular/router';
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
import { Api, Carrinho, erro } from '../../store/api';
import { CatalogoState } from '../../store/catalogo-state';
import { Produto, Sku } from '../../store/models';
import { Icon } from '../../shared/ui/icon';

@Component({
  selector: 'app-produto',
  imports: [CurrencyPipe, FormsModule, RouterLink, Icon],
  templateUrl: './produto.html',
  styleUrls: ['../../shared/ui/forms.scss', './produto.scss'],
})
export class ProdutoDetalhe {
  readonly api = inject(Api);
  private readonly cart = inject(Carrinho);
  private readonly route = inject(ActivatedRoute);
  private readonly destroyRef = inject(DestroyRef);
  private readonly title = inject(Title);
  private readonly estado = inject(CatalogoState);
  private readonly atualizar = new Subject<void>();
  readonly produto = signal<Produto | null>(null);
  readonly opcoes = computed(() => this.produto()?.skus.filter((sku) => sku.ativo) || []);
  readonly sku = signal<Sku | null>(null);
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
    combineLatest([
      this.route.paramMap.pipe(
        map((params) => params.get('slug') || ''),
        distinctUntilChanged(),
      ),
      this.atualizar.pipe(startWith(undefined)),
    ])
      .pipe(
        switchMap(([slug]) => {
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
          this.sku.set(
            this.opcoes().find((sku) => sku.disponivel > 0 && sku.limitePorPedido > 0) ||
              this.opcoes()[0] ||
              null,
          );
          this.estado.familiaSelecionada.set(resultado.produto.familiaId);
          this.title.setTitle(resultado.produto.nome + ' | Loja 3D');
        }
      });
    this.destroyRef.onDestroy(() => this.estado.familiaSelecionada.set(null));
  }

  selecionar(id: number) {
    this.sku.set(this.opcoes().find((sku) => sku.id === id) || null);
    this.quantidade = 1;
    this.mensagem.set('');
    this.adicionado.set(false);
  }
  adicionar() {
    const produto = this.produto();
    const sku = this.sku();
    if (!produto || !sku?.ativo || this.limite() < 1) return;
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
