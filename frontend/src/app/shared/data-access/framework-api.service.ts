import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  ActiveStatusRequest,
  Job,
  JobDetail,
  JobRequest,
  JobSkillLevelRequest,
  JobSkillRequest,
  Skill,
  SkillExpectation,
  SkillRequest,
} from '../domain/framework.models';

@Injectable({ providedIn: 'root' })
export class FrameworkApiService {
  private readonly http = inject(HttpClient);
  private readonly base = environment.apiUrl;

  jobs(): Observable<JobDetail[]> {
    return this.http.get<JobDetail[]>(`${this.base}/admin/jobs`);
  }

  publicJobs(): Observable<Job[]> {
    return this.http.get<Job[]>(`${this.base}/jobs`);
  }

  getJob(id: number): Observable<JobDetail> {
    return this.http.get<JobDetail>(`${this.base}/jobs/${id}`);
  }

  skills(): Observable<Skill[]> {
    return this.http.get<Skill[]>(`${this.base}/admin/skills`);
  }

  createJob(request: JobRequest): Observable<Job> {
    return this.http.post<Job>(`${this.base}/jobs`, request);
  }

  updateJob(id: number, request: JobRequest): Observable<Job> {
    return this.http.put<Job>(`${this.base}/jobs/${id}`, request);
  }

  setJobActive(id: number, request: ActiveStatusRequest): Observable<Job> {
    return this.http.patch<Job>(`${this.base}/jobs/${id}`, request);
  }

  createSkill(request: SkillRequest): Observable<Skill> {
    return this.http.post<Skill>(`${this.base}/skills`, request);
  }

  updateSkill(id: number, request: SkillRequest): Observable<Skill> {
    return this.http.put<Skill>(`${this.base}/skills/${id}`, request);
  }

  setSkillActive(id: number, request: ActiveStatusRequest): Observable<Skill> {
    return this.http.patch<Skill>(`${this.base}/skills/${id}`, request);
  }

  assign(jobId: number, request: JobSkillRequest): Observable<SkillExpectation> {
    return this.http.post<SkillExpectation>(`${this.base}/jobs/${jobId}/skills`, request);
  }

  updateLevel(jobId: number, skillId: number, request: JobSkillLevelRequest): Observable<SkillExpectation> {
    return this.http.put<SkillExpectation>(`${this.base}/jobs/${jobId}/skills/${skillId}`, request);
  }

  removeSkill(jobId: number, skillId: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/jobs/${jobId}/skills/${skillId}`);
  }
}
