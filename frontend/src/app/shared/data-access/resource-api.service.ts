import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ActiveStatusRequest } from '../domain/framework.models';
import { LearningResource, ResourceRequest } from '../domain/resource.models';

@Injectable({ providedIn: 'root' })
export class ResourceApiService {
  private readonly http = inject(HttpClient);
  private readonly base = environment.apiUrl;

  adminResources(): Observable<LearningResource[]> {
    return this.http.get<LearningResource[]>(`${this.base}/admin/resources`);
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
