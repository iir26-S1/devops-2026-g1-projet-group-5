import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ResourceApiService } from './resource-api.service';
import { environment } from '../../../environments/environment';
import { LearningResource, PageResponse, ResourceRequest } from '../domain/resource.models';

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

  const page: PageResponse<LearningResource> = {
    content: [resource],
    totalElements: 1,
    totalPages: 1,
    number: 0,
    size: 10,
    numberOfElements: 1,
    first: true,
    last: true,
    empty: false,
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

  it('loads the administrative catalog with paging parameters only', () => {
    let response: PageResponse<LearningResource> | undefined;

    api
      .adminResources({ page: 2, size: 25, sort: 'provider,desc', filter: {} })
      .subscribe((res) => (response = res));

    const req = http.expectOne(
      (request) => request.url === `${environment.apiUrl}/admin/resources`
    );
    expect(req.request.method).toBe('GET');
    expect(req.request.params.get('page')).toBe('2');
    expect(req.request.params.get('size')).toBe('25');
    expect(req.request.params.get('sort')).toBe('provider,desc');
    expect(req.request.params.has('search')).toBeFalse();
    expect(req.request.params.has('type')).toBeFalse();
    expect(req.request.params.has('difficulty')).toBeFalse();
    expect(req.request.params.has('active')).toBeFalse();
    req.flush(page);

    expect(response?.totalElements).toBe(1);
    expect(response?.content[0].title).toBe('Kubernetes Pod Lifecycle');
  });

  it('appends trimmed search, type, difficulty and active filters', () => {
    api
      .adminResources({
        page: 0,
        size: 10,
        sort: 'title,asc',
        filter: { search: '  kube  ', type: 'DOCUMENTATION', difficulty: 'BEGINNER', active: false },
      })
      .subscribe();

    const req = http.expectOne(
      (request) => request.url === `${environment.apiUrl}/admin/resources`
    );
    expect(req.request.params.get('search')).toBe('kube');
    expect(req.request.params.get('type')).toBe('DOCUMENTATION');
    expect(req.request.params.get('difficulty')).toBe('BEGINNER');
    expect(req.request.params.get('active')).toBe('false');
    req.flush(page);
  });

  it('drops a blank search term', () => {
    api
      .adminResources({ page: 0, size: 10, sort: 'title,asc', filter: { search: '   ' } })
      .subscribe();

    const req = http.expectOne(
      (request) => request.url === `${environment.apiUrl}/admin/resources`
    );
    expect(req.request.params.has('search')).toBeFalse();
    req.flush(page);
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
