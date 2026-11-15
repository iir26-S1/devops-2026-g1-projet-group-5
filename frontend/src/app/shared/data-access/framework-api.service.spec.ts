import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { FrameworkApiService } from './framework-api.service';
import { environment } from '../../../environments/environment';
import { Job, JobDetail, Skill, SkillExpectation } from '../domain/framework.models';

describe('FrameworkApiService', () => {
  let api: FrameworkApiService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    api = TestBed.inject(FrameworkApiService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    http.verify();
  });

  it('loads admin framework catalog endpoints', () => {
    let jobsResponse: JobDetail[] | undefined;
    let skillsResponse: Skill[] | undefined;

    api.jobs().subscribe((res) => (jobsResponse = res));
    api.skills().subscribe((res) => (skillsResponse = res));

    const reqJobs = http.expectOne(`${environment.apiUrl}/admin/jobs`);
    expect(reqJobs.request.method).toBe('GET');
    reqJobs.flush([{ id: 1, title: 'DevOps Engineer', description: 'desc', category: 'Platform', active: true, skills: [] }]);

    const reqSkills = http.expectOne(`${environment.apiUrl}/admin/skills`);
    expect(reqSkills.request.method).toBe('GET');
    reqSkills.flush([{ id: 1, name: 'Docker', category: 'Platform', description: 'desc', active: true }]);

    expect(jobsResponse?.length).toBe(1);
    expect(jobsResponse?.[0].title).toBe('DevOps Engineer');
    expect(skillsResponse?.length).toBe(1);
    expect(skillsResponse?.[0].name).toBe('Docker');
  });

  it('creates a profession using the public collection path', () => {
    let createdJob: Job | undefined;

    api.createJob({ title: 'Platform Engineer', category: 'Platform', description: null })
      .subscribe((res) => (createdJob = res));

    const req = http.expectOne(`${environment.apiUrl}/jobs`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ title: 'Platform Engineer', category: 'Platform', description: null });

    req.flush({ id: 4, title: 'Platform Engineer', category: 'Platform', active: true, skills: [] });
    expect(createdJob?.id).toBe(4);
    expect(createdJob?.title).toBe('Platform Engineer');
  });

  it('updates profession active status via PATCH', () => {
    let updatedJob: Job | undefined;

    api.setJobActive(1, { active: false }).subscribe((res) => (updatedJob = res));

    const req = http.expectOne(`${environment.apiUrl}/jobs/1`);
    expect(req.request.method).toBe('PATCH');
    expect(req.request.body).toEqual({ active: false });

    req.flush({ id: 1, title: 'DevOps Engineer', description: 'desc', category: 'Platform', active: false, skills: [] });
    expect(updatedJob?.active).toBeFalse();
  });

  it('assigns a skill to a profession with target level', () => {
    let expectation: SkillExpectation | undefined;

    api.assign(1, { skillId: 2, targetLevel: 4 }).subscribe((res) => (expectation = res));

    const req = http.expectOne(`${environment.apiUrl}/jobs/1/skills`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ skillId: 2, targetLevel: 4 });

    req.flush({ skillId: 2, name: 'Kubernetes', targetLevel: 4 });
    expect(expectation?.skillId).toBe(2);
    expect(expectation?.targetLevel).toBe(4);
  });

  it('loads public active professions', () => {
    let response: Job[] | undefined;

    api.publicJobs().subscribe((res) => (response = res));

    const req = http.expectOne(`${environment.apiUrl}/jobs`);
    expect(req.request.method).toBe('GET');
    req.flush([{ id: 1, title: 'DevOps Engineer', description: 'Platform automation', category: 'Platform', active: true }]);

    expect(response?.length).toBe(1);
    expect(response?.[0].title).toBe('DevOps Engineer');
  });

  it('loads public job detail with competencies by id', () => {
    let response: JobDetail | undefined;

    api.getJob(1).subscribe((res) => (response = res));

    const req = http.expectOne(`${environment.apiUrl}/jobs/1`);
    expect(req.request.method).toBe('GET');
    req.flush({
      id: 1,
      title: 'DevOps Engineer',
      description: 'Platform automation',
      category: 'Platform',
      active: true,
      skills: [{ skillId: 2, name: 'Docker', targetLevel: 4 }],
    });

    expect(response?.id).toBe(1);
    expect(response?.skills.length).toBe(1);
    expect(response?.skills[0].targetLevel).toBe(4);
  });

  it('removes a skill from a profession', () => {
    let completed = false;

    api.removeSkill(1, 2).subscribe(() => (completed = true));

    const req = http.expectOne(`${environment.apiUrl}/jobs/1/skills/2`);
    expect(req.request.method).toBe('DELETE');
    req.flush(null);

    expect(completed).toBeTrue();
  });
});
