import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '../../../environments/environment';
import { AssessmentSessionApiService } from './assessment-session-api.service';

describe('AssessmentSessionApiService', () => {
  let service: AssessmentSessionApiService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(AssessmentSessionApiService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('starts an assessment with the selected target profession', () => {
    let response: unknown;
    service.start(8).subscribe((session) => (response = session));

    const request = http.expectOne(`${environment.apiUrl}/assessments/start`);
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({ jobId: 8 });
    request.flush(sessionResponse());

    expect(response).toEqual(jasmine.objectContaining({
      assessmentId: 52,
      jobId: 8,
      questionBudget: 1,
      status: 'IN_PROGRESS',
    }));
  });

  it('autosaves selected options through the learner answer endpoint', () => {
    let savedAt = '';
    service.saveAnswer(52, { questionId: 901, selectedOptionIds: [1, 3] })
      .subscribe((response) => (savedAt = response.savedAt));

    const request = http.expectOne(`${environment.apiUrl}/assessments/sessions/52/answers`);
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toEqual({
      questionId: 901,
      selectedOptionIds: [1, 3],
    });
    request.flush({
      questionId: 901,
      selectedOptionIds: [1, 3],
      savedAt: '2026-12-01T10:00:00Z',
    });

    expect(savedAt).toBe('2026-12-01T10:00:00Z');
  });

  it('returns null when the learner has no in-progress session', () => {
    let hasNoSession = false;
    service.getActiveSession().subscribe((session) => (hasNoSession = session === null));

    http.expectOne(`${environment.apiUrl}/assessments/sessions/active`).flush(
      null,
      { status: 204, statusText: 'No Content' }
    );

    expect(hasNoSession).toBeTrue();
  });

  it('rejects a session response with fabricated question counts', () => {
    let contractError = '';
    service.start(8).subscribe({
      error: (error: unknown) => {
        contractError = error instanceof Error ? error.message : '';
      },
    });

    http.expectOne(`${environment.apiUrl}/assessments/start`).flush({
      ...sessionResponse(),
      questions: [],
    });

    expect(contractError).toBe('Assessment session response violated the assessment contract.');
  });

  function sessionResponse(): object {
    return {
      assessmentId: 52,
      jobId: 8,
      targetJobTitle: 'DevOps Engineer',
      status: 'IN_PROGRESS',
      startedAt: '2026-12-01T10:00:00Z',
      questionBudget: 1,
      questions: [
        {
          id: 901,
          skillId: 4,
          skillName: 'Docker',
          difficulty: 2,
          prompt: 'Which option applies?',
          options: [
            { id: 0, text: 'Option A' },
            { id: 1, text: 'Option B' },
            { id: 2, text: 'Option C' },
            { id: 3, text: 'Option D' },
          ],
          selectedOptionIds: [],
        },
      ],
    };
  }
});
