import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize } from 'rxjs';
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
import { TableModule } from 'primeng/table';
import { Tag } from 'primeng/tag';
import { FrameworkApiService } from '../../shared/data-access/framework-api.service';
import { ResourceApiService } from '../../shared/data-access/resource-api.service';
import { Skill } from '../../shared/domain/framework.models';
import {
  LearningResource,
  ResourceAccessType,
  ResourceDifficulty,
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

  readonly search = signal('');
  readonly typeFilter = signal<string>('ALL');
  readonly difficultyFilter = signal<string>('ALL');
  readonly statusFilter = signal<string>('ALL');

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

  readonly typeFilterOptions = [
    { label: 'All Types', value: 'ALL' },
    ...this.typeOptions.map((o) => ({ label: o.label, value: o.value as string })),
  ];

  readonly difficultyFilterOptions = [
    { label: 'All Levels', value: 'ALL' },
    ...this.difficultyOptions.map((o) => ({ label: o.label, value: o.value as string })),
  ];

  readonly statusFilterOptions = [
    { label: 'All Statuses', value: 'ALL' },
    { label: 'Active', value: 'ACTIVE' },
    { label: 'Archived', value: 'ARCHIVED' },
  ];

  readonly activeSkills = computed(() => this.skills().filter((s) => s.active));

  readonly filteredResources = computed(() => {
    const term = this.search().trim().toLowerCase();
    const type = this.typeFilter();
    const difficulty = this.difficultyFilter();
    const status = this.statusFilter();

    return this.resources().filter((resource) => {
      const matchesType = type === 'ALL' || resource.type === type;
      const matchesDifficulty = difficulty === 'ALL' || resource.difficulty === difficulty;
      const matchesStatus =
        status === 'ALL' ||
        (status === 'ACTIVE' && resource.active) ||
        (status === 'ARCHIVED' && !resource.active);

      if (!matchesType || !matchesDifficulty || !matchesStatus) return false;
      if (!term) return true;

      return (
        resource.title.toLowerCase().includes(term) ||
        resource.provider.toLowerCase().includes(term) ||
        (resource.description ?? '').toLowerCase().includes(term) ||
        resource.skills.some((s) => s.name.toLowerCase().includes(term))
      );
    });
  });

  readonly isFiltered = computed(
    () =>
      this.search().length > 0 ||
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
    this.reload();
  }

  reload(): void {
    this.loading.set(true);
    let pending = 2;
    const settle = (): void => {
      pending -= 1;
      if (pending === 0) {
        this.loading.set(false);
      }
    };

    this.api
      .adminResources()
      .pipe(takeUntilDestroyed(this.destroyRef), finalize(settle))
      .subscribe({
        next: (value) => this.resources.set(value),
        error: (error) => this.fail(error),
      });

    this.frameworkApi
      .skills()
      .pipe(takeUntilDestroyed(this.destroyRef), finalize(settle))
      .subscribe({
        next: (value) => this.skills.set(value),
        error: (error) => this.fail(error),
      });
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
