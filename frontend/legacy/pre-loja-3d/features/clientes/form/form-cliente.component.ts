import { Component, inject, OnInit } from '@angular/core';
import { FormArray, FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatCardModule } from '@angular/material/card';
import { MatDividerModule } from '@angular/material/divider';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSnackBar } from '@angular/material/snack-bar';
import { ClienteService } from '../../../core/services/cliente.service';
import { ClienteDTO, EnderecoDTO, Status, TipoEndereco } from '../../../core/models/domain.model';

@Component({
  selector: 'app-form-cliente',
  standalone: true,
  imports: [
    ReactiveFormsModule, RouterLink,
    MatFormFieldModule, MatInputModule, MatSelectModule,
    MatButtonModule, MatIconModule, MatCardModule,
    MatDividerModule, MatProgressSpinnerModule
  ],
  template: `
    <div class="page-header">
      <h2>{{ isEdit ? 'Editar' : 'Novo' }} Cliente</h2>
      <button mat-button routerLink="/clientes"><mat-icon>arrow_back</mat-icon> Voltar</button>
    </div>

    <form [formGroup]="form" (ngSubmit)="salvar()">
      <!-- Dados pessoais -->
      <mat-card class="section-card">
        <mat-card-header><mat-card-title>Dados Pessoais</mat-card-title></mat-card-header>
        <mat-card-content class="form-grid">

          <mat-form-field appearance="outline" class="col-2">
            <mat-label>Nome completo</mat-label>
            <input matInput formControlName="nome" />
            @if (f['nome'].hasError('required') && f['nome'].touched) {
              <mat-error>Obrigatório</mat-error>
            }
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>CPF</mat-label>
            <input matInput formControlName="cpfCnpj" placeholder="000.000.000-00" />
            @if (f['cpfCnpj'].hasError('required') && f['cpfCnpj'].touched) {
              <mat-error>Obrigatório</mat-error>
            }
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Data de Nascimento</mat-label>
            <input matInput type="date" formControlName="dataNascimento" />
            @if (f['dataNascimento'].hasError('required') && f['dataNascimento'].touched) {
              <mat-error>Obrigatório</mat-error>
            }
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>E-mail</mat-label>
            <input matInput type="email" formControlName="email" />
            @if (f['email'].hasError('email') && f['email'].touched) {
              <mat-error>E-mail inválido</mat-error>
            }
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Telefone</mat-label>
            <input matInput formControlName="telefone" placeholder="(11) 99999-9999" />
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Status</mat-label>
            <mat-select formControlName="status">
              <mat-option value="ATIVO">Ativo</mat-option>
              <mat-option value="INATIVO">Inativo</mat-option>
              <mat-option value="BLOQUEADO">Bloqueado</mat-option>
            </mat-select>
          </mat-form-field>

        </mat-card-content>
      </mat-card>

      <!-- Endereços -->
      <mat-card class="section-card">
        <mat-card-header>
          <mat-card-title>Endereços</mat-card-title>
          <span class="spacer"></span>
          <button mat-stroked-button type="button" (click)="addEndereco()">
            <mat-icon>add</mat-icon> Adicionar Endereço
          </button>
        </mat-card-header>
        <mat-card-content>
          @for (endGroup of enderecoGroups; track $index) {
            <div [formGroup]="endGroup" class="endereco-block">
              <div class="endereco-header">
                <span>Endereço {{ $index + 1 }}</span>
                <button mat-icon-button type="button" color="warn"
                        (click)="removeEndereco($index)" matTooltip="Remover">
                  <mat-icon>delete</mat-icon>
                </button>
              </div>
              <div class="form-grid">
                <mat-form-field appearance="outline" class="col-2">
                  <mat-label>Logradouro</mat-label>
                  <input matInput formControlName="logradouro" />
                </mat-form-field>

                <mat-form-field appearance="outline">
                  <mat-label>Número</mat-label>
                  <input matInput formControlName="numero" />
                </mat-form-field>

                <mat-form-field appearance="outline">
                  <mat-label>Complemento</mat-label>
                  <input matInput formControlName="complemento" />
                </mat-form-field>

                <mat-form-field appearance="outline">
                  <mat-label>Bairro</mat-label>
                  <input matInput formControlName="bairro" />
                </mat-form-field>

                <mat-form-field appearance="outline">
                  <mat-label>Cidade</mat-label>
                  <input matInput formControlName="cidade" />
                </mat-form-field>

                <mat-form-field appearance="outline">
                  <mat-label>Estado (UF)</mat-label>
                  <input matInput formControlName="estado" maxlength="2" />
                </mat-form-field>

                <mat-form-field appearance="outline">
                  <mat-label>CEP</mat-label>
                  <input matInput formControlName="cep" placeholder="00000-000" />
                </mat-form-field>

                <mat-form-field appearance="outline">
                  <mat-label>Tipo</mat-label>
                  <mat-select formControlName="tipo">
                    <mat-option value="ENTREGA">Entrega</mat-option>
                    <mat-option value="COBRANCA">Cobrança</mat-option>
                  </mat-select>
                </mat-form-field>

                <mat-form-field appearance="outline">
                  <mat-label>Status</mat-label>
                  <mat-select formControlName="status">
                    <mat-option value="ATIVO">Ativo</mat-option>
                    <mat-option value="INATIVO">Inativo</mat-option>
                  </mat-select>
                </mat-form-field>
              </div>
              <mat-divider />
            </div>
          }
          @if (enderecos.length === 0) {
            <p class="no-address">Nenhum endereço adicionado.</p>
          }
        </mat-card-content>
      </mat-card>

      <!-- Ações -->
      <div class="form-actions">
        <button mat-button type="button" routerLink="/clientes">Cancelar</button>
        <button mat-raised-button color="primary" type="submit" [disabled]="loading">
          @if (loading) { <mat-spinner diameter="20" /> } @else { Salvar }
        </button>
      </div>
    </form>
  `,
  styles: [`
    .page-header  { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
    .section-card { margin-bottom: 16px; }
    .form-grid    { display: grid; grid-template-columns: repeat(3, 1fr); gap: 0 16px; padding-top: 8px; }
    .col-2        { grid-column: span 2; }
    .spacer       { flex: 1; }
    .endereco-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 4px; font-weight: 500; }
    .endereco-block  { margin-bottom: 8px; }
    .no-address  { color: #999; text-align: center; padding: 16px; }
    .form-actions { display: flex; justify-content: flex-end; gap: 8px; margin-top: 8px; }
  `]
})
export class FormClienteComponent implements OnInit {
  private fb             = inject(FormBuilder);
  private clienteService = inject(ClienteService);
  private route          = inject(ActivatedRoute);
  private router         = inject(Router);
  private snack          = inject(MatSnackBar);

  loading = false;
  get isEdit(): boolean { return !!this.route.snapshot.paramMap.get('id'); }
  get clienteId(): number { return +this.route.snapshot.paramMap.get('id')!; }

  form = this.fb.group({
    nome:          ['', [Validators.required, Validators.minLength(3)]],
    cpfCnpj:       ['', Validators.required],
    email:         ['', [Validators.required, Validators.email]],
    telefone:      ['', Validators.required],
    dataNascimento:['', Validators.required],
    status:        ['ATIVO' as Status, Validators.required],
    enderecos:     this.fb.array([])
  });

  get f() { return this.form.controls; }
  get enderecos(): FormArray { return this.form.get('enderecos') as FormArray; }
  get enderecoGroups(): FormGroup[] { return this.enderecos.controls as FormGroup[]; }

  ngOnInit(): void {
    if (this.isEdit) {
      this.clienteService.buscarPorId(this.clienteId).subscribe(cliente => {
        this.form.patchValue(cliente as any);
        cliente.enderecos?.forEach(e => this.enderecos.push(this.buildEnderecoGroup(e)));
      });
    }
  }

  buildEnderecoGroup(e?: Partial<EnderecoDTO>) {
    return this.fb.group({
      id:          [e?.id ?? null],
      logradouro:  [e?.logradouro ?? '', Validators.required],
      numero:      [e?.numero ?? '', Validators.required],
      complemento: [e?.complemento ?? ''],
      bairro:      [e?.bairro ?? '', Validators.required],
      cidade:      [e?.cidade ?? '', Validators.required],
      estado:      [e?.estado ?? '', [Validators.required, Validators.pattern(/^[A-Z]{2}$/)]],
      cep:         [e?.cep ?? '', [Validators.required, Validators.pattern(/^\d{5}-\d{3}$/)]],
      tipo:        [e?.tipo ?? 'ENTREGA' as TipoEndereco, Validators.required],
      status:      [e?.status ?? 'ATIVO' as Status, Validators.required],
      clienteId:   [e?.clienteId ?? null]
    });
  }

  addEndereco(): void { this.enderecos.push(this.buildEnderecoGroup()); }
  removeEndereco(i: number): void { this.enderecos.removeAt(i); }

  salvar(): void {
    if (this.form.invalid) { this.form.markAllAsTouched(); return; }
    this.loading = true;
    const dto = this.form.getRawValue() as ClienteDTO;

    const req$ = this.isEdit
      ? this.clienteService.atualizar(this.clienteId, dto)
      : this.clienteService.criar(dto);

    req$.subscribe({
      next: () => {
        this.snack.open(`Cliente ${this.isEdit ? 'atualizado' : 'cadastrado'} com sucesso.`, 'Fechar', { duration: 3000 });
        this.router.navigate(['/clientes']);
      },
      error: () => { this.loading = false; }
    });
  }
}
