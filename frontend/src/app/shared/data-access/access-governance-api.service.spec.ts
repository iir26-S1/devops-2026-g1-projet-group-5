import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '../../../environments/environment';
import { AccessGovernanceApiService } from './access-governance-api.service';

describe('AccessGovernanceApiService', () => {
  let api: AccessGovernanceApiService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    api = TestBed.inject(AccessGovernanceApiService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('loads a filtered page of users', () => {
    api.users(2, 20, 'alex', 'ADMIN').subscribe();

    const request = http.expectOne((candidate) =>
      candidate.url === `${environment.apiUrl}/admin/users`
      && candidate.params.get('page') === '2'
      && candidate.params.get('search') === 'alex'
      && candidate.params.get('role') === 'ADMIN'
    );
    expect(request.request.method).toBe('GET');
    request.flush({ content: [], page: 2, size: 20, totalElements: 0, totalPages: 0, last: true });
  });

  it('sends the optimistic version with a role change', () => {
    api.updateRole(12, { role: 'ADMIN', expectedVersion: 4 }).subscribe();

    const request = http.expectOne(`${environment.apiUrl}/admin/users/12/role`);
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toEqual({ role: 'ADMIN', expectedVersion: 4 });
    request.flush({
      id: 12,
      email: 'alex@example.com',
      fullName: 'Alex Example',
      role: 'ADMIN',
      version: 5,
      targetJobId: null,
    });
  });

  it('loads audit history with server pagination', () => {
    api.auditLogs(1, 20).subscribe();

    const request = http.expectOne((candidate) =>
      candidate.url === `${environment.apiUrl}/admin/audit-logs`
      && candidate.params.get('page') === '1'
    );
    expect(request.request.method).toBe('GET');
    request.flush({ content: [], page: 1, size: 20, totalElements: 0, totalPages: 0, last: true });
  });
});
