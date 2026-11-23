import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, FormGroup, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { ConfirmationService } from 'primeng/api';
import { Button } from 'primeng/button';
import { Dialog } from 'primeng/dialog';
import { IconField } from 'primeng/iconfield';
import { InputIcon } from 'primeng/inputicon';
import { InputNumber } from 'primeng/inputnumber';
import { InputText } from 'primeng/inputtext';
import { MultiSelect } from 'primeng/multiselect';
import { Select } from 'primeng/select';
import { TableLazyLoadEvent, TableModule } from 'primeng/table';
import { Tag } from 'primeng/tag';
import { Subject, catchError, debounceTime, of, startWith, switchMap, tap } from 'rxjs';
import { FrameworkApiService } from '../../shared/data-access/framework-api.service';
import { ResourceApiService } from '../../shared/data-access/resource-api.service';
import { Skill } from '../../shared/domain/framework.models';
import {
  LearningResource,
  ResourceAccessType,
  ResourceDifficulty,
  ResourcePageQuery,
  ResourceRequest,
  ResourceType,
} from '../../shared/domain/resource.models';
import { EmptyStateComponent } from '../../shared/ui/empty-state/empty-state.component';
import { FormFieldComponent } from '../../shared/ui/form-field/form-field.component';
import { PageHeaderComponent } from '../../shared/ui/page-header/page-header.component';

interface SelectOption<T> {
  label: string;
  value: T;
}

type ResourceStatusFilter = 'ALL' | 'ACTIVE' | 'ARCHIVED';

type ResourceSortField =
  | 'title'
  | 'provider'
  | 'type'
  | 'difficulty'
  | 'active'
  | 'estimatedHours'
  | 'verificationDate';

const SORTABLE_FIELDS: readonly ResourceSortField[] = [
  'title',
  'provider',
  'type',
  'difficulty',
  'active',
  'estimatedHours',
  'verificationDate',
];

function isSortableField(field: string): field is ResourceSortField {
  return (SORTABLE_FIELDS as readonly string[]).includes(field);
}

@Component({
  selector: 'app-resource-admin',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    ReactiveFormsModule,
    Button,
    Dialog,
    IconField,
    InputIcon,
    InputText,
    InputNumber,
    MultiSelect,
    Select,
    TableModule,
    Tag,
    PageHeaderComponent,
    FormFieldComponent,
    EmptyStateComponent,
  ],
  templateUrl: './resource-admin.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ResourceAdminComponent {
  private readonly api = inject(ResourceApiService);
  private readonly frameworkApi = inject(FrameworkApiService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly confirmationService = inject(ConfirmationService);

  readonly resources = signal<LearningResource[]>([]);
  readonly skills = signal<Skill[]>([]);
  readonly error = signal('');
  readonly notice = signal('');
  readonly loading = signal(true);
  readonly dialogOpen = signal(false);
  readonly selectedResourceId = signal<number | null>(null);

  readonly totalRecords = signal(0);
  readonly first = signal(0);
  readonly rows = signal(10);
  readonly sortField = signal<ResourceSortField>('title');
  readonly sortOrder = signal(1);

  readonly search = signal('');
  readonly typeFilter = signal<ResourceType | 'ALL'>('ALL');
  readonly difficultyFilter = signal<ResourceDifficulty | 'ALL'>('ALL');
  readonly statusFilter = signal<ResourceStatusFilter>('ALL');

  private readonly searchInput = new Subject<string>();
  private readonly pageTrigger = new Subject<void>();

  readonly loadingRows = [0, 1, 2, 3, 4];
  readonly typeOptions: SelectOption<ResourceType>[] = [
    { label: 'Course', value: 'COURSE' },
    { label: 'Video', value: 'VIDEO' },
    { label: 'Article', value: 'ARTICLE' },
    { label: 'Documentation', value: 'DOCUMENTATION' },
    { label: 'Workshop', value: 'WORKSHOP' },
  ];

  readonly difficultyOptions: SelectOption<ResourceDifficulty>[] = [
    { label: 'Beginner', value: 'BEGINNER' },
    { label: 'Intermediate', value: 'INTERMEDIATE' },
    { label: 'Advanced', value: 'ADVANCED' },
  ];

  readonly accessTypeOptions: SelectOption<ResourceAccessType>[] = [
    { label: 'Free', value: 'FREE' },
    { label: 'Open Access', value: 'OPEN_ACCESS' },
    { label: 'Registration Required', value: 'REGISTRATION_REQUIRED' },
    { label: 'Subscription', value: 'SUBSCRIPTION' },
    { label: 'Paid', value: 'PAID' },
  ];

  readonly languageOptions: SelectOption<string>[] = [
    { label: 'English', value: 'en' },
    { label: 'French', value: 'fr' },
    { label: 'Spanish', value: 'es' },
    { label: 'German', value: 'de' },
  ];

  readonly typeFilterOptions: { label: string; value: ResourceType | 'ALL' }[] = [
    { label: 'All Types', value: 'ALL' },
    ...this.typeOptions.map((o) => ({ label: o.label, value: o.value })),
  ];

  readonly difficultyFilterOptions: { label: string; value: ResourceDifficulty | 'ALL' }[] = [
    { label: 'All Levels', value: 'ALL' },
    ...this.difficultyOptions.map((o) => ({ label: o.label, value: o.value })),
  ];

  readonly statusFilterOptions: { label: string; value: ResourceStatusFilter }[] = [
    { label: 'All Statuses', value: 'ALL' },
    { label: 'Active', value: 'ACTIVE' },
    { label: 'Archived', value: 'ARCHIVED' },
  ];

  readonly activeSkills = computed(() => this.skills().filter((s) => s.active));

  readonly pageQuery = computed<ResourcePageQuery>(() => {
    const search = this.search().trim();
    const type = this.typeFilter();
    const difficulty = this.difficultyFilter();
    const status = this.statusFilter();

    return {
      page: Math.floor(this.first() / this.rows()),
      size: this.rows(),
      sort: `${this.sortField()},${this.sortOrder() === -1 ? 'desc' : 'asc'}`,
      filter: {
        search: search.length > 0 ? search : undefined,
        type: type === 'ALL' ? undefined : type,
        difficulty: difficulty === 'ALL' ? undefined : difficulty,
        active: status === 'ALL' ? undefined : status === 'ACTIVE',
      },
    };
  });

  readonly isFiltered = computed(
    () =>
      this.search().trim().length > 0 ||
      this.typeFilter() !== 'ALL' ||
      this.difficultyFilter() !== 'ALL' ||
      this.statusFilter() !== 'ALL'
  );

  readonly dialogTitle = computed(() =>
    this.selectedResourceId() === null ? 'New Learning Resource' : 'Edit Learning Resource'
  );

  readonly form = new FormGroup({
    title: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.maxLength(200)],
    }),
    url: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.pattern(/^https?:\/\/[^\s]+$/i)],
    }),
    provider: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.maxLength(120)],
    }),
    description: new FormControl('', { nonNullable: true, validators: [Validators.maxLength(1000)] }),
    type: new FormControl<ResourceType>('COURSE', { nonNullable: true, validators: [Validators.required] }),
    difficulty: new FormControl<ResourceDifficulty>('BEGINNER', {
      nonNullable: true,
      validators: [Validators.required],
    }),
    language: new FormControl('en', { nonNullable: true, validators: [Validators.required] }),
    accessType: new FormControl<ResourceAccessType>('FREE', {
      nonNullable: true,
      validators: [Validators.required],
    }),
    estimatedHours: new FormControl(1, {
      nonNullable: true,
      validators: [Validators.required, Validators.min(1), Validators.max(1000)],
    }),
    targetSkillIds: new FormControl<number[]>([], {
      nonNullable: true,
      validators: [Validators.required, Validators.minLength(1)],
    }),
  });

  constructor() {
    this.pageTrigger
      .pipe(
        startWith(undefined),
        tap(() => this.loading.set(true)),
        switchMap(() =>
          this.api.adminResources(this.pageQuery()).pipe(
            catchError((error: unknown) => {
              this.fail(error);
              return of(null);
            })
          )
        ),
        takeUntilDestroyed(this.destroyRef)
      )
      .subscribe((page) => {
        if (page) {
          this.resources.set(page.content);
          this.totalRecords.set(page.totalElements);
        }
        this.loading.set(false);
      });

    this.searchInput
      .pipe(debounceTime(250), takeUntilDestroyed(this.destroyRef))
      .subscribe(() => this.pageTrigger.next());

    this.frameworkApi
      .skills()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (value) => this.skills.set(value),
        error: (error) => this.fail(error),
      });
  }

  reload(): void {
    this.pageTrigger.next();
  }

  onLazyLoad(event: TableLazyLoadEvent): void {
    const first = typeof event.first === 'number' ? event.first : this.first();
    const rows = typeof event.rows === 'number' && event.rows > 0 ? event.rows : this.rows();
    const sortField =
      typeof event.sortField === 'string' && isSortableField(event.sortField)
        ? event.sortField
        : this.sortField();
    const sortOrder =
      typeof event.sortOrder === 'number' && event.sortOrder !== 0
        ? event.sortOrder
        : this.sortOrder();

    const changed =
      first !== this.first() ||
      rows !== this.rows() ||
      sortField !== this.sortField() ||
      sortOrder !== this.sortOrder();

    this.first.set(first);
    this.rows.set(rows);
    this.sortField.set(sortField);
    this.sortOrder.set(sortOrder);

    if (changed) {
      this.reload();
    }
  }

  openResource(resource?: LearningResource): void {
    this.selectedResourceId.set(resource?.id ?? null);
    this.form.reset({
      title: resource?.title ?? '',
      url: resource?.url ?? '',
      provider: resource?.provider ?? '',
      description: resource?.description ?? '',
      type: resource?.type ?? 'COURSE',
      difficulty: resource?.difficulty ?? 'BEGINNER',
      language: resource?.language ?? 'en',
      accessType: resource?.accessType ?? 'FREE',
      estimatedHours: resource?.estimatedHours ?? 1,
      targetSkillIds: resource?.skills.map((s) => s.skillId) ?? [],
    });
    this.dialogOpen.set(true);
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const value = this.form.getRawValue();
    const request: ResourceRequest = {
      title: value.title.trim(),
      url: value.url.trim(),
      provider: value.provider.trim(),
      description: value.description.trim() || null,
      type: value.type,
      difficulty: value.difficulty,
      language: value.language,
      accessType: value.accessType,
      estimatedHours: value.estimatedHours,
      targetSkillIds: value.targetSkillIds,
    };

    const id = this.selectedResourceId();
    const call = id === null ? this.api.createResource(request) : this.api.updateResource(id, request);

    call.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: () => this.saved('Learning resource saved successfully.'),
      error: (error) => this.fail(error),
    });
  }

  confirmArchive(resource: LearningResource): void {
    if (!resource.active) {
      this.toggleActive(resource);
      return;
    }

    this.confirmationService.confirm({
      message: `Archive "${resource.title}"? It will be excluded from future recommendation inferences.`,
      header: 'Confirm Archive',
      icon: 'pi pi-exclamation-triangle',
      acceptButtonProps: {
        severity: 'danger',
        size: 'small',
        label: 'Archive',
      },
      rejectButtonProps: {
        severity: 'secondary',
        outlined: true,
        size: 'small',
        label: 'Cancel',
      },
      accept: () => this.toggleActive(resource),
    });
  }

  setSearch(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.search.set(input?.value ?? '');
    this.first.set(0);
    this.searchInput.next(this.search());
  }

  setTypeFilter(value: ResourceType | 'ALL'): void {
    this.typeFilter.set(value);
    this.first.set(0);
    this.reload();
  }

  setDifficultyFilter(value: ResourceDifficulty | 'ALL'): void {
    this.difficultyFilter.set(value);
    this.first.set(0);
    this.reload();
  }

  setStatusFilter(value: ResourceStatusFilter): void {
    this.statusFilter.set(value);
    this.first.set(0);
    this.reload();
  }

  clearFilters(): void {
    this.search.set('');
    this.typeFilter.set('ALL');
    this.difficultyFilter.set('ALL');
    this.statusFilter.set('ALL');
    this.first.set(0);
    this.reload();
  }

  getTypeLabel(type: ResourceType): string {
    return this.typeOptions.find((o) => o.value === type)?.label ?? type;
  }

  getDifficultyLabel(difficulty: ResourceDifficulty): string {
    return this.difficultyOptions.find((o) => o.value === difficulty)?.label ?? difficulty;
  }

  getDifficultySeverity(difficulty: ResourceDifficulty): 'success' | 'info' | 'warn' {
    switch (difficulty) {
      case 'BEGINNER':
        return 'success';
      case 'INTERMEDIATE':
        return 'info';
      case 'ADVANCED':
        return 'warn';
      default:
        return 'info';
    }
  }

  getAccessLabel(accessType: ResourceAccessType): string {
    return this.accessTypeOptions.find((o) => o.value === accessType)?.label ?? accessType;
  }

  private toggleActive(resource: LearningResource): void {
    this.api
      .setResourceActive(resource.id, { active: !resource.active })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => this.saved('Resource status updated.'),
        error: (error) => this.fail(error),
      });
  }

  private saved(message: string): void {
    this.notice.set(message);
    this.error.set('');
    this.dialogOpen.set(false);
    this.reload();
  }

  private fail(error: unknown): void {
    if (error instanceof HttpErrorResponse && error.error) {
      if (typeof error.error === 'object' && error.error !== null) {
        const problem = error.error as { detail?: string; title?: string };
        if (problem.detail) {
          this.error.set(problem.detail);
          return;
        }
        if (problem.title) {
          this.error.set(problem.title);
          return;
        }
      } else if (typeof error.error === 'string') {
        this.error.set(error.error);
        return;
      }
    }
    this.error.set(
      error instanceof Error
        ? error.message
        : 'The request failed. Check your network or authorization and retry.'
    );
  }
}
