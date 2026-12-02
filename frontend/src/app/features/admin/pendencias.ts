import { Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { Api, erro } from '../../store/api';

export interface ResumoPedidos {
  producao: number;
  expedicao: number;
  analise: number;
}

@Component({
  selector: 'app-pendencias',
  imports: [RouterLink],
  styleUrls: ['../../shared/ui/forms.scss', './pendencias.scss'],
  template: `
    <div class="section-title">
      <h1>Pendências</h1>
      <button class="secondary" (click)="atualizar()" [disabled]="carregando()">Atualizar</button>
    </div>
    @if (carregando()) {
      <p role="status">Consultando as filas de atendimento…</p>
    } @else if (falha()) {
      <p class="error" role="alert">{{ falha() }}</p>
    } @else if (resumo(); as contagens) {
      <nav class="queues" aria-label="Filas de atendimento">
        @for (item of filas; track item.chave) {
          <a [routerLink]="item.rota" [queryParams]="item.filtro ? { fila: item.filtro } : null">
            <h2>{{ item.nome }}</h2>
            <strong>{{ contagens[item.chave] }}</strong>
            <span>{{ item.descricao }}</span>
          </a>
        }
      </nav>
    }
    <nav class="actions" aria-label="Gestão">
      <a routerLink="/admin/pedidos">Todos os pedidos</a>
      <a routerLink="/admin/catalogo">Catálogo e estoque</a>
    </nav>
  `,
})
export class Pendencias {
  private readonly api = inject(Api);
  private readonly destroyRef = inject(DestroyRef);
  readonly resumo = signal<ResumoPedidos | null>(null);
  readonly carregando = signal(false);
  readonly falha = signal('');
  readonly filas = [
    {
      chave: 'producao',
      nome: 'Produção',
      descricao: 'Pedidos pagos para iniciar ou concluir a produção',
      rota: '/admin/producao',
      filtro: null,
    },
    {
      chave: 'expedicao',
      nome: 'Prontos para envio',
      descricao: 'Pedidos liberados para registrar a expedição',
      rota: '/admin/pedidos',
      filtro: 'EXPEDICAO',
    },
    {
      chave: 'analise',
      nome: 'Precisam de análise',
      descricao: 'Pagamentos em revisão e solicitações de cancelamento a analisar',
      rota: '/admin/pedidos',
      filtro: 'ANALISE',
    },
  ] as const;

  constructor() {
    this.atualizar();
  }

  atualizar() {
    if (this.carregando()) return;
    this.carregando.set(true);
    this.falha.set('');
    this.api
      .get<ResumoPedidos>('/admin/pedidos/resumo')
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (resumo) => {
          this.resumo.set(resumo);
          this.carregando.set(false);
        },
        error: (e) => {
          this.falha.set(erro(e));
          this.carregando.set(false);
        },
      });
  }
}
