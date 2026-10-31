import { Component } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { PageHeaderComponent } from './page-header.component';

@Component({
  standalone: true,
  imports: [PageHeaderComponent],
  template: `
    <app-page-header
      title="Role Benchmark: Site Reliability Engineer"
      description="Evaluates operational and automation readiness across production baselines."
      eyebrow="DOMAIN CATALOG">
      <div actions>
        <button id="test-action-btn">Run Assessment</button>
      </div>
      <div metadata>
        <span id="test-meta">L1-L5 Standard</span>
      </div>
    </app-page-header>
  `
})
class TestHostComponent {}

describe('PageHeaderComponent', () => {
  let fixture: ComponentFixture<TestHostComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [TestHostComponent, PageHeaderComponent]
    }).compileComponents();

    fixture = TestBed.createComponent(TestHostComponent);
    fixture.detectChanges();
  });

  it('should render the required title with h1 semantics', () => {
    const compiled = fixture.nativeElement as HTMLElement;
    const heading = compiled.querySelector('h1');
    expect(heading).toBeTruthy();
    expect(heading?.textContent).toContain('Role Benchmark: Site Reliability Engineer');
  });

  it('should render description and eyebrow when provided', () => {
    const compiled = fixture.nativeElement as HTMLElement;
    const desc = compiled.querySelector('p');
    expect(desc?.textContent).toContain('Evaluates operational and automation readiness');
    expect(compiled.textContent).toContain('DOMAIN CATALOG');
  });

  it('should project actions and metadata into their respective slots', () => {
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('#test-action-btn')?.textContent).toContain('Run Assessment');
    expect(compiled.querySelector('#test-meta')?.textContent).toContain('L1-L5 Standard');
  });
});
