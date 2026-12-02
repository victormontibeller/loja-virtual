import { DestroyRef, DOCUMENT, inject, Injectable, signal } from '@angular/core';

type Tema = 'claro' | 'escuro';
const CHAVE_TEMA = 'loja-tema';

@Injectable({ providedIn: 'root' })
export class PreferenciaTema {
  private readonly documento = inject(DOCUMENT);
  private readonly janela = this.documento.defaultView;
  private readonly armazenamento?: Storage;
  private readonly valor = signal<Tema>('claro');
  readonly atual = this.valor.asReadonly();

  constructor() {
    try {
      this.armazenamento = this.janela?.localStorage;
    } catch {
      // O navegador permite usar a preferência em memória.
    }
    this.carregar();

    const sincronizar = (evento: StorageEvent) => {
      if (
        evento.storageArea === this.armazenamento &&
        (evento.key === CHAVE_TEMA || evento.key === null)
      ) {
        this.carregar();
      }
    };
    this.janela?.addEventListener('storage', sincronizar);
    inject(DestroyRef).onDestroy(() => this.janela?.removeEventListener('storage', sincronizar));
  }

  alternar(): void {
    const tema = this.atual() === 'claro' ? 'escuro' : 'claro';
    this.aplicar(tema);
    try {
      this.armazenamento?.setItem(CHAVE_TEMA, tema);
    } catch {
      // A escolha continua disponível nesta aba.
    }
  }

  private carregar(): void {
    let tema: Tema = 'claro';
    try {
      if (this.armazenamento?.getItem(CHAVE_TEMA) === 'escuro') tema = 'escuro';
    } catch {
      // Usa o padrão quando o navegador bloqueia a leitura.
    }
    this.aplicar(tema);
  }

  private aplicar(tema: Tema): void {
    this.valor.set(tema);
    this.documento.documentElement.dataset['tema'] = tema;
  }
}
