import { ComponentFixture, TestBed } from '@angular/core/testing';
import { StatusIndicatorComponent } from './status-indicator.component';

describe('StatusIndicatorComponent', () => {
  let fixture: ComponentFixture<StatusIndicatorComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [StatusIndicatorComponent]
    }).compileComponents();

    fixture = TestBed.createComponent(StatusIndicatorComponent);
  });

  it('should render label without role=status or aria-live by default when static', () => {
    fixture.componentRef.setInput('label', 'Standard Indicator');
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('Standard Indicator');
    expect(compiled.querySelector('[role="status"]')).toBeNull();
    expect(compiled.querySelector('[aria-live]')).toBeNull();
  });

  it('should expose role=status and aria-live=polite only when dynamic is true', () => {
    fixture.componentRef.setInput('label', 'Saving Answer');
    fixture.componentRef.setInput('dynamic', true);
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    const indicator = compiled.querySelector('span');
    expect(indicator?.getAttribute('role')).toBe('status');
    expect(indicator?.getAttribute('aria-live')).toBe('polite');
  });

  it('should render danger variant with non-pill micro-radius, white background and red tokens', () => {
    fixture.componentRef.setInput('variant', 'danger');
    fixture.componentRef.setInput('label', 'Priority Gap');
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('[!]');
    expect(compiled.textContent).toContain('Priority Gap');
    const badge = compiled.querySelector('span');
    expect(badge?.classList.contains('rounded-xs')).toBeTrue();
    expect(badge?.classList.contains('border-red-200')).toBeTrue();
    expect(badge?.classList.contains('bg-surface-0')).toBeTrue();
    expect(badge?.classList.contains('text-red-600')).toBeTrue();
  });

  it('should render warning variant with white background and amber tokens', () => {
    fixture.componentRef.setInput('variant', 'warning');
    fixture.componentRef.setInput('label', 'Moderate Gap');
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('[-]');
    const badge = compiled.querySelector('span');
    expect(badge?.classList.contains('border-amber-300')).toBeTrue();
    expect(badge?.classList.contains('bg-surface-0')).toBeTrue();
    expect(badge?.classList.contains('text-amber-700')).toBeTrue();
  });

  it('should render success variant with white background and emerald tokens', () => {
    fixture.componentRef.setInput('variant', 'success');
    fixture.componentRef.setInput('label', 'Role Ready');
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('[o]');
    const badge = compiled.querySelector('span');
    expect(badge?.classList.contains('border-emerald-300')).toBeTrue();
    expect(badge?.classList.contains('bg-surface-0')).toBeTrue();
    expect(badge?.classList.contains('text-emerald-700')).toBeTrue();
  });

  it('should render info variant with white background and primary blue tokens without pastel fills', () => {
    fixture.componentRef.setInput('variant', 'info');
    fixture.componentRef.setInput('label', 'Verified');
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    const badge = compiled.querySelector('span');
    expect(badge?.classList.contains('border-blue-200')).toBeTrue();
    expect(badge?.classList.contains('bg-surface-0')).toBeTrue();
    expect(badge?.classList.contains('text-primary')).toBeTrue();
  });
});
