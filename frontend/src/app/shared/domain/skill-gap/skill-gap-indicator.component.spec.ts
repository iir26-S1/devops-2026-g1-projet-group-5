import { ComponentFixture, TestBed } from '@angular/core/testing';
import { SkillGapIndicatorComponent } from './skill-gap-indicator.component';

describe('SkillGapIndicatorComponent', () => {
  let fixture: ComponentFixture<SkillGapIndicatorComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [SkillGapIndicatorComponent]
    }).compileComponents();

    fixture = TestBed.createComponent(SkillGapIndicatorComponent);
  });

  describe('Delta Boundaries & Severity Derivation', () => {
    it('should evaluate -4 delta as CRITICAL GAP with danger variant', () => {
      fixture.componentRef.setInput('observedLevel', 1);
      fixture.componentRef.setInput('targetLevel', 5);
      fixture.detectChanges();

      const compiled = fixture.nativeElement as HTMLElement;
      expect(compiled.textContent).toContain('-4 Levels');
      expect(compiled.textContent).toContain('CRITICAL GAP');
      expect(compiled.textContent).toContain('[!]');
      expect(compiled.querySelector('div')?.getAttribute('aria-label')).toBe('CRITICAL GAP: -4 Levels');

      const tag = compiled.querySelector('app-status-indicator span');
      expect(tag?.classList.contains('border-red-200')).toBeTrue();
      expect(tag?.classList.contains('text-red-600')).toBeTrue();
    });

    it('should evaluate -2 delta as CRITICAL GAP with danger variant', () => {
      fixture.componentRef.setInput('observedLevel', 2);
      fixture.componentRef.setInput('targetLevel', 4);
      fixture.detectChanges();

      const compiled = fixture.nativeElement as HTMLElement;
      expect(compiled.textContent).toContain('-2 Levels');
      expect(compiled.textContent).toContain('CRITICAL GAP');
      expect(compiled.textContent).toContain('[!]');
    });

    it('should evaluate -1 delta as MODERATE GAP with singular label and warning variant', () => {
      fixture.componentRef.setInput('observedLevel', 3);
      fixture.componentRef.setInput('targetLevel', 4);
      fixture.detectChanges();

      const compiled = fixture.nativeElement as HTMLElement;
      expect(compiled.textContent).toContain('-1 Level');
      expect(compiled.textContent).not.toContain('-1 Levels');
      expect(compiled.textContent).toContain('MODERATE GAP');
      expect(compiled.textContent).toContain('[-]');
      expect(compiled.querySelector('div')?.getAttribute('aria-label')).toBe('MODERATE GAP: -1 Level');

      const tag = compiled.querySelector('app-status-indicator span');
      expect(tag?.classList.contains('border-amber-300')).toBeTrue();
      expect(tag?.classList.contains('text-amber-700')).toBeTrue();
    });

    it('should evaluate 0 delta as ROLE READY with success variant', () => {
      fixture.componentRef.setInput('observedLevel', 4);
      fixture.componentRef.setInput('targetLevel', 4);
      fixture.detectChanges();

      const compiled = fixture.nativeElement as HTMLElement;
      expect(compiled.textContent).toContain('0 Levels');
      expect(compiled.textContent).toContain('ROLE READY');
      expect(compiled.textContent).toContain('[o]');

      const tag = compiled.querySelector('app-status-indicator span');
      expect(tag?.classList.contains('border-emerald-300')).toBeTrue();
      expect(tag?.classList.contains('text-emerald-700')).toBeTrue();
    });

    it('should evaluate +1 delta with explicit positive sign and singular label', () => {
      fixture.componentRef.setInput('observedLevel', 5);
      fixture.componentRef.setInput('targetLevel', 4);
      fixture.detectChanges();

      const compiled = fixture.nativeElement as HTMLElement;
      expect(compiled.textContent).toContain('+1 Level');
      expect(compiled.textContent).not.toContain('+1 Levels');
      expect(compiled.textContent).toContain('ROLE READY');
      expect(compiled.textContent).toContain('[o]');
    });

    it('should evaluate +4 delta with explicit positive sign and plural label', () => {
      fixture.componentRef.setInput('observedLevel', 5);
      fixture.componentRef.setInput('targetLevel', 1);
      fixture.detectChanges();

      const compiled = fixture.nativeElement as HTMLElement;
      expect(compiled.textContent).toContain('+4 Levels');
      expect(compiled.textContent).toContain('ROLE READY');
    });
  });

  describe('Unassessed State', () => {
    it('should render explicit UNASSESSED tag and dash delta without deficit numbers when observedLevel is null', () => {
      fixture.componentRef.setInput('observedLevel', null);
      fixture.componentRef.setInput('targetLevel', 4);
      fixture.detectChanges();

      const compiled = fixture.nativeElement as HTMLElement;
      expect(compiled.textContent).toContain('—');
      expect(compiled.textContent).not.toContain('-4 Levels');
      expect(compiled.textContent).toContain('UNASSESSED');
      expect(compiled.querySelector('div')?.getAttribute('aria-label')).toBe('Competency status: Unassessed');

      const tag = compiled.querySelector('app-status-indicator span');
      expect(tag?.classList.contains('border-surface-200')).toBeTrue();
      expect(tag?.classList.contains('text-surface-600')).toBeTrue();
      expect(compiled.textContent).not.toContain('[!]');
      expect(compiled.textContent).not.toContain('[-]');
    });
  });

  describe('Display Modes', () => {
    it('should show only status tag in tag-only mode', () => {
      fixture.componentRef.setInput('observedLevel', 2);
      fixture.componentRef.setInput('targetLevel', 4);
      fixture.componentRef.setInput('displayMode', 'tag-only');
      fixture.detectChanges();

      const compiled = fixture.nativeElement as HTMLElement;
      expect(compiled.querySelector('[data-testid="gap-delta"]')).toBeNull();
      expect(compiled.querySelector('app-status-indicator')).not.toBeNull();
    });

    it('should show only delta in delta-only mode', () => {
      fixture.componentRef.setInput('observedLevel', 2);
      fixture.componentRef.setInput('targetLevel', 4);
      fixture.componentRef.setInput('displayMode', 'delta-only');
      fixture.detectChanges();

      const compiled = fixture.nativeElement as HTMLElement;
      expect(compiled.querySelector('[data-testid="gap-delta"]')).not.toBeNull();
      expect(compiled.querySelector('app-status-indicator')).toBeNull();
    });
  });
});
