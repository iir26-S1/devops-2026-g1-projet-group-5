import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { DashboardLearningPathSummary } from '../learner-dashboard.models';
import { DashboardLearningPathPanelComponent } from './dashboard-learning-path-panel.component';

const UNAVAILABLE_PATH: DashboardLearningPathSummary = {
  availability: 'UNAVAILABLE',
  statusDetail: 'Learning path generation ships with US-10 and US-11.',
  completionPercent: null,
  completedModulesCount: 0,
  totalModulesCount: 0,
  activeModules: [],
  nextMilestones: [],
};

const AVAILABLE_PATH: DashboardLearningPathSummary = {
  availability: 'AVAILABLE',
  statusDetail: 'Your path is generated from the latest diagnostic.',
  completionPercent: 40,
  completedModulesCount: 2,
  totalModulesCount: 5,
  activeModules: [
    {
      moduleId: 'module-1',
      title: 'Container fundamentals',
      skillId: 10,
      skillName: 'Docker',
      provider: 'Internal',
      difficulty: 'BEGINNER',
      completed: false,
    },
  ],
  nextMilestones: [
    {
      competencyId: 10,
      competencyName: 'Docker',
      targetLevel: 4,
      observedLevel: 2,
      completedResourcesCount: 1,
      totalResourcesCount: 3,
    },
  ],
};

describe('DashboardLearningPathPanelComponent', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [DashboardLearningPathPanelComponent],
      providers: [provideRouter([])],
    });
  });

  function render(path: DashboardLearningPathSummary): HTMLElement {
    const fixture = TestBed.createComponent(DashboardLearningPathPanelComponent);
    fixture.componentRef.setInput('path', path);
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  it('renders an explicit pending state when the path is unavailable', () => {
    const content = render(UNAVAILABLE_PATH).textContent ?? '';
    expect(content).toContain('PATH PENDING');
    expect(content).toContain('Learning path generation ships with US-10 and US-11.');
    expect(content).toContain('Not tracked');
    expect(content).toContain('0 / 0');
  });

  it('renders completion, active modules, and milestones when available', () => {
    const content = render(AVAILABLE_PATH).textContent ?? '';
    expect(content).toContain('PATH AVAILABLE');
    expect(content).toContain('40%');
    expect(content).toContain('2 / 5');
    expect(content).toContain('Container fundamentals');
    expect(content).toContain('IN PROGRESS');
    expect(content).toContain('TARGET L4');
    expect(content).toContain('1/3 RESOURCES');
  });

  it('links to the learning path route', () => {
    const element = render(UNAVAILABLE_PATH);
    expect(element.querySelector('a[href="/learning-path"]')).not.toBeNull();
  });
});
