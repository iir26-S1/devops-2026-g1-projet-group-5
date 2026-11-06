import { AbstractControl, ValidationErrors, ValidatorFn, Validators } from '@angular/forms';

export const trimmedEmailValidator: ValidatorFn = (
  control: AbstractControl
): ValidationErrors | null => {
  const value = control.value;
  if (typeof value !== 'string') {
    return { email: true };
  }
  return Validators.email({ value: value.trim() } as AbstractControl);
};
