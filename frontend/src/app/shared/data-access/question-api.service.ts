import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { environment } from '../../../environments/environment';
import { AdminQuestion, AdminQuestionRequest } from '../domain/question.models';

@Injectable({ providedIn: 'root' })
export class QuestionApiService {
  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiUrl}/admin/questions`;

  list(filters?: { skillId?: number; difficulty?: number }) {
    let params = new HttpParams();
    if (filters?.skillId != null) {
      params = params.set('skillId', filters.skillId);
    }
    if (filters?.difficulty != null) {
      params = params.set('difficulty', filters.difficulty);
    }
    return this.http.get<AdminQuestion[]>(this.base, { params });
  }

  get(id: number) {
    return this.http.get<AdminQuestion>(`${this.base}/${id}`);
  }

  create(request: AdminQuestionRequest) {
    return this.http.post<AdminQuestion>(this.base, request);
  }

  update(id: number, request: AdminQuestionRequest) {
    return this.http.put<AdminQuestion>(`${this.base}/${id}`, request);
  }
}
