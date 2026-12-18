
import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    redirectTo: 'client/credit-request',
    pathMatch: 'full'
  },
  {
    path: 'client/credit-request',
    loadComponent: () =>
      import('./features/client/credit-request/credit-request')
        .then(m => m.CreditRequest)
  },
  {
    path: 'client/my-requests',
    loadComponent: () =>
      import('./features/client/my-requests/my-requests')
        .then(m => m.MyRequests)
  },
  {
    path: 'client/notifications',
    loadComponent: () =>
      import('./features/client/notifications/notifications')
        .then(m => m.Notifications)
  },
  {
    path: 'advisor/dashboard',
    loadComponent: () =>
      import('./features/advisor/dashboard/dashboard')
        .then(m => m.Dashboard)
  },
  {
    path: 'advisor/credit-requests',
    loadComponent: () =>
      import('./features/advisor/credit-requests/credit-requests')
        .then(m => m.CreditRequests)
  },
  {
    path: '**',
    redirectTo: 'client/credit-request'
  }
];
