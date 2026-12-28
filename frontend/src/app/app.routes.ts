import { Routes } from '@angular/router';

import { authGuard } from './auth/auth.guard';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'login' },
  {
    path: 'login',
    loadComponent: () => import('./auth/pages/login-page/login-page').then((m) => m.LoginPage)
  },
  {
    path: 'register',
    loadComponent: () => import('./auth/pages/register-page/register-page').then((m) => m.RegisterPage)
  },
  {
    path: 'workspaces',
    loadComponent: () => import('./workspaces/pages/workspaces-page/workspaces-page').then((m) => m.WorkspacesPage),
    canActivate: [authGuard]
  },
  { path: '**', redirectTo: 'login' }
];
