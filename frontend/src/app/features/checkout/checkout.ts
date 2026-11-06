import { Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { RouterLink, Router } from '@angular/router';
import { timer } from 'rxjs';
import { Api, API, Carrinho, Sessao, erro } from '../../store/api';
import { Endereco, Cotacao, Pedido } from '../../store/models';
import { CheckoutTentativas, ComandoCheckout } from '../../store/checkout-tentativa';

@Component({
  selector: 'app-carrinho',
  styleUrls: ['../../shared/ui/forms.scss', './checkout.scss'],
  imports: [FormsModule, CurrencyPipe, DatePipe, RouterLink],
  template: `<div class="section-title">
      <div>
        <span class="eyebrow">DA SUA ESCOLHA AO SEU ESPAÇO</span>
        <h1>Seu carrinho</h1>
      </div>
      <a routerLink="/" class="continue-shopping">Continuar comprando</a>
    </div>
    @if (tentativaAnterior()) {
      <section class="panel" aria-labelledby="recuperacao-titulo" [attr.aria-busy]="busy()">
        <h2 id="recuperacao-titulo">Retome sua tentativa de compra</h2>
        <p>
          Uma tentativa foi enviada por esta conta e ainda precisa ser recuperada. Vamos consultar a
          mesma compra antes de iniciar outra, mesmo que a cotação tenha expirado.
        </p>
        <p class="muted">
          Alterações posteriores no carrinho não modificam a tentativa já enviada.
        </p>
        <button [disabled]="busy()" (click)="finalizar()">
          {{ busy() ? 'Recuperando…' : 'Recuperar tentativa de pagamento' }}
        </button>
        <a routerLink="/conta/pedidos">Consultar meus pedidos</a>
        <p class="error" role="alert">{{ error() }}</p>
      </section>
    } @else if (legadoSemVinculo()) {
      <section class="panel" aria-labelledby="legado-titulo">
        <h2 id="legado-titulo">Confira sua tentativa anterior</h2>
        <p>
          Há um registro de compra de uma versão anterior da loja sem identificação da conta. Não
          foi possível confirmar a qual conta ele pertence. Entre na conta usada na compra e
          consulte Meus pedidos antes de iniciar outra tentativa.
        </p>
        <a class="button" routerLink="/conta/pedidos">Consultar meus pedidos</a>
        <p class="error" role="alert">{{ error() }}</p>
      </section>
    } @else if (cart.linhas().length) {
      <div class="checkout-grid" [attr.aria-busy]="busy()">
        <div class="checkout-steps">
          <section class="panel" aria-labelledby="itens-titulo">
            <h2 id="itens-titulo"><span class="step-number">1</span> Seus itens</h2>
            @for (l of cart.linhas(); track l.skuId) {
              <article class="cart-line">
                <div class="cart-line-description">
                  <a [routerLink]="['/produto', l.slug]"
                    ><h3>{{ l.nome }}</h3></a
                  >
                  <p class="muted">{{ l.opcao }}</p>
                  <span class="badge">{{
                    l.modalidade === 'ENCOMENDA' ? 'Sob encomenda' : 'Pronta entrega'
                  }}</span>
                </div>
                <label class="quantity"
                  >Quantidade
                  <input
                    type="number"
                    min="1"
                    [max]="l.limite"
                    [ngModel]="l.quantidade"
                    [disabled]="busy()"
                    [attr.aria-label]="'Quantidade de ' + l.nome"
                    (ngModelChange)="alterar(l.skuId, $event)"
                  />
                </label>
                <div class="cart-line-price">
                  <strong>{{ l.preco * l.quantidade | currency: 'BRL' }}</strong>
                  <button
                    class="link"
                    [disabled]="busy()"
                    [attr.aria-label]="'Remover ' + l.nome"
                    (click)="remover(l.skuId)"
                  >
                    Remover
                  </button>
                </div>
              </article>
            }
            <p class="muted cart-note">
              Valores e disponibilidade serão confirmados ao calcular a entrega. Pedidos com pronta
              entrega e encomenda seguem em uma única remessa após a produção.
            </p>
          </section>
          <section class="panel" aria-labelledby="endereco-titulo">
            <h2 id="endereco-titulo"><span class="step-number">2</span> Endereço de entrega</h2>
            @if (session.token()) {
              @if (carregandoEnderecos()) {
                <p role="status" class="muted">Buscando seus endereços…</p>
              } @else if (enderecos().length) {
                <label
                  >Enviar para
                  <select
                    [(ngModel)]="enderecoId"
                    [disabled]="busy()"
                    (ngModelChange)="invalidar()"
                  >
                    <option [ngValue]="null">Selecione um endereço</option>
                    @for (e of enderecos(); track e.id) {
                      <option [ngValue]="e.id">
                        {{ e.logradouro }}, {{ e.numero }} — {{ e.cidade }}/{{ e.estado }} —
                        {{ e.cep }}
                      </option>
                    }
                  </select>
                </label>
              } @else {
                <p class="muted">Adicione um endereço na sua conta para calcular a entrega.</p>
              }
              <a routerLink="/conta" [queryParams]="{ retorno: '/carrinho' }"
                >Editar dados e endereços</a
              >
              <p class="muted cart-note">
                CPF e telefone precisam estar preenchidos na sua conta antes de concluir.
              </p>
            } @else {
              <p>Entre na sua conta para escolher o endereço e continuar a compra.</p>
              <a class="button" routerLink="/entrar" [queryParams]="{ retorno: '/carrinho' }"
                >Entrar para continuar</a
              >
            }
          </section>
          <section class="panel" aria-labelledby="entrega-titulo">
            <div class="section-title step-title">
              <h2 id="entrega-titulo"><span class="step-number">3</span> Entrega</h2>
              <button
                class="secondary"
                [disabled]="!enderecoId || busy() || !freteDisponivel()"
                (click)="cotar()"
              >
                {{ cotacoes().length ? 'Recalcular frete' : 'Calcular frete' }}
              </button>
            </div>
            @if (!cotacoes().length) {
              <p class="muted">
                Escolha um endereço e calcule as opções de frete para ver o valor e a previsão de
                entrega.
              </p>
            }
            <fieldset class="shipping-options">
              <legend class="sr-only">Opções de entrega</legend>
              @for (c of cotacoes(); track c.referencia) {
                <label
                  class="shipping-option"
                  [class.shipping-option-selected]="selecionada === c.referencia"
                >
                  <input
                    type="radio"
                    name="frete"
                    [value]="c.referencia"
                    [(ngModel)]="selecionada"
                    [disabled]="busy()"
                  />
                  <span
                    ><strong>Correios {{ c.servico }}</strong>
                    <small
                      >{{ c.prazoPreparacao }} dias úteis de preparação + {{ c.prazoDias }} dias de
                      transporte.</small
                    >
                    <small>Estimativa: {{ c.entregaEstimada | date: 'dd/MM/yyyy' }}</small>
                  </span>
                  <strong>{{ c.valor | currency: 'BRL' }}</strong>
                </label>
              }
            </fieldset>
            @if (expirada()) {
              <p class="notice" role="status">
                Esta cotação expirou. Recalcule o frete para atualizar o valor e continuar.
              </p>
            } @else if (cotacao(); as c) {
              <p class="muted cart-note">Cotação válida até {{ c.expiraEm | date: 'HH:mm' }}.</p>
            }
          </section>
          <section class="panel" aria-labelledby="pagamento-titulo">
            <h2 id="pagamento-titulo"><span class="step-number">4</span> Pagamento</h2>
            <p>Você continuará no Mercado Pago para pagar com Pix ou cartão.</p>
            <p class="muted cart-note">
              A produção das encomendas começa após a confirmação do pagamento integral. Acompanhe a
              confirmação em Meus pedidos.
            </p>
          </section>
        </div>
        <aside class="panel order-summary" aria-labelledby="resumo-titulo">
          <span class="eyebrow">SUA COMPRA</span>
          <h2 id="resumo-titulo">Resumo do pedido</h2>
          <dl class="summary-values">
            <div>
              <dt>Produtos ({{ cart.quantidade() }})</dt>
              <dd>{{ cotacao()?.subtotal ?? cart.total() | currency: 'BRL' }}</dd>
            </div>
            <div>
              <dt>Entrega</dt>
              <dd>{{ cotacao() ? (cotacao()!.valor | currency: 'BRL') : 'A calcular' }}</dd>
            </div>
            <div class="summary-total">
              <dt>{{ cotacao() ? 'Total' : 'Subtotal estimado' }}</dt>
              <dd>{{ cotacao()?.total ?? cart.total() | currency: 'BRL' }}</dd>
            </div>
          </dl>
          @if (session.token()) {
            <button class="checkout-button" [disabled]="!podeFinalizar()" (click)="finalizar()">
              {{ busy() ? 'Aguarde…' : 'Continuar no Mercado Pago' }}
            </button>
          } @else {
            <a
              class="button checkout-button"
              routerLink="/entrar"
              [queryParams]="{ retorno: '/carrinho' }"
              >Entrar para continuar</a
            >
          }
          <p class="muted summary-note">Revise seus itens e a entrega antes de continuar.</p>
          @if (!freteDisponivel() || !pagamentoDisponivel()) {
            <p class="notice">
              {{
                carregandoIntegracoes()
                  ? 'Verificando disponibilidade da entrega e do pagamento…'
                  : 'A finalização da compra está temporariamente indisponível. Tente novamente mais tarde.'
              }}
            </p>
          }
          <p class="error" role="alert">{{ error() }}</p>
          <a class="summary-help" routerLink="/ajuda">Dúvidas sobre sua compra?</a>
        </aside>
      </div>
    } @else {
      <section class="empty panel">
        <span class="eyebrow">VAMOS ENCONTRAR SUA PRÓXIMA PEÇA</span>
        <h2>Seu carrinho está vazio.</h2>
        <p class="muted">Explore as famílias e escolha algo para o seu espaço.</p>
        <a class="button" routerLink="/">Explorar produtos</a>
      </section>
    }`,
})
export class Checkout {
  api = inject(Api);
  cart = inject(Carrinho);
  session = inject(Sessao);
  router = inject(Router);
  private destroyRef = inject(DestroyRef);
  private versaoCotacao = 0;
  private tentativas = inject(CheckoutTentativas);
  tentativaAnterior = this.tentativas.atual;
  legadoSemVinculo = this.tentativas.legadoSemVinculo;
  agora = signal(Date.now());
  enderecos = signal<Endereco[]>([]);
  cotacoes = signal<Cotacao[]>([]);
  enderecoId: number | null = null;
  selecionada = '';
  busy = signal(false);
  error = signal('');
  carregandoEnderecos = signal(false);
  carregandoIntegracoes = signal(true);
  pagamentoDisponivel = signal(false);
  freteDisponivel = signal(false);

  constructor() {
    timer(0, 1000)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => this.agora.set(Date.now()));
    const clienteId = this.session.token()?.clienteId;
    if (clienteId) {
      this.carregandoEnderecos.set(true);
      this.api
        .get<Endereco[]>('/me/enderecos')
        .pipe(takeUntilDestroyed(this.destroyRef))
        .subscribe({
          next: (e) => {
            if (this.session.token()?.clienteId !== clienteId) return;
            this.tentativas.vincularLegado(clienteId, e);
            this.enderecos.set(e);
            this.carregandoEnderecos.set(false);
          },
          error: (e) => {
            this.error.set(erro(e));
            this.carregandoEnderecos.set(false);
          },
        });
    }
    this.api
      .get<{ pagamentoConfigurado: boolean; freteConfigurado: boolean }>('/integracoes/status')
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (s) => {
          this.pagamentoDisponivel.set(s.pagamentoConfigurado);
          this.freteDisponivel.set(s.freteConfigurado);
          this.carregandoIntegracoes.set(false);
        },
        error: (e) => {
          this.error.set(erro(e));
          this.carregandoIntegracoes.set(false);
        },
      });
  }
  invalidar() {
    this.versaoCotacao++;
    this.cotacoes.set([]);
    this.selecionada = '';
  }
  alterar(id: number, q: number) {
    if (this.busy() || this.tentativaAnterior()) return;
    this.cart.alterar(id, q);
    this.invalidar();
  }
  remover(id: number) {
    if (this.busy() || this.tentativaAnterior()) return;
    this.cart.remover(id);
    this.invalidar();
  }
  cotacao() {
    return this.cotacoes().find((c) => c.referencia === this.selecionada);
  }
  expirada() {
    const c = this.cotacao();
    return !!c && !(Date.parse(c.expiraEm) > this.agora());
  }
  private corpo(): ComandoCheckout {
    return { cotacaoId: this.selecionada, enderecoId: this.enderecoId!, itens: this.cart.itens() };
  }
  podeFinalizar() {
    if (!this.session.token()?.clienteId || this.busy() || this.legadoSemVinculo()) return false;
    if (this.tentativaAnterior()) return true;
    return (
      !!this.enderecoId &&
      !!this.cotacao() &&
      !this.expirada() &&
      this.pagamentoDisponivel() &&
      this.freteDisponivel()
    );
  }
  cotar() {
    if (
      this.busy() ||
      this.tentativaAnterior() ||
      this.legadoSemVinculo() ||
      !this.enderecoId ||
      !this.freteDisponivel()
    )
      return;
    this.invalidar();
    const versao = this.versaoCotacao;
    this.busy.set(true);
    this.error.set('');
    this.api
      .post<Cotacao[]>('/fretes/cotacoes', {
        enderecoId: this.enderecoId,
        itens: this.cart.itens(),
      })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (c) => {
          if (versao === this.versaoCotacao) {
            this.cotacoes.set(c);
            this.selecionada = c[0]?.referencia || '';
            this.agora.set(Date.now());
            if (!c.length)
              this.error.set(
                'Não encontramos uma opção de entrega para este endereço. Confira o CEP e tente novamente.',
              );
          }
          this.busy.set(false);
        },
        error: (e) => {
          this.error.set(erro(e));
          this.busy.set(false);
        },
      });
  }
  finalizar() {
    this.agora.set(Date.now());
    if (!this.podeFinalizar()) {
      if (this.expirada())
        this.error.set('A cotação expirou. Recalcule o frete antes de continuar.');
      return;
    }
    this.busy.set(true);
    this.error.set('');
    const tentativa = this.tentativaAnterior() || {
      clienteId: this.session.token()!.clienteId!,
      corpo: this.corpo(),
      chave: crypto.randomUUID(),
    };
    try {
      this.tentativas.salvar(tentativa);
    } catch {
      this.busy.set(false);
      this.error.set(
        'Não foi possível guardar a tentativa neste navegador. Libere o armazenamento da sessão e tente novamente.',
      );
      return;
    }
    const { corpo: body, chave } = tentativa;
    this.api.http
      .post<Pedido>(API + '/checkouts', body, { headers: { 'Idempotency-Key': chave } })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (p) => {
          this.tentativas.resolver(tentativa);
          this.busy.set(false);
          // Uma resposta antiga nunca pode navegar ou limpar o carrinho de outra conta.
          if (this.session.token()?.clienteId !== tentativa.clienteId) return;
          if (JSON.stringify(this.cart.itens()) === JSON.stringify(body.itens)) this.cart.limpar();
          if (
            p.checkoutUrl &&
            p.pagamento === 'PENDENTE' &&
            p.reservaAtiva &&
            !p.cancelado &&
            !p.cancelamentoSolicitado
          )
            location.assign(p.checkoutUrl);
          else this.router.navigate(['/conta/pedidos', p.id]);
        },
        error: (e) => {
          if (
            e instanceof HttpErrorResponse &&
            [
              'COTACAO_INVALIDA',
              'CARRINHO_ALTERADO',
              'ENDERECO_ALTERADO',
              'FRETE_ALTERADO',
              'PERFIL_INCOMPLETO',
              'SALDO_INSUFICIENTE',
              'ITEM_INDISPONIVEL',
            ].includes(e.error?.code)
          ) {
            // Estes códigos confirmam que a API recusou a criação antes de reservar o pedido.
            this.tentativas.resolver(tentativa);
            this.invalidar();
          }
          this.busy.set(false);
          if (this.session.token()?.clienteId === tentativa.clienteId) this.error.set(erro(e));
        },
      });
  }
}
