import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AssessmentResultResponse } from '../domain/assessment-results.models';

@Injectable({ providedIn: 'root' })
export class AssessmentResultsApiService {
  private readonly http = inject(HttpClient);
  private readonly base = environment.apiUrl;

  getResults(assessmentId: number): Observable<AssessmentResultResponse> {
    return this.http.get<AssessmentResultResponse>(`${this.base}/assessments/${assessmentId}/results`);
  }
}

