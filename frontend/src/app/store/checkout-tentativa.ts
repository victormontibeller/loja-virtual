import { computed, inject, Injectable, signal } from '@angular/core';
import { Sessao } from './api';
import { Endereco } from './models';

export interface ComandoCheckout {
  cotacaoId: string;
  enderecoId: number;
  itens: { skuId: number; quantidade: number }[];
}
export interface TentativaCheckout {
  clienteId: number;
  chave: string;
  corpo: ComandoCheckout;
}

/** Mantém somente IDs e quantidades; a API revalida propriedade e calcula valores. */
@Injectable({ providedIn: 'root' })
export class CheckoutTentativas {
  private sessao = inject(Sessao);
  private revisao = signal(0);
  atual = computed(() => {
    this.revisao();
    const clienteId = this.sessao.token()?.clienteId;
    return clienteId ? this.ler(clienteId) : null;
  });

  legadoSemVinculo = computed(() => {
    this.revisao();
    if (!this.sessao.token()?.clienteId || this.atual()) return false;
    try {
      return sessionStorage.getItem('loja-checkout') !== null;
    } catch {
      return false;
    }
  });

  private ler(clienteId: number): TentativaCheckout | null {
    try {
      return this.validar(
        JSON.parse(sessionStorage.getItem(this.chaveStorage(clienteId)) || 'null'),
        clienteId,
      );
    } catch {
      return null;
    }
  }

  private validar(registro: unknown, clienteId: number): TentativaCheckout | null {
    if (!registro || typeof registro !== 'object') return null;
    const v = registro as Partial<TentativaCheckout>;
    if (
      v?.clienteId !== clienteId ||
      typeof v.chave !== 'string' ||
      !/^[A-Za-z0-9_-]{16,100}$/.test(v.chave) ||
      typeof v.corpo?.cotacaoId !== 'string' ||
      !v.corpo.cotacaoId ||
      !Number.isSafeInteger(v.corpo.enderecoId) ||
      v.corpo.enderecoId <= 0 ||
      !Array.isArray(v.corpo.itens) ||
      !v.corpo.itens.length ||
      v.corpo.itens.length > 30 ||
      !v.corpo.itens.every(
        (i: { skuId: number; quantidade: number }) =>
          i &&
          Number.isSafeInteger(i.skuId) &&
          i.skuId > 0 &&
          Number.isSafeInteger(i.quantidade) &&
          i.quantidade > 0 &&
          i.quantidade <= 100,
      )
    )
      return null;
    return {
      clienteId,
      chave: v.chave,
      corpo: {
        cotacaoId: v.corpo.cotacaoId,
        enderecoId: v.corpo.enderecoId,
        itens: v.corpo.itens.map((i: { skuId: number; quantidade: number }) => ({
          skuId: i.skuId,
          quantidade: i.quantidade,
        })),
      },
    };
  }

  /** Formato anterior não informava o comprador. Só migra após prova de propriedade da API. */
  vincularLegado(clienteId: number, enderecos: Endereco[]) {
    if (this.sessao.token()?.clienteId !== clienteId || this.atual()) return;
    try {
      const legado = JSON.parse(sessionStorage.getItem('loja-checkout') || 'null');
      if (typeof legado?.texto !== 'string') return;
      const tentativa = this.validar(
        { clienteId, chave: legado.chave, corpo: JSON.parse(legado.texto) },
        clienteId,
      );
      if (!tentativa || !enderecos.some((e) => e.id === tentativa.corpo.enderecoId)) return;
      this.salvar(tentativa);
      sessionStorage.removeItem('loja-checkout');
      this.revisao.update((v) => v + 1);
    } catch {
      /* Preserva registro não verificável; a interface orienta consultar os pedidos. */
    }
  }

  salvar(tentativa: TentativaCheckout) {
    // Se o navegador não puder persistir, a compra não deve ser enviada sem recuperação.
    sessionStorage.setItem(this.chaveStorage(tentativa.clienteId), JSON.stringify(tentativa));
    this.revisao.update((v) => v + 1);
  }

  resolver(tentativa: TentativaCheckout) {
    if (this.ler(tentativa.clienteId)?.chave !== tentativa.chave) return;
    sessionStorage.removeItem(this.chaveStorage(tentativa.clienteId));
    this.revisao.update((v) => v + 1);
  }

  private chaveStorage(clienteId: number) {
    return 'loja-checkout-v2:' + clienteId;
  }
}
