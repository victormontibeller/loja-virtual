import { Injectable, inject, signal } from '@angular/core';
import { Api, erro } from './api';
import { Familia } from './models';

/** One shared, retryable public-family read for the shell and catalog. */
@Injectable({ providedIn: 'root' })
export class CatalogoState {
  private readonly api = inject(Api);
  private carregado = false;
  readonly familias = signal<Familia[]>([]);
  readonly familiasLoading = signal(false);
  readonly familiasError = signal('');
  readonly familiaSelecionada = signal<number | null>(null);

  carregarFamilias() {
    if (this.carregado || this.familiasLoading()) return;
    this.familiasLoading.set(true);
    this.familiasError.set('');
    this.api.get<Familia[]>('/familias').subscribe({
      next: (familias) => {
        this.familias.set(familias.filter((familia) => familia.ativo));
        this.carregado = true;
        this.familiasLoading.set(false);
      },
      error: (error) => {
        this.familiasError.set(erro(error));
        this.familiasLoading.set(false);
      },
    });
  }

  tentarFamilias() {
    this.carregado = false;
    this.carregarFamilias();
  }
}
