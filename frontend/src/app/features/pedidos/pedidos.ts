import { MatDialog } from '@angular/material/dialog';
import { ConfirmDialogComponent } from '../../shared/components/confirm-dialog/confirm-dialog.component';
import { Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { combineLatest, Subscription, timer } from 'rxjs';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Api, erro } from '../../store/api';
import { Pedido, Pagina } from '../../store/models';
@Component({
  selector: 'app-pedidos',
  styleUrls: ['../../shared/ui/forms.scss', './pedidos.scss'],
  imports: [CurrencyPipe, DatePipe, RouterLink, FormsModule],
  template: `<div class="section-title">
      <div>
        <span class="eyebrow">{{ admin ? 'ADMINISTRAÇÃO' : 'SUA JORNADA' }}</span>
        <h1>
          {{
            id
              ? 'Detalhes do pedido'
              : admin
                ? fila
                  ? 'Fila de produção'
                  : 'Pedidos'
                : 'Meus pedidos'
          }}
        </h1>
      </div>
      <button class="secondary" (click)="carregar()" [disabled]="busy()">Atualizar</button>
    </div>
    @if (id) {
      <a class="back-link" [routerLink]="admin ? '/admin/pedidos' : '/conta/pedidos'"
        >← Voltar aos pedidos</a
      >
    }
    <p role="alert" class="error">{{ error() }}</p>
    @if (busy()) {
      <p role="status">Carregando…</p>
    }
    @for (p of pedidos(); track p.id) {
      <article class="panel order" [attr.aria-labelledby]="'pedido-' + p.id">
        <div class="section-title">
          <div>
            <a [routerLink]="[admin ? '/admin/pedidos' : '/conta/pedidos', p.id]"
              ><h2 [id]="'pedido-' + p.id">Pedido {{ p.codigo }}</h2></a
            ><small>{{ p.criadoEm | date: 'dd/MM/yyyy HH:mm' }}</small>
          </div>
          <strong class="price">{{ p.total | currency: 'BRL' }}</strong>
        </div>
        <div class="status-grid" aria-label="Situação do pedido">
          <div>
            <small>Pagamento</small
            ><strong [attr.data-state]="p.pagamento">{{ rotulo(p.pagamento) }}</strong>
          </div>
          <div>
            <small>Produção</small
            ><strong [attr.data-state]="p.producao">{{ rotulo(p.producao) }}</strong>
          </div>
          <div>
            <small>Entrega</small
            ><strong [attr.data-state]="p.entrega">{{ rotulo(p.entrega) }}</strong>
          </div>
        </div>
        @if (p.cancelado) {
          <p class="notice">Pedido cancelado.</p>
        }
        @if (p.cancelamentoSolicitado && p.pagamento !== 'ESTORNADO') {
          <p class="notice">Cancelamento solicitado. Aguardando análise/reembolso.</p>
        }
        @if (id) {
          @if (p.pagamento === 'PENDENTE' && !p.cancelado && !p.cancelamentoSolicitado) {
            @if (reservaVigente(p)) {
              <p class="notice">
                Reserva dos itens até {{ p.expiraEm | date: 'dd/MM/yyyy HH:mm' }}. Conclua o
                pagamento dentro desse prazo.
              </p>
            } @else {
              <p class="notice">
                O prazo de reserva dos itens terminou. Atualize o pedido para acompanhar a situação
                do pagamento.
              </p>
            }
          }
          <h3>Itens do pedido</h3>
          @for (i of p.itens; track i.skuId) {
            <p class="split">
              <span
                >{{ i.quantidade }} × {{ i.descricao }} ·
                {{ i.modalidade === 'ENCOMENDA' ? 'Sob encomenda' : 'Pronta entrega' }}</span
              ><strong>{{ i.subtotal | currency: 'BRL' }}</strong>
            </p>
          }
          <p class="split">
            <span>Correios {{ p.servicoFrete }}</span
            ><strong>{{ p.frete | currency: 'BRL' }}</strong>
          </p>
          <p>
            Entrega estimada: {{ p.entregaEstimada | date: 'dd/MM/yyyy' }} · Preparação:
            {{ p.prazoPreparacao }} dias úteis.
          </p>
          <div class="delivery-details">
            <h3>Endereço de entrega</h3>
            <p>{{ endereco(p.enderecoSnapshot) }}</p>
          </div>
          @if (p.rastreamento) {
            <p>
              Rastreamento: <strong>{{ p.rastreamento }}</strong> · Consulte no site dos Correios.
            </p>
          }
          <div class="actions">
            @if (
              !admin &&
              p.checkoutUrl &&
              p.pagamento === 'PENDENTE' &&
              reservaVigente(p) &&
              !p.cancelado &&
              !p.cancelamentoSolicitado
            ) {
              <a class="button" [href]="p.checkoutUrl">Continuar pagamento</a>
            }
            @if (
              !admin &&
              !p.cancelado &&
              !p.cancelamentoSolicitado &&
              p.entrega === 'AGUARDANDO' &&
              ['PENDENTE', 'APROVADO', 'REVISAO'].includes(p.pagamento)
            ) {
              <button class="secondary" [disabled]="busy()" (click)="cancelar(p)">
                {{ p.pagamento === 'PENDENTE' ? 'Cancelar pedido' : 'Solicitar cancelamento' }}
              </button>
            }
            @if (admin && p.pagamento === 'APROVADO' && !p.cancelado && !p.cancelamentoSolicitado) {
              @if (p.producao === 'AGUARDANDO') {
                <button [disabled]="busy()" (click)="acao(p, 'producao/iniciar')">
                  Iniciar produção
                </button>
              }
              @if (p.producao === 'EM_PRODUCAO') {
                <button [disabled]="busy()" (click)="acao(p, 'producao/concluir')">
                  Concluir produção
                </button>
              }
              @if (
                p.entrega === 'AGUARDANDO' && ['NAO_NECESSARIA', 'CONCLUIDA'].includes(p.producao)
              ) {
                <label
                  >Código de rastreamento<input
                    [(ngModel)]="rastreio"
                    [disabled]="busy()"
                    maxlength="13"
                    autocapitalize="characters"
                    pattern="[A-Z]{2}[0-9]{9}[A-Z]{2}"
                    placeholder="AA123456789BR" /></label
                ><button
                  (click)="acao(p, 'expedicao', { rastreamento: rastreio })"
                  [disabled]="busy() || !rastreio.match('^[A-Z]{2}[0-9]{9}[A-Z]{2}$')"
                >
                  Registrar envio
                </button>
              }
              @if (p.entrega === 'ENVIADO') {
                <button [disabled]="busy()" (click)="acao(p, 'entrega')">Confirmar entrega</button>
              }
            }
            @if (
              admin &&
              ['APROVADO', 'REVISAO', 'REEMBOLSANDO'].includes(p.pagamento) &&
              p.entrega === 'AGUARDANDO'
            ) {
              <button class="secondary" [disabled]="busy()" (click)="reembolsar(p)">
                Reembolsar integralmente
              </button>
            }
          </div>
          <h3>Histórico do pedido</h3>
          <ol class="timeline">
            @for (h of p.historico; track $index) {
              <li>
                {{ rotulo(h.acao) }} <small>{{ h.criadoEm | date: 'dd/MM HH:mm' }}</small>
              </li>
            }
          </ol>
          <small
            >A confirmação do pagamento passa por verificação. Atualize esta página para
            acompanhar.</small
          >
        } @else {
          <a
            class="order-details-link"
            [routerLink]="[admin ? '/admin/pedidos' : '/conta/pedidos', p.id]"
            >Ver detalhes do pedido →</a
          >
        }
      </article>
    } @empty {
      @if (!busy() && !error()) {
        <div class="empty panel">
          <h2>{{ fila ? 'Nenhum pedido na fila de produção.' : 'Nenhum pedido por aqui.' }}</h2>
          <p class="muted">
            {{
              admin
                ? 'Os pedidos aparecerão aqui conforme a etapa do atendimento.'
                : 'Suas compras e atualizações aparecerão aqui.'
            }}
          </p>
          @if (!admin) {
            <a class="button" routerLink="/">Explorar produtos</a>
          }
        </div>
      }
    }
    @if (!id && totalPages() > 1) {
      <nav class="pagination" aria-label="Páginas de pedidos">
        <button class="secondary" [disabled]="busy() || page === 0" (click)="pagina(-1)">
          Anterior</button
        ><span aria-live="polite">Página {{ page + 1 }} de {{ totalPages() }}</span
        ><button
          class="secondary"
          [disabled]="busy() || page + 1 >= totalPages()"
          (click)="pagina(1)"
        >
          Próxima
        </button>
      </nav>
    }`,
})
export class Pedidos {
  dialog = inject(MatDialog);
  api = inject(Api);
  route = inject(ActivatedRoute);
  private destroyRef = inject(DestroyRef);
  private consulta?: Subscription;
  admin = false;
  fila = false;
  id: string | null = null;
  pedidos = signal<Pedido[]>([]);
  busy = signal(false);
  error = signal('');
  rastreio = '';
  page = 0;
  totalPages = signal(0);
  agora = signal(Date.now());
  constructor() {
    timer(0, 1000)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => this.agora.set(Date.now()));
    combineLatest([this.route.data, this.route.paramMap])
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(([data, params]) => {
        this.admin = data['admin'] === true;
        this.fila = data['fila'] === true;
        this.id = params.get('id');
        this.page = 0;
        this.rastreio = '';
        this.pedidos.set([]);
        this.carregar();
      });
  }
  reservaVigente(p: Pedido) {
    return p.reservaAtiva && Date.parse(p.expiraEm) > this.agora();
  }
  base() {
    return this.admin ? '/admin/pedidos' : '/me/pedidos';
  }
  carregar() {
    this.consulta?.unsubscribe();
    this.busy.set(true);
    this.error.set('');
    if (this.id)
      this.consulta = this.api
        .get<Pedido>(this.base() + '/' + this.id)
        .pipe(takeUntilDestroyed(this.destroyRef))
        .subscribe({
          next: (p) => {
            this.pedidos.set([p]);
            this.busy.set(false);
          },
          error: (e) => {
            this.error.set(erro(e));
            this.busy.set(false);
          },
        });
    else
      this.consulta = this.api
        .get<Pagina<Pedido>>((this.fila ? '/admin/producao' : this.base()) + '?page=' + this.page)
        .pipe(takeUntilDestroyed(this.destroyRef))
        .subscribe({
          next: (p) => {
            this.pedidos.set(p.content);
            this.totalPages.set(p.totalPages);
            this.busy.set(false);
          },
          error: (e) => {
            this.error.set(erro(e));
            this.busy.set(false);
          },
        });
  }
  pagina(d: number) {
    if (this.busy() || this.page + d < 0 || this.page + d >= this.totalPages()) return;
    this.page += d;
    this.carregar();
  }
  rotulo(s: string) {
    const nomes: Record<string, string> = {
      PENDENTE: 'Aguardando pagamento',
      APROVADO: 'Aprovado',
      RECUSADO: 'Recusado',
      EXPIRADO: 'Expirado',
      CANCELADO: 'Cancelado',
      AGUARDANDO: 'Aguardando',
      ENVIADO: 'Enviado',
      ENTREGUE: 'Entregue',
      NAO_NECESSARIA: 'Não necessária',
      EM_PRODUCAO: 'Em produção',
      CONCLUIDA: 'Concluída',
      REVISAO: 'Em revisão',
      REEMBOLSANDO: 'Reembolso em andamento',
      ESTORNADO: 'Reembolsado',
      AGUARDANDO_PAGAMENTO: 'Aguardando pagamento',
    };
    return nomes[s] || s.toLowerCase().replaceAll('_', ' ');
  }
  endereco(s: string) {
    try {
      const e = JSON.parse(s);
      return `${e.logradouro}, ${e.numero} ${e.complemento || ''} · ${e.bairro} · ${e.cidade}/${e.estado} · CEP ${e.cep}`;
    } catch {
      return 'Endereço registrado no pedido';
    }
  }
  acao(p: Pedido, a: string, d: unknown = {}) {
    if (this.busy()) return;
    this.error.set('');
    this.busy.set(true);
    this.api
      .post<Pedido>(this.base() + '/' + p.id + '/' + a, d)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => this.carregar(),
        error: (e) => {
          this.error.set(erro(e));
          this.busy.set(false);
        },
      });
  }
  cancelar(p: Pedido) {
    this.dialog
      .open(ConfirmDialogComponent, {
        data: {
          title: p.pagamento === 'PENDENTE' ? 'Cancelar pedido' : 'Solicitar cancelamento',
          message:
            p.pagamento === 'PENDENTE'
              ? 'Deseja cancelar este pedido? A reserva dos itens será liberada.'
              : 'Deseja solicitar o cancelamento? O pedido aguardará a análise e a confirmação do reembolso.',
          confirmLabel: p.pagamento === 'PENDENTE' ? 'Cancelar pedido' : 'Solicitar cancelamento',
        },
        width: '440px',
        maxWidth: '95vw',
      })
      .afterClosed()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((ok) => {
        if (ok) this.acao(p, 'cancelamento');
      });
  }
  reembolsar(p: Pedido) {
    this.dialog
      .open(ConfirmDialogComponent, {
        data: {
          title: 'Reembolso integral',
          message: 'Solicitar reembolso integral ao Mercado Pago? Esta ação cancela o atendimento.',
          confirmLabel: 'Solicitar reembolso',
        },
        width: '440px',
        maxWidth: '95vw',
      })
      .afterClosed()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((ok) => {
        if (ok) this.acao(p, 'reembolso');
      });
  }
}
