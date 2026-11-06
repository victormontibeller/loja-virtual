import { Location } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Api, Sessao } from '../../store/api';
import { RedefinicaoSenhaInput } from '../../store/models';
import { MENSAGEM_SENHA_BYTES, senhaExcedeBytes } from '../../shared/ui/senha';

@Component({
  selector: 'app-redefinicao-senha',
  imports: [FormsModule, RouterLink],
  styleUrls: ['../../shared/ui/forms.scss', './conta.scss'],
  template: `<section class="auth panel">
    <span class="eyebrow">ACESSO À SUA CONTA</span>
    <h1>Redefinir senha</h1>
    @if (concluido()) {
      <p role="status">Senha redefinida. Entre novamente com sua nova senha.</p>
      <p>As sessões anteriores foram encerradas.</p>
      <p><a routerLink="/entrar">Entrar com a nova senha</a></p>
    } @else if (invalido()) {
      <p role="alert">
        Este link não está disponível ou expirou. Abra novamente um link recebido por e-mail ou
        solicite outro.
      </p>
      <p><a routerLink="/esqueci-senha">Solicitar novo link</a></p>
    } @else {
      <p>Escolha uma nova senha para sua conta.</p>
      <form #f="ngForm" (ngSubmit)="f.valid && enviar()" [attr.aria-busy]="loading()">
        <label
          >Nova senha<input
            type="password"
            name="password"
            [(ngModel)]="password"
            required
            minlength="10"
            maxlength="72"
            autocomplete="new-password"
            aria-describedby="nova-senha-ajuda nova-senha-bytes"
            [attr.aria-invalid]="senhaLonga() || null"
            [disabled]="loading()"
        /></label>
        <small id="nova-senha-ajuda"
          >Use de 10 a 72 caracteres; contas administrativas exigem ao menos 12.</small
        >
        <small id="nova-senha-bytes">{{
          senhaLonga()
            ? mensagemSenhaBytes
            : 'Respeite o limite de 72 bytes em UTF-8. Acentos e emojis podem ocupar mais de um byte.'
        }}</small>
        <label
          >Confirmar nova senha<input
            type="password"
            name="confirmacao"
            [(ngModel)]="confirmacao"
            required
            minlength="10"
            maxlength="72"
            autocomplete="new-password"
            aria-describedby="confirmacao-ajuda"
            [disabled]="loading()"
        /></label>
        <small id="confirmacao-ajuda">{{
          confirmacao && confirmacao !== password ? 'As senhas devem ser iguais.' : ''
        }}</small>
        <p class="error" role="alert">{{ error() }}</p>
        <button [disabled]="loading() || f.invalid || senhaLonga() || password !== confirmacao">
          {{ loading() ? 'Salvando…' : 'Redefinir senha' }}
        </button>
      </form>
      <p><a routerLink="/entrar">Voltar para entrar</a></p>
    }
  </section>`,
})
export class RedefinicaoSenha {
  private readonly api = inject(Api);
  private readonly sessao = inject(Sessao);
  private readonly destroyRef = inject(DestroyRef);
  private token = '';
  readonly loading = signal(false);
  readonly concluido = signal(false);
  readonly invalido = signal(false);
  readonly error = signal('');
  readonly mensagemSenhaBytes = MENSAGEM_SENHA_BYTES;
  password = '';
  confirmacao = '';

  constructor() {
    const route = inject(ActivatedRoute);
    const location = inject(Location);
    const fragmento = new URLSearchParams(route.snapshot.fragment ?? '');
    const tokens = fragmento.getAll('token');
    // O segredo sai do histórico imediatamente e permanece apenas nesta instância.
    location.replaceState('/redefinir-senha');
    if (tokens.length === 1 && tokens[0].length > 0 && tokens[0].length <= 512) {
      this.token = tokens[0];
    } else {
      this.invalido.set(true);
    }
    this.destroyRef.onDestroy(() => this.limparSegredos());
  }

  senhaLonga() {
    return senhaExcedeBytes(this.password);
  }

  enviar() {
    if (this.loading() || this.concluido() || this.invalido()) return;
    if (this.senhaLonga()) {
      this.error.set(MENSAGEM_SENHA_BYTES);
      return;
    }
    if (this.password.length < 10 || this.password !== this.confirmacao) {
      this.error.set('Use ao menos 10 caracteres e confirme a mesma senha.');
      return;
    }
    this.loading.set(true);
    this.error.set('');
    const sessaoAnterior = this.sessao.valido()?.accessToken;
    const comando: RedefinicaoSenhaInput = {
      token: this.token,
      password: this.password,
    };
    this.api
      .post<void>('/auth/redefinicao-senha', comando)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          if (sessaoAnterior) this.sessao.limpar(sessaoAnterior);
          this.limparSegredos();
          this.concluido.set(true);
          this.loading.set(false);
        },
        error: (error: unknown) => {
          this.loading.set(false);
          if (error instanceof HttpErrorResponse && error.error?.code === 'RECUPERACAO_INVALIDA') {
            this.limparSegredos();
            this.invalido.set(true);
          } else if (error instanceof HttpErrorResponse && error.status === 400) {
            this.error.set(
              'Confira a senha: ao menos 10 caracteres, ou 12 para administradores, e no máximo 72 bytes em UTF-8.',
            );
          } else if (error instanceof HttpErrorResponse && error.status === 429) {
            this.error.set(
              'Muitas solicitações. Aguarde alguns minutos antes de tentar novamente.',
            );
          } else {
            this.error.set(
              'Não foi possível confirmar a redefinição. Tente novamente; se o link já tiver sido usado, entre com a nova senha ou solicite outro link.',
            );
          }
        },
      });
  }

  private limparSegredos() {
    this.token = '';
    this.password = '';
    this.confirmacao = '';
  }
}
