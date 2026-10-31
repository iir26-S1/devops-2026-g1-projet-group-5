import { ComponentFixture, TestBed } from '@angular/core/testing';
import { SkillLevelIndicatorComponent } from './skill-level-indicator.component';
import { CompetencyLevel } from '../competency.types';

describe('SkillLevelIndicatorComponent', () => {
  let fixture: ComponentFixture<SkillLevelIndicatorComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [SkillLevelIndicatorComponent]
    }).compileComponents();

    fixture = TestBed.createComponent(SkillLevelIndicatorComponent);
  });

  it('should render standalone L1 to L5 badges correctly', () => {
    const levels: CompetencyLevel[] = [1, 2, 3, 4, 5];

    levels.forEach((lvl) => {
      fixture.componentRef.setInput('level', lvl);
      fixture.componentRef.setInput('variant', 'standalone');
      fixture.detectChanges();

      const compiled = fixture.nativeElement as HTMLElement;
      expect(compiled.textContent).toContain(`L${lvl}`);
    });
  });

  it('should append official descriptor when showDescriptor is true', () => {
    fixture.componentRef.setInput('level', 4);
    fixture.componentRef.setInput('variant', 'target');
    fixture.componentRef.setInput('showDescriptor', true);
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('Target:');
    expect(compiled.textContent).toContain('L4');
    expect(compiled.textContent).toContain('(Proficient)');
    expect(compiled.querySelector('span')?.getAttribute('aria-label')).toBe('target Level 4 (Proficient)');
  });

  it('should render observed variant with prefix', () => {
    fixture.componentRef.setInput('level', 2);
    fixture.componentRef.setInput('variant', 'observed');
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('Observed:');
    expect(compiled.textContent).toContain('L2');
    expect(compiled.querySelector('span')?.getAttribute('aria-label')).toBe('observed Level 2 (Advanced Beginner)');
  });

  it('should render explicit Unassessed label when observed level is null', () => {
    fixture.componentRef.setInput('level', null);
    fixture.componentRef.setInput('variant', 'observed');
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('Observed:');
    expect(compiled.textContent).toContain('Unassessed');
    expect(compiled.querySelector('span')?.getAttribute('aria-label')).toBe('observed Level: Unassessed');
  });

  it('should render standalone badge for unassessed state', () => {
    fixture.componentRef.setInput('level', null);
    fixture.componentRef.setInput('variant', 'standalone');
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('Unassessed');
    expect(compiled.querySelector('span')?.getAttribute('aria-label')).toBe('standalone Level: Unassessed');
  });

  it('should throw an error when target level is null', () => {
    fixture.componentRef.setInput('level', null);
    fixture.componentRef.setInput('variant', 'target');

    expect(() => fixture.detectChanges()).toThrowError(/variant="target" requires a valid CompetencyLevel/);
  });
});
