import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { Button } from 'primeng/button';
import { Skeleton } from 'primeng/skeleton';
import { Subscription } from 'rxjs';
import { AuthSessionService } from '../../features/auth/data-access/auth-session.service';
import { LearnerDashboardApiService } from '../../shared/data-access/learner-dashboard-api.service';
import { asProblemDetail } from '../../shared/data-access/problem-detail';
import { DashboardAssessmentHistoryComponent } from '../../shared/domain/dashboard-assessment-history/dashboard-assessment-history.component';
import { DashboardLearningPathPanelComponent } from '../../shared/domain/dashboard-learning-path-panel/dashboard-learning-path-panel.component';
import { DashboardOnboardingPromptComponent } from '../../shared/domain/dashboard-onboarding-prompt/dashboard-onboarding-prompt.component';
import { DashboardPrioritySkillsComponent } from '../../shared/domain/dashboard-priority-skills/dashboard-priority-skills.component';
import { DashboardReadinessSummaryComponent } from '../../shared/domain/dashboard-readiness-summary/dashboard-readiness-summary.component';
import { LearnerDashboardResponse } from '../../shared/domain/learner-dashboard.models';
import { ErrorStateComponent } from '../../shared/ui/error-state/error-state.component';
import { StatusIndicatorComponent } from '../../shared/ui/status-indicator/status-indicator.component';

export type LearnerDashboardState =
  | { status: 'loading' }
  | { status: 'ready'; dashboard: LearnerDashboardResponse }
  | { status: 'error'; message: string; statusCode?: number };

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [
    RouterLink,
    Button,
    Skeleton,
    ErrorStateComponent,
    StatusIndicatorComponent,
    DashboardReadinessSummaryComponent,
    DashboardPrioritySkillsComponent,
    DashboardAssessmentHistoryComponent,
    DashboardLearningPathPanelComponent,
    DashboardOnboardingPromptComponent,
  ],
  templateUrl: './dashboard.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DashboardComponent {
  private readonly dashboardApi = inject(LearnerDashboardApiService);
  private readonly session = inject(AuthSessionService);
  private readonly destroyRef = inject(DestroyRef);
  private activeLoad?: Subscription;

  readonly state = signal<LearnerDashboardState>({ status: 'loading' });

  readonly analytics = computed(() => {
    const current = this.state();
    return current.status === 'ready' ? current.dashboard.assessmentAnalytics : null;
  });

  readonly targetProfessionLabel = computed<string>(() => {
    const current = this.state();
    if (current.status !== 'ready') {
      return '';
    }
    const dashboard = current.dashboard;
    if (dashboard.targetProfession) {
      return dashboard.targetProfession.title;
    }
    return dashboard.targetProfessionStatus === 'ARCHIVED' ? 'Archived profession' : 'None selected';
  });

  constructor() {
    this.load();
  }

  load(): void {
    this.activeLoad?.unsubscribe();
    this.state.set({ status: 'loading' });

    this.activeLoad = this.dashboardApi
      .getDashboard()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (dashboard) => {
          this.session.updateUser(dashboard.learner);
          this.state.set({ status: 'ready', dashboard });
        },
        error: (error: unknown) => {
          const problem = error instanceof HttpErrorResponse ? asProblemDetail(error.error) : null;
          const statusCode = error instanceof HttpErrorResponse ? error.status : undefined;
          this.state.set({
            status: 'error',
            statusCode,
            message:
              problem?.detail ??
              'Your skill analytics could not be loaded. Verify your connection and try again.',
          });
        },
      });
  }

  retry(): void {
    this.load();
  }
}
