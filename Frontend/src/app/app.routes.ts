import { Routes } from '@angular/router';
export const routes: Routes = [
  {
    path: '',
    title: 'Overview · AutismCare',
    loadComponent: () => import('./features/overview/overview').then((m) => m.Overview),
  },
  {
    path: 'schedule',
    title: 'Schedule · AutismCare',
    loadComponent: () => import('./features/schedule/schedule').then((m) => m.Schedule),
  },
  {
    path: 'games',
    title: 'Games · AutismCare',
    loadComponent: () => import('./features/games/games').then((m) => m.Games),
  },
  {
    path: 'events',
    title: 'Events · AutismCare',
    loadComponent: () => import('./features/events/events').then((m) => m.Events),
  },

  {
    path: 'resources',
    title: 'Resources · AutismCare',
    loadComponent: () =>
      import('./features/resources/resources')
        .then((m) => m.Resources),
  },
  {
    path: 'consultations',
    title: 'Consultations · AutismCare',
    loadComponent: () =>
      import('./features/consultations/consultations').then((m) => m.Consultations),
  },
  {
    path: 'communication',
    title: 'Communication · AutismCare',
    loadComponent: () =>
      import('./features/communication/communication').then((m) => m.Communication),
  },
  {
    path: 'cours',
    title: 'Courses · AutismCare',
    loadComponent: () => import('./features/cours/cours').then((m) => m.Cours),
  },
  { path: '**', redirectTo: '' },
];
