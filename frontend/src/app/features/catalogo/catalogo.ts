import { Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, ParamMap, Router, RouterLink } from '@angular/router';
import {
  catchError,
  combineLatest,
  distinctUntilChanged,
  map,
  of,
  startWith,
  Subject,
  switchMap,
} from 'rxjs';
import { Api, erro } from '../../store/api';
import { CatalogoState } from '../../store/catalogo-state';
import { Pagina, Produto } from '../../store/models';
import { ProductCard } from '../../shared/components/product-card';
import { Icon } from '../../shared/ui/icon';

export interface FiltrosCatalogo {
  busca: string;
  familiaId: number | null;
  page: number;
}
export function filtrosCatalogo(params: ParamMap): FiltrosCatalogo {
  const familia = Number(params.get('familiaId'));
  const pagina = Number(params.get('page'));
  return {
    busca: (params.get('busca') || '').trim(),
    familiaId: Number.isSafeInteger(familia) && familia > 0 ? familia : null,
    page: Number.isSafeInteger(pagina) && pagina >= 0 ? pagina : 0,
  };
}

@Component({
  selector: 'app-catalogo',
  imports: [RouterLink, ProductCard, Icon],
  templateUrl: './catalogo.html',
  styleUrl: './catalogo.scss',
})
export class Catalogo {
  private readonly api = inject(Api);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);
  private readonly atualizar = new Subject<void>();
  readonly estado = inject(CatalogoState);
  readonly produtos = signal<Produto[]>([]);
  readonly loading = signal(true);
  readonly error = signal('');
  readonly filtros = signal<FiltrosCatalogo>({ busca: '', familiaId: null, page: 0 });
  readonly pagina = signal(0);
  readonly totalPaginas = signal(0);
  readonly total = signal(0);

  constructor() {
    this.estado.carregarFamilias();
    combineLatest([
      this.route.queryParamMap.pipe(
        map(filtrosCatalogo),
        distinctUntilChanged(
          (a, b) => a.busca === b.busca && a.familiaId === b.familiaId && a.page === b.page,
        ),
      ),
      this.atualizar.pipe(startWith(undefined)),
    ])
      .pipe(
        switchMap(([filtros]) => {
          this.filtros.set(filtros);
          this.estado.familiaSelecionada.set(filtros.familiaId);
          this.loading.set(true);
          this.error.set('');
          this.produtos.set([]);
          const params = new URLSearchParams({ page: String(filtros.page), size: '12' });
          if (filtros.busca) params.set('busca', filtros.busca);
          if (filtros.familiaId) params.set('familiaId', String(filtros.familiaId));
          return this.api.get<Pagina<Produto>>('/produtos?' + params).pipe(
            map((pagina) => ({ pagina, erro: '' })),
            catchError((error) => of({ pagina: null, erro: erro(error) })),
          );
        }),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((resultado) => {
        this.loading.set(false);
        this.error.set(resultado.erro);
        if (resultado.pagina) {
          this.produtos.set(resultado.pagina.content);
          this.pagina.set(resultado.pagina.number);
          this.totalPaginas.set(resultado.pagina.totalPages);
          this.total.set(resultado.pagina.totalElements);
        }
      });
    this.destroyRef.onDestroy(() => this.estado.familiaSelecionada.set(null));
  }

  familiaNome() {
    return (
      this.estado.familias().find((familia) => familia.id === this.filtros().familiaId)
        ?.descricao || 'Coleção'
    );
  }
  irPagina(page: number) {
    const { busca, familiaId } = this.filtros();
    if (page < 0 || page >= this.totalPaginas()) return Promise.resolve(false);
    return this.router.navigate(['/'], {
      queryParams: { busca: busca || null, familiaId, page: page || null },
    });
  }
  tentarNovamente() {
    this.atualizar.next();
  }
}
