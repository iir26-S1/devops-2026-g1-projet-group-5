import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, FormGroup, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { ConfirmationService } from 'primeng/api';
import { Button } from 'primeng/button';
import { Dialog } from 'primeng/dialog';
import { IconField } from 'primeng/iconfield';
import { InputIcon } from 'primeng/inputicon';
import { InputNumber } from 'primeng/inputnumber';
import { InputText } from 'primeng/inputtext';
import { Select } from 'primeng/select';
import { TableModule } from 'primeng/table';
import { Tag } from 'primeng/tag';
import { FrameworkApiService } from '../../shared/data-access/framework-api.service';
import { CompetencyLevel } from '../../shared/domain/competency.types';
import { JobDetail, JobRequest, Skill, SkillExpectation, SkillRequest } from '../../shared/domain/framework.models';
import { EmptyStateComponent } from '../../shared/ui/empty-state/empty-state.component';
import { FormFieldComponent } from '../../shared/ui/form-field/form-field.component';
import { PageHeaderComponent } from '../../shared/ui/page-header/page-header.component';

type EditorKind = 'job' | 'skill' | 'assign' | 'level';

@Component({
  selector: 'app-framework-admin',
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
    Select,
    TableModule,
    Tag,
    PageHeaderComponent,
    FormFieldComponent,
    EmptyStateComponent,
  ],
  templateUrl: './framework-admin.component.html',
})
export class FrameworkAdminComponent {
  private readonly api = inject(FrameworkApiService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly confirmationService = inject(ConfirmationService);

  readonly jobs = signal<JobDetail[]>([]);
  readonly skills = signal<Skill[]>([]);
  readonly error = signal('');
  readonly notice = signal('');
  readonly dialogOpen = signal(false);
  readonly kind = signal<EditorKind>('job');
  readonly selectedJob = signal<JobDetail | null>(null);
  readonly selectedJobId = signal<number | null>(null);
  readonly selectedSkillId = signal<number | null>(null);
  readonly selectedSkillExpectation = signal<SkillExpectation | null>(null);

  readonly roleSearch = signal<string>('');
  readonly roleCategoryFilter = signal<string>('ALL');
  readonly roleStatusFilter = signal<string>('ALL');

  readonly skillSearch = signal<string>('');
  readonly skillCategoryFilter = signal<string>('ALL');
  readonly skillStatusFilter = signal<string>('ALL');

  readonly roleCategoryOptions = computed(() => {
    const rawCategories = this.jobs()
      .map((j) => j.category)
      .filter((c): c is string => Boolean(c && c.trim().length > 0));
    const unique = Array.from(new Set(rawCategories)).sort((a, b) => a.localeCompare(b));
    return [
      { label: 'All Categories', value: 'ALL' },
      ...unique.map((cat) => ({ label: cat, value: cat })),
    ];
  });

  readonly skillCategoryOptions = computed(() => {
    const rawCategories = this.skills()
      .map((s) => s.category)
      .filter((c): c is string => Boolean(c && c.trim().length > 0));
    const unique = Array.from(new Set(rawCategories)).sort((a, b) => a.localeCompare(b));
    return [
      { label: 'All Categories', value: 'ALL' },
      ...unique.map((cat) => ({ label: cat, value: cat })),
    ];
  });

  readonly statusFilterOptions = [
    { label: 'All Statuses', value: 'ALL' },
    { label: 'Active', value: 'ACTIVE' },
    { label: 'Archived', value: 'ARCHIVED' },
  ];

  readonly filteredJobs = computed(() => {
    const term = this.roleSearch().trim().toLowerCase();
    const cat = this.roleCategoryFilter();
    const status = this.roleStatusFilter();

    return this.jobs().filter((job) => {
      const matchesCategory =
        cat === 'ALL' || job.category.toLowerCase() === cat.toLowerCase();
      const matchesStatus =
        status === 'ALL' ||
        (status === 'ACTIVE' && job.active) ||
        (status === 'ARCHIVED' && !job.active);

      if (!matchesCategory || !matchesStatus) return false;
      if (!term) return true;

      const matchesTitle = job.title.toLowerCase().includes(term);
      const matchesDesc = (job.description || '').toLowerCase().includes(term);
      const matchesCategoryText = job.category.toLowerCase().includes(term);
      const matchesSkills = (job.skills || []).some((s) =>
        s.name.toLowerCase().includes(term)
      );

      return matchesTitle || matchesDesc || matchesCategoryText || matchesSkills;
    });
  });

  readonly filteredSkills = computed(() => {
    const term = this.skillSearch().trim().toLowerCase();
    const cat = this.skillCategoryFilter();
    const status = this.skillStatusFilter();

    return this.skills().filter((skill) => {
      const matchesCategory =
        cat === 'ALL' || skill.category.toLowerCase() === cat.toLowerCase();
      const matchesStatus =
        status === 'ALL' ||
        (status === 'ACTIVE' && skill.active) ||
        (status === 'ARCHIVED' && !skill.active);

      if (!matchesCategory || !matchesStatus) return false;
      if (!term) return true;

      const matchesName = skill.name.toLowerCase().includes(term);
      const matchesDesc = (skill.description || '').toLowerCase().includes(term);
      const matchesCategoryText = skill.category.toLowerCase().includes(term);

      return matchesName || matchesDesc || matchesCategoryText;
    });
  });

  readonly detailsForm = new FormGroup({
    name: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    category: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    description: new FormControl('', { nonNullable: true }),
  });

  readonly assignForm = new FormGroup({
    skillId: new FormControl<number | null>(null, Validators.required),
    targetLevel: new FormControl<CompetencyLevel | null>(3, [
      Validators.required,
      Validators.min(1),
      Validators.max(5),
    ]),
  });

  readonly levelForm = new FormGroup({
    targetLevel: new FormControl<CompetencyLevel>(3, {
      nonNullable: true,
      validators: [Validators.required, Validators.min(1), Validators.max(5)],
    }),
  });

  readonly dialogTitle = computed(() => {
    switch (this.kind()) {
      case 'level':
        return `Edit Level: ${this.selectedSkillExpectation()?.name ?? 'Competency'}`;
      case 'assign':
        return 'Assign Competency to Role';
      case 'skill':
        return this.selectedSkillId() !== null ? 'Edit Competency' : 'New Competency';
      case 'job':
      default:
        return this.selectedJobId() !== null ? 'Edit Profession' : 'New Profession';
    }
  });

  readonly availableSkills = computed(() =>
    this.skills().filter(
      (s) => s.active && !(this.selectedJob()?.skills ?? []).some((l) => l.skillId === s.id)
    )
  );

  constructor() {
    this.reload();
  }

  getLevelBadge(level: number | null | undefined): string {
    switch (level) {
      case 1:
        return 'L1 · Novice';
      case 2:
        return 'L2 · Advanced Beginner';
      case 3:
        return 'L3 · Competent';
      case 4:
        return 'L4 · Proficient';
      case 5:
        return 'L5 · Expert';
      default:
        return 'Select Level';
    }
  }

  reload(): void {
    this.api
      .jobs()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (v) => this.jobs.set(v),
        error: (e) => this.fail(e),
      });

    this.api
      .skills()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (v) => this.skills.set(v),
        error: (e) => this.fail(e),
      });
  }

  openJob(job?: JobDetail): void {
    this.kind.set('job');
    this.selectedJobId.set(job?.id ?? null);
    this.selectedSkillId.set(null);
    this.selectedSkillExpectation.set(null);
    this.detailsForm.setValue({
      name: job?.title ?? '',
      category: job?.category ?? '',
      description: job?.description ?? '',
    });
    this.dialogOpen.set(true);
  }

  openSkill(skill?: Skill): void {
    this.kind.set('skill');
    this.selectedSkillId.set(skill?.id ?? null);
    this.selectedJobId.set(null);
    this.selectedSkillExpectation.set(null);
    this.detailsForm.setValue({
      name: skill?.name ?? '',
      category: skill?.category ?? '',
      description: skill?.description ?? '',
    });
    this.dialogOpen.set(true);
  }

  openAssign(job: JobDetail): void {
    this.kind.set('assign');
    this.selectedJob.set(job);
    this.selectedSkillExpectation.set(null);
    this.assignForm.reset({ skillId: null, targetLevel: 3 });
    this.dialogOpen.set(true);
  }

  openEditLevel(job: JobDetail, skill: SkillExpectation): void {
    this.kind.set('level');
    this.selectedJob.set(job);
    this.selectedSkillExpectation.set(skill);
    this.levelForm.reset({ targetLevel: skill.targetLevel });
    this.dialogOpen.set(true);
  }

  saveDetails(): void {
    if (this.detailsForm.invalid) {
      return;
    }
    const v = this.detailsForm.getRawValue();

    if (this.kind() === 'job') {
      const r: JobRequest = {
        title: v.name,
        category: v.category,
        description: v.description || null,
      };
      const call =
        this.selectedJobId() === null
          ? this.api.createJob(r)
          : this.api.updateJob(this.selectedJobId()!, r);

      call.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
        next: () => this.saved('Profession saved successfully.'),
        error: (e) => this.fail(e),
      });
    } else {
      const r: SkillRequest = {
        name: v.name,
        category: v.category,
        description: v.description || null,
      };
      const call =
        this.selectedSkillId() === null
          ? this.api.createSkill(r)
          : this.api.updateSkill(this.selectedSkillId()!, r);

      call.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
        next: () => this.saved('Competency saved successfully.'),
        error: (e) => this.fail(e),
      });
    }
  }

  saveAssignment(): void {
    const v = this.assignForm.getRawValue();
    const id = this.selectedJob()?.id;

    if (
      !this.assignForm.valid ||
      id === undefined ||
      id === null ||
      v.skillId === null ||
      v.targetLevel === null
    ) {
      return;
    }

    this.api
      .assign(id, { skillId: v.skillId, targetLevel: v.targetLevel })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => this.saved('Competency assigned to profession.'),
        error: (e) => this.fail(e),
      });
  }

  saveLevel(): void {
    if (this.levelForm.invalid) {
      return;
    }
    const jobId = this.selectedJob()?.id;
    const skill = this.selectedSkillExpectation();
    const newLevel = this.levelForm.getRawValue().targetLevel;

    if (!jobId || !skill) {
      return;
    }

    this.api
      .updateLevel(jobId, skill.skillId, { targetLevel: newLevel })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => this.saved(`Target level updated to L${newLevel} for ${skill.name}.`),
        error: (e) => this.fail(e),
      });
  }

  confirmArchiveJob(job: JobDetail): void {
    if (!job.active) {
      this.toggleJob(job);
      return;
    }
    this.confirmationService.confirm({
      message: `Are you sure you want to archive "${job.title}"?`,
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
      accept: () => this.toggleJob(job),
    });
  }

  confirmArchiveSkill(skill: Skill): void {
    if (!skill.active) {
      this.toggleSkill(skill);
      return;
    }
    this.confirmationService.confirm({
      message: `Are you sure you want to archive competency "${skill.name}"?`,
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
      accept: () => this.toggleSkill(skill),
    });
  }

  confirmRemoveSkill(job: JobDetail, skillId: number, skillName: string): void {
    this.confirmationService.confirm({
      message: `Remove competency "${skillName}" from "${job.title}"?`,
      header: 'Confirm Competency Removal',
      icon: 'pi pi-exclamation-triangle',
      acceptButtonProps: {
        severity: 'danger',
        size: 'small',
        label: 'Remove',
      },
      rejectButtonProps: {
        severity: 'secondary',
        outlined: true,
        size: 'small',
        label: 'Cancel',
      },
      accept: () => this.remove(job, skillId),
    });
  }

  toggleJob(job: JobDetail): void {
    this.api
      .setJobActive(job.id, { active: !job.active })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => this.saved('Profession status updated.'),
        error: (e) => this.fail(e),
      });
  }

  toggleSkill(skill: Skill): void {
    this.api
      .setSkillActive(skill.id, { active: !skill.active })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => this.saved('Competency status updated.'),
        error: (e) => this.fail(e),
      });
  }

  remove(job: JobDetail, skillId: number): void {
    this.api
      .removeSkill(job.id, skillId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => this.saved('Competency removed from profession.'),
        error: (e) => this.fail(e),
      });
  }

  setRoleSearch(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.roleSearch.set(input?.value ?? '');
  }

  setSkillSearch(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.skillSearch.set(input?.value ?? '');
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
