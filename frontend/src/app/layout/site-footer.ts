import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Icon } from '../shared/ui/icon';
@Component({
  selector: 'app-site-footer',
  imports: [RouterLink, Icon],
  template: `<footer class="site-footer">
    <div class="footer-inner">
      <div>
        <a class="brand" routerLink="/"
          ><app-icon name="box" /><span>loja<span class="brand-accent">3D</span></span></a
        >
        <p>Peças impressas em 3D.</p>
      </div>
      <div>
        <h2>Explore</h2>
        <a routerLink="/">Todos os produtos</a><a routerLink="/carrinho">Seu carrinho</a>
      </div>
      <div>
        <h2>Atendimento</h2>
        <a routerLink="/ajuda">Central de ajuda</a
        ><a routerLink="/conta/pedidos">Acompanhe seu pedido</a>
      </div>
    </div>
  </footer> `,
  styleUrl: './site-footer.scss',
})
export class SiteFooter {}
