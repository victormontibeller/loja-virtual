import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, Input, OnChanges, OnDestroy, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Subscription } from 'rxjs';
import { Api, erro } from '../../store/api';
import { Cotacao } from '../../store/models';

type Estimativa = Pick<
  Cotacao,
  'servico' | 'valor' | 'prazoDias' | 'prazoPreparacao' | 'entregaEstimada'
>;

@Component({
  selector: 'app-estimativa-frete',
  imports: [FormsModule, DatePipe, CurrencyPipe],
  styleUrls: ['../../shared/ui/forms.scss'],
  styles: [
    `
      :host {
        display: block;
        margin-top: 1.25rem;
        border-top: 1px solid var(--line);
        padding-top: 1rem;
      }
      form {
        display: flex;
        flex-wrap: wrap;
        gap: 0.65rem;
        align-items: end;
      }
      label {
        flex: 1 1 9rem;
        margin: 0;
      }
      ul {
        list-style: none;
        padding: 0;
      }
      li {
        margin: 0.6rem 0;
      }
      small {
        display: block;
        color: var(--muted);
      }
    `,
  ],
  template: `
    <form (ngSubmit)="consultar()" [attr.aria-busy]="carregando()">
      <label
        >CEP para estimar a entrega
        <input
          name="cepEstimativa"
          type="text"
          inputmode="numeric"
          maxlength="9"
          placeholder="00000-000"
          autocomplete="postal-code"
          [ngModel]="cep"
          (ngModelChange)="alterarCep($event)"
        />
      </label>
      <button class="button secondary" type="submit" [disabled]="carregando()">
        Estimar frete
      </button>
    </form>
    <div aria-live="polite">
      @if (carregando()) {
        <p>Consultando a entrega…</p>
      }
      @if (mensagem()) {
        <p>{{ mensagem() }}</p>
      }
      @if (opcoes().length) {
        <ul aria-label="Estimativas de entrega">
          @for (o of opcoes(); track o.servico) {
            <li>
              <strong>{{ o.servico }} · {{ o.valor | currency: 'BRL' }}</strong>
              <small
                >Preparação: {{ o.prazoPreparacao }} dias úteis · Transporte:
                {{ o.prazoDias }} dias.</small
              >
              <small>Entrega estimada em {{ o.entregaEstimada | date: 'dd/MM/yyyy' }}.</small>
            </li>
          }
        </ul>
        <p class="muted">O frete do pedido completo será confirmado no carrinho.</p>
      }
    </div>
  `,
})
export class EstimativaFrete implements OnChanges, OnDestroy {
  @Input({ required: true }) skuId!: number;
  @Input({ required: true }) quantidade!: number;
  @Input({ required: true }) limite!: number;
  private readonly api = inject(Api);
  private consulta?: Subscription;
  cep = '';
  readonly carregando = signal(false);
  readonly opcoes = signal<Estimativa[]>([]);
  readonly mensagem = signal('');

  alterarCep(cep: string) {
    this.cep = cep;
    this.limpar();
  }

  ngOnChanges() {
    this.limpar();
  }
  ngOnDestroy() {
    this.consulta?.unsubscribe();
  }

  private limpar() {
    this.consulta?.unsubscribe();
    this.carregando.set(false);
    this.opcoes.set([]);
    this.mensagem.set('');
  }

  consultar() {
    this.limpar();
    if (!/^\d{5}-?\d{3}$/.test(this.cep)) {
      this.mensagem.set('Informe um CEP com oito dígitos.');
      return;
    }
    if (
      !Number.isInteger(this.quantidade) ||
      this.quantidade < 1 ||
      this.quantidade > this.limite
    ) {
      this.mensagem.set('Confira a quantidade da peça para estimar o frete.');
      return;
    }
    this.carregando.set(true);
    this.consulta = this.api
      .post<Estimativa[]>('/fretes/estimativas', {
        cep: this.cep.replace('-', ''),
        skuId: this.skuId,
        quantidade: this.quantidade,
      })
      .subscribe({
        next: (opcoes) => {
          this.carregando.set(false);
          this.opcoes.set(opcoes);
          if (!opcoes.length)
            this.mensagem.set('Nenhum serviço de entrega disponível para este CEP.');
        },
        error: (e) => {
          this.carregando.set(false);
          this.mensagem.set(erro(e));
        },
      });
  }
}
