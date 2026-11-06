import { Component, inject, OnInit } from '@angular/core';
import { MatTableModule, MatTableDataSource } from '@angular/material/table';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatChipsModule } from '@angular/material/chips';
import { MatTooltipModule } from '@angular/material/tooltip';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatDialogModule, MatDialog } from '@angular/material/dialog';
import { MatSnackBar } from '@angular/material/snack-bar';
import { RouterLink } from '@angular/router';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { PedidoService } from '../../../core/services/pedido.service';
import { PedidoDTO } from '../../../core/models/domain.model';
import { AuthService } from '../../../core/services/auth.service';
import { ConfirmDialogComponent } from '../../../shared/components/confirm-dialog/confirm-dialog.component';

@Component({
  selector: 'app-lista-pedidos',
  standalone: true,
  imports: [
    MatTableModule, MatPaginatorModule, MatButtonModule, MatIconModule,
    MatChipsModule, MatTooltipModule, MatProgressSpinnerModule,
    MatDialogModule, RouterLink, CurrencyPipe, DatePipe
  ],
  template: `
    <div class="page-header">
      <h2>Pedidos</h2>
      <button mat-raised-button color="primary" routerLink="novo">
        <mat-icon>add</mat-icon> Novo Pedido
      </button>
    </div>

    @if (loading) {
      <div class="loading"><mat-spinner diameter="40" /></div>
    } @else {
      <mat-table [dataSource]="dataSource" class="mat-elevation-z2">

        <ng-container matColumnDef="codigo">
          <mat-header-cell *matHeaderCellDef>Código</mat-header-cell>
          <mat-cell *matCellDef="let row">{{ row.codigo }}</mat-cell>
        </ng-container>

        <ng-container matColumnDef="cliente">
          <mat-header-cell *matHeaderCellDef>Cliente</mat-header-cell>
          <mat-cell *matCellDef="let row">{{ row.nomeCliente }}</mat-cell>
        </ng-container>

        <ng-container matColumnDef="data">
          <mat-header-cell *matHeaderCellDef>Data</mat-header-cell>
          <mat-cell *matCellDef="let row">{{ row.dataPedido | date:'dd/MM/yyyy HH:mm' }}</mat-cell>
        </ng-container>

        <ng-container matColumnDef="total">
          <mat-header-cell *matHeaderCellDef>Total</mat-header-cell>
          <mat-cell *matCellDef="let row">{{ row.valorTotal | currency:'BRL' }}</mat-cell>
        </ng-container>

        <ng-container matColumnDef="status">
          <mat-header-cell *matHeaderCellDef>Status</mat-header-cell>
          <mat-cell *matCellDef="let row">
            <mat-chip [class]="'pedido-' + row.statusPedido?.toLowerCase()">
              {{ row.statusPedido }}
            </mat-chip>
          </mat-cell>
        </ng-container>

        <ng-container matColumnDef="acoes">
          <mat-header-cell *matHeaderCellDef>Ações</mat-header-cell>
          <mat-cell *matCellDef="let row">
            <button mat-icon-button matTooltip="Ver detalhes" [routerLink]="[row.id]">
              <mat-icon>visibility</mat-icon>
            </button>
            @if (row.statusPedido !== 'CANCELADO' && row.statusPedido !== 'ENTREGUE') {
              <button mat-icon-button color="warn" matTooltip="Cancelar" (click)="cancelar(row)">
                <mat-icon>cancel</mat-icon>
              </button>
            }
          </mat-cell>
        </ng-container>

        <mat-header-row *matHeaderRowDef="colunas" />
        <mat-row *matRowDef="let row; columns: colunas;" />
        <tr class="mat-row" *matNoDataRow>
          <td class="mat-cell no-data" colspan="6">Nenhum pedido encontrado.</td>
        </tr>
      </mat-table>

      <mat-paginator [length]="total" [pageSize]="pageSize"
                     [pageSizeOptions]="[10, 20, 50]" (page)="onPage($event)" />
    }
  `,
  styles: [`
    .page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
    .loading { display: flex; justify-content: center; padding: 40px; }
    .no-data { text-align: center; padding: 24px; color: #999; }
    mat-table { width: 100%; }
    .pedido-pendente   { --mdc-chip-label-text-color: #e65100; background: #fff3e0 !important; }
    .pedido-confirmado { --mdc-chip-label-text-color: #1565c0; background: #e3f2fd !important; }
    .pedido-enviado    { --mdc-chip-label-text-color: #6a1b9a; background: #f3e5f5 !important; }
    .pedido-entregue   { --mdc-chip-label-text-color: #2e7d32; background: #e8f5e9 !important; }
    .pedido-cancelado  { --mdc-chip-label-text-color: #c62828; background: #ffebee !important; }
  `]
})
export class ListaPedidosComponent implements OnInit {
  private pedidoService = inject(PedidoService);
  private dialog        = inject(MatDialog);
  private snack         = inject(MatSnackBar);

  colunas    = ['codigo', 'cliente', 'data', 'total', 'status', 'acoes'];
  dataSource = new MatTableDataSource<PedidoDTO>();
  total = 0; pageSize = 20; page = 0; loading = false;

  ngOnInit(): void { this.carregar(); }

  carregar(): void {
    this.loading = true;
    this.pedidoService.listar(this.page, this.pageSize).subscribe({
      next: res => { this.dataSource.data = res.content; this.total = res.totalElements; this.loading = false; },
      error: () => { this.loading = false; }
    });
  }

  onPage(e: PageEvent): void { this.page = e.pageIndex; this.pageSize = e.pageSize; this.carregar(); }

  cancelar(pedido: PedidoDTO): void {
    this.dialog.open(ConfirmDialogComponent, {
      data: { title: 'Cancelar Pedido', message: `Deseja cancelar o pedido ${pedido.codigo}?`, confirmLabel: 'Cancelar Pedido' }
    }).afterClosed().subscribe(confirmed => {
      if (!confirmed) return;
      this.pedidoService.cancelar(pedido.id!).subscribe({
        next: () => { this.snack.open('Pedido cancelado.', 'Fechar', { duration: 3000 }); this.carregar(); }
      });
    });
  }
}
