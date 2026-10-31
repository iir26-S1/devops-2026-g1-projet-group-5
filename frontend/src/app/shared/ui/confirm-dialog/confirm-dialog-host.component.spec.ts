import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideAnimations } from '@angular/platform-browser/animations';
import { ConfirmationService } from 'primeng/api';
import { ConfirmDialogHostComponent } from './confirm-dialog-host.component';

describe('ConfirmDialogHostComponent', () => {
  let fixture: ComponentFixture<ConfirmDialogHostComponent>;
  let confirmationService: ConfirmationService;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ConfirmDialogHostComponent],
      providers: [ConfirmationService, provideAnimations()]
    }).compileComponents();

    fixture = TestBed.createComponent(ConfirmDialogHostComponent);
    confirmationService = TestBed.inject(ConfirmationService);
    fixture.detectChanges();
  });

  it('should create the confirmation dialog host', () => {
    expect(fixture.componentInstance).toBeTruthy();
  });

  it('should open confirmation dialog when confirmation service triggers confirm', () => {
    let accepted = false;

    confirmationService.confirm({
      header: 'Pause Assessment?',
      message: 'Your progress will be saved for 30 days.',
      accept: () => {
        accepted = true;
      }
    });

    fixture.detectChanges();

    const dialog = document.querySelector('.p-dialog');
    expect(dialog).toBeTruthy();
    expect(document.body.textContent).toContain('Pause Assessment?');
    expect(document.body.textContent).toContain('Your progress will be saved for 30 days.');

    const acceptBtn = document.querySelector('.p-confirm-dialog-accept') as HTMLButtonElement;
    if (acceptBtn) {
      acceptBtn.click();
      expect(accepted).toBeTrue();
    }
  });
});
