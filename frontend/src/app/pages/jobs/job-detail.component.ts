import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { ConfirmationService } from 'primeng/api';
import { Button } from 'primeng/button';
import { Tag } from 'primeng/tag';
import { firstValueFrom } from 'rxjs';
import { AuthApiService } from '../../features/auth/data-access/auth-api.service';
import { AuthSessionService } from '../../features/auth/data-access/auth-session.service';
import { FrameworkApiService } from '../../shared/data-access/framework-api.service';
import { COMPETENCY_LEVEL_METADATA } from '../../shared/domain/competency.types';
import { JobDetail } from '../../shared/domain/framework.models';
import { SkillLevelIndicatorComponent } from '../../shared/domain/skill-level/skill-level-indicator.component';
import { EmptyStateComponent } from '../../shared/ui/empty-state/empty-state.component';
import { ErrorStateComponent } from '../../shared/ui/error-state/error-state.component';
import { PageHeaderComponent } from '../../shared/ui/page-header/page-header.component';

export type JobDetailState =
  | { status: 'loading' }
  | { status: 'ready'; job: JobDetail }
  | { status: 'not-found'; message: string }
  | { status: 'error'; message: string };

@Component({
  selector: 'app-job-detail',
  standalone: true,
  imports: [
    RouterLink,
    Button,
    Tag,
    PageHeaderComponent,
    EmptyStateComponent,
    ErrorStateComponent,
    SkillLevelIndicatorComponent,
  ],
  templateUrl: './job-detail.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class JobDetailComponent {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly frameworkApi = inject(FrameworkApiService);
  private readonly authApi = inject(AuthApiService);
  readonly authSession = inject(AuthSessionService);
  private readonly confirmationService = inject(ConfirmationService);
  private readonly destroyRef = inject(DestroyRef);

  readonly state = signal<JobDetailState>({ status: 'loading' });
  readonly saving = signal(false);
  readonly selectionSuccess = signal(false);
  readonly selectionError = signal<string | null>(null);

  readonly metadata = COMPETENCY_LEVEL_METADATA;

  readonly isLearner = computed(() => this.authSession.role() === 'LEARNER');
  readonly isAdmin = computed(() => this.authSession.role() === 'ADMIN');
  readonly isCurrentTarget = computed(() => {
    const s = this.state();
    const user = this.authSession.user();
    if (s.status !== 'ready' || !user) {
      return false;
    }
    return user.targetJobId === s.job.id;
  });

  constructor() {
    this.route.paramMap.pipe(takeUntilDestroyed()).subscribe((params) => {
      const rawId = params.get('id');
      this.loadJob(rawId);
    });
  }

  loadJob(rawId: string | null): void {
    if (!rawId) {
      this.state.set({ status: 'not-found', message: 'Missing profession identifier.' });
      return;
    }

    const jobId = Number(rawId);
    if (!Number.isInteger(jobId) || jobId <= 0) {
      this.state.set({
        status: 'not-found',
        message: 'Invalid profession identifier.',
      });
      return;
    }

    this.state.set({ status: 'loading' });
    this.selectionError.set(null);
    this.selectionSuccess.set(false);

    this.frameworkApi
      .getJob(jobId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (job) => {
          this.state.set({ status: 'ready', job });
        },
        error: (error: unknown) => {
          if (error instanceof HttpErrorResponse && error.status === 404) {
            this.state.set({
              status: 'not-found',
              message: 'The requested engineering profession was not found or is no longer active.',
            });
          } else {
            this.state.set({
              status: 'error',
              message: 'Failed to load profession details. Please verify your connection and try again.',
            });
          }
        },
      });
  }

  onSelectTarget(): void {
    const s = this.state();
    if (s.status !== 'ready' || this.saving()) {
      return;
    }

    if (!this.authSession.authenticated()) {
      void this.router.navigate(['/login'], {
        queryParams: { redirect: `/jobs/${s.job.id}` },
      });
      return;
    }

    if (!this.isLearner()) {
      return;
    }

    const currentUser = this.authSession.user();
    if (currentUser?.targetJobId && currentUser.targetJobId !== s.job.id) {
      this.confirmationService.confirm({
        header: 'Replace Target Profession',
        message: `Your current target profession will be replaced with ${s.job.title}. Future assessments will evaluate your competencies against this role's baseline requirements.`,
        acceptLabel: 'Confirm replacement',
        rejectLabel: 'Cancel',
        acceptButtonStyleClass: 'p-button-primary p-button-sm font-sans',
        rejectButtonStyleClass: 'p-button-secondary p-button-outlined p-button-sm font-sans',
        accept: () => {
          void this.executeTargetSelection(s.job.id);
        },
      });
      return;
    }

    void this.executeTargetSelection(s.job.id);
  }

  private async executeTargetSelection(jobId: number): Promise<void> {
    this.saving.set(true);
    this.selectionError.set(null);
    this.selectionSuccess.set(false);

    try {
      const updatedUser = await firstValueFrom(
        this.authApi.setTargetJob({ jobId }).pipe(takeUntilDestroyed(this.destroyRef))
      );
      this.authSession.updateUser(updatedUser);
      this.selectionSuccess.set(true);
    } catch (error: unknown) {
      if (error instanceof HttpErrorResponse) {
        if (error.status === 409) {
          this.selectionError.set('This profession is inactive and cannot be selected as a target.');
        } else if (error.status === 403) {
          this.selectionError.set('Only learner accounts are authorized to select a target profession.');
        } else if (error.status === 404) {
          this.selectionError.set('The requested profession does not exist.');
        } else {
          this.selectionError.set('Failed to set target profession. Please try again.');
        }
      } else {
        this.selectionError.set('A network error occurred while saving your target profession.');
      }
    } finally {
      this.saving.set(false);
    }
  }

  retry(): void {
    const rawId = this.route.snapshot.paramMap.get('id');
    this.loadJob(rawId);
  }
}

