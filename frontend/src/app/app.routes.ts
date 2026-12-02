import { Routes } from '@angular/router';
import { contaGuard, adminGuard } from './store/api';
export const routes: Routes = [
  {
    path: '',
    title: 'Peças para o seu dia | Loja 3D',
    loadComponent: () => import('./features/catalogo/catalogo').then((m) => m.Catalogo),
  },
  {
    path: 'produto/:slug',
    title: 'Conheça a peça | Loja 3D',
    loadComponent: () => import('./features/catalogo/produto').then((m) => m.ProdutoDetalhe),
  },
  {
    path: 'entrar',
    title: 'Entrar | Loja 3D',
    loadComponent: () => import('./features/conta/conta').then((m) => m.Auth),
  },
  {
    path: 'esqueci-senha',
    title: 'Recuperar senha | Loja 3D',
    loadComponent: () =>
      import('./features/conta/recuperacao-senha').then((m) => m.RecuperacaoSenha),
  },
  {
    path: 'redefinir-senha',
    title: 'Redefinir senha | Loja 3D',
    loadComponent: () =>
      import('./features/conta/redefinicao-senha').then((m) => m.RedefinicaoSenha),
  },
  {
    path: 'cadastro',
    title: 'Criar conta | Loja 3D',
    data: { cadastro: true },
    loadComponent: () => import('./features/conta/conta').then((m) => m.Auth),
  },
  {
    path: 'carrinho',
    title: 'Seu carrinho | Loja 3D',
    loadComponent: () => import('./features/checkout/checkout').then((m) => m.Checkout),
  },
  {
    path: 'conta',
    title: 'Meus dados | Loja 3D',
    canActivate: [contaGuard],
    loadComponent: () => import('./features/conta/conta').then((m) => m.Conta),
  },
  {
    path: 'conta/pedidos',
    title: 'Meus pedidos | Loja 3D',
    canActivate: [contaGuard],
    loadComponent: () => import('./features/pedidos/pedidos').then((m) => m.Pedidos),
  },
  {
    path: 'conta/pedidos/:id',
    title: 'Detalhes do pedido | Loja 3D',
    canActivate: [contaGuard],
    loadComponent: () => import('./features/pedidos/pedidos').then((m) => m.Pedidos),
  },
  {
    path: 'admin',
    title: 'Pendências | Gestão Loja 3D',
    canActivate: [adminGuard],
    loadComponent: () => import('./features/admin/pendencias').then((m) => m.Pendencias),
  },
  {
    path: 'admin/catalogo',
    title: 'Catálogo e estoque | Loja 3D',
    canActivate: [adminGuard],
    loadComponent: () => import('./features/admin/admin').then((m) => m.Admin),
  },
  {
    path: 'admin/producao',
    title: 'Fila de produção | Loja 3D',
    canActivate: [adminGuard],
    data: { admin: true, fila: true },
    loadComponent: () => import('./features/pedidos/pedidos').then((m) => m.Pedidos),
  },
  {
    path: 'admin/pedidos',
    title: 'Pedidos | Gestão Loja 3D',
    canActivate: [adminGuard],
    data: { admin: true },
    loadComponent: () => import('./features/pedidos/pedidos').then((m) => m.Pedidos),
  },
  {
    path: 'admin/pedidos/:id',
    title: 'Detalhes do pedido | Gestão Loja 3D',
    canActivate: [adminGuard],
    data: { admin: true },
    loadComponent: () => import('./features/pedidos/pedidos').then((m) => m.Pedidos),
  },
  {
    path: 'ajuda',
    title: 'Central de ajuda | Loja 3D',
    loadComponent: () => import('./features/ajuda/ajuda').then((m) => m.Ajuda),
  },
  {
    path: 'acesso-negado',
    title: 'Acesso restrito | Loja 3D',
    data: { negado: true },
    loadComponent: () => import('./features/ajuda/status-page').then((m) => m.StatusPage),
  },
  {
    path: '**',
    title: 'Página não encontrada | Loja 3D',
    loadComponent: () => import('./features/ajuda/status-page').then((m) => m.StatusPage),
  },
];
