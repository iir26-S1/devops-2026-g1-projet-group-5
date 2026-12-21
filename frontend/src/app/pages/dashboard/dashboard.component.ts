import { HttpErrorResponse } from '@angular/common/http';
import { PercentPipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { Button, ButtonDirective } from 'primeng/button';
import { Tag } from 'primeng/tag';
import { ProgressBar } from 'primeng/progressbar';
import { Observable, Subject, catchError, map, of, startWith, switchMap, tap } from 'rxjs';
import { AuthApiService } from '../../features/auth/data-access/auth-api.service';
import { UserResponse } from '../../features/auth/data-access/auth.models';
import { AuthSessionService } from '../../features/auth/data-access/auth-session.service';
import { AssessmentSessionApiService } from '../../shared/data-access/assessment-session-api.service';
import { AssessmentResultsApiService } from '../../shared/data-access/assessment-results-api.service';
import { LearningCurriculumApiService } from '../../shared/data-access/learning-curriculum-api.service';
import { CurriculumMilestone, LearningCurriculum } from '../../shared/domain/learning-curriculum.models';
import { ActiveAssessmentSessionResponse } from '../../shared/domain/assessment-session.models';
import { AssessmentResultResponse, SkillScore } from '../../shared/domain/assessment-results.models';
import { CompetencyResultRowComponent } from '../../shared/domain/competency-result-row/competency-result-row.component';
import { FrameworkApiService } from '../../shared/data-access/framework-api.service';
import { JobDetail } from '../../shared/domain/framework.models';
import { EmptyStateComponent } from '../../shared/ui/empty-state/empty-state.component';
import { ErrorStateComponent } from '../../shared/ui/error-state/error-state.component';
import { SkillRadarComponent } from './skill-radar.component';

export type TargetProfessionState =
  | { status: 'none' }
  | { status: 'loading' }
  | { status: 'active'; job: JobDetail }
  | { status: 'archived' }
  | { status: 'error'; message: string };

export type DashboardProfileState =
  | { status: 'loading' }
  | { status: 'ready'; user: UserResponse; targetJob: TargetProfessionState }
  | { status: 'error'; message: string };

export type ActiveAssessmentState =
  | { status: 'loading' }
  | { status: 'none' }
  | { status: 'active'; session: ActiveAssessmentSessionResponse }
  | { status: 'error'; message: string };

export type AssessmentHistoryState =
  | { status: 'loading' }
  | { status: 'ready'; latest: AssessmentResultResponse | null }
  | { status: 'error' };

export type CurriculumState =
  | { status: 'loading' }
  | { status: 'empty' }
  | { status: 'profile-incomplete' }
  | { status: 'ready'; curriculum: LearningCurriculum }
  | { status: 'error' };

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [RouterLink, Button, ButtonDirective, Tag, ProgressBar, PercentPipe, CompetencyResultRowComponent, EmptyStateComponent, ErrorStateComponent, SkillRadarComponent],
  templateUrl: './dashboard.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DashboardComponent {
  private readonly authApi = inject(AuthApiService);
  private readonly frameworkApi = inject(FrameworkApiService);
  private readonly assessmentApi = inject(AssessmentSessionApiService);
  private readonly resultsApi = inject(AssessmentResultsApiService);
  private readonly curriculumApi = inject(LearningCurriculumApiService);
  private readonly session = inject(AuthSessionService);
  private readonly refreshProfile = new Subject<void>();
  private readonly refreshActiveAssessment = new Subject<void>();
  private readonly refreshHistory = new Subject<void>();
  private readonly refreshCurriculum = new Subject<void>();

  readonly curriculumState = toSignal(
    this.refreshCurriculum.pipe(
      startWith(undefined),
      switchMap(() => {
        if (this.session.role() !== 'LEARNER') {
          return of<CurriculumState>({ status: 'empty' });
        }
        return this.curriculumApi.getActive().pipe(
          map((curriculum): CurriculumState => ({ status: 'ready', curriculum })),
          startWith({ status: 'loading' } as CurriculumState),
          catchError((error: unknown) => {
            if (error instanceof HttpErrorResponse && error.status === 404) {
              return of<CurriculumState>({ status: 'empty' });
            }
            if (error instanceof HttpErrorResponse && error.status === 409) {
              return of<CurriculumState>({ status: 'profile-incomplete' });
            }
            return of<CurriculumState>({ status: 'error' });
          })
        );
      })
    ),
    { initialValue: { status: 'loading' } as CurriculumState }
  );

  readonly upcomingMilestones = computed<readonly CurriculumMilestone[]>(() => {
    const path = this.curriculumState();
    if (path.status !== 'ready') {
      return [];
    }
    return path.curriculum.milestones
      .filter((milestone) => !milestone.completed)
      .sort((a, b) => a.order - b.order || a.milestoneId - b.milestoneId);
  });

  readonly historyState = toSignal(
    this.refreshHistory.pipe(
      startWith(undefined),
      switchMap(() => {
        if (this.session.role() !== 'LEARNER') {
          return of<AssessmentHistoryState>({ status: 'loading' });
        }
        return this.resultsApi.getHistory().pipe(
          map((reports): AssessmentHistoryState => ({
            status: 'ready',
            latest: reports[0] ?? null,
          })),
          startWith({ status: 'loading' } as AssessmentHistoryState),
          catchError(() => of<AssessmentHistoryState>({ status: 'error' }))
        );
      })
    ),
    { initialValue: { status: 'loading' } as AssessmentHistoryState }
  );

  readonly prioritySkills = computed<readonly SkillScore[]>(() => {
    const history = this.historyState();
    if (history.status !== 'ready' || !history.latest) {
      return [];
    }
    return history.latest.skillScores
      .filter((skill) => skill.severity !== 'BENCHMARK_MET')
      .sort((a, b) => a.gap - b.gap || a.skillName.localeCompare(b.skillName));
  });

  readonly profileState = toSignal(
    this.refreshProfile.pipe(
      startWith(undefined),
      switchMap(() =>
        this.authApi.getCurrentUser().pipe(
          tap((user) => this.session.updateUser(user)),
          switchMap((user) => this.loadTargetJobState(user)),
          startWith({ status: 'loading' } as DashboardProfileState),
          catchError(() =>
            of<DashboardProfileState>({
              status: 'error',
              message:
                'Your protected profile could not be loaded. Please try again or sign in again if the problem continues.',
            })
          )
        )
      )
    ),
    { initialValue: { status: 'loading' } as DashboardProfileState }
  );

  readonly activeAssessmentState = toSignal(
    this.refreshActiveAssessment.pipe(
      startWith(undefined),
      switchMap(() => {
        if (this.session.role() !== 'LEARNER') {
          return of<ActiveAssessmentState>({ status: 'none' });
        }
        return this.assessmentApi.getActiveSession().pipe(
          map((session): ActiveAssessmentState =>
            session ? { status: 'active', session } : { status: 'none' }
          ),
          startWith({ status: 'loading' } as ActiveAssessmentState),
          catchError(() =>
            of<ActiveAssessmentState>({
              status: 'error',
              message: 'Your saved assessment could not be checked.',
            })
          )
        );
      })
    ),
    { initialValue: { status: 'loading' } as ActiveAssessmentState }
  );

  private loadTargetJobState(user: UserResponse): Observable<DashboardProfileState> {
    if (!user.targetJobId) {
      return of({
        status: 'ready',
        user,
        targetJob: { status: 'none' },
      });
    }

    return this.frameworkApi.getJob(user.targetJobId).pipe(
      map(
        (job): DashboardProfileState => ({
          status: 'ready',
          user,
          targetJob: { status: 'active', job },
        })
      ),
      catchError((error: unknown) => {
        if (error instanceof HttpErrorResponse && error.status === 404) {
          return of<DashboardProfileState>({
            status: 'ready',
            user,
            targetJob: { status: 'archived' },
          });
        }
        return of<DashboardProfileState>({
          status: 'ready',
          user,
          targetJob: {
            status: 'error',
            message: 'Unable to load your selected target profession details.',
          },
        });
      })
    );
  }

  retry(): void {
    this.refreshProfile.next();
  }

  retryActiveAssessment(): void {
    this.refreshActiveAssessment.next();
  }

  retryHistory(): void {
    this.refreshHistory.next();
  }

  retryCurriculum(): void {
    this.refreshCurriculum.next();
  }
}
