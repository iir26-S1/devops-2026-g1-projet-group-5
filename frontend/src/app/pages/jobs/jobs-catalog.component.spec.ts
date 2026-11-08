import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { FrameworkApiService } from '../../shared/data-access/framework-api.service';
import { Job } from '../../shared/domain/framework.models';
import { JobsCatalogComponent } from './jobs-catalog.component';

describe('JobsCatalogComponent', () => {
  let fixture: ComponentFixture<JobsCatalogComponent>;
  let component: JobsCatalogComponent;
  let frameworkApiSpy: jasmine.SpyObj<FrameworkApiService>;

  const mockJobs: Job[] = [
    {
      id: 1,
      title: 'DevOps Engineer',
      description: 'Platform and CI/CD automation.',
      category: 'Platform',
      active: true,
    },
    {
      id: 2,
      title: 'Cloud Architect',
      description: 'Cloud design and governance.',
      category: 'Infrastructure',
      active: true,
    },
  ];

  beforeEach(async () => {
    frameworkApiSpy = jasmine.createSpyObj<FrameworkApiService>('FrameworkApiService', ['publicJobs']);
    frameworkApiSpy.publicJobs.and.returnValue(of(mockJobs));

    await TestBed.configureTestingModule({
      imports: [JobsCatalogComponent],
      providers: [
        provideRouter([]),
        { provide: FrameworkApiService, useValue: frameworkApiSpy },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(JobsCatalogComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('loads and renders active professions in the catalog', () => {
    expect(frameworkApiSpy.publicJobs).toHaveBeenCalled();
    const el: HTMLElement = fixture.nativeElement;

    expect(component.state().status).toBe('ready');
    expect(el.textContent).toContain('DevOps Engineer');
    expect(el.textContent).toContain('Cloud Architect');
    expect(el.textContent).toContain('Platform and CI/CD automation.');
    expect(el.textContent).toContain('Platform');
  });

  it('renders an empty state when no active professions exist', () => {
    frameworkApiSpy.publicJobs.and.returnValue(of([]));
    component.retry();
    fixture.detectChanges();

    const el: HTMLElement = fixture.nativeElement;
    expect(component.state().status).toBe('ready');
    expect(el.textContent).toContain('No Professions Available');
  });

  it('renders error state and retries successfully when requested', () => {
    frameworkApiSpy.publicJobs.and.returnValue(throwError(() => new Error('Network error')));
    component.retry();
    fixture.detectChanges();

    let el: HTMLElement = fixture.nativeElement;
    expect(component.state().status).toBe('error');
    expect(el.textContent).toContain('Profession Catalog Unavailable');

    frameworkApiSpy.publicJobs.and.returnValue(of(mockJobs));
    component.retry();
    fixture.detectChanges();

    el = fixture.nativeElement;
    expect(component.state().status).toBe('ready');
    expect(el.textContent).toContain('DevOps Engineer');
  });

  it('provides navigation links to profession detail', () => {
    const el: HTMLElement = fixture.nativeElement;
    const links: NodeListOf<HTMLAnchorElement> = el.querySelectorAll('a[href="/jobs/1"]');
    expect(links.length).toBeGreaterThan(0);
  });
});

