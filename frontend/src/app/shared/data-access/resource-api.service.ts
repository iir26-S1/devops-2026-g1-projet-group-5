import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ActiveStatusRequest } from '../domain/framework.models';
import {
  LearningResource,
  PageResponse,
  ResourcePageQuery,
  ResourceRequest,
} from '../domain/resource.models';

@Injectable({ providedIn: 'root' })
export class ResourceApiService {
  private readonly http = inject(HttpClient);
  private readonly base = environment.apiUrl;

  adminResources(query: ResourcePageQuery): Observable<PageResponse<LearningResource>> {
    const { search, type, difficulty, active } = query.filter;
    let params = new HttpParams().set('page', query.page).set('size', query.size).set('sort', query.sort);

    if (search && search.trim().length > 0) {
      params = params.set('search', search.trim());
    }
    if (type) {
      params = params.set('type', type);
    }
    if (difficulty) {
      params = params.set('difficulty', difficulty);
    }
    if (active !== undefined) {
      params = params.set('active', active);
    }

    return this.http.get<PageResponse<LearningResource>>(`${this.base}/admin/resources`, { params });
  }

  createResource(request: ResourceRequest): Observable<LearningResource> {
    return this.http.post<LearningResource>(`${this.base}/resources`, request);
  }

  updateResource(id: number, request: ResourceRequest): Observable<LearningResource> {
    return this.http.put<LearningResource>(`${this.base}/resources/${id}`, request);
  }

  setResourceActive(id: number, request: ActiveStatusRequest): Observable<LearningResource> {
    return this.http.patch<LearningResource>(`${this.base}/resources/${id}`, request);
  }
}
