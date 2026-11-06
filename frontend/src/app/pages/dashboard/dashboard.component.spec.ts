import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { environment } from '../../../environments/environment';
import { AuthSessionService } from '../../features/auth/data-access/auth-session.service';
import { DashboardComponent } from './dashboard.component';

describe('DashboardComponent', () => {
  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      imports: [DashboardComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])]
    });
    TestBed.inject(AuthSessionService).start({
      token: 'signed-token',
      tokenType: 'Bearer',
      expiresInSeconds: 3600,
      user: {
        id: 42,
        email: 'candidate@engineering.org',
        fullName: 'Candidate User',
        role: 'LEARNER',
        targetJobId: null
      }
    });
  });

  afterEach(() => {
    TestBed.inject(HttpTestingController).verify();
    sessionStorage.clear();
  });

  it('loads and renders the protected user profile', () => {
    const fixture = TestBed.createComponent(DashboardComponent);
    fixture.detectChanges();
    const request = TestBed.inject(HttpTestingController).expectOne(
      `${environment.apiUrl}/users/me`
    );
    request.flush({
      id: 42,
      email: 'candidate@engineering.org',
      fullName: 'Candidate User',
      role: 'LEARNER',
      targetJobId: null
    });
    fixture.detectChanges();

    const content = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(content).toContain('Welcome back, Candidate User.');
    expect(content).toContain('candidate@engineering.org');
  });

  it('shows an explicit error state and retries the profile request', () => {
    const fixture = TestBed.createComponent(DashboardComponent);
    fixture.detectChanges();
    const http = TestBed.inject(HttpTestingController);
    http.expectOne(`${environment.apiUrl}/users/me`).flush(
      { title: 'Service unavailable' },
      { status: 503, statusText: 'Service Unavailable' }
    );
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Profile unavailable');

    fixture.componentInstance.retry();
    http.expectOne(`${environment.apiUrl}/users/me`).flush({
      id: 42,
      email: 'candidate@engineering.org',
      fullName: 'Candidate User',
      role: 'LEARNER',
      targetJobId: null
    });
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain(
      'Welcome back, Candidate User.'
    );
  });
});
