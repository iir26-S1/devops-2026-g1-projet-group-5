import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ProvenanceIndicatorComponent } from './provenance-indicator.component';

describe('ProvenanceIndicatorComponent', () => {
  let fixture: ComponentFixture<ProvenanceIndicatorComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ProvenanceIndicatorComponent]
    }).compileComponents();

    fixture = TestBed.createComponent(ProvenanceIndicatorComponent);
  });

  it('should render ML_MODEL with info variant and [i] glyph', () => {
    fixture.componentRef.setInput('source', 'ML_MODEL');
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('ML Recommendation Engine');
    expect(compiled.textContent).toContain('[i]');
    expect(compiled.querySelector('div')?.getAttribute('aria-label')).toBe(
      'Recommendation Source: ML Recommendation Engine'
    );

    const badge = compiled.querySelector('app-status-indicator span');
    expect(badge?.classList.contains('border-blue-200')).toBeTrue();
    expect(badge?.classList.contains('text-primary')).toBeTrue();
  });

  it('should render RULE_ENGINE with strictly neutral styling and no warning colors', () => {
    fixture.componentRef.setInput('source', 'RULE_ENGINE');
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('Deterministic Rule Engine');
    expect(compiled.textContent).not.toContain('CRITICAL');
    expect(compiled.textContent).not.toContain('WARNING');

    const badge = compiled.querySelector('app-status-indicator span');
    expect(badge?.classList.contains('border-surface-200')).toBeTrue();
    expect(badge?.classList.contains('text-surface-600')).toBeTrue();
    expect(badge?.classList.contains('border-amber-300')).toBeFalse();
  });

  it('should render fallback label when source is null', () => {
    fixture.componentRef.setInput('source', null);
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('Curriculum Roadmap');
  });

  it('should render operational modelStatus chip when provided', () => {
    fixture.componentRef.setInput('source', 'RULE_ENGINE');
    fixture.componentRef.setInput('modelStatus', 'DEGRADED');
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('Status: DEGRADED');
    expect(compiled.querySelector('div')?.getAttribute('aria-label')).toBe(
      'Recommendation Source: Deterministic Rule Engine, Status: DEGRADED'
    );
  });

  it('should omit modelStatus chip when modelStatus is null', () => {
    fixture.componentRef.setInput('source', 'ML_MODEL');
    fixture.componentRef.setInput('modelStatus', null);
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).not.toContain('Status:');
  });

  it('should toggle secondary explanatory note based on compact input', () => {
    fixture.componentRef.setInput('source', 'RULE_ENGINE');
    fixture.componentRef.setInput('compact', false);
    fixture.detectChanges();

    let compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('(Validated prerequisite DAG ordering)');

    fixture.componentRef.setInput('compact', true);
    fixture.detectChanges();
    compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).not.toContain('(Validated prerequisite DAG ordering)');
  });

  it('should render the traceable model version when provided', () => {
    fixture.componentRef.setInput('source', 'ML_MODEL');
    fixture.componentRef.setInput('modelVersion', 'content-tfidf-1.1.0');
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('Model: content-tfidf-1.1.0');
    expect(compiled.querySelector('div')?.getAttribute('aria-label')).toContain(
      'Model: content-tfidf-1.1.0'
    );
  });

  it('should render confidence as a rounded percentage', () => {
    fixture.componentRef.setInput('source', 'ML_MODEL');
    fixture.componentRef.setInput('confidenceScore', 0.734);
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('Confidence: 73%');
  });

  it('should omit confidence outside the zero to one range', () => {
    fixture.componentRef.setInput('source', 'ML_MODEL');
    fixture.componentRef.setInput('confidenceScore', 1.4);
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).not.toContain('Confidence:');
  });

  it('should omit model version when null', () => {
    fixture.componentRef.setInput('source', 'ML_MODEL');
    fixture.componentRef.setInput('modelVersion', null);
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).not.toContain('Model:');
  });
});
