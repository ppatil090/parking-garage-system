import { Routes } from '@angular/router';
import { Garage } from './garage/garage';

export const routes: Routes = [
  { path: '', component: Garage, title: 'Garage' },
  {
    path: 'history',
    loadComponent: () => import('./history/history').then((m) => m.History),
    title: 'History',
  },
  {
    path: 'setup',
    loadComponent: () => import('./setup/setup').then((m) => m.Setup),
    title: 'Layout setup',
  },
  { path: '**', redirectTo: '' },
];
