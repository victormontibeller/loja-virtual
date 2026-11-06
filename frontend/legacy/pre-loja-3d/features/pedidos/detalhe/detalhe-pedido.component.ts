import { Component, inject, OnInit } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatChipsModule } from '@angular/material/chips';
import { MatDividerModule } from '@angular/material/divider';
import { MatTableModule } from '@angular/material/table';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatDialogModule, MatDialog } from '@angular/material/dialog';
import { MatSnackBar } from '@angular/material/snack-bar';
import { MatSelectModule } from '@angular/material/select';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { PedidoService } from '../../../core/services/pedido.service';
import { PagamentoService } from '../../../core/services/pagamento.service';
import { PedidoDTO, PagamentoDTO, StatusPedido, FormaPagamento } from '../../../core/models/domain.model';
import { ConfirmDialogComponent } from '../../../shared/components/confirm-dialog/confirm-dialog.component';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatFormFieldModule } from '@angular/material/form-field';

@Component({
  selector: 'app-detalhe-pedido',
  standalone: true,
  imports: [
    RouterLink, CurrencyPipe, DatePipe, ReactiveFormsModule,
    MatCardModule, MatButtonModule, MatIconModule, MatChipsModule,
    MatDividerModule, MatTableModule, MatProgressSpinnerModule,
    MatDialogModule, MatSelectModule, MatFormFieldModule
  ],
  template: `
    @if (loading) {
      <div class="loading"><mat-spinner diameter="40" /></div>
    }
    @if (pedido) {
      <div class="page-header">
        <h2>Pedido {{ pedido.codigo }}</h2>
        <button mat-button routerLink="/pedidos"><mat-icon>arrow_back</mat-icon> Voltar</button>
      </div>

      <!-- Informações gerais -->
      <mat-card class="section-card">
        <mat-card-content class="info-grid">
          <div><strong>Cliente:</strong> {{ pedido.nomeCliente }}</div>
          <div><strong>Data:</strong> {{ pedido.dataPedido | date:'dd/MM/yyyy HH:mm' }}</div>
          <div>
            <strong>Status:</strong>
            <mat-chip [class]="'pedido-' + pedido.statusPedido?.toLowerCase()">
              {{ pedido.statusPedido }}
            </mat-chip>
          </div>
          <div><strong>Total:</strong> {{ pedido.valorTotal | currency:'BRL' }}</div>
          @if (pedido.observacao) {
            <div class="full"><strong>Observação:</strong> {{ pedido.observacao }}</div>
          }
        </mat-card-content>
      </mat-card>

      <!-- Itens -->
      <mat-card class="section-card">
        <mat-card-header><mat-card-title>Itens</mat-card-title></mat-card-header>
        <mat-card-content>
          <mat-table [dataSource]="pedido.itens">
            <ng-container matColumnDef="produto">
              <mat-header-cell *matHeaderCellDef>Produto</mat-header-cell>
              <mat-cell *matCellDef="let row">{{ row.descricaoProduto }}</mat-cell>
            </ng-container>
            <ng-container matColumnDef="qtd">
              <mat-header-cell *matHeaderCellDef>Qtd</mat-header-cell>
              <mat-cell *matCellDef="let row">{{ row.quantidade }}</mat-cell>
            </ng-container>
            <ng-container matColumnDef="preco">
              <mat-header-cell *matHeaderCellDef>Preço Unit.</mat-header-cell>
              <mat-cell *matCellDef="let row">{{ row.precoUnitario | currency:'BRL' }}</mat-cell>
            </ng-container>
            <ng-container matColumnDef="subtotal">
              <mat-header-cell *matHeaderCellDef>Subtotal</mat-header-cell>
              <mat-cell *matCellDef="let row">{{ row.subtotal | currency:'BRL' }}</mat-cell>
            </ng-container>
            <mat-header-row *matHeaderRowDef="['produto','qtd','preco','subtotal']" />
            <mat-row *matRowDef="let row; columns: ['produto','qtd','preco','subtotal'];" />
          </mat-table>
        </mat-card-content>
      </mat-card>

      <!-- Ações de status -->
      @if (pedido.statusPedido !== 'CANCELADO' && pedido.statusPedido !== 'ENTREGUE') {
        <mat-card class="section-card">
          <mat-card-header><mat-card-title>Ações</mat-card-title></mat-card-header>
          <mat-card-content class="actions-row">
            @if (pedido.statusPedido === 'CONFIRMADO') {
              <button mat-stroked-button (click)="atualizarStatus('ENVIADO')">
                <mat-icon>local_shipping</mat-icon> Marcar como Enviado
              </button>
            }
            @if (pedido.statusPedido === 'ENVIADO') {
              <button mat-stroked-button color="primary" (click)="atualizarStatus('ENTREGUE')">
                <mat-icon>check_circle</mat-icon> Confirmar Entrega
              </button>
            }
            <button mat-stroked-button color="warn" (click)="cancelar()">
              <mat-icon>cancel</mat-icon> Cancelar Pedido
            </button>
          </mat-card-content>
        </mat-card>
      }

      <!-- Pagamento -->
      <mat-card class="section-card">
        <mat-card-header><mat-card-title>Pagamento</mat-card-title></mat-card-header>
        <mat-card-content>
          @if (pagamento) {
            <div class="info-grid">
              <div><strong>Forma:</strong> {{ pagamento.formaPagamento }}</div>
              <div><strong>Valor:</strong> {{ pagamento.valor | currency:'BRL' }}</div>
              <div><strong>Data:</strong> {{ pagamento.dataPagamento | date:'dd/MM/yyyy HH:mm' }}</div>
              <div>
                <strong>Status:</strong>
                <mat-chip [class]="'pag-' + pagamento.statusPagamento?.toLowerCase()">
                  {{ pagamento.statusPagamento }}
                </mat-chip>
              </div>
            </div>
            @if (pagamento.statusPagamento === 'APROVADO') {
              <div class="actions-row" style="margin-top:12px">
                <button mat-stroked-button color="warn" (click)="estornar()">
                  <mat-icon>undo</mat-icon> Estornar Pagamento
                </button>
              </div>
            }
          } @else if (pedido.statusPedido === 'PENDENTE') {
            <form [formGroup]="pagForm" (ngSubmit)="registrarPagamento()" class="pag-form">
              <mat-form-field appearance="outline">
                <mat-label>Forma de Pagamento</mat-label>
                <mat-select formControlName="formaPagamento">
                  <mat-option value="PIX">PIX</mat-option>
                  <mat-option value="BOLETO">Boleto</mat-option>
                  <mat-option value="CARTAO_CREDITO">Cartão de Crédito</mat-option>
                  <mat-option value="CARTAO_DEBITO">Cartão de Débito</mat-option>
                </mat-select>
              </mat-form-field>
              <button mat-raised-button color="primary" type="submit" [disabled]="loadingPag">
                @if (loadingPag) { <mat-spinner diameter="18" /> } @else { Registrar Pagamento }
              </button>
            </form>
          } @else {
            <p style="color:#999">Nenhum pagamento registrado.</p>
          }
        </mat-card-content>
      </mat-card>
    }
  `,
  styles: [`
    .page-header  { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
    .section-card { margin-bottom: 16px; }
    .loading      { display: flex; justify-content: center; padding: 40px; }
    .info-grid    { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
    .full         { grid-column: 1 / -1; }
    .actions-row  { display: flex; gap: 8px; flex-wrap: wrap; }
    .pag-form     { display: flex; align-items: center; gap: 16px; }
    mat-table     { width: 100%; }
    .pedido-pendente   { --mdc-chip-label-text-color: #e65100; background: #fff3e0 !important; }
    .pedido-confirmado { --mdc-chip-label-text-color: #1565c0; background: #e3f2fd !important; }
    .pedido-enviado    { --mdc-chip-label-text-color: #6a1b9a; background: #f3e5f5 !important; }
    .pedido-entregue   { --mdc-chip-label-text-color: #2e7d32; background: #e8f5e9 !important; }
    .pedido-cancelado  { --mdc-chip-label-text-color: #c62828; background: #ffebee !important; }
    .pag-aprovado  { --mdc-chip-label-text-color: #2e7d32; background: #e8f5e9 !important; }
    .pag-estornado { --mdc-chip-label-text-color: #c62828; background: #ffebee !important; }
    .pag-pendente  { --mdc-chip-label-text-color: #e65100; background: #fff3e0 !important; }
  `]
})
export class DetalhePedidoComponent implements OnInit {
  private route          = inject(ActivatedRoute);
  private pedidoService  = inject(PedidoService);
  private pagamentoService = inject(PagamentoService);
  private dialog         = inject(MatDialog);
  private snack          = inject(MatSnackBar);
  private fb             = inject(FormBuilder);

  pedido:    PedidoDTO   | null = null;
  pagamento: PagamentoDTO| null = null;
  loading    = false;
  loadingPag = false;

  pagForm = this.fb.group({
    formaPagamento: [null as FormaPagamento | null, Validators.required]
  });

  get pedidoId(): number { return +this.route.snapshot.paramMap.get('id')!; }

  ngOnInit(): void { this.carregar(); }

  carregar(): void {
    this.loading = true;
    this.pedidoService.buscarPorId(this.pedidoId).subscribe({
      next: p => {
        this.pedido = p;
        this.loading = false;
        this.pagamentoService.buscarPorPedido(this.pedidoId).subscribe({
          next: pag => { this.pagamento = pag; },
          error: () => { this.pagamento = null; }
        });
      },
      error: () => { this.loading = false; }
    });
  }

  atualizarStatus(status: StatusPedido): void {
    this.pedidoService.atualizarStatus(this.pedidoId, status).subscribe({
      next: () => { this.snack.open('Status atualizado.', 'Fechar', { duration: 3000 }); this.carregar(); }
    });
  }

  cancelar(): void {
    this.dialog.open(ConfirmDialogComponent, {
      data: { title: 'Cancelar Pedido', message: 'Deseja cancelar este pedido?', confirmLabel: 'Cancelar Pedido' }
    }).afterClosed().subscribe(confirmed => {
      if (!confirmed) return;
      this.pedidoService.cancelar(this.pedidoId).subscribe({
        next: () => { this.snack.open('Pedido cancelado.', 'Fechar', { duration: 3000 }); this.carregar(); }
      });
    });
  }

  registrarPagamento(): void {
    if (this.pagForm.invalid) { this.pagForm.markAllAsTouched(); return; }
    this.loadingPag = true;
    this.pagamentoService.registrar({
      pedidoId: this.pedidoId,
      formaPagamento: this.pagForm.value.formaPagamento!
    }).subscribe({
      next: () => { this.snack.open('Pagamento registrado!', 'Fechar', { duration: 3000 }); this.carregar(); this.loadingPag = false; },
      error: () => { this.loadingPag = false; }
    });
  }

  estornar(): void {
    this.dialog.open(ConfirmDialogComponent, {
      data: { title: 'Estornar Pagamento', message: 'Confirma o estorno? O pedido será cancelado.', confirmLabel: 'Estornar' }
    }).afterClosed().subscribe(confirmed => {
      if (!confirmed) return;
      this.pagamentoService.estornar(this.pedidoId).subscribe({
        next: () => { this.snack.open('Pagamento estornado.', 'Fechar', { duration: 3000 }); this.carregar(); }
      });
    });
  }
}
