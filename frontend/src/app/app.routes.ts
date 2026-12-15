import { Routes } from '@angular/router';
import { adminGuard } from './core/guards/admin.guard';
import { HomeComponent } from './pages/home/home.component';
import { authGuard, guestGuard } from './features/auth/guards/auth.guard';

const loadQuestionEditor = () =>
  import('./pages/admin/question-editor.component').then(m => m.QuestionEditorComponent);

export const routes: Routes = [
  { path: '', component: HomeComponent, pathMatch: 'full' },
  {
    path: 'admin/users',
    canActivate: [adminGuard],
    loadComponent: () =>
      import('./pages/admin/access-governance.component').then((m) => m.AccessGovernanceComponent),
  },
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
    path: 'admin/resources',
    canActivate: [adminGuard],
    loadComponent: () =>
      import('./pages/admin/resource-admin.component').then((m) => m.ResourceAdminComponent),
  },
  {
    path: 'admin/questions',
    canActivate: [adminGuard],
    children: [
      {
        path: '',
        pathMatch: 'full',
        loadComponent: () =>
          import('./pages/admin/question-bank.component').then((m) => m.QuestionBankComponent),
      },
      { path: 'new', loadComponent: loadQuestionEditor },
      { path: ':id', loadComponent: loadQuestionEditor },
    ],
  },
  {
    path: 'admin/roles',
    redirectTo: 'admin/users',
    pathMatch: 'full',
  },
  {
    path: 'login',
    canActivate: [guestGuard],
    loadComponent: () =>
      import('./features/auth/pages/login/login.component').then((m) => m.LoginComponent)
  },
  {
    path: 'dashboard',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./pages/dashboard/dashboard.component').then((m) => m.DashboardComponent)
  },
  {
    path: 'assessments',
    pathMatch: 'full',
    redirectTo: 'assessments/start',
  },
  {
    path: 'assessments/start',
    canActivate: [authGuard],
    data: { startNew: true },
    loadComponent: () =>
      import('./pages/assessments/assessment-runner.component').then(
        (m) => m.AssessmentRunnerComponent
      ),
  },
  {
    path: 'assessments/sessions/:id',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./pages/assessments/assessment-runner.component').then(
        (m) => m.AssessmentRunnerComponent
      ),
  },
  {
    path: 'jobs',
    loadComponent: () =>
      import('./pages/jobs/jobs-catalog.component').then((m) => m.JobsCatalogComponent),
  },
  {
    path: 'learning-path',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./pages/learning-path/learning-path.component').then((m) => m.LearningPathComponent),
  },
  {
    path: 'jobs/:id',
    loadComponent: () =>
      import('./pages/jobs/job-detail.component').then((m) => m.JobDetailComponent),
  },
  {
    path: 'assessments/:id/results',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./pages/assessments/assessment-results.component').then(
        (m) => m.AssessmentResultsComponent
      ),
  },
  {
    path: 'learning-path',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./pages/learning-path/learning-path.component').then(
        (m) => m.LearningPathComponent
      ),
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
