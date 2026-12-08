import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { LearningPathComponent } from './learning-path.component';
import { environment } from '../../../environments/environment';

const ENDPOINT = `${environment.apiUrl}/learners/me/learning-path`;

function readyPayload() {
  return {
    learnerId: 7,
    recommendationSource: 'ML_MODEL',
    modelStatus: 'ONLINE',
    modelVersion: 'sha256:d0aed7c64e68',
    recommendations: [
      {
        courseId: '2',
        title: 'DevOps Fundamentals',
        provider: 'Advancing Women in Tech',
        targetSkillId: 1,
        estimatedHours: 10,
        difficulty: 'BEGINNER',
        confidenceScore: 0.6471,
      },
    ],
  };
}

function unavailable(): HttpErrorResponse {
  return new HttpErrorResponse({
    status: 503,
    statusText: 'Service Unavailable',
    error: {
      type: 'about:blank',
      title: 'Service Unavailable',
      status: 503,
      detail: 'The recommendation engine is currently unavailable. Please retry later.',
      instance: '/api/v1/learners/me/learning-path',
    },
  });
}

describe('LearningPathComponent', () => {
  let fixture: ComponentFixture<LearningPathComponent>;
  let httpMock: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [LearningPathComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();

    fixture = TestBed.createComponent(LearningPathComponent);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  function text(): string {
    return (fixture.nativeElement as HTMLElement).textContent ?? '';
  }

  function retryButton(): HTMLButtonElement | null {
    const buttons = (fixture.nativeElement as HTMLElement).querySelectorAll('button');
    return (
      Array.from(buttons).find((button) =>
        (button.textContent ?? '').toLowerCase().includes('try again')
      ) ?? null
    );
  }

  it('renders the unavailable state with a retry action', () => {
    fixture.detectChanges();
    httpMock.expectOne(ENDPOINT).flush(unavailable().error, { status: 503, statusText: 'Service Unavailable' });
    fixture.detectChanges();

    expect(text()).toContain('Recommendation Engine Unavailable');
    expect(retryButton()).not.toBeNull();
  });

  it('never shows model provenance while unavailable', () => {
    fixture.detectChanges();
    httpMock.expectOne(ENDPOINT).flush(unavailable().error, { status: 503, statusText: 'Service Unavailable' });
    fixture.detectChanges();

    const html = (fixture.nativeElement as HTMLElement).innerHTML;
    expect(html).not.toContain('ML_MODEL');
    expect(html).not.toContain('RULE_ENGINE');
    expect(html).not.toContain('sha256:');
  });

  it('never renders substitute course content while unavailable', () => {
    fixture.detectChanges();
    httpMock.expectOne(ENDPOINT).flush(unavailable().error, { status: 503, statusText: 'Service Unavailable' });
    fixture.detectChanges();

    expect(text()).not.toContain('Recommended courses');
    expect(fixture.componentInstance.courses().length).toBe(0);
    expect(fixture.componentInstance.provenance()).toBeNull();
  });

  it('issues a fresh request when retry is clicked', () => {
    fixture.detectChanges();
    httpMock.expectOne(ENDPOINT).flush(unavailable().error, { status: 503, statusText: 'Service Unavailable' });
    fixture.detectChanges();

    retryButton()?.click();
    fixture.detectChanges();

    const retried = httpMock.expectOne(ENDPOINT);
    expect(retried.request.method).toBe('POST');
    retried.flush(readyPayload());
    fixture.detectChanges();

    expect(text()).toContain('DevOps Fundamentals');
  });

  it('returns to the normal display once the service recovers', () => {
    fixture.detectChanges();
    httpMock.expectOne(ENDPOINT).flush(unavailable().error, { status: 503, statusText: 'Service Unavailable' });
    fixture.detectChanges();
    expect(fixture.componentInstance.state().status).toBe('unavailable');

    fixture.componentInstance.retry();
    httpMock.expectOne(ENDPOINT).flush(readyPayload());
    fixture.detectChanges();

    expect(fixture.componentInstance.state().status).toBe('ready');
    expect(text()).toContain('Advancing Women in Tech');
    expect(text()).toContain('SKILL #1');
  });

  it('shows provenance only from a real successful response', () => {
    fixture.detectChanges();
    httpMock.expectOne(ENDPOINT).flush(readyPayload());
    fixture.detectChanges();

    expect(fixture.componentInstance.provenance()?.recommendationSource).toBe('ML_MODEL');
    expect(text()).toContain('ML Recommendation Engine');
    expect(text()).toContain('sha256:d0aed7c64e68');
  });

  it('keeps a missing assessment as a business conflict, not an outage', () => {
    fixture.detectChanges();
    httpMock.expectOne(ENDPOINT).flush(
      {
        status: 409,
        title: 'Conflict',
        detail: 'No assessed skill levels exist for learner 7',
      },
      { status: 409, statusText: 'Conflict' }
    );
    fixture.detectChanges();

    expect(fixture.componentInstance.state().status).toBe('conflict');
    expect(text()).toContain('Assessment Required');
    expect(text()).not.toContain('Recommendation Engine Unavailable');
  });
});
