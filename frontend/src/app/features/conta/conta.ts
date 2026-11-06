import { MatDialog } from '@angular/material/dialog';
import { ConfirmDialogComponent } from '../../shared/components/confirm-dialog/confirm-dialog.component';
import { Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink, ActivatedRoute } from '@angular/router';
import { Api, Sessao, erro } from '../../store/api';
import { Token, Perfil, Endereco } from '../../store/models';
import { MENSAGEM_SENHA_BYTES, senhaExcedeBytes } from '../../shared/ui/senha';

export function retornoSeguro(caminho: string | null): string | null {
  return caminho && /^\/(?:carrinho|conta(?:\/pedidos(?:\/\d+)?)?)$/.test(caminho) ? caminho : null;
}

@Component({
  selector: 'app-auth',
  styleUrls: ['../../shared/ui/forms.scss', './conta.scss'],
  imports: [FormsModule, RouterLink],
  template: `<section class="auth panel">
    <span class="eyebrow">BEM-VINDO À LOJA 3D</span>
    <h1>{{ cadastro ? 'Crie sua conta' : 'Que bom ter você aqui' }}</h1>
    <p>
      {{
        cadastro
          ? 'Monte seu carrinho e acompanhe seus pedidos.'
          : 'Entre para continuar sua compra.'
      }}
    </p>
    <form #f="ngForm" (ngSubmit)="f.valid && enviar()" [attr.aria-busy]="loading()">
      @if (cadastro) {
        <label
          >Nome<input
            name="nome"
            [(ngModel)]="nome"
            required
            minlength="3"
            maxlength="100"
            autocomplete="name"
        /></label>
      }
      <label
        >Email<input
          type="email"
          name="email"
          [(ngModel)]="email"
          required
          email
          autocomplete="email" /></label
      ><label
        >Senha<input
          type="password"
          name="password"
          [(ngModel)]="password"
          required
          [minlength]="cadastro ? 10 : 1"
          maxlength="72"
          [attr.aria-describedby]="cadastro ? 'senha-ajuda senha-bytes' : 'senha-bytes'"
          [attr.aria-invalid]="senhaLonga() || null"
          [autocomplete]="cadastro ? 'new-password' : 'current-password'"
      /></label>
      @if (cadastro) {
        <small id="senha-ajuda"
          >Use de 10 a 72 caracteres, respeitando o limite de 72 bytes em UTF-8.</small
        >
      }
      <small id="senha-bytes">{{
        senhaLonga()
          ? mensagemSenhaBytes
          : 'Acentos e emojis podem ocupar mais de um byte por caractere.'
      }}</small>
      <p class="error" role="alert">{{ error() }}</p>
      <button [disabled]="loading() || f.invalid || senhaLonga()">
        {{ loading() ? 'Aguarde…' : cadastro ? 'Criar conta' : 'Entrar' }}
      </button>
    </form>
    @if (!cadastro) {
      <p><a routerLink="/esqueci-senha">Esqueci minha senha</a></p>
    }
    <p>
      @if (cadastro) {
        Já tem conta?
        <a routerLink="/entrar" [queryParams]="{ retorno: retorno }">Entrar</a>
      } @else {
        Primeira visita?
        <a routerLink="/cadastro" [queryParams]="{ retorno: retorno }">Criar conta</a>
      }
    </p>
  </section>`,
})
export class Auth {
  api = inject(Api);
  sessao = inject(Sessao);
  router = inject(Router);
  route = inject(ActivatedRoute);
  private destroyRef = inject(DestroyRef);
  cadastro = this.route.snapshot.data['cadastro'] === true;
  retorno = retornoSeguro(this.route.snapshot.queryParamMap.get('retorno'));
  nome = '';
  email = '';
  password = '';
  loading = signal(false);
  error = signal('');
  mensagemSenhaBytes = MENSAGEM_SENHA_BYTES;
  senhaLonga() {
    return senhaExcedeBytes(this.password);
  }
  enviar() {
    if (this.loading()) return;
    if (this.senhaLonga()) {
      this.error.set(MENSAGEM_SENHA_BYTES);
      return;
    }
    this.loading.set(true);
    this.error.set('');
    this.api
      .post<Token>(
        '/auth/' + (this.cadastro ? 'register' : 'login'),
        this.cadastro
          ? { nome: this.nome, email: this.email, password: this.password }
          : { email: this.email, password: this.password },
      )
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (t) => {
          this.sessao.salvar(t);
          this.router.navigateByUrl(this.retorno || (t.role === 'ADMIN' ? '/admin' : '/conta'));
        },
        error: (e) => {
          this.error.set(erro(e));
          this.loading.set(false);
        },
      });
  }
}
@Component({
  selector: 'app-conta',
  styleUrls: ['../../shared/ui/forms.scss', './conta.scss'],
  imports: [FormsModule, RouterLink],
  template: `<div class="section-title">
      <div>
        <span class="eyebrow">SEU ESPAÇO</span>
        <h1>Minha conta</h1>
      </div>
      <div class="actions">
        @if (retorno === '/carrinho') {
          <a class="button" routerLink="/carrinho">Voltar ao carrinho</a>
        }
        <a class="button secondary" routerLink="/conta/pedidos">Meus pedidos</a>
      </div>
    </div>
    <p role="status" class="notice">{{ mensagem() }}</p>
    <p role="alert" class="error">{{ error() }}</p>
    <div class="two-columns">
      <section class="panel">
        <h2>Dados pessoais</h2>
        <p class="muted section-description">
          Mantenha seus dados completos para finalizar suas compras.
        </p>
        @if (perfil(); as perfil) {
          <form #p="ngForm" (ngSubmit)="p.valid && salvarPerfil()">
            <label
              >Nome<input
                name="nome"
                [(ngModel)]="perfil.nome"
                required
                minlength="3"
                maxlength="100"
                autocomplete="name" /></label
            ><label
              >Email<input
                type="email"
                [value]="perfil.email"
                readonly
                autocomplete="email" /></label
            ><label
              >CPF<input
                name="cpf"
                [(ngModel)]="perfil.cpf"
                pattern="[0-9]{11}"
                inputmode="numeric"
                maxlength="11"
                placeholder="Apenas números" /></label
            ><label
              >Telefone<input
                name="telefone"
                [(ngModel)]="perfil.telefone"
                pattern="[0-9]{10,15}"
                type="tel"
                autocomplete="tel"
                maxlength="15"
                placeholder="DDD e número" /></label
            ><small class="form-hint"
              >CPF e telefone são necessários antes de finalizar a compra.</small
            ><button [disabled]="p.invalid || busy()">Salvar dados</button>
          </form>
        }
      </section>
      <section class="panel">
        <h2>Endereços de entrega</h2>
        <p class="muted section-description">Escolha um endereço salvo durante a compra.</p>
        @for (e of enderecos(); track e.id) {
          <article class="address">
            <strong>{{ e.logradouro }}, {{ e.numero }}</strong>
            <p>
              {{ e.bairro }} · {{ e.cidade }} / {{ e.estado }}<br />CEP
              {{ e.cep }}
            </p>
            <div class="actions">
              <button
                class="link"
                [disabled]="busy()"
                (click)="editar(e)"
                [attr.aria-label]="'Editar endereço ' + e.logradouro"
              >
                Editar
              </button>
              <button
                class="link"
                [disabled]="busy()"
                (click)="excluir(e.id)"
                [attr.aria-label]="'Excluir endereço ' + e.logradouro"
              >
                Excluir
              </button>
            </div>
          </article>
        } @empty {
          <p>Adicione seu primeiro endereço.</p>
        }
        <h3 id="endereco-formulario" tabindex="-1">
          {{ enderecoId ? 'Editar endereço' : 'Novo endereço' }}
        </h3>
        <form #a="ngForm" (ngSubmit)="a.valid && salvarEndereco()">
          <label
            >CEP<input
              name="cep"
              [(ngModel)]="endereco.cep"
              required
              pattern="[0-9]{8}"
              inputmode="numeric"
              autocomplete="postal-code"
              maxlength="8" /></label
          ><label
            >Logradouro<input name="logradouro" [(ngModel)]="endereco.logradouro" required
          /></label>
          <div class="two-columns">
            <label>Número<input name="numero" [(ngModel)]="endereco.numero" required /></label
            ><label
              >Complemento<input name="complemento" [(ngModel)]="endereco.complemento"
            /></label>
          </div>
          <label>Bairro<input name="bairro" [(ngModel)]="endereco.bairro" required /></label>
          <div class="two-columns">
            <label>Cidade<input name="cidade" [(ngModel)]="endereco.cidade" required /></label
            ><label
              >Estado (UF)<input
                name="estado"
                [(ngModel)]="endereco.estado"
                required
                pattern="[A-Z]{2}"
                autocapitalize="characters"
                maxlength="2"
            /></label>
          </div>
          <button [disabled]="a.invalid || busy()">Salvar endereço</button>
          @if (enderecoId) {
            <button type="button" class="secondary" (click)="limpar()">Cancelar edição</button>
          }
        </form>
      </section>
    </div>`,
})
export class Conta {
  dialog = inject(MatDialog);
  api = inject(Api);
  private destroyRef = inject(DestroyRef);
  retorno = retornoSeguro(inject(ActivatedRoute).snapshot.queryParamMap.get('retorno'));
  perfil = signal<Perfil | null>(null);
  enderecos = signal<Endereco[]>([]);
  enderecoId: number | null = null;
  endereco = this.vazio();
  busy = signal(false);
  error = signal('');
  mensagem = signal('');
  constructor() {
    this.api
      .get<Perfil>('/me')
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (p) => this.perfil.set(p),
        error: (e) => this.error.set(erro(e)),
      });
    this.carregar();
  }
  vazio() {
    return {
      logradouro: '',
      numero: '',
      complemento: '',
      bairro: '',
      cidade: '',
      estado: '',
      cep: '',
    };
  }
  carregar() {
    this.api
      .get<Endereco[]>('/me/enderecos')
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (e) => this.enderecos.set(e),
        error: (e) => this.error.set(erro(e)),
      });
  }
  salvarPerfil() {
    const atual = this.perfil();
    if (!atual || this.busy()) return;
    this.error.set('');
    this.mensagem.set('');
    this.busy.set(true);
    const { nome, cpf, telefone } = atual;
    this.api
      .put<Perfil>('/me', {
        nome,
        cpf: cpf || null,
        telefone: telefone || null,
      })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (p) => {
          this.perfil.set(p);
          this.busy.set(false);
          this.mensagem.set('Dados atualizados.');
          this.error.set('');
        },
        error: (e) => {
          this.error.set(erro(e));
          this.busy.set(false);
        },
      });
  }
  editar(e: Endereco) {
    const { id, ...campos } = e;
    this.enderecoId = id;
    this.endereco = { ...campos };
    document.getElementById('endereco-formulario')?.focus();
  }
  limpar() {
    this.enderecoId = null;
    this.endereco = this.vazio();
  }
  salvarEndereco() {
    if (this.busy()) return;
    this.error.set('');
    this.mensagem.set('');
    this.busy.set(true);
    const req = this.enderecoId
      ? this.api.put('/me/enderecos/' + this.enderecoId, this.endereco)
      : this.api.post('/me/enderecos', this.endereco);
    req.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: () => {
        this.busy.set(false);
        this.limpar();
        this.carregar();
        this.error.set('');
        this.mensagem.set('Endereço salvo.');
      },
      error: (e) => {
        this.error.set(erro(e));
        this.busy.set(false);
      },
    });
  }
  excluir(id: number) {
    if (this.busy()) return;
    this.dialog
      .open(ConfirmDialogComponent, {
        data: {
          title: 'Excluir endereço',
          message: 'Excluir este endereço? Os pedidos anteriores serão preservados.',
          confirmLabel: 'Excluir',
        },
        width: '440px',
        maxWidth: '95vw',
      })
      .afterClosed()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((ok) => {
        if (ok) {
          this.busy.set(true);
          this.api
            .delete('/me/enderecos/' + id)
            .pipe(takeUntilDestroyed(this.destroyRef))
            .subscribe({
              next: () => {
                this.busy.set(false);
                if (this.enderecoId === id) this.limpar();
                this.carregar();
                this.error.set('');
                this.mensagem.set('Endereço excluído.');
              },
              error: (e) => {
                this.error.set(erro(e));
                this.busy.set(false);
              },
            });
        }
      });
  }
}
