import { Component, inject, OnInit, ViewChild } from '@angular/core';
import { MatTableModule, MatTableDataSource } from '@angular/material/table';
import { MatPaginatorModule, MatPaginator, PageEvent } from '@angular/material/paginator';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatDialogModule, MatDialog } from '@angular/material/dialog';
import { MatSnackBar } from '@angular/material/snack-bar';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatChipsModule } from '@angular/material/chips';
import { MatTooltipModule } from '@angular/material/tooltip';
import { FamiliaService } from '../../../core/services/familia.service';
import { FamiliaDTO } from '../../../core/models/domain.model';
import { AuthService } from '../../../core/services/auth.service';
import { ConfirmDialogComponent } from '../../../shared/components/confirm-dialog/confirm-dialog.component';
import { FamiliaFormDialogComponent } from './familia-form-dialog.component';

@Component({
  selector: 'app-lista-familias',
  standalone: true,
  imports: [
    MatTableModule, MatPaginatorModule, MatButtonModule, MatIconModule,
    MatDialogModule, MatProgressSpinnerModule, MatChipsModule, MatTooltipModule
  ],
  template: `
    <div class="page-header">
      <h2>Famílias de Produtos</h2>
      <button mat-raised-button color="primary" (click)="openForm()">
        <mat-icon>add</mat-icon> Nova Família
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

        <ng-container matColumnDef="descricao">
          <mat-header-cell *matHeaderCellDef>Descrição</mat-header-cell>
          <mat-cell *matCellDef="let row">{{ row.descricao }}</mat-cell>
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
            <button mat-icon-button matTooltip="Editar" (click)="openForm(row)">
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
          <td class="mat-cell no-data" colspan="4">Nenhuma família encontrada.</td>
        </tr>
      </mat-table>

      <mat-paginator
        [length]="total"
        [pageSize]="pageSize"
        [pageSizeOptions]="[10, 20, 50]"
        (page)="onPage($event)" />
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
export class ListaFamiliasComponent implements OnInit {
  private familiaService = inject(FamiliaService);
  private dialog         = inject(MatDialog);
  private snack          = inject(MatSnackBar);
  private auth           = inject(AuthService);

  colunas    = ['codigo', 'descricao', 'status', 'acoes'];
  dataSource = new MatTableDataSource<FamiliaDTO>();
  total      = 0;
  pageSize   = 20;
  page       = 0;
  loading    = false;

  get isAdmin(): boolean { return this.auth.isAdmin(); }

  ngOnInit(): void { this.carregar(); }

  carregar(): void {
    this.loading = true;
    this.familiaService.listar(this.page, this.pageSize).subscribe({
      next: res => {
        this.dataSource.data = res.content;
        this.total = res.totalElements;
        this.loading = false;
      },
      error: () => { this.loading = false; }
    });
  }

  onPage(e: PageEvent): void {
    this.page = e.pageIndex;
    this.pageSize = e.pageSize;
    this.carregar();
  }

  openForm(familia?: FamiliaDTO): void {
    const ref = this.dialog.open(FamiliaFormDialogComponent, {
      width: '480px',
      data: familia ?? null
    });
    ref.afterClosed().subscribe(saved => { if (saved) this.carregar(); });
  }

  excluir(familia: FamiliaDTO): void {
    const ref = this.dialog.open(ConfirmDialogComponent, {
      data: {
        title: 'Excluir Família',
        message: `Deseja excluir a família "${familia.descricao}"? Esta ação não pode ser desfeita.`,
        confirmLabel: 'Excluir'
      }
    });
    ref.afterClosed().subscribe(confirmed => {
      if (!confirmed) return;
      this.familiaService.excluir(familia.id!).subscribe({
        next: () => {
          this.snack.open('Família excluída com sucesso.', 'Fechar', { duration: 3000 });
          this.carregar();
        }
      });
    });
  }
}
