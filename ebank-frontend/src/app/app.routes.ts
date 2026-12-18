import { Routes } from '@angular/router';
import { homeRedirect, roleGuard } from './core/auth/role.guard';

export const routes: Routes = [
  { path: '', pathMatch: 'full', canActivate: [homeRedirect], children: [] },

  // Espace client
  {
    path: 'client/credit-request',
    canActivate: [roleGuard('CLIENT')],
    loadComponent: () => import('./features/client/credit-request/credit-request').then(m => m.CreditRequest)
  },
  {
    path: 'client/my-requests',
    canActivate: [roleGuard('CLIENT')],
    loadComponent: () => import('./features/client/my-requests/my-requests').then(m => m.MyRequests)
  },
  {
    path: 'client/notifications',
    canActivate: [roleGuard('CLIENT')],
    loadComponent: () => import('./features/client/notifications/notifications').then(m => m.Notifications)
  },
  {
    path: 'client/telegram',
    canActivate: [roleGuard('CLIENT')],
    loadComponent: () => import('./features/client/telegram-link/telegram-link').then(m => m.TelegramLink)
  },

  // Espace conseiller
  {
    path: 'advisor/dashboard',
    canActivate: [roleGuard('ADVISOR')],
    loadComponent: () => import('./features/advisor/dashboard/dashboard').then(m => m.Dashboard)
  },
  {
    path: 'advisor/credit-requests',
    canActivate: [roleGuard('ADVISOR')],
    loadComponent: () => import('./features/advisor/credit-requests/credit-requests').then(m => m.CreditRequests)
  },

  {
    path: 'forbidden',
    loadComponent: () => import('./shared/components/forbidden').then(m => m.Forbidden)
  },
  { path: '**', redirectTo: '' }
];
