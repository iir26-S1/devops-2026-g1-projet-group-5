import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormControl, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { PrimeTemplate } from 'primeng/api';
import { Button, ButtonDirective } from 'primeng/button';
import { IconField } from 'primeng/iconfield';
import { InputIcon } from 'primeng/inputicon';
import { InputText } from 'primeng/inputtext';
import { Select } from 'primeng/select';
import { Skeleton } from 'primeng/skeleton';
import { TableModule } from 'primeng/table';
import { Subject, catchError, forkJoin, map, merge, of, shareReplay, startWith, switchMap } from 'rxjs';
import { FrameworkApiService } from '../../shared/data-access/framework-api.service';
import { QuestionApiService } from '../../shared/data-access/question-api.service';
import { COMPETENCY_LEVEL_METADATA, CompetencyLevel } from '../../shared/domain/competency.types';
import { Skill } from '../../shared/domain/framework.models';
import { AdminQuestion } from '../../shared/domain/question.models';
import { SkillLevelIndicatorComponent } from '../../shared/domain/skill-level/skill-level-indicator.component';
import { EmptyStateComponent } from '../../shared/ui/empty-state/empty-state.component';
import { ErrorStateComponent } from '../../shared/ui/error-state/error-state.component';
import { PageHeaderComponent } from '../../shared/ui/page-header/page-header.component';

type BankState =
  | { kind: 'loading' }
  | { kind: 'error' }
  | { kind: 'ready'; questions: AdminQuestion[]; skills: Skill[] };

@Component({
  selector: 'app-question-bank',
  standalone: true,
  imports: [
    RouterLink, ReactiveFormsModule, PrimeTemplate, Button, ButtonDirective, IconField, InputIcon, InputText,
    Select, Skeleton, TableModule, SkillLevelIndicatorComponent, PageHeaderComponent, EmptyStateComponent,
    ErrorStateComponent,
  ],
  templateUrl: './question-bank.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class QuestionBankComponent {
  private readonly api = inject(QuestionApiService);
  private readonly skills = inject(FrameworkApiService).skills().pipe(shareReplay(1));
  private readonly refresh = new Subject<void>();

  readonly levels = Object.values(COMPETENCY_LEVEL_METADATA);
  readonly filters = new FormGroup({
    skillId: new FormControl<number | null>(null),
    difficulty: new FormControl<CompetencyLevel | null>(null),
  });
  readonly search = signal('');
  readonly skillOptions = signal<Skill[]>([]);
  readonly state = toSignal(
    merge(this.filters.valueChanges, this.refresh).pipe(
      startWith(undefined),
      switchMap(() => {
        const { skillId, difficulty } = this.filters.getRawValue();
        return forkJoin({ questions: this.api.list(skillId, difficulty), skills: this.skills }).pipe(
          map((result): BankState => {
            this.skillOptions.set(result.skills);
            return { kind: 'ready', ...result };
          }),
          catchError(() => of<BankState>({ kind: 'error' })),
          startWith({ kind: 'loading' } satisfies BankState),
        );
      }),
    ),
    { initialValue: { kind: 'loading' } satisfies BankState },
  );
  readonly skillsById = computed(() => {
    const state = this.state();
    return new Map(state.kind === 'ready' ? state.skills.map((skill) => [skill.id, skill.name]) : []);
  });
  readonly visibleQuestions = computed(() => {
    const state = this.state();
    const term = this.search().trim().toLowerCase();
    return state.kind === 'ready'
      ? state.questions.filter((question) => question.prompt.toLowerCase().includes(term))
      : [];
  });

  retry(): void {
    this.refresh.next();
  }
}
