import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { signal } from '@angular/core';
import { ConfirmationService } from 'primeng/api';
import { AppComponent } from './app.component';
import { AuthSessionService } from './features/auth/data-access/auth-session.service';
import type { UserRole } from './features/auth/data-access/auth.models';

describe('AppComponent', () => {
  let mockRoleSignal: ReturnType<typeof signal<UserRole | null>>;
  let mockUserSignal: ReturnType<typeof signal<{ fullName: string } | null>>;

  beforeEach(async () => {
    mockRoleSignal = signal<UserRole | null>(null);
    mockUserSignal = signal<{ fullName: string } | null>(null);

    await TestBed.configureTestingModule({
      imports: [AppComponent],
      providers: [
        provideRouter([]),
        provideNoopAnimations(),
        ConfirmationService,
        {
          provide: AuthSessionService,
          useValue: {
            role: mockRoleSignal,
            user: mockUserSignal,
            end: jasmine.createSpy('end'),
          },
        },
      ],
    }).compileComponents();
  });

  it('should create the app', () => {
    const fixture = TestBed.createComponent(AppComponent);
    const app = fixture.componentInstance;
    expect(app).toBeTruthy();
  });

  it(`should have the 'SkillGap' title`, () => {
    const fixture = TestBed.createComponent(AppComponent);
    const app = fixture.componentInstance;
    expect(app.title).toEqual('SkillGap');
  });

  it('should render brand logo text', () => {
    const fixture = TestBed.createComponent(AppComponent);
    fixture.detectChanges();
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('.brand-text')?.textContent).toContain('SkillGap');
  });

  it('should exclude Framework menu item for unauthenticated user', () => {
    mockRoleSignal.set(null);
    const fixture = TestBed.createComponent(AppComponent);
    fixture.detectChanges();
    const app = fixture.componentInstance;

    const labels = app.menuItems().map((item) => item.label);
    expect(labels).toContain('Home');
    expect(labels).toContain('Careers');
    expect(labels).not.toContain('Framework');
  });

  it('should include the administration menu when user is admin', () => {
    mockRoleSignal.set('ADMIN');
    const fixture = TestBed.createComponent(AppComponent);
    fixture.detectChanges();
    const app = fixture.componentInstance;

    const labels = app.menuItems().map((item) => item.label);
    const administration = app.menuItems().find((item) => item.label === 'Administration');
    const administrationLabels = administration?.items?.map((item) => item.label);
    expect(labels).toContain('Home');
    expect(labels).toContain('Administration');
    expect(administrationLabels).toContain('Users and access');
    expect(administrationLabels).toContain('Framework');
  });

  it('should render platform attribution in the footer', () => {
    const fixture = TestBed.createComponent(AppComponent);
    fixture.detectChanges();
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('footer')?.textContent).toContain('DevOps 2026 Group 5');
  });
});
