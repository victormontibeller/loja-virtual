import { Component } from '@angular/core';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { RouterLink } from '@angular/router';
@Component({
  selector: 'app-lista-pagamentos',
  standalone: true,
  imports: [MatCardModule, MatButtonModule, MatIconModule, RouterLink],
  template: `
    <div class="page-header">
      <h2>Pagamentos</h2>
    </div>
    <mat-card>
      <mat-card-content class="info">
        <mat-icon style="font-size:48px;color:#9e9e9e">payments</mat-icon>
        <p>O registro e estorno de pagamentos é feito na tela de detalhe de cada pedido.</p>
        <button mat-raised-button color="primary" routerLink="/pedidos">
          <mat-icon>receipt_long</mat-icon> Ver Pedidos
        </button>
      </mat-card-content>
    </mat-card>
  `,
  styles: [`
    .page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
    .info { display: flex; flex-direction: column; align-items: center; gap: 16px; padding: 32px; text-align: center; }
  `]
})
export class ListaPagamentosComponent {}
