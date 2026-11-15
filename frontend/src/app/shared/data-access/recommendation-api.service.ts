import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { LearningPathResponse, RecommendationRequest } from '../domain/recommendation.models';

@Injectable({ providedIn: 'root' })
export class RecommendationApiService {
  private readonly http = inject(HttpClient);
  private readonly base = environment.apiUrl;

  recommend(request: RecommendationRequest): Observable<LearningPathResponse> {
    return this.http.post<LearningPathResponse>(`${this.base}/recommendations`, request);
  }
}
