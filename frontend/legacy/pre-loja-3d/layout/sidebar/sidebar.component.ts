import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { MatListModule } from '@angular/material/list';
import { MatIconModule } from '@angular/material/icon';
import { AuthService } from '../../core/services/auth.service';

interface NavItem {
  label: string;
  icon: string;
  route: string;
  adminOnly?: boolean;
}

@Component({
  selector: 'app-sidebar',
  standalone: true,
  imports: [RouterLink, RouterLinkActive, MatListModule, MatIconModule],
  template: `
    <mat-nav-list>
      @for (item of navItems; track item.route) {
        @if (!item.adminOnly || isAdmin) {
          <a mat-list-item
             [routerLink]="item.route"
             routerLinkActive="active-link">
            <mat-icon matListItemIcon>{{ item.icon }}</mat-icon>
            <span matListItemTitle>{{ item.label }}</span>
          </a>
        }
      }
    </mat-nav-list>
  `,
  styles: [`
    :host { display: block; padding-top: 8px; }
    .active-link { background: rgba(0,0,0,.08); font-weight: 600; }
  `]
})
export class SidebarComponent {
  private auth = inject(AuthService);

  get isAdmin(): boolean { return this.auth.isAdmin(); }

  navItems: NavItem[] = [
    { label: 'Clientes',  icon: 'people',        route: '/clientes' },
    { label: 'Catálogo',  icon: 'inventory_2',   route: '/catalogo' },
    { label: 'Pedidos',   icon: 'receipt_long',  route: '/pedidos' },
    { label: 'Pagamentos',icon: 'payments',       route: '/pagamentos' },
  ];
}

