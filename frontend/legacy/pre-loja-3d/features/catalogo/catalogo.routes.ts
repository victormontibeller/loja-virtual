import { Routes } from '@angular/router';

export const catalogoRoutes: Routes = [
  { path: '', redirectTo: 'familias', pathMatch: 'full' },
  { path: 'familias', loadComponent: () => import('./familias/lista-familias.component').then(m => m.ListaFamiliasComponent) },
  { path: 'produtos', loadComponent: () => import('./produtos/lista-produtos.component').then(m => m.ListaProdutosComponent) }
];

