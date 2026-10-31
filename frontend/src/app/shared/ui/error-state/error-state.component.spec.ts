import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ErrorStateComponent } from './error-state.component';

describe('ErrorStateComponent', () => {
  let fixture: ComponentFixture<ErrorStateComponent>;
  let component: ErrorStateComponent;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ErrorStateComponent]
    }).compileComponents();

    fixture = TestBed.createComponent(ErrorStateComponent);
    component = fixture.componentInstance;
  });

  it('should render error title and problem message with alert semantics', () => {
    fixture.componentRef.setInput('title', 'Connection Timeout');
    fixture.componentRef.setInput('message', 'Unable to persist assessment response to upstream cluster.');
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('[role="alert"]')).toBeTruthy();
    expect(compiled.querySelector('h3')?.textContent).toContain('Connection Timeout');
    expect(compiled.querySelector('p')?.textContent).toContain('Unable to persist assessment response');
    expect(compiled.textContent).toContain('[!]');
  });

  it('should format title with RFC 7807 status code when provided', () => {
    fixture.componentRef.setInput('title', 'Session Finalized');
    fixture.componentRef.setInput('message', 'Draft assessment can no longer accept mutations.');
    fixture.componentRef.setInput('statusCode', 409);
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('h3')?.textContent).toContain('Error 409: Session Finalized');
  });

  it('should NOT render retry button by default when actionLabel is omitted', () => {
    fixture.componentRef.setInput('title', 'Validation Error');
    fixture.componentRef.setInput('message', 'Schema constraint violation.');
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('p-button')).toBeNull();
  });

  it('should render action button and emit retry output only when actionLabel is explicitly provided', () => {
    fixture.componentRef.setInput('title', 'Network Error');
    fixture.componentRef.setInput('message', 'Retrying may resolve transient routing failures.');
    fixture.componentRef.setInput('actionLabel', 'Retry Save');
    fixture.detectChanges();

    let retryClicked = false;
    component.retry.subscribe(() => {
      retryClicked = true;
    });

    const button = fixture.nativeElement.querySelector('p-button button') as HTMLButtonElement;
    expect(button).toBeTruthy();
    expect(button.textContent).toContain('Retry Save');
    button.click();

    expect(retryClicked).toBeTrue();
  });
});
