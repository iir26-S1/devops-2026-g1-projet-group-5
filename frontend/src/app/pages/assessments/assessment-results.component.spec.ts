import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { BehaviorSubject, NEVER, Subject, of, throwError } from 'rxjs';
import { AssessmentResultsApiService } from '../../shared/data-access/assessment-results-api.service';
import { AssessmentResultResponse } from '../../shared/domain/assessment-results.models';
import { AssessmentResultsComponent } from './assessment-results.component';

describe('AssessmentResultsComponent', () => {
  let fixture: ComponentFixture<AssessmentResultsComponent>;
  let component: AssessmentResultsComponent;
  let apiSpy: jasmine.SpyObj<AssessmentResultsApiService>;
  let paramMapSubject: BehaviorSubject<ReturnType<typeof convertToParamMap>>;

  const mockResult: AssessmentResultResponse = {
    assessmentId: 1104,
    targetJobId: 4,
    targetJobTitle: 'Cloud Platform Engineer',
    completedAt: '2026-11-04T14:32:00Z',
    questionCount: 18,
    overallScorePercent: 68,
    overallReadinessIndex: 0.62,
    atTargetCount: 1,
    criticalGapsCount: 1,
    moderateGapsCount: 1,
    metBenchmarksCount: 1,
    provenance: {
      recommendationId: 'R-593',
      recommendationSource: 'ML_MODEL',
      modelStatus: 'ONLINE',
      modelVersion: 'recommender-onnx-1.1.0',
      confidenceScore: 0.86,
      summary: 'Recommendation R-593 ranks gaps by role criticality, delta magnitude, and validated prerequisite order.',
    },
    skillScores: [
      {
        skillId: 3,
        skillName: 'CI/CD reliability',
        currentLevel: 4,
        targetLevel: 4,
        gap: 0,
        severity: 'BENCHMARK_MET',
        rationale: 'Promotion, rollback, and verification met the role baseline.',
      },
      {
        skillId: 2,
        skillName: 'Infrastructure as code',
        currentLevel: 3,
        targetLevel: 4,
        gap: -1,
        severity: 'MODERATE_GAP',
        rationale: 'Module composition is sound; remote-state recovery remains inconsistent.',
      },
      {
        skillId: 1,
        skillName: 'Container orchestration',
        currentLevel: 2,
        targetLevel: 4,
        gap: -2,
        severity: 'CRITICAL_GAP',
        rationale: 'Eviction lifecycles and probe-failure diagnosis need reinforcement.',
      },
    ],
  };

  beforeEach(async () => {
    paramMapSubject = new BehaviorSubject(convertToParamMap({ id: '1104' }));
    apiSpy = jasmine.createSpyObj<AssessmentResultsApiService>('AssessmentResultsApiService', ['getResults', 'getHistory']);
    apiSpy.getResults.and.returnValue(of(mockResult));
    apiSpy.getHistory.and.returnValue(of([]));

    await TestBed.configureTestingModule({
      imports: [AssessmentResultsComponent],
      providers: [
        provideRouter([]),
        {
          provide: ActivatedRoute,
          useValue: {
            paramMap: paramMapSubject.asObservable(),
            snapshot: { paramMap: convertToParamMap({ id: '1104' }) },
          },
        },
        { provide: AssessmentResultsApiService, useValue: apiSpy },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(AssessmentResultsComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('renders diagnostic header, readiness summary, provenance, and severity-sorted rows', () => {
    const el = fixture.nativeElement as HTMLElement;
    expect(el.textContent).toContain('Cloud Platform Engineer diagnostic');
    expect(el.textContent).toContain('1 OF 3 COMPETENCIES MEET OR EXCEED TARGET');
    expect(el.textContent).toContain('1 exactly at target');
    expect(el.textContent).toContain('1 critical gaps');
    expect(el.textContent).toContain('ML Recommendation Engine');
    expect(el.textContent).toContain('Confidence: 86%');
    expect(el.textContent).toContain('Recommendation R-593');

    const headings = Array.from(el.querySelectorAll('app-competency-result-row h3')).map((h) =>
      h.textContent?.trim()
    );
    expect(headings).toEqual([
      'Container orchestration',
      'Infrastructure as code',
      'CI/CD reliability',
    ]);
  });

  it('shows not-found state on HTTP 404', () => {
    apiSpy.getResults.and.returnValue(throwError(() => new HttpErrorResponse({ status: 404 })));
    paramMapSubject.next(convertToParamMap({ id: '9999' }));
    fixture.detectChanges();

    expect(component.state().status).toBe('not-found');
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Diagnostic Report Not Found');
  });

  it('rejects non-positive assessment identifiers without calling API', () => {
    apiSpy.getResults.calls.reset();
    paramMapSubject.next(convertToParamMap({ id: 'invalid' }));
    fixture.detectChanges();

    expect(apiSpy.getResults).not.toHaveBeenCalled();
    expect(component.state().status).toBe('not-found');
  });

  it('renders fail-fast error state and supports retry on server errors', () => {
    apiSpy.getResults.and.returnValue(
      throwError(
        () =>
          new HttpErrorResponse({
            status: 503,
            error: {
              type: 'about:blank',
              title: 'Service Unavailable',
              status: 503,
              detail: 'Diagnostic scoring is temporarily unavailable.',
              instance: '/api/v1/assessments/1104/results',
            },
          })
      )
    );
    paramMapSubject.next(convertToParamMap({ id: '1104' }));
    fixture.detectChanges();

    expect(component.state().status).toBe('error');
    const el = fixture.nativeElement as HTMLElement;
    expect(el.textContent).toContain('Diagnostic Report Unavailable');
    expect(el.textContent).toContain('Diagnostic scoring is temporarily unavailable.');

    apiSpy.getResults.and.returnValue(of(mockResult));
    component.retry();
    fixture.detectChanges();
    expect(component.state().status).toBe('ready');
  });

  it('renders a ledger-shaped skeleton while results are loading', () => {
    apiSpy.getResults.and.returnValue(NEVER);
    paramMapSubject.next(convertToParamMap({ id: '1200' }));
    fixture.detectChanges();

    const el = fixture.nativeElement as HTMLElement;
    expect(component.state().status).toBe('loading');
    expect(el.querySelectorAll('p-skeleton').length).toBeGreaterThan(3);
    expect(el.textContent).toContain('Loading competency diagnostic report');
  });

  it('downloads the persisted diagnostic payload as JSON', () => {
    const createObjectUrl = spyOn(URL, 'createObjectURL').and.returnValue('blob:diagnostic-report');
    const revokeObjectUrl = spyOn(URL, 'revokeObjectURL');
    const anchorClick = spyOn(HTMLAnchorElement.prototype, 'click');

    component.downloadReport();

    expect(createObjectUrl).toHaveBeenCalled();
    expect(anchorClick).toHaveBeenCalled();
    expect(revokeObjectUrl).toHaveBeenCalledWith('blob:diagnostic-report');
  });

  it('cancels an in-flight request when the route assessment id changes', () => {
    const firstRequest = new Subject<AssessmentResultResponse>();
    const secondRequest = new Subject<AssessmentResultResponse>();
    apiSpy.getResults.and.returnValues(firstRequest.asObservable(), secondRequest.asObservable());

    paramMapSubject.next(convertToParamMap({ id: '1201' }));
    paramMapSubject.next(convertToParamMap({ id: '1202' }));

    expect(firstRequest.observed).toBeFalse();

    const newerResult: AssessmentResultResponse = {
      ...mockResult,
      assessmentId: 1202,
      targetJobTitle: 'Staff Site Reliability Engineer',
    };
    secondRequest.next(newerResult);
    secondRequest.complete();
    fixture.detectChanges();

    expect(component.state()).toEqual({ status: 'ready', result: newerResult });
  });
});

