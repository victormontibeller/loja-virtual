import { Component, inject, input } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { CatalogoState } from '../store/catalogo-state';
import { Icon } from '../shared/ui/icon';
@Component({
  selector: 'app-category-nav',
  imports: [RouterLink, RouterLinkActive, Icon],
  template: ` <nav [attr.aria-label]="admin() ? 'Administração' : 'Famílias de produtos'">
    <p class="nav-title">{{ admin() ? 'GESTÃO DA LOJA' : 'EXPLORE POR CATEGORIA' }}</p>
    @if (admin()) {
      <a
        routerLink="/admin"
        routerLinkActive="selected"
        [routerLinkActiveOptions]="{ exact: true }"
        ariaCurrentWhenActive="page"
        ><app-icon name="grid" />Catálogo</a
      >
      <a routerLink="/admin/pedidos" routerLinkActive="selected" ariaCurrentWhenActive="page"
        ><app-icon name="box" />Pedidos</a
      >
      <a routerLink="/admin/producao" routerLinkActive="selected" ariaCurrentWhenActive="page"
        ><app-icon name="truck" />Produção</a
      >
    } @else {
      <a
        routerLink="/"
        [class.selected]="!catalogo.familiaSelecionada()"
        [attr.aria-current]="!catalogo.familiaSelecionada() ? 'page' : null"
        ><app-icon name="grid" />Todos os produtos</a
      >
      @for (f of catalogo.familias(); track f.id) {
        <a
          routerLink="/"
          [queryParams]="{ familiaId: f.id }"
          [class.selected]="catalogo.familiaSelecionada() === f.id"
          [attr.aria-current]="catalogo.familiaSelecionada() === f.id ? 'page' : null"
          ><span class="category-dot"></span>{{ f.descricao }}<app-icon class="next" name="chevron"
        /></a>
      }
      @if (catalogo.familiasLoading()) {
        <p role="status" class="hint">Carregando categorias…</p>
      }
      @if (catalogo.familiasError()) {
        <p class="hint" role="alert">Não foi possível carregar as categorias.</p>
        <button class="retry" (click)="catalogo.tentarFamilias()">Tentar novamente</button>
      }
      <div class="nav-note">
        <app-icon name="box" /><strong>Feitas camada por camada.</strong>
        <p>Conheça as opções de pronta entrega e sob encomenda de cada peça.</p>
        <a routerLink="/ajuda">Como funciona <app-icon name="arrow" /></a>
      </div>
    }
  </nav>`,
  styleUrl: './category-nav.scss',
})
export class CategoryNav {
  admin = input(false);
  catalogo = inject(CatalogoState);
  constructor() {
    this.catalogo.carregarFamilias();
  }
}
