import { Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Subscription } from 'rxjs';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { CurrencyPipe } from '@angular/common';
import { MatDialog } from '@angular/material/dialog';
import { Api, erro } from '../../store/api';
import { CatalogoState } from '../../store/catalogo-state';
import { Pagina, Produto, Familia, Sku } from '../../store/models';
import { ProdutoFormDialogComponent } from '../catalogo/produtos/produto-form-dialog.component';
@Component({
  selector: 'app-admin',
  styleUrls: ['../../shared/ui/forms.scss', './admin.scss'],
  imports: [FormsModule, CurrencyPipe],
  template: `<div class="section-title">
      <div>
        <span class="eyebrow">ADMINISTRAÇÃO</span>
        <h1>Catálogo & estoque</h1>
      </div>
      <div class="actions">
        <button (click)="editar(null)">Novo produto</button>
      </div>
    </div>
    <p class="error" role="alert">{{ error() }}</p>
    <p class="notice" role="status">{{ mensagem() }}</p>
    <form class="filters" (ngSubmit)="filtrar()">
      <label
        >Buscar no catálogo<input
          type="search"
          name="busca"
          [(ngModel)]="busca"
          placeholder="Nome do produto"
      /></label>
      <label
        >Família
        <select name="familia" [(ngModel)]="familiaFiltro">
          <option [ngValue]="null">Todas as famílias</option>
          @for (f of familias(); track f.id) {
            <option [ngValue]="f.id">{{ f.descricao }}</option>
          }
        </select>
      </label>
      <button [disabled]="loading()">Buscar</button>
    </form>
    @if (loading()) {
      <p role="status">Carregando…</p>
    }
    @for (p of produtos(); track p.id) {
      <article class="panel">
        <div class="section-title">
          <div>
            <h2>{{ p.nome }}</h2>
            <small>{{ p.codigo }} · {{ p.familia }}</small>
            <span class="badge" [class.inactive]="!p.ativo">{{
              p.ativo ? 'Ativo' : 'Inativo'
            }}</span>
          </div>
          <button class="secondary" [disabled]="loading()" (click)="editar(p)">
            Editar produto
          </button>
        </div>
        <details class="variacoes">
          <summary>Variações ({{ p.skus.length }})</summary>
          <div
            class="table-scroll"
            tabindex="0"
            role="region"
            [attr.aria-label]="'Estoque e opções de ' + p.nome"
          >
            <table>
              <caption class="sr-only">
                Opções de compra, disponibilidade e produção de
                {{
                  p.nome
                }}
              </caption>
              <thead>
                <tr>
                  <th scope="col">Opção</th>
                  <th scope="col">Modalidade</th>
                  <th scope="col">Preço</th>
                  <th scope="col">Saldo físico</th>
                  <th scope="col">Reservado</th>
                  <th scope="col">Pendentes / limite</th>
                  <th scope="col">Prazo</th>
                </tr>
              </thead>
              <tbody>
                @for (s of p.skus; track s.id) {
                  <tr>
                    <th scope="row">
                      {{ s.codigo }}<br /><small
                        >{{ s.cor }} · {{ s.material }} · {{ s.tamanho }}</small
                      >
                    </th>
                    <td>{{ s.modalidade === 'ENCOMENDA' ? 'Sob encomenda' : 'Pronta entrega' }}</td>
                    <td>{{ s.preco | currency: 'BRL' }}</td>
                    <td>
                      @if (s.modalidade === 'PRONTA_ENTREGA') {
                        <input
                          [attr.aria-label]="'Saldo físico de ' + s.codigo"
                          type="number"
                          min="0"
                          step="1"
                          [ngModel]="saldos.has(s.id) ? saldos.get(s.id) : s.estoque"
                          (ngModelChange)="saldos.set(s.id, $event)"
                          [disabled]="salvandoSku() !== null || conflitos.has(s.id)"
                        />
                        <button
                          class="link"
                          [disabled]="
                            salvandoSku() !== null ||
                            conflitos.has(s.id) ||
                            !saldoValido(saldos.get(s.id))
                          "
                          [attr.aria-label]="'Salvar saldo de ' + s.codigo"
                          (click)="estoque(s)"
                        >
                          Salvar saldo
                        </button>
                        @if (conflitos.has(s.id)) {
                          <button type="button" class="secondary" (click)="carregar()">
                            Recarregar catálogo
                          </button>
                        }
                      } @else {
                        <span aria-label="Não se aplica">—</span>
                      }
                    </td>
                    <td>{{ s.reservado }}</td>
                    <td>
                      {{
                        s.modalidade === 'ENCOMENDA' ? s.pendentes + ' / ' + s.limitePendentes : '—'
                      }}
                    </td>
                    <td>
                      {{
                        s.modalidade === 'ENCOMENDA'
                          ? s.prazoProducao + ' dias úteis'
                          : 'Disponível'
                      }}
                    </td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
        </details>
      </article>
    } @empty {
      @if (!loading() && !error()) {
        <section class="panel empty">
          <h2>
            {{
              buscaAplicada || familiaAplicada
                ? 'Nenhum produto encontrado.'
                : 'Seu catálogo começa aqui.'
            }}
          </h2>
          <p class="muted">
            {{
              buscaAplicada || familiaAplicada
                ? 'Experimente outro nome ou família.'
                : 'Cadastre uma família e adicione o primeiro produto.'
            }}
          </p>
        </section>
      }
    }
    @if (pages() > 1) {
      <nav class="pagination" aria-label="Páginas do catálogo administrativo">
        <button class="secondary" [disabled]="loading() || page === 0" (click)="irPagina(page - 1)">
          Anterior</button
        ><span aria-live="polite">Página {{ page + 1 }} de {{ pages() }}</span
        ><button
          class="secondary"
          [disabled]="loading() || page + 1 >= pages()"
          (click)="irPagina(page + 1)"
        >
          Próxima
        </button>
      </nav>
    }
    <section class="panel families-panel">
      <h2>Famílias de produtos</h2>
      <p class="muted">As famílias ativas aparecem na navegação da loja.</p>
      <div class="chips">
        @for (f of familias(); track f.id) {
          <button class="secondary" (click)="editarFamilia(f)">
            {{ f.descricao }} · {{ f.ativo ? 'Ativa' : 'Inativa' }}
          </button>
        }
      </div>
      <h3>{{ familiaId ? 'Editar família' : 'Nova família' }}</h3>
      <form #f="ngForm" (ngSubmit)="f.valid && salvarFamilia()" class="filters">
        <label>Código<input name="codigo" [(ngModel)]="familia.codigo" required /></label
        ><label>Descrição<input name="descricao" [(ngModel)]="familia.descricao" required /></label
        ><label class="check"
          ><input type="checkbox" name="ativo" [(ngModel)]="familia.ativo" />Ativa</label
        ><button [disabled]="f.invalid || salvandoFamilia()">
          {{ familiaId ? 'Salvar família' : 'Criar família' }}
        </button>
        @if (familiaId) {
          <button
            type="button"
            class="secondary"
            (click)="limparFamilia()"
            [disabled]="salvandoFamilia()"
          >
            Cancelar
          </button>
        }
      </form>
    </section>`,
})
export class Admin {
  api = inject(Api);
  dialog = inject(MatDialog);
  catalogo = inject(CatalogoState);
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private destroyRef = inject(DestroyRef);
  private consulta?: Subscription;
  salvandoSku = signal<number | null>(null);
  salvandoFamilia = signal(false);
  mensagem = signal('');
  produtos = signal<Produto[]>([]);
  familias = signal<Familia[]>([]);
  error = signal('');
  loading = signal(false);
  pages = signal(0);
  page = 0;
  busca = '';
  buscaAplicada = '';
  familiaFiltro: number | null = null;
  familiaAplicada: number | null = null;
  saldos = new Map<number, number | null>();
  conflitos = new Set<number>();
  familiaId: number | null = null;
  familia = { codigo: '', descricao: '', ativo: true };
  constructor() {
    this.route.queryParamMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((params) => {
      const familia = Number(params.get('familiaId'));
      const page = Number(params.get('page'));
      this.busca = this.buscaAplicada = (params.get('busca') ?? '').trim();
      this.familiaFiltro = this.familiaAplicada =
        Number.isSafeInteger(familia) && familia > 0 ? familia : null;
      this.page = Number.isSafeInteger(page) && page >= 0 ? page : 0;
      this.produtos.set([]);
      this.pages.set(0);
      this.carregar();
    });
    this.carregarFamilias();
  }
  filtrar() {
    if (
      this.busca.trim() === this.buscaAplicada &&
      this.familiaFiltro === this.familiaAplicada &&
      this.page === 0
    ) {
      this.carregar();
      return;
    }
    return this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { busca: this.busca.trim() || null, familiaId: this.familiaFiltro },
    });
  }
  irPagina(page: number, substituir = false) {
    this.router.navigate([], {
      relativeTo: this.route,
      queryParams: {
        busca: this.buscaAplicada || null,
        familiaId: this.familiaAplicada,
        page: page || null,
      },
      replaceUrl: substituir,
    });
  }
  carregar() {
    this.consulta?.unsubscribe();
    this.error.set('');
    this.loading.set(true);
    const params = new URLSearchParams({ page: String(this.page), busca: this.buscaAplicada });
    if (this.familiaAplicada) params.set('familiaId', String(this.familiaAplicada));
    this.consulta = this.api
      .get<Pagina<Produto>>('/admin/produtos?' + params)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (r) => {
          if (this.page > 0 && this.page >= r.totalPages) {
            this.irPagina(Math.max(0, r.totalPages - 1), true);
            return;
          }
          this.saldos.clear();
          this.conflitos.clear();
          this.produtos.set(r.content);
          this.pages.set(r.totalPages);
          this.loading.set(false);
        },
        error: (e) => {
          this.error.set(erro(e));
          this.loading.set(false);
        },
      });
  }
  carregarFamilias() {
    this.api
      .get<Familia[]>('/admin/familias')
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({ next: (r) => this.familias.set(r), error: (e) => this.error.set(erro(e)) });
  }
  editar(p: Produto | null) {
    this.dialog
      .open(ProdutoFormDialogComponent, {
        data: p,
        width: '780px',
        maxWidth: '95vw',
        closeOnNavigation: false,
      })
      .afterClosed()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((ok) => {
        if (ok) this.carregar();
      });
  }
  saldoValido(saldo: number | null | undefined): saldo is number {
    return typeof saldo === 'number' && Number.isInteger(saldo) && saldo >= 0;
  }
  estoque(s: Sku) {
    const saldo = this.saldos.has(s.id) ? this.saldos.get(s.id) : s.estoque;
    if (this.salvandoSku() !== null || this.conflitos.has(s.id) || !this.saldoValido(saldo)) return;
    this.salvandoSku.set(s.id);
    this.error.set('');
    this.mensagem.set('');
    this.api
      .put('/admin/skus/' + s.id + '/estoque', { estoque: saldo, versao: s.versao })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.error.set('');
          this.salvandoSku.set(null);
          this.mensagem.set('Saldo atualizado.');
          this.carregar();
        },
        error: (e) => {
          if (e.status === 409 && e.error?.code === 'EDICAO_DESATUALIZADA')
            this.conflitos.add(s.id);
          this.error.set(erro(e));
          this.salvandoSku.set(null);
        },
      });
  }
  editarFamilia(f: Familia) {
    this.familiaId = f.id;
    this.familia = { codigo: f.codigo, descricao: f.descricao, ativo: f.ativo };
  }
  limparFamilia() {
    this.familiaId = null;
    this.familia = { codigo: '', descricao: '', ativo: true };
  }
  salvarFamilia() {
    if (this.salvandoFamilia()) return;
    this.salvandoFamilia.set(true);
    this.error.set('');
    this.mensagem.set('');
    (this.familiaId
      ? this.api.put('/admin/familias/' + this.familiaId, this.familia)
      : this.api.post('/admin/familias', this.familia)
    )
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.limparFamilia();
          this.salvandoFamilia.set(false);
          this.mensagem.set('Família salva.');
          this.carregarFamilias();
          this.catalogo.tentarFamilias();
        },
        error: (e) => {
          this.error.set(erro(e));
          this.salvandoFamilia.set(false);
        },
      });
  }
}
