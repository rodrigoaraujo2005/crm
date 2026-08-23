import { Routes } from '@angular/router';

/**
 * Rotas da aplicação.
 *
 * Cada feature é carregada sob demanda (lazy) para manter o bundle inicial pequeno.
 * As telas em si são implementadas nas fases F5/F6 — ver
 * `docs/01-plano-de-desenvolvimento.md` §6 e §11.
 */
export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
  {
    path: 'dashboard',
    title: 'Dashboard — CRM Ímpar',
    loadComponent: () =>
      import('./features/dashboard/dashboard-page').then((m) => m.DashboardPage),
  },
  { path: '**', redirectTo: 'dashboard' },
];
