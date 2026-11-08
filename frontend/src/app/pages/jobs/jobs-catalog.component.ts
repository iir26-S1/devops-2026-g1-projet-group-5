import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { Button } from 'primeng/button';
import { Tag } from 'primeng/tag';
import { Subject, catchError, map, of, startWith, switchMap } from 'rxjs';
import { FrameworkApiService } from '../../shared/data-access/framework-api.service';
import { Job } from '../../shared/domain/framework.models';
import { EmptyStateComponent } from '../../shared/ui/empty-state/empty-state.component';
import { ErrorStateComponent } from '../../shared/ui/error-state/error-state.component';
import { PageHeaderComponent } from '../../shared/ui/page-header/page-header.component';

export type CatalogState =
  | { status: 'loading' }
  | { status: 'ready'; jobs: Job[] }
  | { status: 'error'; message: string };

@Component({
  selector: 'app-jobs-catalog',
  standalone: true,
  imports: [
    RouterLink,
    Button,
    Tag,
    PageHeaderComponent,
    EmptyStateComponent,
    ErrorStateComponent,
  ],
  templateUrl: './jobs-catalog.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class JobsCatalogComponent {
  private readonly frameworkApi = inject(FrameworkApiService);
  private readonly refreshTrigger = new Subject<void>();

  readonly state = toSignal(
    this.refreshTrigger.pipe(
      startWith(undefined),
      switchMap(() =>
        this.frameworkApi.publicJobs().pipe(
          map((jobs): CatalogState => ({ status: 'ready', jobs })),
          catchError(() =>
            of<CatalogState>({
              status: 'error',
              message: 'Unable to load the profession catalog. Please verify your connection and try again.',
            })
          )
        )
      )
    ),
    { initialValue: { status: 'loading' } as CatalogState }
  );

  retry(): void {
    this.refreshTrigger.next();
  }
}

