import { Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { RouterLink } from '@angular/router';
import { Api } from '../../store/api';
import { RecuperacaoSenhaInput, RecuperacaoSenhaResponse } from '../../store/models';

export const MENSAGEM_RECUPERACAO =
  'Se houver uma conta com esse e-mail, você receberá as instruções para redefinir sua senha.';

@Component({
  selector: 'app-recuperacao-senha',
  imports: [FormsModule, RouterLink],
  styleUrls: ['../../shared/ui/forms.scss', './conta.scss'],
  template: `<section class="auth panel">
    <span class="eyebrow">ACESSO À SUA CONTA</span>
    <h1>Esqueci minha senha</h1>
    @if (enviado()) {
      <p role="status">{{ mensagem }}</p>
      <p>Confira também a pasta de spam.</p>
    } @else {
      <p>Informe o e-mail da sua conta para receber um link de recuperação.</p>
      <form #f="ngForm" (ngSubmit)="f.valid && enviar()" [attr.aria-busy]="loading()">
        <label
          >E-mail<input
            type="email"
            name="email"
            [(ngModel)]="email"
            required
            email
            maxlength="255"
            autocomplete="email"
            [disabled]="loading()"
        /></label>
        <p class="error" role="alert">{{ error() }}</p>
        <button [disabled]="loading() || f.invalid">
          {{ loading() ? 'Enviando…' : 'Enviar instruções' }}
        </button>
      </form>
    }
    <p><a routerLink="/entrar">Voltar para entrar</a></p>
  </section>`,
})
export class RecuperacaoSenha {
  private readonly api = inject(Api);
  private readonly destroyRef = inject(DestroyRef);
  readonly mensagem = MENSAGEM_RECUPERACAO;
  readonly loading = signal(false);
  readonly enviado = signal(false);
  readonly error = signal('');
  email = '';

  enviar() {
    if (this.loading() || this.enviado()) return;
    this.loading.set(true);
    this.error.set('');
    const comando: RecuperacaoSenhaInput = { email: this.email.trim() };
    this.api
      .post<RecuperacaoSenhaResponse>('/auth/recuperacao-senha', comando)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.email = '';
          this.enviado.set(true);
          this.loading.set(false);
        },
        error: (error: unknown) => {
          this.loading.set(false);
          this.error.set(
            error instanceof HttpErrorResponse && error.status === 429
              ? 'Muitas solicitações. Aguarde alguns minutos antes de tentar novamente.'
              : 'A recuperação de senha está indisponível. Tente novamente mais tarde.',
          );
        },
      });
  }
}
