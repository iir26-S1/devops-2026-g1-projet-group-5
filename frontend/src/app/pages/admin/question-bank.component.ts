import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { PrimeTemplate } from 'primeng/api';
import { Button, ButtonDirective } from 'primeng/button';
import { InputText } from 'primeng/inputtext';
import { Select } from 'primeng/select';
import { Skeleton } from 'primeng/skeleton';
import { TableModule } from 'primeng/table';
import { Subject, catchError, forkJoin, of, startWith, switchMap } from 'rxjs';
import { FrameworkApiService } from '../../shared/data-access/framework-api.service';
import { QuestionApiService } from '../../shared/data-access/question-api.service';
import { COMPETENCY_LEVEL_METADATA } from '../../shared/domain/competency.types';
import { SkillLevelIndicatorComponent } from '../../shared/domain/skill-level/skill-level-indicator.component';
import { EmptyStateComponent } from '../../shared/ui/empty-state/empty-state.component';
import { ErrorStateComponent } from '../../shared/ui/error-state/error-state.component';
import { PageHeaderComponent } from '../../shared/ui/page-header/page-header.component';

@Component({
  selector: 'app-question-bank',
  standalone: true,
  imports: [
    RouterLink, PrimeTemplate, Button, ButtonDirective, InputText, Select, Skeleton, TableModule,
    SkillLevelIndicatorComponent, PageHeaderComponent, EmptyStateComponent, ErrorStateComponent,
  ],
  templateUrl: './question-bank.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class QuestionBankComponent {
  private readonly api = inject(QuestionApiService);
  private readonly framework = inject(FrameworkApiService);
  readonly refresh = new Subject<void>();
  readonly levels = Object.values(COMPETENCY_LEVEL_METADATA);

  readonly bank = toSignal(this.refresh.pipe(
    startWith(undefined),
    switchMap(() => forkJoin({ questions: this.api.list(), skills: this.framework.skills() }).pipe(
      catchError(() => of(null)),
      startWith(undefined),
    )),
  ));
  readonly skillNames = computed(() => new Map(
    this.bank()?.skills.map(({ id, name }): [number, string] => [id, name]) ?? []
  ));
}
