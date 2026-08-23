import { Routes } from '@angular/router';

import { authGuard, guestGuard } from './core/auth/auth.guard';

/**
 * Rotas da aplicação.
 *
 * Cada tela é carregada sob demanda: o bundle inicial fica com o shell e o dashboard, e as demais
 * áreas só são baixadas quando o usuário entra nelas.
 */
export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'dashboard' },

  {
    path: 'login',
    title: 'Entrar — CRM Ímpar',
    canActivate: [guestGuard],
    loadComponent: () => import('./features/auth/login-page').then((m) => m.LoginPage),
  },

  {
    path: 'dashboard',
    title: 'Dashboard — CRM Ímpar',
    canActivate: [authGuard],
    loadComponent: () => import('./features/dashboard/dashboard-page').then((m) => m.DashboardPage),
  },

  {
    path: 'vehicles',
    title: 'Veículos — CRM Ímpar',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/vehicles/vehicle-list-page').then((m) => m.VehicleListPage),
  },
  {
    path: 'vehicles/new',
    title: 'Novo veículo — CRM Ímpar',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/vehicles/vehicle-form-page').then((m) => m.VehicleFormPage),
  },
  {
    path: 'vehicles/:id/edit',
    title: 'Editar veículo — CRM Ímpar',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/vehicles/vehicle-form-page').then((m) => m.VehicleFormPage),
  },

  {
    path: 'customers',
    title: 'Clientes — CRM Ímpar',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/customers/customer-list-page').then((m) => m.CustomerListPage),
  },
  {
    path: 'customers/new',
    title: 'Novo cliente — CRM Ímpar',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/customers/customer-form-page').then((m) => m.CustomerFormPage),
  },
  {
    path: 'customers/:id/edit',
    title: 'Editar cliente — CRM Ímpar',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/customers/customer-form-page').then((m) => m.CustomerFormPage),
  },

  {
    path: 'opportunities',
    title: 'Oportunidades — CRM Ímpar',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/opportunities/opportunity-list-page').then((m) => m.OpportunityListPage),
  },
  {
    path: 'opportunities/new',
    title: 'Nova oportunidade — CRM Ímpar',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/opportunities/opportunity-form-page').then((m) => m.OpportunityFormPage),
  },
  {
    path: 'opportunities/:id/edit',
    title: 'Editar oportunidade — CRM Ímpar',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/opportunities/opportunity-form-page').then((m) => m.OpportunityFormPage),
  },

  { path: '**', redirectTo: 'dashboard' },
];
