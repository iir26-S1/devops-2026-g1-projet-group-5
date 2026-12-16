import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, Subject, throwError } from 'rxjs';
import { LearningCurriculumApiService } from '../../shared/data-access/learning-curriculum-api.service';
import { LearningCurriculum } from '../../shared/domain/learning-curriculum.models';
import { LearningPathComponent } from './learning-path.component';

describe('LearningPathComponent', () => {
  let fixture: ComponentFixture<LearningPathComponent>;
  let api: jasmine.SpyObj<LearningCurriculumApiService>;

  function createCurriculum(): LearningCurriculum {
  return {
    curriculumId: 7,
    targetJobId: 2,
    targetJobTitle: 'DevOps Engineer',
    generatedAt: '2026-12-08T09:14:22Z',
    recommendationSource: 'ML_MODEL',
    modelStatus: 'ONLINE',
    modelVersion: 'sha256:d0aed7c64e68',
    completedMilestones: 1,
    totalMilestones: 2,
    progressPercentage: 50,
    milestones: [
      {
        milestoneId: 31,
        order: 1,
        resourceId: 4,
        title: 'Jenkins - From Zero to Hero Specialization',
        provider: 'Coursera',
        resourceUrl: 'https://www.coursera.org/specializations/jenkins',
        accessBadge: 'PAID',
        estimatedHours: 14,
        difficulty: 'BEGINNER',
        targetSkillId: 3,
        targetSkillName: 'CI/CD Pipelines',
        observedLevel: 1,
        targetLevel: 4,
        completed: true,
        completedAt: '2026-12-15T18:42:07Z',
      },
      {
        milestoneId: 32,
        order: 2,
        resourceId: 9,
        title: 'Kubernetes for Absolute Beginners',
        provider: 'Udemy',
        resourceUrl: 'https://www.udemy.com/course/kubernetes',
        accessBadge: 'FREE',
        estimatedHours: 6,
        difficulty: 'INTERMEDIATE',
        targetSkillId: 5,
        targetSkillName: 'Container Orchestration',
        observedLevel: null,
        targetLevel: 3,
        completed: false,
        completedAt: null,
      },
    ],
  };
  }

  beforeEach(() => {
    api = jasmine.createSpyObj<LearningCurriculumApiService>('LearningCurriculumApiService', [
      'generate',
      'getActive',
      'setMilestoneCompletion',
    ]);
    api.getActive.and.returnValue(of(createCurriculum()));

    TestBed.configureTestingModule({
      imports: [LearningPathComponent],
      providers: [provideRouter([]), { provide: LearningCurriculumApiService, useValue: api }],
    });

    fixture = TestBed.createComponent(LearningPathComponent);
  });

  function render(): HTMLElement {
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  it('renders ordered milestones with provider, badges and progress', () => {
    const compiled = render();

    expect(compiled.textContent).toContain('DevOps Engineer learning path');
    expect(compiled.textContent).toContain('STEP 1');
    expect(compiled.textContent).toContain('CI/CD Pipelines');
    expect(compiled.textContent).toContain('Coursera');
    expect(compiled.textContent).toContain('PAID');
    expect(compiled.textContent).toContain('14h est.');
    expect(compiled.textContent).toContain('1 of 2 milestones completed');
    expect(compiled.textContent).toContain('6h');

    const progressbar = compiled.querySelector('[role="progressbar"]') as HTMLElement;
    expect(progressbar.getAttribute('aria-valuenow')).toBe('50');
  });

  it('shows the most recent completion date so progress survives a new session', () => {
    const compiled = render();

    expect(compiled.textContent).toContain('Last completed 2026-12-15');
    expect(compiled.textContent).toContain('1 of 2 milestones completed');
  });

  it('omits the completion date when no milestone is completed', () => {
    api.getActive.and.returnValue(
      of({
        ...createCurriculum(),
        completedMilestones: 0,
        progressPercentage: 0,
        milestones: [
          { ...createCurriculum().milestones[0], completed: false, completedAt: null },
          createCurriculum().milestones[1],
        ],
      })
    );
    const localFixture = TestBed.createComponent(LearningPathComponent);
    localFixture.detectChanges();
    const compiled = localFixture.nativeElement as HTMLElement;

    expect(compiled.textContent).not.toContain('Last completed');
    expect(compiled.textContent).toContain('0 of 2 milestones completed');
  });

  it('records milestone completion and refreshes the overall progress', () => {
    api.setMilestoneCompletion.and.returnValue(
      of({ ...createCurriculum(), completedMilestones: 2, progressPercentage: 100 })
    );

    const compiled = render();
    const checkboxes = compiled.querySelectorAll<HTMLInputElement>('input[type="checkbox"]');
    const second = checkboxes[1];
    second.checked = true;
    second.dispatchEvent(new Event('change'));

    expect(api.setMilestoneCompletion).toHaveBeenCalledWith(32, { completed: true });
    fixture.detectChanges();
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('100%');
  });

  it('prevents another milestone save while one is in flight', () => {
    const pending = new Subject<LearningCurriculum>();
    api.setMilestoneCompletion.and.returnValue(pending);
    const compiled = render();
    const checkboxes = compiled.querySelectorAll<HTMLInputElement>('input[type="checkbox"]');
    checkboxes[0].click();
    fixture.detectChanges();
    expect(checkboxes[1].disabled).toBeTrue();
    fixture.componentInstance.toggleMilestone(32, true);
    expect(api.setMilestoneCompletion).toHaveBeenCalledTimes(1);
    pending.next(createCurriculum());
    fixture.detectChanges();
    expect(checkboxes[1].disabled).toBeFalse();
  });

  it('reports a failed milestone save without dropping the curriculum', () => {
    api.setMilestoneCompletion.and.returnValue(
      throwError(() => new HttpErrorResponse({ status: 409 }))
    );

    const compiled = render();
    const checkboxes = compiled.querySelectorAll<HTMLInputElement>('input[type="checkbox"]');
    const second = checkboxes[1];
    second.checked = true;
    second.dispatchEvent(new Event('change'));
    fixture.detectChanges();

    const rendered = fixture.nativeElement as HTMLElement;
    expect(rendered.textContent).toContain('The milestone state could not be saved. Try again.');
    expect(rendered.textContent).toContain('Milestone state was not saved.');
    expect(rendered.textContent).toContain('CI/CD Pipelines');
  });

  it('offers a generation action when no curriculum exists yet', () => {
    api.generate.and.returnValue(of(createCurriculum()));
    api.getActive.and.returnValue(throwError(() => new HttpErrorResponse({ status: 404 })));
    fixture = TestBed.createComponent(LearningPathComponent);

    const compiled = render();
    const generateButton = Array.from(compiled.querySelectorAll('button')).find((button) =>
      button.textContent?.includes('Generate learning path')
    );
    expect(generateButton).toBeDefined();

    generateButton?.click();
    fixture.detectChanges();

    expect(api.generate).toHaveBeenCalledWith(10);
    expect((fixture.nativeElement as HTMLElement).textContent).toContain(
      'DevOps Engineer learning path'
    );
  });

  it('renders the empty state when the learner has no active curriculum', () => {
    api.getActive.and.returnValue(throwError(() => new HttpErrorResponse({ status: 404 })));
    fixture = TestBed.createComponent(LearningPathComponent);

    const compiled = render();

    expect(compiled.textContent).toContain('No learning path yet');
    expect(compiled.textContent).toContain('Generate learning path');
  });

  it('keeps the saved curriculum visible and retries generation after a 503', () => {
    api.generate.and.returnValues(
      throwError(() => new HttpErrorResponse({ status: 503, error: { status: 503, detail: 'Engine unavailable' } })),
      of(createCurriculum())
    );
    render();
    fixture.componentInstance.generate();
    fixture.detectChanges();
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('Engine unavailable');
    expect(compiled.textContent).toContain('CI/CD Pipelines');
    const retry = Array.from(compiled.querySelectorAll('button')).find((button) =>
      button.textContent?.includes('Try again')
    );
    expect(retry).toBeDefined();
    retry?.click();
    fixture.detectChanges();
    expect(api.generate).toHaveBeenCalledTimes(2);
    expect(compiled.textContent).not.toContain('Engine unavailable');
    expect(compiled.textContent).toContain('CI/CD Pipelines');
  });

  it('shows the actual 409 detail without claiming an assessment is required', () => {
    api.generate.and.returnValue(throwError(() => new HttpErrorResponse({
      status: 409, error: { status: 409, detail: 'There is no skill gap to recommend against' },
    })));
    render();
    fixture.componentInstance.generate();
    fixture.detectChanges();
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('There is no skill gap to recommend against');
    expect(compiled.textContent).not.toContain('Assessment Required');
  });
});
