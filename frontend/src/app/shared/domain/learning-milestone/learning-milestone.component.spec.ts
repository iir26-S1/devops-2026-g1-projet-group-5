import { ComponentFixture, TestBed } from '@angular/core/testing';
import { LearningMilestoneComponent, LearningMilestoneData } from './learning-milestone.component';

describe('LearningMilestoneComponent', () => {
  let fixture: ComponentFixture<LearningMilestoneComponent>;

  const mockMilestone: LearningMilestoneData = {
    competencyId: 101,
    competencyName: 'Container Orchestration',
    targetLevel: 4,
    observedLevel: 2,
    prerequisiteFor: ['CI/CD Pipelines', 'Cloud Architecture'],
    resources: [
      {
        courseId: 'k8s-pod-lifecycle',
        title: 'Kubernetes Pod Lifecycle & Rolling Updates',
        provider: 'Kubernetes Official Documentation',
        url: 'https://kubernetes.io/docs/concepts/workloads/pods/pod-lifecycle/',
        difficulty: 'INTERMEDIATE',
        access: 'OPEN_ACCESS',
        completed: false
      },
      {
        courseId: 'docker-fundamentals',
        title: 'Docker Production Diagnostics',
        provider: 'Linux Foundation',
        url: 'https://training.linuxfoundation.org',
        difficulty: 'BEGINNER',
        access: 'FREE',
        completed: true
      }
    ]
  };

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [LearningMilestoneComponent]
    }).compileComponents();

    fixture = TestBed.createComponent(LearningMilestoneComponent);
  });

  it('should render milestone title, prerequisites, and gap indicator when observedLevel is present', () => {
    fixture.componentRef.setInput('milestone', mockMilestone);
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('Container Orchestration');
    expect(compiled.textContent).toContain('Prerequisite for:');
    expect(compiled.textContent).toContain('CI/CD Pipelines');
    expect(compiled.textContent).toContain('Cloud Architecture');

    // Reuses SkillGapIndicatorComponent: displays delta -2 Levels
    expect(compiled.textContent).toContain('-2 Levels');
    expect(compiled.textContent).toContain('CRITICAL GAP');
  });

  it('should render SkillLevelIndicatorComponent with target variant when observedLevel is omitted', () => {
    const targetOnlyMilestone: LearningMilestoneData = {
      competencyId: 102,
      competencyName: 'Linux Kernel Scripting',
      targetLevel: 3,
      resources: []
    };

    fixture.componentRef.setInput('milestone', targetOnlyMilestone);
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('Linux Kernel Scripting');
    expect(compiled.textContent).toContain('Target:');
    expect(compiled.textContent).toContain('L3');
    expect(compiled.textContent).toContain('(Competent)');
    expect(compiled.textContent).toContain('No learning resources configured for this milestone.');
  });

  it('should generate unique scoped IDs for resource checkboxes', () => {
    fixture.componentRef.setInput('milestone', mockMilestone);
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    const checkbox1 = compiled.querySelector(
      '#milestone-101-resource-k8s-pod-lifecycle'
    ) as HTMLInputElement;
    const checkbox2 = compiled.querySelector(
      '#milestone-101-resource-docker-fundamentals'
    ) as HTMLInputElement;

    expect(checkbox1).not.toBeNull();
    expect(checkbox2).not.toBeNull();
    expect(checkbox1.checked).toBeFalse();
    expect(checkbox2.checked).toBeTrue();

    // Verify accessible labels
    expect(checkbox1.getAttribute('aria-label')).toBe(
      'Mark Kubernetes Pod Lifecycle & Rolling Updates from Kubernetes Official Documentation as completed'
    );
  });

  it('should format external links with security and accessibility attributes', () => {
    fixture.componentRef.setInput('milestone', mockMilestone);
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    const link = compiled.querySelector('a') as HTMLAnchorElement;

    expect(link).not.toBeNull();
    expect(link.getAttribute('target')).toBe('_blank');
    expect(link.getAttribute('rel')).toBe('noopener noreferrer');
    expect(link.textContent).toContain('(opens in a new tab)');
    expect(link.querySelector('i.pi-external-link')).not.toBeNull();
  });

  it('should render difficulty and access metadata with neutral styling', () => {
    fixture.componentRef.setInput('milestone', mockMilestone);
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('INTERMEDIATE');
    expect(compiled.textContent).toContain('OPEN_ACCESS');

    const badges = compiled.querySelectorAll('li span.font-mono');
    badges.forEach((b) => {
      // Ensure no alarming or decorative colors
      expect(b.classList.contains('border-red-200')).toBeFalse();
      expect(b.classList.contains('border-amber-300')).toBeFalse();
    });
  });

  it('should emit resourceToggle output when checkbox is clicked', () => {
    fixture.componentRef.setInput('milestone', mockMilestone);
    fixture.detectChanges();

    let emittedEvent: { courseId: string; completed: boolean } | undefined;
    fixture.componentInstance.resourceToggle.subscribe((event) => {
      emittedEvent = event;
    });

    const checkbox1 = fixture.nativeElement.querySelector(
      '#milestone-101-resource-k8s-pod-lifecycle'
    ) as HTMLInputElement;

    checkbox1.checked = true;
    checkbox1.dispatchEvent(new Event('change'));

    expect(emittedEvent).toEqual({
      courseId: 'k8s-pod-lifecycle',
      completed: true
    });
  });
});
