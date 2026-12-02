import { Component, computed, inject, input, signal } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { Api } from '../../store/api';
import { Produto, Sku } from '../../store/models';
import { Icon } from '../ui/icon';

@Component({
  selector: 'app-product-card',
  imports: [CurrencyPipe, RouterLink, Icon],
  template: `
    <a
      class="product-card"
      [routerLink]="['/produto', produto().slug]"
      [queryParams]="{ sku: capa().sku?.id }"
    >
      <div class="product-image">
        @if (capa().foto; as foto) {
          <img
            [src]="api.image(foto, 'miniatura')"
            alt=""
            loading="lazy"
            (error)="registrarFalha(foto)"
          />
          @if (capa().daOpcao && capa().sku; as opcaoFotografada) {
            <span class="foto-opcao"
              >Na foto · {{ opcaoFotografada.cor }} · {{ opcaoFotografada.tamanho }}</span
            >
          }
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
        @if (preco() !== null) {
          <p class="price">
            <span>{{ variaPreco() ? 'A partir de' : 'Preço' }}</span
            ><strong>{{ preco() | currency: 'BRL' }}</strong>
          </p>
        } @else {
          <p class="price"><span>Sem opções disponíveis</span></p>
        }
        @if (modalidades()) {
          <p class="fulfillment">{{ modalidades() }}</p>
        }
        <span class="card-action"
          >{{ vendaveis().length ? 'Ver opções' : 'Ver detalhes' }}<app-icon name="arrow"
        /></span>
      </div>
    </a>
  `,
  styleUrl: './product-card.scss',
})
export class ProductCard {
  readonly api = inject(Api);
  readonly produto = input.required<Produto>();
  readonly modalidade = input<Sku['modalidade'] | null>(null);
  private readonly falhas = signal<ReadonlySet<string>>(new Set());
  private readonly skus = computed(() =>
    this.produto().skus.filter(
      (s) => s.ativo && (!this.modalidade() || s.modalidade === this.modalidade()),
    ),
  );
  readonly vendaveis = computed(() =>
    this.skus()
      .filter((s) => s.disponivel > 0 && s.limitePorPedido > 0)
      .sort((a, b) => a.preco - b.preco || a.id - b.id),
  );
  readonly preco = computed(() => this.vendaveis().at(0)?.preco ?? null);
  readonly variaPreco = computed(() => this.vendaveis().some((s) => s.preco !== this.preco()));
  readonly capa = computed(() => {
    const opcoes = this.vendaveis().length ? this.vendaveis() : this.skus();
    const padrao = opcoes.at(0);
    const carregavel = (foto: string) => !this.falhas().has(foto);
    const geral = this.produto().imagens.find(carregavel);
    if (geral) return { foto: geral, sku: padrao, daOpcao: false };
    for (const sku of opcoes) {
      const foto = sku.imagens?.find(carregavel);
      if (foto) return { foto, sku, daOpcao: true };
    }
    return { foto: undefined, sku: padrao, daOpcao: false };
  });
  registrarFalha(foto: string) {
    this.falhas.update((anteriores) => new Set([...anteriores, foto]));
  }
  readonly modalidades = computed(() => {
    const modalidades = new Set(this.vendaveis().map((sku) => sku.modalidade));
    if (modalidades.size > 1) return 'Pronta entrega e sob encomenda';
    if (modalidades.has('ENCOMENDA')) return 'Sob encomenda';
    return modalidades.has('PRONTA_ENTREGA') ? 'Pronta entrega' : '';
  });
}
