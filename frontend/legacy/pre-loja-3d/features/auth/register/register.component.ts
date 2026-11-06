import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { AuthService } from '../../../core/services/auth.service';

@Component({
  selector: 'app-register',
  standalone: true,
  imports: [
    ReactiveFormsModule, RouterLink,
    MatCardModule, MatFormFieldModule, MatInputModule,
    MatButtonModule, MatIconModule, MatProgressSpinnerModule
  ],
  template: `
    <div class="auth-container">
      <mat-card class="auth-card">
        <mat-card-header>
          <mat-card-title>Criar conta</mat-card-title>
          <mat-card-subtitle>Preencha os dados para se cadastrar</mat-card-subtitle>
        </mat-card-header>

        <mat-card-content>
          <form [formGroup]="form" (ngSubmit)="submit()">
            <mat-form-field appearance="outline" class="full-width">
              <mat-label>Username</mat-label>
              <input matInput formControlName="username" />
              @if (form.get('username')?.hasError('required') && form.get('username')?.touched) {
                <mat-error>Username é obrigatório</mat-error>
              }
              @if (form.get('username')?.hasError('minlength') && form.get('username')?.touched) {
                <mat-error>Mínimo 3 caracteres</mat-error>
              }
            </mat-form-field>

            <mat-form-field appearance="outline" class="full-width">
              <mat-label>Senha</mat-label>
              <input matInput [type]="hidePassword ? 'password' : 'text'"
                     formControlName="password" autocomplete="new-password" />
              <button mat-icon-button matSuffix type="button"
                      (click)="hidePassword = !hidePassword">
                <mat-icon>{{ hidePassword ? 'visibility_off' : 'visibility' }}</mat-icon>
              </button>
              @if (form.get('password')?.hasError('minlength') && form.get('password')?.touched) {
                <mat-error>Mínimo 6 caracteres</mat-error>
              }
            </mat-form-field>

            <mat-form-field appearance="outline" class="full-width">
              <mat-label>ID do Cliente (opcional)</mat-label>
              <input matInput type="number" formControlName="clienteId"
                     placeholder="Vincule sua conta a um cliente existente" />
              <mat-hint>Deixe em branco se ainda não possui cadastro de cliente</mat-hint>
            </mat-form-field>

            <button mat-raised-button color="primary" type="submit"
                    class="full-width submit-btn" [disabled]="loading">
              @if (loading) { <mat-spinner diameter="20" /> }
              @else { Cadastrar }
            </button>
          </form>
        </mat-card-content>

        <mat-card-actions>
          <span>Já tem conta?</span>
          <a routerLink="/auth/login" mat-button color="primary">Entrar</a>
        </mat-card-actions>
      </mat-card>
    </div>
  `,
  styles: [`
    .auth-container {
      display: flex; align-items: center; justify-content: center;
      min-height: 100vh; background: #f5f5f5;
    }
    .auth-card  { width: 100%; max-width: 400px; padding: 16px; }
    .full-width { width: 100%; }
    .submit-btn { margin-top: 8px; height: 44px; }
    mat-card-actions { justify-content: center; }
  `]
})
export class RegisterComponent {
  private fb     = inject(FormBuilder);
  private auth   = inject(AuthService);
  private router = inject(Router);

  form = this.fb.group({
    username: ['', [Validators.required, Validators.minLength(3)]],
    password: ['', [Validators.required, Validators.minLength(6)]],
    clienteId: [null as number | null]
  });

  loading = false;
  hidePassword = true;

  submit(): void {
    if (this.form.invalid) { this.form.markAllAsTouched(); return; }
    this.loading = true;

    const value = this.form.getRawValue();
    this.auth.register({
      username: value.username!,
      password: value.password!,
      clienteId: value.clienteId || null
    }).subscribe({
      next: () => this.router.navigate(['/']),
      error: () => { this.loading = false; }
    });
  }
}

