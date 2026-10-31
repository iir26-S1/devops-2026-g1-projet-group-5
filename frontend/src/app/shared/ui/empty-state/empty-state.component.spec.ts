import { Component } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { EmptyStateComponent } from './empty-state.component';

@Component({
  standalone: true,
  imports: [EmptyStateComponent],
  template: `
    <app-empty-state
      title="No Active Assessments Found"
      description="You have not initialized an evaluation for this role. Browse available roles to begin."
      icon="pi pi-compass"
      actionLabel="Explore Roles"
      (actionClick)="handleAction()">
      <button action id="custom-action">Custom Action</button>
    </app-empty-state>
  `
})
class TestHostComponent {
  actionTriggered = false;
  handleAction(): void {
    this.actionTriggered = true;
  }
}

describe('EmptyStateComponent', () => {
  let fixture: ComponentFixture<TestHostComponent>;
  let host: TestHostComponent;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [TestHostComponent, EmptyStateComponent]
    }).compileComponents();

    fixture = TestBed.createComponent(TestHostComponent);
    host = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should render title and description with correct typography', () => {
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('h3')?.textContent).toContain('No Active Assessments Found');
    expect(compiled.querySelector('p')?.textContent).toContain('You have not initialized an evaluation');
  });

  it('should render the configured icon', () => {
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('i.pi-compass')).toBeTruthy();
  });

  it('should project custom action slot and emit actionClick when action button is triggered', () => {
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('#custom-action')?.textContent).toContain('Custom Action');

    const pBtn = compiled.querySelector('p-button button') as HTMLButtonElement;
    expect(pBtn).toBeTruthy();
    pBtn.click();
    expect(host.actionTriggered).toBeTrue();
  });
});
