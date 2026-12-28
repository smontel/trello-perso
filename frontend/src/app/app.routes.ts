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
  {
    path: 'workspaces/:workspaceId/boards',
    loadComponent: () => import('./boards/pages/boards-page/boards-page').then((m) => m.BoardsPage),
    canActivate: [authGuard]
  },
  {
    path: 'workspaces/:workspaceId/members',
    loadComponent: () => import('./members/pages/members-page/members-page').then((m) => m.MembersPage),
    canActivate: [authGuard]
  },
  {
    path: 'boards/:id',
    loadComponent: () => import('./boards/pages/board-page/board-page').then((m) => m.BoardPage),
    canActivate: [authGuard]
  },
  { path: '**', redirectTo: 'login' }
];
