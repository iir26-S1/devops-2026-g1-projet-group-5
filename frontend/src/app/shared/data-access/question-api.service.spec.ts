import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '../../../environments/environment';
import { AdminQuestion, AdminQuestionRequest } from '../domain/question.models';
import { QuestionApiService } from './question-api.service';

describe('QuestionApiService', () => {
  let api: QuestionApiService;
  let http: HttpTestingController;

  const mockQuestion: AdminQuestion = {
    id: 1,
    skillId: 10,
    difficulty: 2,
    prompt: 'Which command runs containers?',
    options: ['docker run', 'docker build', 'docker stop', 'docker rm'],
    correctOptionIndexes: [0],
    explanation: 'docker run creates and starts a container.',
  };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    api = TestBed.inject(QuestionApiService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    http.verify();
  });

  it('lists questions without query params when filters are omitted', () => {
    let result: AdminQuestion[] | undefined;
    api.list().subscribe((data) => (result = data));

    const req = http.expectOne(`${environment.apiUrl}/admin/questions`);
    expect(req.request.method).toBe('GET');
    expect(req.request.params.keys().length).toBe(0);
    req.flush([mockQuestion]);

    expect(result).toEqual([mockQuestion]);
  });

  it('lists questions with filter query params when provided', () => {
    let result: AdminQuestion[] | undefined;
    api.list({ skillId: 10, difficulty: 2 }).subscribe((data) => (result = data));

    const req = http.expectOne(
      (r) =>
        r.url === `${environment.apiUrl}/admin/questions` &&
        r.params.get('skillId') === '10' &&
        r.params.get('difficulty') === '2'
    );
    expect(req.request.method).toBe('GET');
    req.flush([mockQuestion]);

    expect(result).toEqual([mockQuestion]);
  });

  it('gets a question by id', () => {
    let result: AdminQuestion | undefined;
    api.get(1).subscribe((data) => (result = data));

    const req = http.expectOne(`${environment.apiUrl}/admin/questions/1`);
    expect(req.request.method).toBe('GET');
    req.flush(mockQuestion);

    expect(result).toEqual(mockQuestion);
  });

  it('creates a new question', () => {
    const request: AdminQuestionRequest = {
      skillId: 10,
      difficulty: 2,
      prompt: 'Which command runs containers?',
      options: ['docker run', 'docker build', 'docker stop', 'docker rm'],
      correctOptionIndexes: [0],
      explanation: 'docker run creates and starts a container.',
    };

    let result: AdminQuestion | undefined;
    api.create(request).subscribe((data) => (result = data));

    const req = http.expectOne(`${environment.apiUrl}/admin/questions`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(request);
    req.flush({ ...request, id: 5 });

    expect(result?.id).toBe(5);
  });

  it('updates an existing question', () => {
    const request: AdminQuestionRequest = {
      skillId: 10,
      difficulty: 3,
      prompt: 'Updated prompt',
      options: ['A', 'B', 'C', 'D'],
      correctOptionIndexes: [1, 2],
      explanation: 'Updated explanation.',
    };

    let result: AdminQuestion | undefined;
    api.update(1, request).subscribe((data) => (result = data));

    const req = http.expectOne(`${environment.apiUrl}/admin/questions/1`);
    expect(req.request.method).toBe('PUT');
    expect(req.request.body).toEqual(request);
    req.flush({ ...request, id: 1 });

    expect(result?.difficulty).toBe(3);
    expect(result?.correctOptionIndexes).toEqual([1, 2]);
  });
});
