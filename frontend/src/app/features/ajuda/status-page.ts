import { Component, inject } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Icon } from '../../shared/ui/icon';
@Component({
  imports: [RouterLink, Icon],
  template: `<section class="status">
    <app-icon [name]="negado ? 'shield' : 'search'" />
    <p class="eyebrow">{{ negado ? 'ACESSO RESTRITO' : 'PÁGINA NÃO ENCONTRADA' }}</p>
    <h1>{{ negado ? 'Este acesso não está disponível' : 'Não encontramos esta página' }}</h1>
    <p>
      {{
        negado
          ? 'Sua conta não tem permissão para acessar esta área.'
          : 'O endereço pode ter mudado. Explore a coleção para encontrar sua próxima peça.'
      }}
    </p>
    <a class="button" routerLink="/">Voltar à loja <app-icon name="arrow" /></a>
  </section>`,
  styles: [
    `
      .status {
        max-width: 650px;
        margin: 64px auto;
        text-align: center;
      }
      .status > app-icon {
        font-size: 3rem;
        color: var(--blue);
        margin-bottom: 24px;
      }
      .status > p:not(.eyebrow) {
        color: var(--muted);
        margin-bottom: 32px;
      }
    `,
  ],
})
export class StatusPage {
  negado = inject(ActivatedRoute).snapshot.data['negado'] === true;
}
