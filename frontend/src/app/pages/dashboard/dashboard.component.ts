import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { Button } from 'primeng/button';
import { Subject, catchError, map, of, startWith, switchMap } from 'rxjs';
import { AuthApiService } from '../../features/auth/data-access/auth-api.service';
import { UserResponse } from '../../features/auth/data-access/auth.models';
import { AuthSessionService } from '../../features/auth/data-access/auth-session.service';

type ProfileState =
  | { status: 'loading' }
  | { status: 'ready'; user: UserResponse }
  | { status: 'error' };

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [RouterLink, Button],
  templateUrl: './dashboard.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class DashboardComponent {
  private readonly authApi = inject(AuthApiService);
  private readonly session = inject(AuthSessionService);
  private readonly restoredUser = this.session.user();
  private readonly refreshProfile = new Subject<void>();

  readonly profileState = toSignal(
    this.refreshProfile.pipe(
      startWith(undefined),
      switchMap(() => this.authApi.getCurrentUser().pipe(
        map((user): ProfileState => ({ status: 'ready', user })),
        catchError(() => of<ProfileState>({ status: 'error' }))
      ))
    ),
    {
      initialValue: this.restoredUser
        ? { status: 'ready', user: this.restoredUser }
        : { status: 'loading' }
    }
  );

  retry(): void {
    this.refreshProfile.next();
  }
}
