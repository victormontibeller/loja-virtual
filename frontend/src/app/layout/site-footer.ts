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
        <p>Objetos pensados para fazer<br />parte do seu dia.</p>
      </div>
      <div>
        <h2>Explore</h2>
        <a routerLink="/">Todos os produtos</a><a routerLink="/carrinho">Seu carrinho</a>
      </div>
      <div>
        <h2>Estamos por aqui</h2>
        <a routerLink="/ajuda">Central de ajuda</a
        ><a routerLink="/conta/pedidos">Acompanhe seu pedido</a>
      </div>
      <p class="footer-note">Peças impressas em 3D.<br />Escolha sua forma de fazer parte.</p>
    </div>
    <div class="footer-bottom">Loja 3D <span>Design, detalhe e possibilidades.</span></div>
  </footer> `,
  styleUrl: './site-footer.scss',
})
export class SiteFooter {}
