import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AssessmentResultResponse } from '../assessment-results.models';
import { DashboardReadinessSummaryComponent } from './dashboard-readiness-summary.component';

const LATEST: AssessmentResultResponse = {
  assessmentId: 501,
  targetJobId: 1,
  targetJobTitle: 'DevOps Engineer',
  completedAt: '2026-12-01T10:00:00Z',
  questionCount: 12,
  overallScorePercent: 62.5,
  overallReadinessIndex: 0.55,
  atTargetCount: 1,
  criticalGapsCount: 1,
  moderateGapsCount: 0,
  metBenchmarksCount: 1,
  skillScores: [],
};

describe('DashboardReadinessSummaryComponent', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [DashboardReadinessSummaryComponent],
      providers: [provideRouter([])],
    });
  });

  function render(previous: number | null, delta: number | null): HTMLElement {
    const fixture = TestBed.createComponent(DashboardReadinessSummaryComponent);
    fixture.componentRef.setInput('latest', LATEST);
    fixture.componentRef.setInput('previousReadinessIndex', previous);
    fixture.componentRef.setInput('readinessDelta', delta);
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  it('renders an improved trend with a signed delta', () => {
    const content = render(0.3, 0.25).textContent ?? '';
    expect(content).toContain('55');
    expect(content).toContain('READINESS IMPROVED');
    expect(content).toContain('+25 PTS VS PREVIOUS');
    expect(content).toContain('Previous assessment readiness 30%');
  });

  it('renders a declined trend', () => {
    const content = render(0.7, -0.15).textContent ?? '';
    expect(content).toContain('READINESS DECLINED');
    expect(content).toContain('-15 PTS VS PREVIOUS');
  });

  it('renders a baseline state without a prior assessment', () => {
    const content = render(null, null).textContent ?? '';
    expect(content).toContain('BASELINE ASSESSMENT');
    expect(content).toContain('NO PRIOR ASSESSMENT');
    expect(content).toContain('This is your baseline assessment for DevOps Engineer.');
  });

  it('links to the full diagnostic and a new assessment run', () => {
    const element = render(0.3, 0.25);
    expect(element.querySelector('a[href="/assessments/501/results"]')).not.toBeNull();
    expect(element.querySelector('a[href="/assessments/start"]')).not.toBeNull();
  });
});
