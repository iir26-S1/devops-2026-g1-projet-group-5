import { ComponentFixture, TestBed } from '@angular/core/testing';
import { AssessmentSaveStatusComponent } from './assessment-save-status.component';

describe('AssessmentSaveStatusComponent', () => {
  let fixture: ComponentFixture<AssessmentSaveStatusComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AssessmentSaveStatusComponent]
    }).compileComponents();

    fixture = TestBed.createComponent(AssessmentSaveStatusComponent);
  });

  describe('State Rendering & Visual Mapping', () => {
    it('should render saving state with info variant and dynamic polite live announcement', () => {
      fixture.componentRef.setInput('status', 'saving');
      fixture.detectChanges();

      const compiled = fixture.nativeElement as HTMLElement;
      expect(compiled.textContent).toContain('Saving...');
      expect(compiled.textContent).toContain('[~]');
      expect(compiled.querySelector('[role="alert"]')).toBeNull();

      const innerBadge = compiled.querySelector('app-status-indicator span');
      expect(innerBadge?.getAttribute('role')).toBe('status');
      expect(innerBadge?.getAttribute('aria-live')).toBe('polite');
    });

    it('should render saved state with success variant and timestamp', () => {
      fixture.componentRef.setInput('status', 'saved');
      fixture.componentRef.setInput('lastSavedText', '14:32:05');
      fixture.detectChanges();

      const compiled = fixture.nativeElement as HTMLElement;
      expect(compiled.textContent).toContain('Saved at 14:32:05');
      expect(compiled.textContent).toContain('[o]');

      const innerBadge = compiled.querySelector('app-status-indicator span');
      expect(innerBadge?.getAttribute('role')).toBe('status');
      expect(innerBadge?.getAttribute('aria-live')).toBe('polite');
    });

    it('should render saved state without timestamp when lastSavedText is null', () => {
      fixture.componentRef.setInput('status', 'saved');
      fixture.componentRef.setInput('lastSavedText', null);
      fixture.detectChanges();

      const compiled = fixture.nativeElement as HTMLElement;
      expect(compiled.textContent).toContain('Saved');
      expect(compiled.textContent).not.toContain('Saved at');
    });

    it('should render idle state with neutral variant and zero live region attributes', () => {
      fixture.componentRef.setInput('status', 'idle');
      fixture.detectChanges();

      const compiled = fixture.nativeElement as HTMLElement;
      expect(compiled.textContent).toContain('Ready');
      expect(compiled.querySelector('[role="alert"]')).toBeNull();

      const innerBadge = compiled.querySelector('app-status-indicator span');
      expect(innerBadge?.getAttribute('role')).toBeNull();
      expect(innerBadge?.getAttribute('aria-live')).toBeNull();
    });
  });

  describe('Failure State & Retry Control Invariant', () => {
    it('should render role=alert on outer container without nested inner live region on failure', () => {
      fixture.componentRef.setInput('status', 'failed');
      fixture.componentRef.setInput('errorMessage', 'Cluster network timeout');
      fixture.detectChanges();

      const compiled = fixture.nativeElement as HTMLElement;
      const alertContainer = compiled.querySelector('div[role="alert"]');
      expect(alertContainer).not.toBeNull();
      expect(compiled.textContent).toContain('Cluster network timeout');
      expect(compiled.textContent).toContain('[!]');

      // Verify non-duplication: inner status indicator must NOT have role=status or aria-live
      const innerBadge = alertContainer?.querySelector('app-status-indicator span');
      expect(innerBadge?.getAttribute('role')).toBeNull();
      expect(innerBadge?.getAttribute('aria-live')).toBeNull();
    });

    it('should show retry button strictly when status is failed AND allowRetry is true', () => {
      fixture.componentRef.setInput('status', 'failed');
      fixture.componentRef.setInput('allowRetry', true);
      fixture.detectChanges();

      let retryBtn = fixture.nativeElement.querySelector('button');
      expect(retryBtn).not.toBeNull();
      expect(retryBtn.textContent.trim()).toBe('Retry');

      // Now set allowRetry to false
      fixture.componentRef.setInput('allowRetry', false);
      fixture.detectChanges();
      retryBtn = fixture.nativeElement.querySelector('button');
      expect(retryBtn).toBeNull();
    });

    it('should hide retry button when status is not failed even if allowRetry is true', () => {
      fixture.componentRef.setInput('status', 'saving');
      fixture.componentRef.setInput('allowRetry', true);
      fixture.detectChanges();

      expect(fixture.nativeElement.querySelector('button')).toBeNull();
    });

    it('should emit retry output when retry button is clicked', () => {
      fixture.componentRef.setInput('status', 'failed');
      fixture.componentRef.setInput('allowRetry', true);
      fixture.detectChanges();

      let emitted = false;
      fixture.componentInstance.retry.subscribe(() => {
        emitted = true;
      });

      const retryBtn = fixture.nativeElement.querySelector('button') as HTMLButtonElement;
      retryBtn.click();
      expect(emitted).toBeTrue();
    });
  });
});
