import { Routes } from '@angular/router';
import { adminGuard } from './core/guards/admin.guard';
import { HomeComponent } from './pages/home/home.component';

export const routes: Routes = [
  { path: '', component: HomeComponent, pathMatch: 'full' },
  {
    path: 'register',
    loadComponent: () =>
      import('./features/auth/pages/register/register.component').then((m) => m.RegisterComponent),
  },
  {
    path: 'admin/framework',
    canActivate: [adminGuard],
    loadComponent: () =>
      import('./pages/admin/framework-admin.component').then((m) => m.FrameworkAdminComponent),
  },
  {
    path: 'admin/roles',
    redirectTo: 'admin/framework',
    pathMatch: 'full',
  },
  {
    path: 'ui-showcase',
    loadComponent: () =>
      import('./pages/ui-showcase/ui-showcase.component').then((m) => m.UiShowcaseComponent),
  },
  {
    path: '**',
    redirectTo: '',
  },
];
