import { ComponentFixture, TestBed } from '@angular/core/testing';
import { CompetencyResultRowComponent } from './competency-result-row.component';

describe('CompetencyResultRowComponent', () => {
  let fixture: ComponentFixture<CompetencyResultRowComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [CompetencyResultRowComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(CompetencyResultRowComponent);
  });

  it('renders observed/target levels, stepper, delta tag, and diagnostic rationale', () => {
    fixture.componentRef.setInput('skillName', 'Container orchestration');
    fixture.componentRef.setInput('observedLevel', 2);
    fixture.componentRef.setInput('targetLevel', 4);
    fixture.componentRef.setInput(
      'rationale',
      'Routine workload actions were correct; eviction lifecycles need reinforcement.'
    );
    fixture.detectChanges();

    const el = fixture.nativeElement as HTMLElement;
    expect(el.textContent).toContain('Container orchestration');
    expect(el.textContent).toContain('L2');
    expect(el.textContent).toContain('L4');
    expect(el.textContent).toContain('-2 Levels');
    expect(el.textContent).toContain('CRITICAL GAP');
    expect(el.textContent).toContain('Routine workload actions were correct');
    expect(el.querySelectorAll('[data-state="achieved"]').length).toBe(2);
    expect(el.querySelectorAll('[data-state="gap"]').length).toBe(2);
  });

  it('omits rationale paragraph when rationale is null', () => {
    fixture.componentRef.setInput('skillName', 'CI/CD reliability');
    fixture.componentRef.setInput('observedLevel', 4);
    fixture.componentRef.setInput('targetLevel', 4);
    fixture.componentRef.setInput('rationale', null);
    fixture.detectChanges();

    const el = fixture.nativeElement as HTMLElement;
    expect(el.textContent).toContain('ROLE READY');
    expect(el.querySelector('p')).toBeNull();
  });
});

