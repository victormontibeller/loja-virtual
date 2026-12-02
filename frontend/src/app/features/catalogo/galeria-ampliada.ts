import { DIALOG_DATA, DialogRef } from '@angular/cdk/dialog';
import { Component, inject, signal } from '@angular/core';
import { Api } from '../../store/api';
import { Icon } from '../../shared/ui/icon';

export interface FotosAmpliadas {
  nome: string;
  fotos: readonly string[];
  inicial: number;
}

@Component({
  selector: 'app-galeria-ampliada',
  imports: [Icon],
  host: {
    '(keydown.arrowleft)': 'mover(-1, $event)',
    '(keydown.arrowright)': 'mover(1, $event)',
  },
  template: ` <header>
      <h2 id="galeria-titulo">{{ dados.nome }}</h2>
      <button
        type="button"
        class="button secondary fechar"
        aria-label="Fechar galeria"
        (click)="fechar()"
      >
        <app-icon name="close" />
      </button>
    </header>
    <div class="foto">
      @if (falhas().has(indice())) {
        <p>Imagem não disponível</p>
      } @else {
        <img
          [src]="api.image(dados.fotos[indice()])"
          [alt]="dados.nome + ' — foto ' + (indice() + 1)"
          (error)="falhou(indice())"
        />
      }
    </div>
    <footer>
      @if (dados.fotos.length > 1) {
        <button
          class="button secondary"
          type="button"
          aria-label="Foto anterior"
          (click)="mover(-1)"
        >
          <app-icon class="anterior" name="chevron" />
        </button>
      }
      <span aria-live="polite">Foto {{ indice() + 1 }} de {{ dados.fotos.length }}</span>
      @if (dados.fotos.length > 1) {
        <button class="button secondary" type="button" aria-label="Próxima foto" (click)="mover(1)">
          <app-icon name="chevron" />
        </button>
      }
    </footer>`,
  styles: [
    `
      :host {
        display: grid;
        gap: 12px;
        max-height: 92dvh;
        overflow: auto;
        padding: clamp(12px, 2vw, 24px);
        background: var(--surface);
        color: var(--ink);
        border-radius: var(--radius-lg);
      }
      header,
      footer {
        display: flex;
        justify-content: space-between;
        align-items: center;
        gap: 12px;
      }
      h2,
      p {
        margin: 0;
      }
      h2 {
        font-size: 1.15rem;
      }
      .button {
        padding: 8px;
        min-width: 44px;
      }
      .foto {
        display: grid;
        place-items: center;
        height: min(62dvh, 800px);
        min-height: 0;
        background: var(--media-bg);
        border-radius: var(--radius);
        color: var(--muted);
      }
      img {
        display: block;
        width: 100%;
        height: 100%;
        object-fit: contain;
        min-height: 0;
      }
      footer {
        justify-content: center;
        font-size: 0.86rem;
      }
      .anterior {
        transform: rotate(180deg);
      }
    `,
  ],
})
export class GaleriaAmpliada {
  readonly api = inject(Api);
  readonly dados = inject<FotosAmpliadas>(DIALOG_DATA);
  readonly indice = signal(this.dados.inicial);
  readonly falhas = signal<ReadonlySet<number>>(new Set());
  private readonly dialogo = inject<DialogRef<number>>(DialogRef);

  mover(delta: number, evento?: Event) {
    evento?.preventDefault();
    this.indice.update(
      (atual) => (atual + delta + this.dados.fotos.length) % this.dados.fotos.length,
    );
  }
  falhou(indice: number) {
    this.falhas.update((anteriores) => new Set([...anteriores, indice]));
  }
  fechar() {
    this.dialogo.close(this.indice());
  }
}
