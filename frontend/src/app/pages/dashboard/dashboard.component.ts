import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { Button } from 'primeng/button';
import { Tag } from 'primeng/tag';
import { Observable, Subject, catchError, map, of, startWith, switchMap, tap } from 'rxjs';
import { AuthApiService } from '../../features/auth/data-access/auth-api.service';
import { UserResponse } from '../../features/auth/data-access/auth.models';
import { AuthSessionService } from '../../features/auth/data-access/auth-session.service';
import { FrameworkApiService } from '../../shared/data-access/framework-api.service';
import { JobDetail } from '../../shared/domain/framework.models';
import { EmptyStateComponent } from '../../shared/ui/empty-state/empty-state.component';
import { ErrorStateComponent } from '../../shared/ui/error-state/error-state.component';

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

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [RouterLink, Button, Tag, EmptyStateComponent, ErrorStateComponent],
  templateUrl: './dashboard.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DashboardComponent {
  private readonly authApi = inject(AuthApiService);
  private readonly frameworkApi = inject(FrameworkApiService);
  private readonly session = inject(AuthSessionService);
  private readonly refreshProfile = new Subject<void>();

  readonly profileState = toSignal(
    this.refreshProfile.pipe(
      startWith(undefined),
      switchMap(() =>
        this.authApi.getCurrentUser().pipe(
          tap((user) => this.session.updateUser(user)),
          switchMap((user) => this.loadTargetJobState(user)),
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
}
