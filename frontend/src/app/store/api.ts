import { Injectable, inject, signal, computed } from '@angular/core';
import { HttpClient, HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { CanActivateFn, Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { environment } from '../../environments/environment';
import { Token, LinhaCarrinho, Produto, Sku } from './models';
export const API = new URL(environment.apiUrl, location.origin).href.replace(/\/$/, '');
@Injectable({ providedIn: 'root' })
export class Api {
  http = inject(HttpClient);
  get<T>(p: string) {
    return this.http.get<T>(API + p);
  }
  post<T>(p: string, d: unknown = {}) {
    return this.http.post<T>(API + p, d);
  }
  put<T>(p: string, d: unknown) {
    return this.http.put<T>(API + p, d);
  }
  delete(p: string) {
    return this.http.delete(API + p);
  }
  image(path: string, tamanho: 'detalhe' | 'miniatura' = 'detalhe') {
    const url = new URL(path, API);
    if (tamanho === 'miniatura') url.searchParams.set('tamanho', tamanho);
    return url.href;
  }
}
@Injectable({ providedIn: 'root' })
export class Sessao {
  private router = inject(Router);
  token = signal<Token | null>(this.load());
  private load(): Token | null {
    try {
      const saved = JSON.parse(sessionStorage.getItem('loja-sessao') || 'null');
      return saved && saved.expira > Date.now() ? saved.token : null;
    } catch {
      return null;
    }
  }
  salvar(token: Token) {
    sessionStorage.setItem(
      'loja-sessao',
      JSON.stringify({ token, expira: Date.now() + token.expiresIn * 1000 }),
    );
    this.token.set(token);
  }
  valido() {
    const atual = this.load();
    if (!atual) this.token.set(null);
    return atual;
  }
  limpar(tokenEsperado?: string) {
    if (tokenEsperado && this.load()?.accessToken !== tokenEsperado) return;
    sessionStorage.removeItem('loja-sessao');
    this.token.set(null);
  }
  sair() {
    this.limpar();
    this.router.navigateByUrl('/');
  }
}
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const s = inject(Sessao);
  const token = s.valido();
  const dest = new URL(req.url, location.origin),
    base = new URL(API, location.origin);
  const propria =
    dest.origin === base.origin &&
    (dest.pathname === base.pathname || dest.pathname.startsWith(base.pathname + '/'));
  const autenticacaoPublica =
    propria &&
    ['/auth/login', '/auth/register', '/auth/recuperacao-senha', '/auth/redefinicao-senha'].some(
      (path) => dest.pathname === base.pathname + path,
    );
  const enviado = propria && !autenticacaoPublica ? token?.accessToken : undefined;
  return next(
    enviado ? req.clone({ setHeaders: { Authorization: 'Bearer ' + enviado } }) : req,
  ).pipe(
    catchError((error: unknown) => {
      if (enviado && error instanceof HttpErrorResponse && error.status === 401) {
        s.limpar(enviado);
      }
      return throwError(() => error);
    }),
  );
};
export const contaGuard: CanActivateFn = (_route, state) =>
  inject(Sessao).valido()
    ? true
    : inject(Router).createUrlTree(['/entrar'], {
        queryParams: { retorno: state.url },
      });
export const adminGuard: CanActivateFn = () =>
  inject(Sessao).valido()?.role === 'ADMIN'
    ? true
    : inject(Router).createUrlTree(['/acesso-negado']);
export function erro(e: unknown): string {
  return e instanceof HttpErrorResponse
    ? e.error?.message ||
        (e.status === 0
          ? 'Não foi possível conectar à loja. Tente novamente.'
          : 'Não foi possível concluir a operação.')
    : 'Não foi possível concluir a operação.';
}
@Injectable({ providedIn: 'root' })
export class Carrinho {
  readonly limiteLinhas = 30;
  linhas = signal<LinhaCarrinho[]>(this.load());
  total = computed(() => this.linhas().reduce((a, l) => a + l.preco * l.quantidade, 0));
  quantidade = computed(() => this.linhas().reduce((a, l) => a + l.quantidade, 0));
  private load(): LinhaCarrinho[] {
    try {
      const v = JSON.parse(localStorage.getItem('loja-carrinho') || '[]');
      return Array.isArray(v)
        ? v.filter(
            (l) =>
              l && Number.isInteger(l.skuId) && Number.isInteger(l.quantidade) && l.quantidade > 0,
          )
        : [];
    } catch {
      return [];
    }
  }
  private persistir(l: LinhaCarrinho[]) {
    this.linhas.set(l);
    localStorage.setItem('loja-carrinho', JSON.stringify(l));
  }
  atingiuLimiteDeLinhas(skuId: number) {
    return (
      this.linhas().length >= this.limiteLinhas && !this.linhas().some((l) => l.skuId === skuId)
    );
  }
  adicionar(p: Produto, s: Sku, q: number) {
    if (this.atingiuLimiteDeLinhas(s.id)) return false;
    const linhas = [...this.linhas()];
    const indice = linhas.findIndex((linha) => linha.skuId === s.id);
    const quantidade = (linhas[indice]?.quantidade ?? 0) + q;
    const limite = Math.min(s.disponivel, s.limitePorPedido);
    if (!Number.isInteger(q) || q < 1 || quantidade > limite) return false;

    const linha: LinhaCarrinho = {
      skuId: s.id,
      slug: p.slug,
      nome: p.nome,
      imagem: s.imagens?.[0] || p.imagens?.[0],
      opcao: s.material + ' · ' + s.cor + ' · ' + s.tamanho,
      preco: s.preco,
      modalidade: s.modalidade,
      quantidade,
      limite,
    };
    if (indice < 0) linhas.push(linha);
    else linhas[indice] = linha;
    this.persistir(linhas);
    return true;
  }
  alterar(id: number, q: number) {
    if (!Number.isInteger(q) || q < 1) return;
    this.persistir(
      this.linhas().map((l) => (l.skuId === id ? { ...l, quantidade: Math.min(q, l.limite) } : l)),
    );
  }
  remover(id: number) {
    this.persistir(this.linhas().filter((l) => l.skuId !== id));
  }
  limpar() {
    this.persistir([]);
  }
  itens() {
    return this.linhas().map((l) => ({
      skuId: l.skuId,
      quantidade: l.quantidade,
    }));
  }
}
