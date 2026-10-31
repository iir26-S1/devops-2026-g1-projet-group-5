import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { HomeComponent } from './home.component';

describe('HomeComponent', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [HomeComponent],
      providers: [provideRouter([])]
    }).compileComponents();
  });

  it('should create the home component', () => {
    const fixture = TestBed.createComponent(HomeComponent);
    const component = fixture.componentInstance;
    expect(component).toBeTruthy();
  });

  it('should render the hero title and value proposition', () => {
    const fixture = TestBed.createComponent(HomeComponent);
    fixture.detectChanges();
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('h1')?.textContent).toContain('Systematic Competency Benchmarks for Engineering Roles');
  });

  it('should render the live competency matrix sandbox panel', () => {
    const fixture = TestBed.createComponent(HomeComponent);
    fixture.detectChanges();
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('#competency-matrix-sandbox')).toBeTruthy();
  });

  it('should initialize with devops track and allow switching tracks', () => {
    const fixture = TestBed.createComponent(HomeComponent);
    const component = fixture.componentInstance;
    fixture.detectChanges();

    expect(component.selectedTrackId()).toBe('devops');
    expect(component.currentBenchmark().id).toBe('devops');
    expect(component.currentBenchmark().readinessPercentage).toBe(74);

    component.selectTrack('fullstack');
    fixture.detectChanges();

    expect(component.selectedTrackId()).toBe('fullstack');
    expect(component.currentBenchmark().id).toBe('fullstack');
    expect(component.currentBenchmark().readinessPercentage).toBe(82);
  });

  it('should render role benchmark table rows', () => {
    const fixture = TestBed.createComponent(HomeComponent);
    fixture.detectChanges();
    const compiled = fixture.nativeElement as HTMLElement;
    const rows = compiled.querySelectorAll('tbody tr');
    expect(rows.length).toBe(4);
  });
});
