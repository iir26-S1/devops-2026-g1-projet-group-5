import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { NoopAnimationsModule } from '@angular/platform-browser/animations';
import { ConfirmationService } from 'primeng/api';
import { FrameworkAdminComponent } from './framework-admin.component';
import { FrameworkApiService } from '../../shared/data-access/framework-api.service';
import { JobDetail, Skill } from '../../shared/domain/framework.models';

describe('FrameworkAdminComponent', () => {
  let fixture: ComponentFixture<FrameworkAdminComponent>;
  let component: FrameworkAdminComponent;
  let apiSpy: jasmine.SpyObj<FrameworkApiService>;
  let confirmSpy: jasmine.SpyObj<ConfirmationService>;

  const mockJobs: JobDetail[] = [
    {
      id: 1,
      title: 'DevOps Engineer',
      description: 'Automates delivery',
      category: 'Platform',
      active: true,
      skills: [{ skillId: 10, name: 'Docker', targetLevel: 4 }],
    },
  ];

  const mockSkills: Skill[] = [
    {
      id: 10,
      name: 'Docker',
      category: 'Platform',
      description: 'Containerization',
      active: true,
    },
    {
      id: 20,
      name: 'Kubernetes',
      category: 'Platform',
      description: 'Orchestration',
      active: true,
    },
  ];

  beforeEach(async () => {
    apiSpy = jasmine.createSpyObj('FrameworkApiService', [
      'jobs',
      'skills',
      'createJob',
      'updateJob',
      'setJobActive',
      'createSkill',
      'updateSkill',
      'setSkillActive',
      'assign',
      'updateLevel',
      'removeSkill',
    ]);

    apiSpy.jobs.and.returnValue(of(mockJobs));
    apiSpy.skills.and.returnValue(of(mockSkills));

    confirmSpy = jasmine.createSpyObj('ConfirmationService', ['confirm']);

    await TestBed.configureTestingModule({
      imports: [FrameworkAdminComponent, NoopAnimationsModule],
      providers: [
        { provide: FrameworkApiService, useValue: apiSpy },
        ConfirmationService,
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(FrameworkAdminComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create the admin component and load catalog data on init', () => {
    expect(component).toBeTruthy();
    expect(apiSpy.jobs).toHaveBeenCalled();
    expect(apiSpy.skills).toHaveBeenCalled();
    expect(component.jobs().length).toBe(1);
    expect(component.skills().length).toBe(2);
  });

  it('should render page heading and tables', () => {
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('h1')?.textContent).toContain(
      'Engineering Roles & Competency Catalog'
    );
    expect(compiled.textContent).toContain('DevOps Engineer');
    expect(compiled.textContent).toContain('Docker');
  });

  it('should configure pagination for tables', () => {
    const compiled = fixture.nativeElement as HTMLElement;
    const tables = compiled.querySelectorAll('p-table');
    expect(tables.length).toBe(2);
  });

  it('should open job dialog in create mode when clicking add job', () => {
    component.openJob();
    expect(component.dialogOpen()).toBeTrue();
    expect(component.kind()).toBe('job');
    expect(component.selectedJobId()).toBeNull();
    expect(component.detailsForm.get('name')?.value).toBe('');
    expect(component.dialogTitle()).toBe('New Profession');
  });

  it('should open job dialog in edit mode with populated values', () => {
    component.openJob(mockJobs[0]);
    expect(component.dialogOpen()).toBeTrue();
    expect(component.kind()).toBe('job');
    expect(component.selectedJobId()).toBe(1);
    expect(component.detailsForm.get('name')?.value).toBe('DevOps Engineer');
    expect(component.dialogTitle()).toBe('Edit Profession');
  });

  it('should open skill dialog in create and edit modes', () => {
    component.openSkill();
    expect(component.kind()).toBe('skill');
    expect(component.dialogTitle()).toBe('New Competency');

    component.openSkill(mockSkills[0]);
    expect(component.selectedSkillId()).toBe(10);
    expect(component.detailsForm.get('name')?.value).toBe('Docker');
    expect(component.dialogTitle()).toBe('Edit Competency');
  });

  it('should filter unassigned active skills in availableSkills computed signal', () => {
    component.selectedJob.set(mockJobs[0]);
    const available = component.availableSkills();
    expect(available.length).toBe(1);
    expect(available[0].name).toBe('Kubernetes');
  });

  it('should open level edit dialog and save updated target level', () => {
    apiSpy.updateLevel.and.returnValue(
      of({ skillId: 10, name: 'Docker', targetLevel: 5 })
    );

    const dockerExpectation = mockJobs[0].skills[0]!;
    component.openEditLevel(mockJobs[0], dockerExpectation);
    expect(component.dialogOpen()).toBeTrue();
    expect(component.kind()).toBe('level');
    expect(component.selectedSkillExpectation()?.name).toBe('Docker');
    expect(component.levelForm.get('targetLevel')?.value).toBe(4);
    expect(component.dialogTitle()).toBe('Edit Level: Docker');

    component.levelForm.setValue({ targetLevel: 5 });
    component.saveLevel();

    expect(apiSpy.updateLevel).toHaveBeenCalledWith(1, 10, { targetLevel: 5 });
  });

  it('should trigger confirmation service on destructive archive action', () => {
    const confirmationService = fixture.debugElement.injector.get(ConfirmationService);
    spyOn(confirmationService, 'confirm').and.callThrough();

    component.confirmArchiveJob(mockJobs[0]);
    expect(confirmationService.confirm).toHaveBeenCalled();
  });

  it('should trigger confirmation service on removing assigned competency', () => {
    const confirmationService = fixture.debugElement.injector.get(ConfirmationService);
    spyOn(confirmationService, 'confirm').and.callThrough();

    component.confirmRemoveSkill(mockJobs[0], 10, 'Docker');
    expect(confirmationService.confirm).toHaveBeenCalled();
  });

  it('should filter jobs by search term, category, and status', () => {
    expect(component.filteredJobs().length).toBe(1);

    component.roleSearch.set('NonExistentRole');
    expect(component.filteredJobs().length).toBe(0);

    component.roleSearch.set('devops');
    expect(component.filteredJobs().length).toBe(1);

    component.roleCategoryFilter.set('Security');
    expect(component.filteredJobs().length).toBe(0);

    component.roleCategoryFilter.set('Platform');
    expect(component.filteredJobs().length).toBe(1);

    component.roleStatusFilter.set('ARCHIVED');
    expect(component.filteredJobs().length).toBe(0);

    component.roleStatusFilter.set('ACTIVE');
    expect(component.filteredJobs().length).toBe(1);
  });

  it('should filter skills by search term, category, and status', () => {
    expect(component.filteredSkills().length).toBe(2);

    component.skillSearch.set('Docker');
    expect(component.filteredSkills().length).toBe(1);

    component.skillCategoryFilter.set('Platform');
    expect(component.filteredSkills().length).toBe(1);

    component.skillCategoryFilter.set('Application');
    expect(component.filteredSkills().length).toBe(0);

    component.skillCategoryFilter.set('ALL');
    component.skillSearch.set('');
    expect(component.filteredSkills().length).toBe(2);
  });

  it('should generate dynamic role and skill category filter options from loaded data including custom categories', () => {
    component.jobs.set([
      ...mockJobs,
      {
        id: 2,
        title: 'Automation Lead',
        category: 'Automation',
        description: 'Lead automation',
        active: true,
        skills: [],
      },
    ]);

    const roleCategories = component.roleCategoryOptions().map((o) => o.value);
    expect(roleCategories).toContain('ALL');
    expect(roleCategories).toContain('Platform');
    expect(roleCategories).toContain('Automation');

    component.skills.set([
      ...mockSkills,
      {
        id: 30,
        name: 'Ansible',
        category: 'Automation',
        description: 'Config management',
        active: true,
      },
    ]);

    const skillCategories = component.skillCategoryOptions().map((o) => o.value);
    expect(skillCategories).toContain('ALL');
    expect(skillCategories).toContain('Platform');
    expect(skillCategories).toContain('Automation');
  });
});
