import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  AdminAuditLogPage,
  AdminUser,
  AdminUserPage,
  UpdateUserRoleRequest,
  UserRole,
} from '../domain/access-governance.models';

@Injectable({ providedIn: 'root' })
export class AccessGovernanceApiService {
  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiUrl}/admin`;

  users(page: number, size: number, search: string, role: UserRole | null): Observable<AdminUserPage> {
    let params = new HttpParams().set('page', page).set('size', size);
    if (search?.trim()) params = params.set('search', search.trim());
    if (role) params = params.set('role', role);
    return this.http.get<AdminUserPage>(`${this.base}/users`, { params });
  }

  updateRole(userId: number, request: UpdateUserRoleRequest): Observable<AdminUser> {
    return this.http.put<AdminUser>(`${this.base}/users/${userId}/role`, request);
  }

  auditLogs(page: number, size: number): Observable<AdminAuditLogPage> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<AdminAuditLogPage>(`${this.base}/audit-logs`, { params });
  }
}
