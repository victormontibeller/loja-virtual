import { Component, inject, Inject, OnInit } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatButtonModule } from '@angular/material/button';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { FamiliaService } from '../../../core/services/familia.service';
import { FamiliaDTO, Status } from '../../../core/models/domain.model';

@Component({
  selector: 'app-familia-form-dialog',
  standalone: true,
  imports: [
    ReactiveFormsModule, MatDialogModule, MatFormFieldModule,
    MatInputModule, MatSelectModule, MatButtonModule, MatProgressSpinnerModule
  ],
  template: `
    <h2 mat-dialog-title>{{ isEdit ? 'Editar' : 'Nova' }} Família</h2>

    <mat-dialog-content>
      <form [formGroup]="form" class="form-grid">
        <mat-form-field appearance="outline" class="full">
          <mat-label>Código</mat-label>
          <input matInput formControlName="codigo" />
          @if (form.get('codigo')?.hasError('required') && form.get('codigo')?.touched) {
            <mat-error>Código é obrigatório</mat-error>
          }
        </mat-form-field>

        <mat-form-field appearance="outline" class="full">
          <mat-label>Descrição</mat-label>
          <input matInput formControlName="descricao" />
          @if (form.get('descricao')?.hasError('required') && form.get('descricao')?.touched) {
            <mat-error>Descrição é obrigatória</mat-error>
          }
        </mat-form-field>

        <mat-form-field appearance="outline">
          <mat-label>Status</mat-label>
          <mat-select formControlName="status">
            <mat-option value="ATIVO">Ativo</mat-option>
            <mat-option value="INATIVO">Inativo</mat-option>
            <mat-option value="BLOQUEADO">Bloqueado</mat-option>
          </mat-select>
        </mat-form-field>

        <mat-form-field appearance="outline">
          <mat-label>ID da Família Pai (opcional)</mat-label>
          <input matInput type="number" formControlName="paiId" />
        </mat-form-field>
      </form>
    </mat-dialog-content>

    <mat-dialog-actions align="end">
      <button mat-button mat-dialog-close>Cancelar</button>
      <button mat-raised-button color="primary" (click)="salvar()" [disabled]="loading">
        @if (loading) { <mat-spinner diameter="18" /> } @else { Salvar }
      </button>
    </mat-dialog-actions>
  `,
  styles: [`
    .form-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 0 16px; padding-top: 8px; }
    .full { grid-column: 1 / -1; }
  `]
})
export class FamiliaFormDialogComponent implements OnInit {
  private fb      = inject(FormBuilder);
  private service = inject(FamiliaService);
  private ref     = inject(MatDialogRef<FamiliaFormDialogComponent>);

  constructor(@Inject(MAT_DIALOG_DATA) public data: FamiliaDTO | null) {}

  get isEdit(): boolean { return !!this.data?.id; }
  loading = false;

  form = this.fb.group({
    codigo:   ['', [Validators.required, Validators.minLength(3)]],
    descricao:['', [Validators.required, Validators.minLength(5)]],
    status:   ['ATIVO' as Status, Validators.required],
    paiId:    [null as number | null]
  });

  ngOnInit(): void {
    if (this.data) this.form.patchValue(this.data as any);
  }

  salvar(): void {
    if (this.form.invalid) { this.form.markAllAsTouched(); return; }
    this.loading = true;
    const dto = this.form.getRawValue() as FamiliaDTO;

    const req$ = this.isEdit
      ? this.service.atualizar(this.data!.id!, dto)
      : this.service.criar(dto);

    req$.subscribe({
      next: () => this.ref.close(true),
      error: () => { this.loading = false; }
    });
  }
}

