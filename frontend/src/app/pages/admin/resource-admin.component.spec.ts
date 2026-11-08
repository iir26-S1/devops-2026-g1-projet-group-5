import { ComponentFixture, TestBed } from '@angular/core/testing';
import { HttpErrorResponse } from '@angular/common/http';
import { NoopAnimationsModule } from '@angular/platform-browser/animations';
import { ConfirmationService } from 'primeng/api';
import { of, throwError } from 'rxjs';
import { ResourceAdminComponent } from './resource-admin.component';
import { FrameworkApiService } from '../../shared/data-access/framework-api.service';
import { ResourceApiService } from '../../shared/data-access/resource-api.service';
import { LearningResource } from '../../shared/domain/resource.models';
import { Skill } from '../../shared/domain/framework.models';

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

    resourceApiSpy.adminResources.and.returnValue(of(mockResources));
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

  it('filters resources by search term, type, difficulty and status', () => {
    component.setSearch({ target: { value: 'terraform' } } as unknown as Event);
    expect(component.filteredResources().length).toBe(1);
    expect(component.filteredResources()[0].id).toBe(2);

    component.setSearch({ target: { value: '' } } as unknown as Event);
    component.typeFilter.set('DOCUMENTATION');
    expect(component.filteredResources().length).toBe(1);
    expect(component.filteredResources()[0].id).toBe(1);

    component.typeFilter.set('ALL');
    component.difficultyFilter.set('ADVANCED');
    expect(component.filteredResources().length).toBe(1);

    component.difficultyFilter.set('ALL');
    component.statusFilter.set('ARCHIVED');
    expect(component.filteredResources().length).toBe(1);
    expect(component.filteredResources()[0].active).toBeFalse();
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

  function apiLoaded(): boolean {
    return (
      resourceApiSpy.adminResources.calls.count() > 0 && frameworkApiSpy.skills.calls.count() > 0
    );
  }
});
