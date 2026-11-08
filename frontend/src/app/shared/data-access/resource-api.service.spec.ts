import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ResourceApiService } from './resource-api.service';
import { environment } from '../../../environments/environment';
import { LearningResource, ResourceRequest } from '../domain/resource.models';

describe('ResourceApiService', () => {
  let api: ResourceApiService;
  let http: HttpTestingController;

  const resource: LearningResource = {
    id: 7,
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
  };

  const request: ResourceRequest = {
    title: resource.title,
    url: resource.url,
    provider: resource.provider,
    description: resource.description,
    type: resource.type,
    difficulty: resource.difficulty,
    language: resource.language,
    accessType: resource.accessType,
    estimatedHours: resource.estimatedHours,
    targetSkillIds: [10],
  };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    api = TestBed.inject(ResourceApiService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    http.verify();
  });

  it('loads the administrative catalog including archived records', () => {
    let response: LearningResource[] | undefined;

    api.adminResources().subscribe((res) => (response = res));

    const req = http.expectOne(`${environment.apiUrl}/admin/resources`);
    expect(req.request.method).toBe('GET');
    req.flush([resource]);

    expect(response?.length).toBe(1);
    expect(response?.[0].title).toBe('Kubernetes Pod Lifecycle');
  });

  it('creates a resource through the public collection path', () => {
    let created: LearningResource | undefined;

    api.createResource(request).subscribe((res) => (created = res));

    const req = http.expectOne(`${environment.apiUrl}/resources`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(request);
    req.flush(resource);

    expect(created?.id).toBe(7);
    expect(created?.active).toBeTrue();
  });

  it('updates a resource with a full representation', () => {
    let updated: LearningResource | undefined;

    api.updateResource(7, request).subscribe((res) => (updated = res));

    const req = http.expectOne(`${environment.apiUrl}/resources/7`);
    expect(req.request.method).toBe('PUT');
    expect(req.request.body).toEqual(request);
    req.flush(resource);

    expect(updated?.provider).toBe('CNCF');
  });

  it('changes resource status through PATCH', () => {
    let updated: LearningResource | undefined;

    api.setResourceActive(7, { active: false }).subscribe((res) => (updated = res));

    const req = http.expectOne(`${environment.apiUrl}/resources/7`);
    expect(req.request.method).toBe('PATCH');
    expect(req.request.body).toEqual({ active: false });
    req.flush({ ...resource, active: false });

    expect(updated?.active).toBeFalse();
  });
});
