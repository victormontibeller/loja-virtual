import { Routes } from '@angular/router';

export const clientesRoutes: Routes = [
  { path: '', loadComponent: () => import('./lista/lista-clientes.component').then(m => m.ListaClientesComponent) },
  { path: 'novo', loadComponent: () => import('./form/form-cliente.component').then(m => m.FormClienteComponent) },
  { path: ':id/editar', loadComponent: () => import('./form/form-cliente.component').then(m => m.FormClienteComponent) }
];

