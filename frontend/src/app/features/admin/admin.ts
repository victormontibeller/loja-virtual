import { Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Subscription } from 'rxjs';
import { FormsModule } from '@angular/forms';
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
    <form class="filters" (ngSubmit)="carregar(0)">
      <label
        >Buscar no catálogo<input
          type="search"
          name="busca"
          [(ngModel)]="busca"
          placeholder="Nome do produto" /></label
      ><button [disabled]="loading()">Buscar</button>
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
                        [(ngModel)]="s.estoque"
                        [disabled]="salvandoSku() !== null"
                      />
                      <button
                        class="link"
                        [disabled]="salvandoSku() !== null || !saldoValido(s.estoque)"
                        [attr.aria-label]="'Salvar saldo de ' + s.codigo"
                        (click)="estoque(s)"
                      >
                        Salvar saldo
                      </button>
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
                      s.modalidade === 'ENCOMENDA' ? s.prazoProducao + ' dias úteis' : 'Disponível'
                    }}
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      </article>
    } @empty {
      @if (!loading() && !error()) {
        <section class="panel empty">
          <h2>{{ busca ? 'Nenhum produto encontrado.' : 'Seu catálogo começa aqui.' }}</h2>
          <p class="muted">
            {{
              busca
                ? 'Experimente outro nome ou código.'
                : 'Cadastre uma família e adicione o primeiro produto.'
            }}
          </p>
        </section>
      }
    }
    @if (pages() > 1) {
      <nav class="pagination" aria-label="Páginas do catálogo administrativo">
        <button class="secondary" [disabled]="loading() || page === 0" (click)="carregar(page - 1)">
          Anterior</button
        ><span aria-live="polite">Página {{ page + 1 }} de {{ pages() }}</span
        ><button
          class="secondary"
          [disabled]="loading() || page + 1 >= pages()"
          (click)="carregar(page + 1)"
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
  familiaId: number | null = null;
  familia = { codigo: '', descricao: '', ativo: true };
  constructor() {
    this.carregar(0);
    this.carregarFamilias();
  }
  carregar(page: number) {
    this.consulta?.unsubscribe();
    this.error.set('');
    this.loading.set(true);
    this.consulta = this.api
      .get<Pagina<Produto>>(
        '/admin/produtos?page=' + page + '&busca=' + encodeURIComponent(this.busca),
      )
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (r) => {
          this.produtos.set(r.content);
          this.pages.set(r.totalPages);
          this.page = page;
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
        if (ok) this.carregar(this.page);
      });
  }
  saldoValido(saldo: number) {
    return Number.isInteger(saldo) && saldo >= 0;
  }
  estoque(s: Sku) {
    if (this.salvandoSku() !== null || !this.saldoValido(s.estoque)) return;
    this.salvandoSku.set(s.id);
    this.error.set('');
    this.mensagem.set('');
    this.api
      .put('/admin/skus/' + s.id + '/estoque', { estoque: s.estoque, versao: s.versao })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.error.set('');
          this.salvandoSku.set(null);
          this.mensagem.set('Saldo atualizado.');
          this.carregar(this.page);
        },
        error: (e) => {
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
