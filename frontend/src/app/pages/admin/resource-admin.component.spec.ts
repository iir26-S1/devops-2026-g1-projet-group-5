import { ComponentFixture, TestBed, fakeAsync, tick } from '@angular/core/testing';
import { HttpErrorResponse } from '@angular/common/http';
import { NoopAnimationsModule } from '@angular/platform-browser/animations';
import { ConfirmationService } from 'primeng/api';
import { TableLazyLoadEvent } from 'primeng/table';
import { of, throwError } from 'rxjs';
import { ResourceAdminComponent } from './resource-admin.component';
import { FrameworkApiService } from '../../shared/data-access/framework-api.service';
import { ResourceApiService } from '../../shared/data-access/resource-api.service';
import {
  LearningResource,
  PageResponse,
  ResourcePageQuery,
} from '../../shared/domain/resource.models';
import { Skill } from '../../shared/domain/framework.models';

function pageOf(
  content: LearningResource[],
  totalElements = content.length
): PageResponse<LearningResource> {
  return {
    content,
    totalElements,
    totalPages: Math.ceil(totalElements / 10),
    number: 0,
    size: 10,
    numberOfElements: content.length,
    first: true,
    last: true,
    empty: content.length === 0,
  };
}

describe('ResourceAdminComponent', () => {
  let fixture: ComponentFixture<ResourceAdminComponent>;
  let component: ResourceAdminComponent;
  let resourceApiSpy: jasmine.SpyObj<ResourceApiService>;
  let frameworkApiSpy: jasmine.SpyObj<FrameworkApiService>;
  let confirmSpy: jasmine.SpyObj<ConfirmationService>;

  const mockSkills: Skill[] = [
    { id: 10, name: 'Kubernetes', category: 'Platform', description: 'Orchestration', active: true },
    { id: 20, name: 'Terraform', category: 'Platform', description: 'IaC', active: true },
    { id: 30, name: 'Legacy Skill', category: 'Platform', description: 'Archived', active: false },
  ];

  const mockResources: LearningResource[] = [
    {
      id: 1,
      title: 'Kubernetes Pod Lifecycle',
      url: 'https://kubernetes.io/docs/concepts/workloads/pods/',
      provider: 'CNCF',
      description: 'Pod lifecycle reference',
      type: 'DOCUMENTATION',
      difficulty: 'INTERMEDIATE',
      language: 'en',
      accessType: 'OPEN_ACCESS',
      estimatedHours: 3,
      active: true,
      verificationDate: '2026-01-15',
      skills: [{ skillId: 10, name: 'Kubernetes' }],
    },
    {
      id: 2,
      title: 'Deprecated Terraform Guide',
      url: 'https://example.com/terraform',
      provider: 'HashiCorp',
      description: 'Outdated guide',
      type: 'COURSE',
      difficulty: 'ADVANCED',
      language: 'en',
      accessType: 'FREE',
      estimatedHours: 10,
      active: false,
      verificationDate: '2025-06-01',
      skills: [{ skillId: 20, name: 'Terraform' }],
    },
  ];

  beforeEach(async () => {
    resourceApiSpy = jasmine.createSpyObj('ResourceApiService', [
      'adminResources',
      'createResource',
      'updateResource',
      'setResourceActive',
    ]);
    frameworkApiSpy = jasmine.createSpyObj('FrameworkApiService', ['skills']);
    confirmSpy = jasmine.createSpyObj('ConfirmationService', ['confirm']);

    resourceApiSpy.adminResources.and.returnValue(of(pageOf(mockResources)));
    resourceApiSpy.createResource.and.returnValue(of(mockResources[0]));
    resourceApiSpy.updateResource.and.returnValue(of(mockResources[0]));
    resourceApiSpy.setResourceActive.and.returnValue(of({ ...mockResources[0], active: false }));
    frameworkApiSpy.skills.and.returnValue(of(mockSkills));

    await TestBed.configureTestingModule({
      imports: [ResourceAdminComponent, NoopAnimationsModule],
      providers: [
        { provide: ResourceApiService, useValue: resourceApiSpy },
        { provide: FrameworkApiService, useValue: frameworkApiSpy },
        { provide: ConfirmationService, useValue: confirmSpy },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(ResourceAdminComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('loads catalog and competency data on init', () => {
    expect(apiLoaded()).toBeTrue();
    expect(component.resources().length).toBe(2);
    expect(component.skills().length).toBe(3);
  });

  it('renders the page heading and seeded resources', () => {
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('h1')?.textContent).toContain('Verified Learning Resource Catalog');
    expect(compiled.textContent).toContain('Kubernetes Pod Lifecycle');
    expect(compiled.textContent).toContain('CNCF');
  });

  it('exposes only active competencies as assignment options', () => {
    const options = component.activeSkills();
    expect(options.length).toBe(2);
    expect(options.some((s) => s.name === 'Legacy Skill')).toBeFalse();
  });

  it('debounces the search term into a single trimmed filter request', fakeAsync(() => {
    const initialCalls = resourceApiSpy.adminResources.calls.count();

    component.setSearch({ target: { value: '  terraform  ' } } as unknown as Event);
    tick(250);

    expect(resourceApiSpy.adminResources.calls.count()).toBe(initialCalls + 1);
    expect(lastQuery().page).toBe(0);
    expect(lastQuery().filter.search).toBe('terraform');
  }));

  it('forwards type, difficulty and status filters then resets to the first page', () => {
    component.first.set(20);

    component.setTypeFilter('DOCUMENTATION');
    expect(lastQuery().page).toBe(0);
    expect(lastQuery().filter.type).toBe('DOCUMENTATION');

    component.setDifficultyFilter('ADVANCED');
    expect(lastQuery().filter.difficulty).toBe('ADVANCED');

    component.setStatusFilter('ARCHIVED');
    expect(lastQuery().filter.active).toBeFalse();

    component.setStatusFilter('ACTIVE');
    expect(lastQuery().filter.active).toBeTrue();
  });

  it('sends page, size and sort from lazily loaded table events', () => {
    component.onLazyLoad({
      first: 20,
      rows: 20,
      sortField: 'provider',
      sortOrder: -1,
    } as TableLazyLoadEvent);

    expect(lastQuery().page).toBe(1);
    expect(lastQuery().size).toBe(20);
    expect(lastQuery().sort).toBe('provider,desc');
  });

  it('ignores a lazy load sort field outside the allow list', () => {
    component.onLazyLoad({
      first: 0,
      rows: 10,
      sortField: 'skills',
      sortOrder: 1,
    } as TableLazyLoadEvent);

    expect(lastQuery().sort).toBe('title,asc');
  });

  it('clears every filter and returns to the first page', () => {
    component.setTypeFilter('COURSE');
    component.setStatusFilter('ARCHIVED');

    component.clearFilters();

    expect(lastQuery().page).toBe(0);
    expect(lastQuery().filter).toEqual({
      search: undefined,
      type: undefined,
      difficulty: undefined,
      active: undefined,
    });
  });

  it('opens the editor pre-filled when editing an existing resource', () => {
    component.openResource(mockResources[0]);

    expect(component.dialogOpen()).toBeTrue();
    expect(component.selectedResourceId()).toBe(1);
    expect(component.form.getRawValue().title).toBe('Kubernetes Pod Lifecycle');
    expect(component.form.getRawValue().targetSkillIds).toEqual([10]);
  });

  it('rejects an invalid URL before calling the API', () => {
    component.openResource();
    component.form.patchValue({
      title: 'New Resource',
      url: 'not-a-url',
      provider: 'Provider',
      targetSkillIds: [10],
    });

    component.save();

    expect(component.form.valid).toBeFalse();
    expect(resourceApiSpy.createResource).not.toHaveBeenCalled();
  });

  it('creates a resource with the normalised payload', () => {
    component.openResource();
    component.form.setValue({
      title: '  New Course  ',
      url: 'https://example.com/course',
      provider: '  Provider  ',
      description: '   ',
      type: 'COURSE',
      difficulty: 'BEGINNER',
      language: 'en',
      accessType: 'FREE',
      estimatedHours: 5,
      targetSkillIds: [10, 20],
    });

    component.save();

    expect(resourceApiSpy.createResource).toHaveBeenCalledWith({
      title: 'New Course',
      url: 'https://example.com/course',
      provider: 'Provider',
      description: null,
      type: 'COURSE',
      difficulty: 'BEGINNER',
      language: 'en',
      accessType: 'FREE',
      estimatedHours: 5,
      targetSkillIds: [10, 20],
    });
  });

  it('updates an existing resource instead of creating a new one', () => {
    component.openResource(mockResources[0]);
    component.form.patchValue({ title: 'Updated Title' });

    component.save();

    expect(resourceApiSpy.updateResource).toHaveBeenCalled();
    expect(resourceApiSpy.createResource).not.toHaveBeenCalled();
    expect(resourceApiSpy.updateResource.calls.mostRecent().args[0]).toBe(1);
  });

  it('asks for confirmation before archiving an active resource', () => {
    component.confirmArchive(mockResources[0]);

    expect(confirmSpy.confirm).toHaveBeenCalled();
    expect(resourceApiSpy.setResourceActive).not.toHaveBeenCalled();

    const confirmation = confirmSpy.confirm.calls.mostRecent().args[0];
    confirmation.accept?.();

    expect(resourceApiSpy.setResourceActive).toHaveBeenCalledWith(1, { active: false });
  });

  it('restores an archived resource without a confirmation prompt', () => {
    component.confirmArchive(mockResources[1]);

    expect(confirmSpy.confirm).not.toHaveBeenCalled();
    expect(resourceApiSpy.setResourceActive).toHaveBeenCalledWith(2, { active: true });
  });

  it('surfaces RFC 9457 problem details on failure', () => {
    resourceApiSpy.adminResources.and.returnValue(
      throwError(
        () =>
          new HttpErrorResponse({
            status: 400,
            error: { detail: 'Catalog unavailable', title: 'Service Error' },
          })
      )
    );

    component.reload();

    expect(component.error()).toBe('Catalog unavailable');
  });

  function lastQuery(): ResourcePageQuery {
    return resourceApiSpy.adminResources.calls.mostRecent().args[0];
  }

  function apiLoaded(): boolean {
    return (
      resourceApiSpy.adminResources.calls.count() > 0 && frameworkApiSpy.skills.calls.count() > 0
    );
  }
});
