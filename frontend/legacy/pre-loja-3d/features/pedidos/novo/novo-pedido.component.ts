import { Component, inject, OnInit } from '@angular/core';
import { FormArray, FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatCardModule } from '@angular/material/card';
import { MatDividerModule } from '@angular/material/divider';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSnackBar } from '@angular/material/snack-bar';
import { CurrencyPipe } from '@angular/common';
import { ClienteService } from '../../../core/services/cliente.service';
import { ProdutoService } from '../../../core/services/produto.service';
import { PedidoService } from '../../../core/services/pedido.service';
import { ClienteDTO, EnderecoDTO, ProdutoDTO } from '../../../core/models/domain.model';

@Component({
  selector: 'app-novo-pedido',
  standalone: true,
  imports: [
    ReactiveFormsModule, RouterLink, CurrencyPipe,
    MatFormFieldModule, MatInputModule, MatSelectModule,
    MatButtonModule, MatIconModule, MatCardModule,
    MatDividerModule, MatProgressSpinnerModule
  ],
  template: `
    <div class="page-header">
      <h2>Novo Pedido</h2>
      <button mat-button routerLink="/pedidos"><mat-icon>arrow_back</mat-icon> Voltar</button>
    </div>

    <form [formGroup]="form" (ngSubmit)="salvar()">

      <!-- Cliente e endereço -->
      <mat-card class="section-card">
        <mat-card-header><mat-card-title>Cliente</mat-card-title></mat-card-header>
        <mat-card-content class="form-grid">

          <mat-form-field appearance="outline" class="col-2">
            <mat-label>Cliente</mat-label>
            <mat-select formControlName="clienteId" (selectionChange)="onClienteChange($event.value)">
              @for (c of clientes; track c.id) {
                <mat-option [value]="c.id">{{ c.nome }} — {{ c.cpfCnpj }}</mat-option>
              }
            </mat-select>
            @if (form.get('clienteId')?.hasError('required') && form.get('clienteId')?.touched) {
              <mat-error>Obrigatório</mat-error>
            }
          </mat-form-field>

          <mat-form-field appearance="outline" class="col-2">
            <mat-label>Endereço de Entrega</mat-label>
            <mat-select formControlName="enderecoEntregaId">
              @for (e of enderecos; track e.id) {
                <mat-option [value]="e.id">
                  {{ e.logradouro }}, {{ e.numero }} — {{ e.cidade }}/{{ e.estado }} ({{ e.tipo }})
                </mat-option>
              }
            </mat-select>
            @if (form.get('enderecoEntregaId')?.hasError('required') && form.get('enderecoEntregaId')?.touched) {
              <mat-error>Obrigatório</mat-error>
            }
          </mat-form-field>

          <mat-form-field appearance="outline" class="col-2">
            <mat-label>Observação (opcional)</mat-label>
            <textarea matInput formControlName="observacao" rows="2"></textarea>
          </mat-form-field>

        </mat-card-content>
      </mat-card>

      <!-- Itens -->
      <mat-card class="section-card">
        <mat-card-header>
          <mat-card-title>Itens do Pedido</mat-card-title>
          <span class="spacer"></span>
          <button mat-stroked-button type="button" (click)="addItem()">
            <mat-icon>add</mat-icon> Adicionar Item
          </button>
        </mat-card-header>
        <mat-card-content>

          @for (itemGroup of itemGroups; track $index) {
            <div [formGroup]="itemGroup" class="item-row">
              <mat-form-field appearance="outline" class="item-produto">
                <mat-label>Produto</mat-label>
                <mat-select formControlName="produtoId">
                  @for (p of produtos; track p.id) {
                    <mat-option [value]="p.id">
                      {{ p.descricao }} — {{ p.preco | currency:'BRL' }}
                    </mat-option>
                  }
                </mat-select>
              </mat-form-field>

              <mat-form-field appearance="outline" class="item-qtd">
                <mat-label>Qtd</mat-label>
                <input matInput type="number" min="1" formControlName="quantidade" />
              </mat-form-field>

              <button mat-icon-button type="button" color="warn" (click)="removeItem($index)">
                <mat-icon>delete</mat-icon>
              </button>
            </div>
            <mat-divider />
          }

          @if (itens.length === 0) {
            <p class="no-items">Adicione ao menos um item ao pedido.</p>
          }
        </mat-card-content>
      </mat-card>

      <div class="form-actions">
        <button mat-button type="button" routerLink="/pedidos">Cancelar</button>
        <button mat-raised-button color="primary" type="submit" [disabled]="loading">
          @if (loading) { <mat-spinner diameter="20" /> } @else { Criar Pedido }
        </button>
      </div>
    </form>
  `,
  styles: [`
    .page-header  { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
    .section-card { margin-bottom: 16px; }
    .form-grid    { display: grid; grid-template-columns: 1fr 1fr; gap: 0 16px; padding-top: 8px; }
    .col-2        { grid-column: 1 / -1; }
    .spacer       { flex: 1; }
    .item-row     { display: flex; align-items: center; gap: 12px; padding: 8px 0; }
    .item-produto { flex: 1; }
    .item-qtd     { width: 100px; }
    .no-items     { color: #999; text-align: center; padding: 16px; }
    .form-actions { display: flex; justify-content: flex-end; gap: 8px; margin-top: 8px; }
  `]
})
export class NovoPedidoComponent implements OnInit {
  private fb            = inject(FormBuilder);
  private clienteService= inject(ClienteService);
  private produtoService= inject(ProdutoService);
  private pedidoService = inject(PedidoService);
  private router        = inject(Router);
  private snack         = inject(MatSnackBar);

  clientes:  ClienteDTO[]  = [];
  enderecos: EnderecoDTO[] = [];
  produtos:  ProdutoDTO[]  = [];
  loading = false;

  form = this.fb.group({
    clienteId:        [null as number | null, Validators.required],
    enderecoEntregaId:[null as number | null, Validators.required],
    observacao:       [''],
    itens:            this.fb.array([], Validators.required)
  });

  get itens(): FormArray { return this.form.get('itens') as FormArray; }
  get itemGroups(): FormGroup[] { return this.itens.controls as FormGroup[]; }

  ngOnInit(): void {
    this.clienteService.listar(0, 100).subscribe(res => this.clientes = res.content);
    this.produtoService.listar(0, 100).subscribe(res => this.produtos = res.content.filter(p => p.status === 'ATIVO'));
  }

  onClienteChange(clienteId: number): void {
    const cliente = this.clientes.find(c => c.id === clienteId);
    this.enderecos = cliente?.enderecos?.filter(e => e.tipo === 'ENTREGA') ?? [];
    this.form.get('enderecoEntregaId')?.reset();
  }

  addItem(): void {
    this.itens.push(this.fb.group({
      produtoId: [null, Validators.required],
      quantidade:[1, [Validators.required, Validators.min(1)]]
    }));
  }

  removeItem(i: number): void { this.itens.removeAt(i); }

  salvar(): void {
    if (this.form.invalid || this.itens.length === 0) {
      this.form.markAllAsTouched();
      if (this.itens.length === 0) this.snack.open('Adicione ao menos um item.', 'Fechar', { duration: 3000 });
      return;
    }
    this.loading = true;
    this.pedidoService.criar(this.form.getRawValue() as any).subscribe({
      next: pedido => {
        this.snack.open(`Pedido ${pedido.codigo} criado com sucesso!`, 'Fechar', { duration: 4000 });
        this.router.navigate(['/pedidos', pedido.id]);
      },
      error: () => { this.loading = false; }
    });
  }
}
