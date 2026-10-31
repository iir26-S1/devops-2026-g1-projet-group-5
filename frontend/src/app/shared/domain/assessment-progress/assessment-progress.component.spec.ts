import { ComponentFixture, TestBed } from '@angular/core/testing';
import { AssessmentProgressComponent } from './assessment-progress.component';

describe('AssessmentProgressComponent', () => {
  let fixture: ComponentFixture<AssessmentProgressComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AssessmentProgressComponent]
    }).compileComponents();

    fixture = TestBed.createComponent(AssessmentProgressComponent);
  });

  describe('Determinate Progress Mode', () => {
    it('should display progress and attach ARIA attributes to the track element', () => {
      fixture.componentRef.setInput('currentIndex', 7);
      fixture.componentRef.setInput('totalQuestions', 18);
      fixture.componentRef.setInput('competencyTopic', 'Container Orchestration');
      fixture.detectChanges();

      const compiled = fixture.nativeElement as HTMLElement;
      expect(compiled.textContent).toContain('Question 7 of 18');
      expect(compiled.textContent).toContain('Competency: Container Orchestration');

      const progressbar = compiled.querySelector('[role="progressbar"]');
      expect(progressbar).not.toBeNull();
      expect(progressbar?.getAttribute('aria-valuenow')).toBe('7');
      expect(progressbar?.getAttribute('aria-valuemin')).toBe('1');
      expect(progressbar?.getAttribute('aria-valuemax')).toBe('18');
      expect(progressbar?.getAttribute('aria-valuetext')).toBe(
        'Question 7 of 18, Competency: Container Orchestration'
      );
    });

    it('should clamp display text and progress calculation consistently when currentIndex > totalQuestions', () => {
      fixture.componentRef.setInput('currentIndex', 20);
      fixture.componentRef.setInput('totalQuestions', 18);
      fixture.detectChanges();

      const compiled = fixture.nativeElement as HTMLElement;
      expect(compiled.textContent).toContain('Question 18 of 18 (Complete)');

      const progressbar = compiled.querySelector('[role="progressbar"]');
      expect(progressbar?.getAttribute('aria-valuenow')).toBe('18');

      const innerBar = progressbar?.querySelector('div');
      expect(innerBar?.style.width).toBe('100%');
    });

    it('should clamp currentIndex to 1 when zero or negative', () => {
      fixture.componentRef.setInput('currentIndex', -2);
      fixture.componentRef.setInput('totalQuestions', 10);
      fixture.detectChanges();

      const compiled = fixture.nativeElement as HTMLElement;
      expect(compiled.textContent).toContain('Loading session...');

      const progressbar = compiled.querySelector('[role="progressbar"]');
      expect(progressbar?.getAttribute('aria-valuenow')).toBeNull();
    });

    it('should display custom statusText or compute rounded percentage', () => {
      fixture.componentRef.setInput('currentIndex', 7);
      fixture.componentRef.setInput('totalQuestions', 18);
      fixture.detectChanges();

      const compiled = fixture.nativeElement as HTMLElement;
      expect(compiled.textContent).toContain('39% Progress');

      fixture.componentRef.setInput('statusText', '42% Progress');
      fixture.detectChanges();
      expect(compiled.textContent).toContain('42% Progress');
    });
  });

  describe('Indeterminate Progress Mode', () => {
    it('should render indeterminate bar without valuenow when totalQuestions is null', () => {
      fixture.componentRef.setInput('currentIndex', 4);
      fixture.componentRef.setInput('totalQuestions', null);
      fixture.componentRef.setInput('competencyTopic', 'Linux & Shell');
      fixture.detectChanges();

      const compiled = fixture.nativeElement as HTMLElement;
      expect(compiled.textContent).toContain('Question 4');
      expect(compiled.textContent).not.toContain('Question 4 of');

      const progressbar = compiled.querySelector('[role="progressbar"]');
      expect(progressbar).not.toBeNull();
      expect(progressbar?.getAttribute('aria-valuenow')).toBeNull();
      expect(progressbar?.getAttribute('aria-valuemin')).toBeNull();
      expect(progressbar?.getAttribute('aria-valuemax')).toBeNull();
      expect(progressbar?.getAttribute('aria-valuetext')).toBe(
        'Question 4, Competency: Linux & Shell'
      );
    });

    it('should render loading state when currentIndex is null', () => {
      fixture.componentRef.setInput('currentIndex', null);
      fixture.componentRef.setInput('totalQuestions', null);
      fixture.detectChanges();

      const compiled = fixture.nativeElement as HTMLElement;
      expect(compiled.textContent).toContain('Loading session...');

      const progressbar = compiled.querySelector('[role="progressbar"]');
      expect(progressbar?.getAttribute('aria-valuenow')).toBeNull();
    });
  });

  describe('Empty Session Handling', () => {
    it('should display No questions and omit progressbar role when totalQuestions is 0', () => {
      fixture.componentRef.setInput('currentIndex', 1);
      fixture.componentRef.setInput('totalQuestions', 0);
      fixture.detectChanges();

      const compiled = fixture.nativeElement as HTMLElement;
      expect(compiled.textContent).toContain('No questions');

      const progressbar = compiled.querySelector('[role="progressbar"]');
      expect(progressbar).toBeNull();
    });
  });
});
