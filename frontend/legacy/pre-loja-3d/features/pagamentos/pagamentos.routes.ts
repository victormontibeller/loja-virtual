import { Routes } from '@angular/router';

export const pagamentosRoutes: Routes = [
  { path: '', loadComponent: () => import('./lista-pagamentos.component').then(m => m.ListaPagamentosComponent) }
];

