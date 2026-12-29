import { Routes } from '@angular/router';
import { Garage } from './garage/garage';
import { auditPage, needs, signInPage } from './shared/session';

export const routes: Routes = [
  { path: '', component: Garage, title: 'Garage', canActivate: [needs('attendant')] },
  {
    path: 'history',
    loadComponent: () => import('./history/history').then((m) => m.History),
    title: 'History',
    canActivate: [needs('attendant')],
  },
  {
    path: 'payments',
    loadComponent: () => import('./payments/payments').then((m) => m.Payments),
    title: 'Payments',
    canActivate: [needs('attendant')],
  },
  {
    path: 'setup',
    loadComponent: () => import('./setup/setup').then((m) => m.Setup),
    title: 'Layout setup',
    canActivate: [needs('admin')],
  },
  {
    path: 'audit',
    loadComponent: () => import('./audit/audit').then((m) => m.Audit),
    title: 'Audit log',
    canActivate: [auditPage],
  },
  {
    path: 'sign-in',
    loadComponent: () => import('./sign-in/sign-in').then((m) => m.SignIn),
    title: 'Sign in',
    canActivate: [signInPage],
  },
  { path: '**', redirectTo: '' },
];
