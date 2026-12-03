import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { DashboardAssessmentSummary } from '../learner-dashboard.models';
import { DashboardAssessmentHistoryComponent } from './dashboard-assessment-history.component';

const SUMMARY: DashboardAssessmentSummary = {
  assessmentId: 501,
  targetJobId: 1,
  targetJobTitle: 'DevOps Engineer',
  completedAt: '2026-12-01T10:00:00Z',
  questionCount: 12,
  overallScorePercent: 62.5,
  overallReadinessIndex: 0.55,
  criticalGapsCount: 1,
  moderateGapsCount: 2,
  metBenchmarksCount: 3,
};

describe('DashboardAssessmentHistoryComponent', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [DashboardAssessmentHistoryComponent],
      providers: [provideRouter([])],
    });
  });

  function render(assessments: readonly DashboardAssessmentSummary[], total: number): HTMLElement {
    const fixture = TestBed.createComponent(DashboardAssessmentHistoryComponent);
    fixture.componentRef.setInput('assessments', assessments);
    fixture.componentRef.setInput('totalCount', total);
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  it('renders one ledger row per assessment with readiness and gap counts', () => {
    const element = render([SUMMARY], 4);
    const rows = element.querySelectorAll('tbody tr');
    expect(rows.length).toBe(1);
    const content = rows[0].textContent ?? '';
    expect(content).toContain('DevOps Engineer');
    expect(content).toContain('55%');
    expect(content).toContain('63%');
    expect(content).toContain('1');
    expect(content).toContain('2');
    expect(content).toContain('3');
    expect(element.textContent).toContain('4 completed · showing 1 most recent');
  });

  it('links each row to the diagnostic report', () => {
    const element = render([SUMMARY], 1);
    expect(element.querySelector('a[href="/assessments/501/results"]')).not.toBeNull();
  });

  it('renders an empty table body when no assessments are available', () => {
    const element = render([], 0);
    expect(element.querySelectorAll('tbody tr').length).toBe(0);
  });
});
