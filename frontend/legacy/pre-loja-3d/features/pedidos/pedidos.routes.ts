import { Routes } from '@angular/router';

export const pedidosRoutes: Routes = [
  { path: '', loadComponent: () => import('./lista/lista-pedidos.component').then(m => m.ListaPedidosComponent) },
  { path: 'novo', loadComponent: () => import('./novo/novo-pedido.component').then(m => m.NovoPedidoComponent) },
  { path: ':id', loadComponent: () => import('./detalhe/detalhe-pedido.component').then(m => m.DetalhePedidoComponent) }
];

