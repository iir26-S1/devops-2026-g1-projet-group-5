import { Component } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FormFieldComponent } from './form-field.component';

@Component({
  standalone: true,
  imports: [FormFieldComponent],
  template: `
    <app-form-field
      label="Work Email"
      forId="email-input"
      [required]="true"
      [error]="errorMessage"
      [hint]="hintMessage">
      <input id="email-input" type="email" class="test-input" />
    </app-form-field>
  `
})
class TestHostComponent {
  errorMessage = '';
  hintMessage = 'Enter your organization email address';
}

describe('FormFieldComponent', () => {
  let fixture: ComponentFixture<TestHostComponent>;
  let host: TestHostComponent;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [TestHostComponent, FormFieldComponent]
    }).compileComponents();

    fixture = TestBed.createComponent(TestHostComponent);
    host = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should render label associated with input via for attribute', () => {
    const compiled = fixture.nativeElement as HTMLElement;
    const label = compiled.querySelector('label');
    expect(label?.getAttribute('for')).toBe('email-input');
    expect(label?.textContent).toContain('Work Email');
    expect(label?.textContent).toContain('*');
  });

  it('should project the form control input', () => {
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('input#email-input')).toBeTruthy();
  });

  it('should associate hint via aria-describedby when no error is present', () => {
    const compiled = fixture.nativeElement as HTMLElement;
    const input = compiled.querySelector('input#email-input');
    expect(input?.getAttribute('aria-describedby')).toBe('email-input-hint');
    expect(input?.getAttribute('aria-invalid')).toBeNull();

    const hint = compiled.querySelector('#email-input-hint');
    expect(hint?.textContent).toContain('Enter your organization email address');
  });

  it('should associate error via aria-describedby and set aria-invalid=true when error is present', () => {
    host.errorMessage = 'Email address format is invalid';
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    const input = compiled.querySelector('input#email-input');
    expect(input?.getAttribute('aria-describedby')).toBe('email-input-error');
    expect(input?.getAttribute('aria-invalid')).toBe('true');

    const errorEl = compiled.querySelector('#email-input-error');
    expect(errorEl?.getAttribute('role')).toBe('alert');
    expect(errorEl?.textContent).toContain('Email address format is invalid');
  });

  it('should remove aria-invalid when error is resolved', () => {
    host.errorMessage = 'Initial error';
    fixture.detectChanges();

    let input = fixture.nativeElement.querySelector('input#email-input');
    expect(input?.getAttribute('aria-invalid')).toBe('true');

    host.errorMessage = '';
    fixture.detectChanges();

    input = fixture.nativeElement.querySelector('input#email-input');
    expect(input?.getAttribute('aria-invalid')).toBeNull();
    expect(input?.getAttribute('aria-describedby')).toBe('email-input-hint');
  });
});
