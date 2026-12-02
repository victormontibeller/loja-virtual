import {
  Component,
  computed,
  DestroyRef,
  ElementRef,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { NavigationEnd, Router, RouterLink, RouterOutlet } from '@angular/router';
import { A11yModule } from '@angular/cdk/a11y';
import { filter } from 'rxjs';
import { Api, Carrinho, Sessao } from './store/api';
import { CategoryNav } from './layout/category-nav';
import { CatalogoState } from './store/catalogo-state';
import { PreferenciaTema } from './store/tema';
import { SiteFooter } from './layout/site-footer';
import { Icon } from './shared/ui/icon';
@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, FormsModule, A11yModule, CategoryNav, Icon, SiteFooter],
  templateUrl: './app.html',
  styleUrls: ['./app.scss', './layout/site-header.scss'],
  host: { '(document:keydown.escape)': 'escape()', '(window:resize)': 'redimensionar()' },
})
export class App {
  estado = inject(CatalogoState);
  cart = inject(Carrinho);
  session = inject(Sessao);
  router = inject(Router);
  readonly tema = inject(PreferenciaTema);
  readonly acaoTema = computed(() =>
    this.tema.atual() === 'escuro' ? 'Ativar modo claro' : 'Ativar modo escuro',
  );
  teste = signal(false);
  drawer = signal(false);
  url = signal(this.router.url);
  busca = '';
  private account = viewChild<ElementRef<HTMLDetailsElement>>('account');
  private main = viewChild<ElementRef<HTMLElement>>('main');
  private menuButton = viewChild<ElementRef<HTMLButtonElement>>('menuButton');
  path = computed(() => this.url().split(/[?#]/)[0]);
  admin = computed(() => this.path() === '/admin' || this.path().startsWith('/admin/'));
  catalogo = computed(() => this.path() === '/' || this.path().startsWith('/produto/'));
  lateral = computed(() => this.admin() || this.catalogo());
  constructor() {
    inject(Api)
      .get<{ ambienteTeste: boolean }>('/integracoes/status')
      .subscribe({ next: (s) => this.teste.set(s.ambienteTeste), error: () => {} });
    this.router.events
      .pipe(
        filter((e) => e instanceof NavigationEnd),
        takeUntilDestroyed(),
      )
      .subscribe((e) => {
        const previous = this.path();
        this.url.set(e.urlAfterRedirects);
        this.busca =
          this.path() === '/'
            ? (this.router.parseUrl(e.urlAfterRedirects).queryParams['busca'] ?? '')
            : '';
        this.fecharMenus();
        if (previous !== this.path())
          requestAnimationFrame(() => this.main()?.nativeElement.focus({ preventScroll: true }));
      });
    inject(DestroyRef).onDestroy(() => document.body.style.removeProperty('overflow'));
  }
  pesquisar() {
    const familiaId = this.catalogo() ? this.estado.familiaSelecionada() : undefined;
    this.router.navigate(['/'], {
      queryParamsHandling: this.path() === '/' ? 'merge' : 'replace',
      queryParams: { busca: this.busca.trim() || null, familiaId: familiaId || null, page: null },
    });
  }
  abrirMenu() {
    this.drawer.set(true);
    document.body.style.overflow = 'hidden';
  }
  fecharMenus() {
    if (this.account()) this.account()!.nativeElement.open = false;
    if (this.drawer()) {
      this.drawer.set(false);
      document.body.style.removeProperty('overflow');
      queueMicrotask(() => this.menuButton()?.nativeElement.focus());
    }
  }
  escape() {
    const account = this.account()?.nativeElement;
    const wasOpen = account?.open;
    this.fecharMenus();
    if (wasOpen) account?.querySelector('summary')?.focus();
  }
  redimensionar() {
    if (window.innerWidth >= 1024) this.fecharMenus();
  }
}
