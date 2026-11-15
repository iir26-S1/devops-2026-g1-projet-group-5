import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { ProvenanceIndicatorComponent } from './provenance-indicator.component';

@Component({
  standalone: true,
  imports: [ProvenanceIndicatorComponent],
  template: `
    <app-provenance-indicator
      [source]="source"
      [modelStatus]="modelStatus"
      [modelVersion]="modelVersion"
      [confidenceScore]="confidenceScore">
    </app-provenance-indicator>
  `,
})
class HostComponent {
  source: 'ML_MODEL' | 'RULE_ENGINE' | null = null;
  modelStatus: string | null = null;
  modelVersion: string | null = null;
  confidenceScore: number | null = null;
}

describe('ProvenanceIndicatorComponent bound to a real API response', () => {
  let fixture: ReturnType<typeof TestBed.createComponent<HostComponent>>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({ imports: [HostComponent] }).compileComponents();
    fixture = TestBed.createComponent(HostComponent);
  });

  it('should render all four provenance signals from the recommendation payload', () => {
    fixture.componentInstance.source = 'ML_MODEL';
    fixture.componentInstance.modelStatus = 'ONLINE';
    fixture.componentInstance.modelVersion = 'content-tfidf-1.1.0';
    fixture.componentInstance.confidenceScore = 0.8875;
    fixture.detectChanges();

    const text = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(text).toContain('ML Recommendation Engine');
    expect(text).toContain('Status: ONLINE');
    expect(text).toContain('Model: content-tfidf-1.1.0');
    expect(text).toContain('Confidence: 89%');
  });

  it('should expose every provenance signal through the accessible label', () => {
    fixture.componentInstance.source = 'ML_MODEL';
    fixture.componentInstance.modelStatus = 'ONLINE';
    fixture.componentInstance.modelVersion = 'content-tfidf-1.1.0';
    fixture.componentInstance.confidenceScore = 0.8875;
    fixture.detectChanges();

    const host = (fixture.nativeElement as HTMLElement).querySelector('app-provenance-indicator div');
    expect(host?.getAttribute('aria-label')).toBe(
      'Recommendation Source: ML Recommendation Engine, Status: ONLINE, ' +
      'Model: content-tfidf-1.1.0, Confidence: 89%'
    );
  });
});