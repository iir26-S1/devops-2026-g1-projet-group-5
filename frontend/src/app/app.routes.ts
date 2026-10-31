import { Routes } from '@angular/router';
import { HomeComponent } from './pages/home/home.component';

export const routes: Routes = [
  { path: '', component: HomeComponent, pathMatch: 'full' },
  {
    path: 'ui-showcase',
    loadComponent: () =>
      import('./pages/ui-showcase/ui-showcase.component').then((m) => m.UiShowcaseComponent)
  }
];
