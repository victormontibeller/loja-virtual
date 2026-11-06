import { Component, computed, inject, input, signal } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { Api } from '../../store/api';
import { Produto } from '../../store/models';
import { Icon } from '../ui/icon';

@Component({
  selector: 'app-product-card',
  imports: [CurrencyPipe, RouterLink, Icon],
  template: `
    <a class="product-card" [routerLink]="['/produto', produto().slug]">
      <div class="product-image">
        @if (produto().imagens[0] && imagemFalhou() !== produto().imagens[0]) {
          <img
            [src]="api.image(produto().imagens[0], 'miniatura')"
            [alt]="produto().nome"
            loading="lazy"
            (error)="imagemFalhou.set(produto().imagens[0])"
          />
        } @else {
          <div class="image-placeholder">
            <span aria-hidden="true"><app-icon name="box" /></span
            ><span>Imagem não disponível</span>
          </div>
        }
      </div>
      <div class="product-info">
        <span class="family">{{ produto().familia }}</span>
        <h3>{{ produto().nome }}</h3>
        <p class="fulfillment">{{ modalidades() }}</p>
        @if (preco() !== null) {
          <p class="price">
            <span>{{ variaPreco() ? 'A partir de' : 'Preço' }}</span
            ><strong>{{ preco() | currency: 'BRL' }}</strong>
          </p>
        } @else {
          <p class="price"><span>Sem opções disponíveis</span></p>
        }
        <span class="card-action"
          >{{ disponivel() ? 'Ver opções' : 'Indisponível no momento' }}<app-icon name="arrow"
        /></span>
      </div>
    </a>
  `,
  styleUrl: './product-card.scss',
})
export class ProductCard {
  readonly api = inject(Api);
  readonly produto = input.required<Produto>();
  readonly imagemFalhou = signal('');
  readonly skus = computed(() => this.produto().skus.filter((sku) => sku.ativo));
  readonly preco = computed(() =>
    this.skus().length ? Math.min(...this.skus().map((sku) => sku.preco)) : null,
  );
  readonly variaPreco = computed(() => new Set(this.skus().map((sku) => sku.preco)).size > 1);
  readonly disponivel = computed(() =>
    this.skus().some((sku) => sku.disponivel > 0 && sku.limitePorPedido > 0),
  );
  readonly modalidades = computed(() => {
    const modalidades = new Set(this.skus().map((sku) => sku.modalidade));
    if (modalidades.size > 1) return 'Pronta entrega e sob encomenda';
    if (modalidades.has('ENCOMENDA')) return 'Sob encomenda';
    return modalidades.has('PRONTA_ENTREGA') ? 'Pronta entrega' : 'Confira outras peças da coleção';
  });
}
