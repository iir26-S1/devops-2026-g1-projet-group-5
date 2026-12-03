import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { SkillScore } from '../assessment-results.models';
import { DashboardPrioritySkillsComponent } from './dashboard-priority-skills.component';

const CRITICAL: SkillScore = {
  skillId: 10,
  skillName: 'Docker',
  currentLevel: 2,
  targetLevel: 4,
  gap: -2,
  severity: 'CRITICAL_GAP',
  rationale: 'Container packaging not demonstrated.',
};

const MODERATE: SkillScore = {
  skillId: 11,
  skillName: 'Kubernetes',
  currentLevel: 2,
  targetLevel: 3,
  gap: -1,
  severity: 'MODERATE_GAP',
  rationale: 'Orchestration basics partially demonstrated.',
};

describe('DashboardPrioritySkillsComponent', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [DashboardPrioritySkillsComponent],
      providers: [provideRouter([])],
    });
  });

  function render(skills: readonly SkillScore[]): HTMLElement {
    const fixture = TestBed.createComponent(DashboardPrioritySkillsComponent);
    fixture.componentRef.setInput('skills', skills);
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  it('orders skills by deficit severity', () => {
    const element = render([MODERATE, CRITICAL]);
    const rows = Array.from(element.querySelectorAll('app-competency-result-row'));
    expect(rows.length).toBe(2);
    expect(rows[0].textContent).toContain('Docker');
    expect(rows[1].textContent).toContain('Kubernetes');
  });

  it('renders an explicit empty state when no gaps remain', () => {
    const content = render([]).textContent ?? '';
    expect(content).toContain('No Priority Gaps Detected');
  });

  it('links to the learning path', () => {
    const element = render([CRITICAL]);
    expect(element.querySelector('a[href="/learning-path"]')).not.toBeNull();
  });
});
