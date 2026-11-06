import { Component, inject, OnInit } from '@angular/core';
import { MatTableModule, MatTableDataSource } from '@angular/material/table';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatDialogModule, MatDialog } from '@angular/material/dialog';
import { MatSnackBar } from '@angular/material/snack-bar';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatChipsModule } from '@angular/material/chips';
import { MatTooltipModule } from '@angular/material/tooltip';
import { RouterLink } from '@angular/router';
import { ClienteService } from '../../../core/services/cliente.service';
import { ClienteDTO } from '../../../core/models/domain.model';
import { AuthService } from '../../../core/services/auth.service';
import { ConfirmDialogComponent } from '../../../shared/components/confirm-dialog/confirm-dialog.component';

@Component({
  selector: 'app-lista-clientes',
  standalone: true,
  imports: [
    MatTableModule, MatPaginatorModule, MatButtonModule, MatIconModule,
    MatDialogModule, MatProgressSpinnerModule, MatChipsModule, MatTooltipModule, RouterLink
  ],
  template: `
    <div class="page-header">
      <h2>Clientes</h2>
      <button mat-raised-button color="primary" routerLink="novo">
        <mat-icon>add</mat-icon> Novo Cliente
      </button>
    </div>

    @if (loading) {
      <div class="loading"><mat-spinner diameter="40" /></div>
    } @else {
      <mat-table [dataSource]="dataSource" class="mat-elevation-z2">

        <ng-container matColumnDef="nome">
          <mat-header-cell *matHeaderCellDef>Nome</mat-header-cell>
          <mat-cell *matCellDef="let row">{{ row.nome }}</mat-cell>
        </ng-container>

        <ng-container matColumnDef="cpfCnpj">
          <mat-header-cell *matHeaderCellDef>CPF</mat-header-cell>
          <mat-cell *matCellDef="let row">{{ row.cpfCnpj }}</mat-cell>
        </ng-container>

        <ng-container matColumnDef="email">
          <mat-header-cell *matHeaderCellDef>E-mail</mat-header-cell>
          <mat-cell *matCellDef="let row">{{ row.email }}</mat-cell>
        </ng-container>

        <ng-container matColumnDef="telefone">
          <mat-header-cell *matHeaderCellDef>Telefone</mat-header-cell>
          <mat-cell *matCellDef="let row">{{ row.telefone }}</mat-cell>
        </ng-container>

        <ng-container matColumnDef="status">
          <mat-header-cell *matHeaderCellDef>Status</mat-header-cell>
          <mat-cell *matCellDef="let row">
            <mat-chip [class]="'status-' + row.status.toLowerCase()">{{ row.status }}</mat-chip>
          </mat-cell>
        </ng-container>

        <ng-container matColumnDef="acoes">
          <mat-header-cell *matHeaderCellDef>Ações</mat-header-cell>
          <mat-cell *matCellDef="let row">
            <button mat-icon-button matTooltip="Editar" [routerLink]="[row.id, 'editar']">
              <mat-icon>edit</mat-icon>
            </button>
            @if (isAdmin) {
              <button mat-icon-button color="warn" matTooltip="Excluir" (click)="excluir(row)">
                <mat-icon>delete</mat-icon>
              </button>
            }
          </mat-cell>
        </ng-container>

        <mat-header-row *matHeaderRowDef="colunas" />
        <mat-row *matRowDef="let row; columns: colunas;" />
        <tr class="mat-row" *matNoDataRow>
          <td class="mat-cell no-data" colspan="6">Nenhum cliente encontrado.</td>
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
    .status-ativo    { --mdc-chip-label-text-color: #2e7d32; background: #e8f5e9 !important; }
    .status-inativo  { --mdc-chip-label-text-color: #616161; background: #f5f5f5 !important; }
    .status-bloqueado{ --mdc-chip-label-text-color: #c62828; background: #ffebee !important; }
  `]
})
export class ListaClientesComponent implements OnInit {
  private clienteService = inject(ClienteService);
  private dialog         = inject(MatDialog);
  private snack          = inject(MatSnackBar);
  private auth           = inject(AuthService);

  colunas    = ['nome', 'cpfCnpj', 'email', 'telefone', 'status', 'acoes'];
  dataSource = new MatTableDataSource<ClienteDTO>();
  total = 0; pageSize = 20; page = 0; loading = false;

  get isAdmin(): boolean { return this.auth.isAdmin(); }

  ngOnInit(): void { this.carregar(); }

  carregar(): void {
    this.loading = true;
    this.clienteService.listar(this.page, this.pageSize).subscribe({
      next: res => { this.dataSource.data = res.content; this.total = res.totalElements; this.loading = false; },
      error: () => { this.loading = false; }
    });
  }

  onPage(e: PageEvent): void { this.page = e.pageIndex; this.pageSize = e.pageSize; this.carregar(); }

  excluir(cliente: ClienteDTO): void {
    this.dialog.open(ConfirmDialogComponent, {
      data: { title: 'Excluir Cliente', message: `Deseja excluir "${cliente.nome}"?`, confirmLabel: 'Excluir' }
    }).afterClosed().subscribe(confirmed => {
      if (!confirmed) return;
      this.clienteService.excluir(cliente.id!).subscribe({
        next: () => { this.snack.open('Cliente excluído.', 'Fechar', { duration: 3000 }); this.carregar(); }
      });
    });
  }
}
