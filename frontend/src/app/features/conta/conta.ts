import { MatDialog } from '@angular/material/dialog';
import { ConfirmDialogComponent } from '../../shared/components/confirm-dialog/confirm-dialog.component';
import { Component, computed, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink, ActivatedRoute } from '@angular/router';
import { timer } from 'rxjs';
import { Api, Sessao, erro } from '../../store/api';
import { FormEndereco, FormPerfil } from './dados-compra';
import { proximaEtapaPedido } from '../pedidos/etapa-pedido';
import { Token, Perfil, Endereco, Pagina, Pedido } from '../../store/models';
import { MENSAGEM_SENHA_BYTES, senhaExcedeBytes } from '../../shared/ui/senha';

export function retornoSeguro(caminho: string | null): string | null {
  if (!caminho) return null;
  if (caminho === '/carrinho' || caminho === '/conta') return caminho;
  const pedidos = /^\/conta\/pedidos(?:\/\d+)?(?:\?page=(\d+))?$/.exec(caminho);
  if (!pedidos || (pedidos[1] && !Number.isSafeInteger(Number(pedidos[1])))) return null;
  return caminho;
}

@Component({
  selector: 'app-auth',
  styleUrls: ['../../shared/ui/forms.scss', './conta.scss'],
  imports: [FormsModule, RouterLink],
  template: `<section class="auth panel">
    <h1>{{ cadastro ? 'Crie sua conta' : 'Entrar na sua conta' }}</h1>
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
  imports: [FormEndereco, FormPerfil, RouterLink, CurrencyPipe, DatePipe],
  template: `@if (sessaoAtual()) {
      <div class="section-title">
        <div>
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
      <section class="panel latest-order" aria-labelledby="ultimo-pedido">
        <h2 id="ultimo-pedido">Último pedido</h2>
        @if (carregandoPedido()) {
          <p role="status">Buscando seu último pedido…</p>
        } @else if (falhaPedido()) {
          <p role="alert" class="error">{{ falhaPedido() }}</p>
          <button class="secondary" type="button" (click)="carregarPedido()">
            Tentar carregar pedido novamente
          </button>
        } @else if (pedido(); as p) {
          <p>
            <strong>{{ p.codigo }}</strong> · {{ p.criadoEm | date: 'dd/MM/yyyy' }} ·
            {{ p.total | currency: 'BRL' }}
          </p>
          <p>{{ proximaEtapa(p, agora()) }}</p>
          <a class="button" [routerLink]="['/conta/pedidos', p.id]">Acompanhar pedido</a>
        } @else {
          <p>Você ainda não fez pedidos.</p>
          <a class="link" routerLink="/">Explorar produtos</a>
        }
      </section>
      <div class="two-columns">
        <section class="panel">
          <h2>Dados pessoais</h2>
          <p class="muted section-description">
            Mantenha seus dados completos para finalizar suas compras.
          </p>
          @if (falhaPerfil()) {
            <p role="alert" class="error">{{ falhaPerfil() }}</p>
            <button type="button" class="secondary" (click)="carregarPerfil()">
              Tentar carregar dados novamente
            </button>
          } @else if (perfil(); as perfil) {
            <app-form-perfil
              [perfil]="perfil"
              [bloqueado]="busy()"
              (ocupado)="gravarDados($event)"
              (salvo)="perfilSalvo($event)"
            />
          } @else {
            <p role="status">Buscando seus dados…</p>
          }
        </section>
        <section class="panel">
          <h2>Endereços de entrega</h2>
          <p class="muted section-description">Escolha um endereço salvo durante a compra.</p>
          @if (carregandoEnderecos()) {
            <p role="status">Buscando seus endereços…</p>
          } @else if (falhaEnderecos()) {
            <p class="error" role="alert">{{ falhaEnderecos() }}</p>
            <button type="button" class="secondary" (click)="carregar()">
              Tentar carregar endereços novamente
            </button>
          } @else {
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
              {{ editando() ? 'Editar endereço' : 'Novo endereço' }}
            </h3>
            <app-form-endereco
              [endereco]="editando()"
              [podeCancelar]="!!editando()"
              [bloqueado]="busy()"
              (ocupado)="gravarDados($event)"
              (salvo)="enderecoSalvo($event)"
              (cancelado)="editando.set(null)"
            />
          }
        </section>
      </div>
    } @else {
      <section class="panel">
        <h1>Minha conta</h1>
        <p>Entre com sua conta de comprador para consultar seus dados e pedidos.</p>
        <a class="button" routerLink="/entrar" [queryParams]="{ retorno: '/conta' }">Entrar</a>
      </section>
    }`,
})
export class Conta {
  dialog = inject(MatDialog);
  api = inject(Api);
  private destroyRef = inject(DestroyRef);
  private sessao = inject(Sessao);
  private comprador = this.sessao.token()?.clienteId;
  readonly sessaoAtual = computed(
    () => !!this.comprador && this.sessao.token()?.clienteId === this.comprador,
  );
  readonly agora = signal(Date.now());
  retorno = retornoSeguro(inject(ActivatedRoute).snapshot.queryParamMap.get('retorno'));
  perfil = signal<Perfil | null>(null);
  enderecos = signal<Endereco[]>([]);
  carregandoEnderecos = signal(false);
  falhaEnderecos = signal('');
  editando = signal<Endereco | null>(null);
  busy = signal(false);
  error = signal('');
  mensagem = signal('');
  readonly proximaEtapa = proximaEtapaPedido;
  pedido = signal<Pedido | null>(null);
  falhaPedido = signal('');
  falhaPerfil = signal('');
  carregandoPedido = signal(false);
  constructor() {
    if (!this.sessaoAtual()) return;
    timer(1000, 1000)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => {
        if (this.sessao.token()) this.sessao.valido();
        this.agora.set(Date.now());
      });
    this.carregarPerfil();
    this.carregar();
    this.carregarPedido();
  }
  carregarPedido() {
    if (this.carregandoPedido()) return;
    this.carregandoPedido.set(true);
    this.falhaPedido.set('');
    this.api
      .get<Pagina<Pedido>>('/me/pedidos?size=1')
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (pagina) => {
          this.pedido.set(pagina.content[0] ?? null);
          this.carregandoPedido.set(false);
        },
        error: (e) => {
          this.falhaPedido.set(erro(e));
          this.carregandoPedido.set(false);
        },
      });
  }
  carregarPerfil() {
    this.falhaPerfil.set('');
    this.api
      .get<Perfil>('/me')
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (p) => this.perfil.set(p),
        error: (e) => this.falhaPerfil.set(erro(e)),
      });
  }
  carregar() {
    if (this.carregandoEnderecos()) return;
    this.carregandoEnderecos.set(true);
    this.falhaEnderecos.set('');
    this.api
      .get<Endereco[]>('/me/enderecos')
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (enderecos) => {
          this.enderecos.set(enderecos);
          this.carregandoEnderecos.set(false);
        },
        error: (e) => {
          this.falhaEnderecos.set(erro(e));
          this.carregandoEnderecos.set(false);
        },
      });
  }
  gravarDados(ocupado: boolean) {
    this.busy.set(ocupado);
    if (ocupado) {
      this.error.set('');
      this.mensagem.set('');
    }
  }
  perfilSalvo(perfil: Perfil) {
    this.perfil.set(perfil);
    this.mensagem.set('Dados atualizados.');
    this.error.set('');
  }
  editar(e: Endereco) {
    this.editando.set(e);
    document.getElementById('endereco-formulario')?.focus();
  }
  enderecoSalvo(endereco: Endereco) {
    this.enderecos.update((lista) =>
      this.editando()
        ? lista.map((e) => (e.id === endereco.id ? endereco : e))
        : [...lista, endereco],
    );
    this.editando.set(null);
    this.mensagem.set('Endereço salvo.');
    this.error.set('');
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
                if (this.editando()?.id === id) this.editando.set(null);
                this.enderecos.update((lista) => lista.filter((e) => e.id !== id));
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
