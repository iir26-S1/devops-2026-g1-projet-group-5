import { ComponentFixture, TestBed } from '@angular/core/testing';
import { CompetencyStepperComponent } from './competency-stepper.component';

describe('CompetencyStepperComponent', () => {
  let fixture: ComponentFixture<CompetencyStepperComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [CompetencyStepperComponent]
    }).compileComponents();

    fixture = TestBed.createComponent(CompetencyStepperComponent);
  });

  describe('Assessed State Segments & Accessibility', () => {
    it('should classify segments correctly for deficit gap (-2)', () => {
      fixture.componentRef.setInput('observedLevel', 2);
      fixture.componentRef.setInput('targetLevel', 4);
      fixture.detectChanges();

      const container = fixture.nativeElement.querySelector('div') as HTMLElement;
      expect(container.getAttribute('role')).toBe('meter');
      expect(container.getAttribute('aria-valuemin')).toBe('1');
      expect(container.getAttribute('aria-valuemax')).toBe('5');
      expect(container.getAttribute('aria-valuenow')).toBe('2');
      expect(container.getAttribute('aria-valuetext')).toBe(
        'Observed Level 2 of 5, Target Level 4 of 5, Delta -2 levels'
      );

      const segments = fixture.nativeElement.querySelectorAll('[data-state]');
      expect(segments.length).toBe(5);
      expect(segments[0].getAttribute('data-state')).toBe('achieved');
      expect(segments[1].getAttribute('data-state')).toBe('achieved');
      expect(segments[2].getAttribute('data-state')).toBe('gap');
      expect(segments[3].getAttribute('data-state')).toBe('gap');
      expect(segments[4].getAttribute('data-state')).toBe('unreached');
    });

    it('should format singular level delta in aria-valuetext for -1 delta', () => {
      fixture.componentRef.setInput('observedLevel', 3);
      fixture.componentRef.setInput('targetLevel', 4);
      fixture.detectChanges();

      const container = fixture.nativeElement.querySelector('div') as HTMLElement;
      expect(container.getAttribute('aria-valuenow')).toBe('3');
      expect(container.getAttribute('aria-valuetext')).toBe(
        'Observed Level 3 of 5, Target Level 4 of 5, Delta -1 level'
      );
    });

    it('should format 0 levels delta in aria-valuetext for role ready state', () => {
      fixture.componentRef.setInput('observedLevel', 4);
      fixture.componentRef.setInput('targetLevel', 4);
      fixture.detectChanges();

      const container = fixture.nativeElement.querySelector('div') as HTMLElement;
      expect(container.getAttribute('aria-valuenow')).toBe('4');
      expect(container.getAttribute('aria-valuetext')).toBe(
        'Observed Level 4 of 5, Target Level 4 of 5, Delta 0 levels'
      );
    });

    it('should handle positive delta boundaries (+1 and +4)', () => {
      fixture.componentRef.setInput('observedLevel', 5);
      fixture.componentRef.setInput('targetLevel', 4);
      fixture.detectChanges();

      let container = fixture.nativeElement.querySelector('div') as HTMLElement;
      expect(container.getAttribute('aria-valuetext')).toBe(
        'Observed Level 5 of 5, Target Level 4 of 5, Delta +1 level'
      );

      fixture.componentRef.setInput('observedLevel', 5);
      fixture.componentRef.setInput('targetLevel', 1);
      fixture.detectChanges();

      container = fixture.nativeElement.querySelector('div') as HTMLElement;
      expect(container.getAttribute('aria-valuetext')).toBe(
        'Observed Level 5 of 5, Target Level 1 of 5, Delta +4 levels'
      );
    });

    it('should handle maximum deficit boundary (-4)', () => {
      fixture.componentRef.setInput('observedLevel', 1);
      fixture.componentRef.setInput('targetLevel', 5);
      fixture.detectChanges();

      const container = fixture.nativeElement.querySelector('div') as HTMLElement;
      expect(container.getAttribute('aria-valuetext')).toBe(
        'Observed Level 1 of 5, Target Level 5 of 5, Delta -4 levels'
      );

      const segments = fixture.nativeElement.querySelectorAll('[data-state]');
      expect(segments[0].getAttribute('data-state')).toBe('achieved');
      expect(segments[1].getAttribute('data-state')).toBe('gap');
      expect(segments[2].getAttribute('data-state')).toBe('gap');
      expect(segments[3].getAttribute('data-state')).toBe('gap');
      expect(segments[4].getAttribute('data-state')).toBe('gap');
    });
  });

  describe('Unassessed State Accessibility & Neutral Segments', () => {
    it('should not expose role=meter or aria-valuenow when unassessed', () => {
      fixture.componentRef.setInput('observedLevel', null);
      fixture.componentRef.setInput('targetLevel', 3);
      fixture.detectChanges();

      const container = fixture.nativeElement.querySelector('div') as HTMLElement;
      expect(container.getAttribute('role')).not.toBe('meter');
      expect(container.getAttribute('aria-valuenow')).toBeNull();
      expect(container.getAttribute('aria-valuemin')).toBeNull();
      expect(container.getAttribute('aria-valuemax')).toBeNull();
      expect(container.getAttribute('aria-valuetext')).toBeNull();
      expect(container.getAttribute('aria-label')).toBe(
        'Unassessed competency. Target requirement is Level 3 (Competent) of 5.'
      );
    });

    it('should render neutral track and target milestone without deficit fills when unassessed', () => {
      fixture.componentRef.setInput('observedLevel', null);
      fixture.componentRef.setInput('targetLevel', 3);
      fixture.detectChanges();

      const segments = fixture.nativeElement.querySelectorAll('[data-state]');
      expect(segments.length).toBe(5);

      // Segments 1 and 2: unassessed track
      expect(segments[0].getAttribute('data-state')).toBe('unassessed-track');
      expect(segments[1].getAttribute('data-state')).toBe('unassessed-track');

      // Segment 3: unassessed target indicator
      expect(segments[2].getAttribute('data-state')).toBe('unassessed-target');

      // Segments 4 and 5: beyond target unreached
      expect(segments[3].getAttribute('data-state')).toBe('unreached');
      expect(segments[4].getAttribute('data-state')).toBe('unreached');

      // Verify zero segments have achieved or gap states
      expect(fixture.nativeElement.querySelector('[data-state="achieved"]')).toBeNull();
      expect(fixture.nativeElement.querySelector('[data-state="gap"]')).toBeNull();
    });
  });
});
