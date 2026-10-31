import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ConfirmationService } from 'primeng/api';
import { UiShowcaseComponent } from './ui-showcase.component';

describe('UiShowcaseComponent', () => {
  let fixture: ComponentFixture<UiShowcaseComponent>;
  let component: UiShowcaseComponent;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [UiShowcaseComponent],
      providers: [ConfirmationService]
    }).compileComponents();

    fixture = TestBed.createComponent(UiShowcaseComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create the UI showcase component', () => {
    expect(component).toBeTruthy();
  });

  it('should render section headings for Groups A, B, and C', () => {
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('Group C: Workflow Telemetry & Curriculum Primitives');
    expect(compiled.textContent).toContain('Group B: Competency Progression & Skill Gap Indicators');
    expect(compiled.textContent).toContain('Group A: Foundational Shared UI Primitives');
  });

  it('should update liveSaveStatus when state simulator buttons are clicked', () => {
    component.setSaveState('failed');
    fixture.detectChanges();

    expect(component.liveSaveStatus()).toBe('failed');
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('Save failed: Network connection interrupted');

    component.setSaveState('saving');
    fixture.detectChanges();
    expect(component.liveSaveStatus()).toBe('saving');
    expect(compiled.textContent).toContain('Saving...');
  });

  it('should toggle milestone completion status when resource toggle is triggered', () => {
    const initialCompleted = component.milestone1().resources[0].completed;
    expect(initialCompleted).toBeFalse();

    component.onMilestone1Toggle({
      courseId: 'k8s-pod-lifecycle',
      completed: true
    });
    fixture.detectChanges();

    const updatedResource = component.milestone1().resources.find(
      (r) => r.courseId === 'k8s-pod-lifecycle'
    );
    expect(updatedResource?.completed).toBeTrue();
  });

  it('should invoke confirmation service when triggerConfirmDemo is called', () => {
    const confirmationService = TestBed.inject(ConfirmationService);
    spyOn(confirmationService, 'confirm').and.callThrough();

    component.triggerConfirmDemo();
    expect(confirmationService.confirm).toHaveBeenCalled();
  });
});
