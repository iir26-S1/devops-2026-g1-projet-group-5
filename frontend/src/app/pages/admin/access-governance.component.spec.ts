import { HttpErrorResponse } from '@angular/common/http';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { ComponentFixture, fakeAsync, TestBed, tick } from '@angular/core/testing';
import { ConfirmationService } from 'primeng/api';
import { of, Subject, throwError } from 'rxjs';
import { AccessGovernanceApiService } from '../../shared/data-access/access-governance-api.service';
import { AdminUser, AdminUserPage } from '../../shared/domain/access-governance.models';
import { AccessGovernanceComponent } from './access-governance.component';

describe('AccessGovernanceComponent', () => {
  const learner: AdminUser = {
    id: 2,
    email: 'learner@skillgap.io',
    fullName: 'Learner One',
    role: 'LEARNER',
    version: 0,
    targetJobId: null,
  };
  const emptyAuditPage = {
    content: [],
    page: 0,
    size: 20,
    totalElements: 0,
    totalPages: 0,
    last: true,
  };
  const userPage = (user: AdminUser): AdminUserPage => ({
    content: [user],
    page: 0,
    size: 20,
    totalElements: 1,
    totalPages: 1,
    last: true,
  });

  let fixture: ComponentFixture<AccessGovernanceComponent>;
  let component: AccessGovernanceComponent;
  let api: jasmine.SpyObj<AccessGovernanceApiService>;
  let confirmation: jasmine.SpyObj<ConfirmationService>;

  beforeEach(async () => {
    sessionStorage.clear();
    api = jasmine.createSpyObj<AccessGovernanceApiService>(
      'AccessGovernanceApiService',
      ['users', 'updateRole', 'auditLogs']
    );
    confirmation = jasmine.createSpyObj<ConfirmationService>('ConfirmationService', ['confirm']);
    api.users.and.returnValue(of(userPage(learner)));
    api.auditLogs.and.returnValue(of(emptyAuditPage));

    await TestBed.configureTestingModule({
      imports: [AccessGovernanceComponent],
      providers: [
        provideNoopAnimations(),
        { provide: AccessGovernanceApiService, useValue: api },
        { provide: ConfirmationService, useValue: confirmation },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(AccessGovernanceComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  afterEach(() => sessionStorage.clear());

  it('loads the user directory and audit history', () => {
    expect(api.users).toHaveBeenCalledWith(0, 20, '', null);
    expect(api.auditLogs).toHaveBeenCalledWith(0, 20);
    expect(fixture.nativeElement.textContent).toContain('Learner One');
  });

  it('confirms a promotion and refreshes users and audit history', () => {
    api.updateRole.and.returnValue(of({ ...learner, role: 'ADMIN', version: 1 }));

    component.confirmRoleChange(learner);
    const request = confirmation.confirm.calls.mostRecent().args[0];
    request.accept?.();
    fixture.detectChanges();

    expect(api.updateRole).toHaveBeenCalledWith(2, { role: 'ADMIN', expectedVersion: 0 });
    expect(api.users).toHaveBeenCalledTimes(2);
    expect(api.auditLogs).toHaveBeenCalledTimes(2);
    expect(fixture.nativeElement.textContent).toContain(
      'Role updated. Existing sessions for this user have been invalidated.'
    );
  });

  it('keeps the loaded directory visible when a stale update conflicts', () => {
    api.updateRole.and.returnValue(throwError(() => new HttpErrorResponse({
      status: 409,
      error: { detail: 'The user was modified by another request. Refresh and try again.' },
    })));

    component.confirmRoleChange(learner);
    confirmation.confirm.calls.mostRecent().args[0].accept?.();
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Learner One');
    expect(fixture.nativeElement.textContent).toContain('Role update failed');
    expect(fixture.nativeElement.textContent).toContain('The user was modified by another request.');
  });

  it('ignores an older search response that resolves after the latest query', fakeAsync(() => {
    const first = new Subject<AdminUserPage>();
    const second = new Subject<AdminUserPage>();
    api.users.calls.reset();
    api.users.and.returnValues(first, second);

    component.loadUsers();
    component.searchControl.setValue('latest');
    tick(300);
    second.next(userPage({ ...learner, id: 3, fullName: 'Latest Result' }));
    first.next(userPage({ ...learner, id: 4, fullName: 'Stale Result' }));
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Latest Result');
    expect(fixture.nativeElement.textContent).not.toContain('Stale Result');
  }));
});
