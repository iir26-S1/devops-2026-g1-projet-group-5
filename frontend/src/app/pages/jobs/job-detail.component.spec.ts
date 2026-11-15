import { HttpErrorResponse } from '@angular/common/http';
import { WritableSignal, signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, Router, convertToParamMap, provideRouter } from '@angular/router';
import { Confirmation, ConfirmationService } from 'primeng/api';
import { BehaviorSubject, of, throwError } from 'rxjs';
import { AuthApiService } from '../../features/auth/data-access/auth-api.service';
import { AuthSessionService } from '../../features/auth/data-access/auth-session.service';
import { UserResponse, UserRole } from '../../features/auth/data-access/auth.models';
import { FrameworkApiService } from '../../shared/data-access/framework-api.service';
import { JobDetail } from '../../shared/domain/framework.models';
import { JobDetailComponent } from './job-detail.component';

describe('JobDetailComponent', () => {
  let fixture: ComponentFixture<JobDetailComponent>;
  let component: JobDetailComponent;
  let frameworkApiSpy: jasmine.SpyObj<FrameworkApiService>;
  let authApiSpy: jasmine.SpyObj<AuthApiService>;
  let sessionUpdateUserSpy: jasmine.Spy<(user: UserResponse) => void>;
  let confirmationSpy: jasmine.SpyObj<ConfirmationService>;
  let router: Router;
  let paramMapSubject: BehaviorSubject<ReturnType<typeof convertToParamMap>>;
  let sessionUser: WritableSignal<UserResponse | null>;
  let sessionAuthenticated: WritableSignal<boolean>;
  let sessionRole: WritableSignal<UserRole | null>;

  const mockJob: JobDetail = {
    id: 1,
    title: 'DevOps Engineer',
    description: 'Platform and CI/CD operations.',
    category: 'Platform',
    active: true,
    skills: [
      { skillId: 10, name: 'Docker', targetLevel: 4 },
      { skillId: 11, name: 'Kubernetes', targetLevel: 3 },
    ],
  };

  const mockLearner: UserResponse = {
    id: 42,
    email: 'learner@skillgap.io',
    fullName: 'Learner User',
    role: 'LEARNER',
    targetJobId: null,
  };

  beforeEach(async () => {
    paramMapSubject = new BehaviorSubject(convertToParamMap({ id: '1' }));
    frameworkApiSpy = jasmine.createSpyObj<FrameworkApiService>('FrameworkApiService', ['getJob']);
    authApiSpy = jasmine.createSpyObj<AuthApiService>('AuthApiService', ['setTargetJob']);
    confirmationSpy = jasmine.createSpyObj<ConfirmationService>('ConfirmationService', ['confirm']);
    sessionUser = signal<UserResponse | null>(mockLearner);
    sessionAuthenticated = signal(true);
    sessionRole = signal<UserRole | null>('LEARNER');
    sessionUpdateUserSpy = jasmine.createSpy('updateUser');
    sessionUpdateUserSpy.and.callFake((user) => sessionUser.set(user));

    const sessionStub: Pick<AuthSessionService, 'authenticated' | 'role' | 'user' | 'updateUser'> = {
      authenticated: sessionAuthenticated.asReadonly(),
      role: sessionRole.asReadonly(),
      user: sessionUser.asReadonly(),
      updateUser: sessionUpdateUserSpy,
    };

    frameworkApiSpy.getJob.and.returnValue(of(mockJob));

    await TestBed.configureTestingModule({
      imports: [JobDetailComponent],
      providers: [
        provideRouter([]),
        {
          provide: ActivatedRoute,
          useValue: {
            paramMap: paramMapSubject.asObservable(),
            snapshot: { paramMap: convertToParamMap({ id: '1' }) },
          },
        },
        { provide: FrameworkApiService, useValue: frameworkApiSpy },
        { provide: AuthApiService, useValue: authApiSpy },
        { provide: AuthSessionService, useValue: sessionStub },
        { provide: ConfirmationService, useValue: confirmationSpy },
      ],
    }).compileComponents();

    router = TestBed.inject(Router);
    spyOn(router, 'navigate');

    fixture = TestBed.createComponent(JobDetailComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('loads and renders profession details and expected competency levels', () => {
    expect(frameworkApiSpy.getJob).toHaveBeenCalledWith(1);
    const el: HTMLElement = fixture.nativeElement;

    expect(component.state().status).toBe('ready');
    expect(el.textContent).toContain('DevOps Engineer');
    expect(el.textContent).toContain('Platform and CI/CD operations.');
    expect(el.textContent).toContain('Docker');
    expect(el.textContent).toContain('L4');
    expect(el.textContent).toContain('Kubernetes');
    expect(el.textContent).toContain('L3');
  });

  it('rejects invalid non-numeric route parameters without calling the API', () => {
    frameworkApiSpy.getJob.calls.reset();
    component.loadJob('invalid-id');
    fixture.detectChanges();

    expect(frameworkApiSpy.getJob).not.toHaveBeenCalled();
    expect(component.state().status).toBe('not-found');
    expect(fixture.nativeElement.textContent).toContain('Invalid profession identifier');
  });

  it('rejects negative or zero route parameters without calling the API', () => {
    frameworkApiSpy.getJob.calls.reset();
    component.loadJob('-5');
    fixture.detectChanges();

    expect(frameworkApiSpy.getJob).not.toHaveBeenCalled();
    expect(component.state().status).toBe('not-found');
  });

  it('renders not-found state when API returns 404', () => {
    frameworkApiSpy.getJob.and.returnValue(
      throwError(() => new HttpErrorResponse({ status: 404 }))
    );

    component.loadJob('999');
    fixture.detectChanges();

    expect(component.state().status).toBe('not-found');
    expect(fixture.nativeElement.textContent).toContain('Profession Not Found');
  });

  it('renders error state on network failure and allows retry', () => {
    frameworkApiSpy.getJob.and.returnValue(
      throwError(() => new HttpErrorResponse({ status: 500 }))
    );

    component.loadJob('1');
    fixture.detectChanges();

    expect(component.state().status).toBe('error');
    expect(fixture.nativeElement.textContent).toContain('Profession Details Unavailable');

    frameworkApiSpy.getJob.and.returnValue(of(mockJob));
    component.retry();
    fixture.detectChanges();

    expect(component.state().status).toBe('ready');
  });

  it('renders empty competency state when profession has no skills', () => {
    frameworkApiSpy.getJob.and.returnValue(
      of({ ...mockJob, skills: [] })
    );

    component.loadJob('1');
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain(
      'No competencies are currently assigned to this profession'
    );
  });

  it('redirects unauthenticated visitor to login preserving return URL', () => {
    sessionAuthenticated.set(false);
    sessionUser.set(null);

    component.onSelectTarget();

    expect(router.navigate).toHaveBeenCalledWith(['/login'], {
      queryParams: { redirect: '/jobs/1' },
    });
    expect(authApiSpy.setTargetJob).not.toHaveBeenCalled();
  });

  it('submits target profession selection for authenticated learner', async () => {
    const updatedUser: UserResponse = { ...mockLearner, targetJobId: 1 };
    authApiSpy.setTargetJob.and.returnValue(of(updatedUser));

    component.onSelectTarget();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(authApiSpy.setTargetJob).toHaveBeenCalledWith({ jobId: 1 });
    expect(sessionUpdateUserSpy).toHaveBeenCalledWith(updatedUser);
    expect(component.selectionSuccess()).toBeTrue();
    expect(fixture.nativeElement.textContent).toContain('is now your selected target profession');
  });

  it('displays selected state when profession is already learner target', () => {
    sessionUser.set({ ...mockLearner, targetJobId: 1 });
    fixture.detectChanges();

    expect(component.isCurrentTarget()).toBeTrue();
    expect(fixture.nativeElement.textContent).toContain('Current target profession');
  });

  it('requests confirmation when replacing an existing target profession', () => {
    sessionUser.set({ ...mockLearner, targetJobId: 2 });
    fixture.detectChanges();

    component.onSelectTarget();

    expect(confirmationSpy.confirm).toHaveBeenCalled();
    expect(authApiSpy.setTargetJob).not.toHaveBeenCalled();
  });

  it('executes selection after confirmation is accepted', async () => {
    sessionUser.set({ ...mockLearner, targetJobId: 2 });
    confirmationSpy.confirm.and.callFake((conf: Confirmation) => {
      conf.accept?.();
      return confirmationSpy;
    });

    const updatedUser: UserResponse = { ...mockLearner, targetJobId: 1 };
    authApiSpy.setTargetJob.and.returnValue(of(updatedUser));

    component.onSelectTarget();
    await fixture.whenStable();

    expect(authApiSpy.setTargetJob).toHaveBeenCalledWith({ jobId: 1 });
    expect(sessionUpdateUserSpy).toHaveBeenCalledWith(updatedUser);
  });

  it('does not send API request when replacement confirmation is rejected', () => {
    sessionUser.set({ ...mockLearner, targetJobId: 2 });
    confirmationSpy.confirm.and.callFake((conf: Confirmation) => {
      conf.reject?.();
      return confirmationSpy;
    });

    component.onSelectTarget();

    expect(authApiSpy.setTargetJob).not.toHaveBeenCalled();
    expect(component.saving()).toBeFalse();
  });

  it('displays selection error when API fails and preserves profession info', async () => {
    authApiSpy.setTargetJob.and.returnValue(
      throwError(() => new HttpErrorResponse({ status: 409 }))
    );

    component.onSelectTarget();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(component.selectionError()).toContain('This profession is inactive');
    expect(component.state().status).toBe('ready');
    expect(fixture.nativeElement.textContent).toContain('DevOps Engineer');
  });
});

