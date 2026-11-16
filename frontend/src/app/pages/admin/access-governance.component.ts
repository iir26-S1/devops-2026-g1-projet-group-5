import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { ConfirmationService } from 'primeng/api';
import { Button } from 'primeng/button';
import { InputText } from 'primeng/inputtext';
import { Paginator, PaginatorState } from 'primeng/paginator';
import { Select } from 'primeng/select';
import { Skeleton } from 'primeng/skeleton';
import { TableModule } from 'primeng/table';
import { Tag } from 'primeng/tag';
import { debounceTime, distinctUntilChanged, finalize } from 'rxjs';
import { AuthSessionService } from '../../features/auth/data-access/auth-session.service';
import { AccessGovernanceApiService } from '../../shared/data-access/access-governance-api.service';
import { AdminAuditLog, AdminUser, UserRole } from '../../shared/domain/access-governance.models';
import { EmptyStateComponent } from '../../shared/ui/empty-state/empty-state.component';
import { ErrorStateComponent } from '../../shared/ui/error-state/error-state.component';
import { PageHeaderComponent } from '../../shared/ui/page-header/page-header.component';

interface RoleFilterOption {
  label: string;
  value: UserRole | null;
}

@Component({
  selector: 'app-access-governance',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    Button,
    InputText,
    Paginator,
    Select,
    Skeleton,
    TableModule,
    Tag,
    EmptyStateComponent,
    ErrorStateComponent,
    PageHeaderComponent,
  ],
  templateUrl: './access-governance.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AccessGovernanceComponent {
  private readonly api = inject(AccessGovernanceApiService);
  private readonly session = inject(AuthSessionService);
  private readonly confirmationService = inject(ConfirmationService);
  private readonly destroyRef = inject(DestroyRef);

  readonly users = signal<AdminUser[]>([]);
  readonly auditLogs = signal<AdminAuditLog[]>([]);
  readonly usersLoading = signal(true);
  readonly auditLoading = signal(true);
  readonly changingUserId = signal<number | null>(null);
  readonly userError = signal('');
  readonly mutationError = signal('');
  readonly auditError = signal('');
  readonly notice = signal('');
  readonly userPage = signal(0);
  readonly auditPage = signal(0);
  readonly pageSize = 20;
  readonly userTotal = signal(0);
  readonly auditTotal = signal(0);
  readonly searchControl = new FormControl('', { nonNullable: true });
  readonly roleControl = new FormControl<UserRole | null>(null);
  readonly loadingRows = [0, 1, 2, 3, 4];
  readonly roleOptions: RoleFilterOption[] = [
    { label: 'All roles', value: null },
    { label: 'Administrators', value: 'ADMIN' },
    { label: 'Learners', value: 'LEARNER' },
  ];
  private userRequestId = 0;

  constructor() {
    this.searchControl.valueChanges
      .pipe(debounceTime(300), distinctUntilChanged(), takeUntilDestroyed(this.destroyRef))
      .subscribe(() => {
        this.mutationError.set('');
        this.userPage.set(0);
        this.loadUsers();
      });
    this.roleControl.valueChanges.pipe(takeUntilDestroyed(this.destroyRef)).subscribe(() => {
      this.mutationError.set('');
      this.userPage.set(0);
      this.loadUsers();
    });
    this.loadUsers();
    this.loadAuditLogs();
  }

  loadUsers(): void {
    const requestId = ++this.userRequestId;
    this.usersLoading.set(true);
    this.userError.set('');
    this.api
      .users(this.userPage(), this.pageSize, this.searchControl.value, this.roleControl.value)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => {
          if (requestId === this.userRequestId) this.usersLoading.set(false);
        })
      )
      .subscribe({
        next: (page) => {
          if (requestId !== this.userRequestId) return;
          this.users.set(page.content);
          this.userTotal.set(page.totalElements);
        },
        error: (error: unknown) => {
          if (requestId === this.userRequestId) this.userError.set(this.errorDetail(error));
        },
      });
  }

  loadAuditLogs(): void {
    this.auditLoading.set(true);
    this.auditError.set('');
    this.api
      .auditLogs(this.auditPage(), this.pageSize)
      .pipe(takeUntilDestroyed(this.destroyRef), finalize(() => this.auditLoading.set(false)))
      .subscribe({
        next: (page) => {
          this.auditLogs.set(page.content);
          this.auditTotal.set(page.totalElements);
        },
        error: (error: unknown) => this.auditError.set(this.errorDetail(error)),
      });
  }

  confirmRoleChange(user: AdminUser): void {
    const newRole: UserRole = user.role === 'ADMIN' ? 'LEARNER' : 'ADMIN';
    this.confirmationService.confirm({
      header: newRole === 'ADMIN' ? 'Grant administrator access' : 'Remove administrator access',
      message: `${user.fullName} will become ${this.roleLabel(newRole).toLowerCase()}. Their existing sessions will end immediately.`,
      icon: 'pi pi-shield',
      acceptButtonProps: { label: 'Update role', size: 'small', severity: newRole === 'ADMIN' ? 'primary' : 'danger' },
      rejectButtonProps: { label: 'Cancel', size: 'small', severity: 'secondary', outlined: true },
      accept: () => this.updateRole(user, newRole),
    });
  }

  changeUserPage(event: PaginatorState): void {
    this.mutationError.set('');
    this.userPage.set(event.page ?? 0);
    this.loadUsers();
  }

  changeAuditPage(event: PaginatorState): void {
    this.auditPage.set(event.page ?? 0);
    this.loadAuditLogs();
  }

  roleLabel(role: UserRole): string {
    return role === 'ADMIN' ? 'Administrator' : 'Learner';
  }

  isCurrentUser(user: AdminUser): boolean {
    return this.session.user()?.id === user.id;
  }

  private updateRole(user: AdminUser, role: UserRole): void {
    this.changingUserId.set(user.id);
    this.notice.set('');
    this.mutationError.set('');
    this.api
      .updateRole(user.id, { role, expectedVersion: user.version })
      .pipe(takeUntilDestroyed(this.destroyRef), finalize(() => this.changingUserId.set(null)))
      .subscribe({
        next: () => {
          this.notice.set('Role updated. Existing sessions for this user have been invalidated.');
          this.loadUsers();
          this.auditPage.set(0);
          this.loadAuditLogs();
        },
        error: (error: unknown) => {
          this.mutationError.set(this.errorDetail(error));
          if (error instanceof HttpErrorResponse && error.status === 409) this.loadUsers();
        },
      });
  }

  private errorDetail(error: unknown): string {
    if (error instanceof HttpErrorResponse && typeof error.error === 'object' && error.error !== null) {
      const problem = error.error as { detail?: string };
      if (problem.detail) return problem.detail;
    }
    return 'The governance data could not be loaded. Check your connection and try again.';
  }
}
