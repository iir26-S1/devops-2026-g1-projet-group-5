import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { FrameworkApiService } from '../../shared/data-access/framework-api.service';
import { QuestionApiService } from '../../shared/data-access/question-api.service';
import { Skill } from '../../shared/domain/framework.models';
import { AdminQuestion } from '../../shared/domain/question.models';
import { QuestionBankComponent } from './question-bank.component';

describe('QuestionBankComponent', () => {
  let fixture: ComponentFixture<QuestionBankComponent>;
  let component: QuestionBankComponent;
  let questionApiSpy: jasmine.SpyObj<QuestionApiService>;
  let frameworkApiSpy: jasmine.SpyObj<FrameworkApiService>;

  const mockSkills: Skill[] = [
    { id: 1, name: 'Docker', category: 'Platform', description: 'Containers', active: true },
    { id: 2, name: 'Kubernetes', category: 'Platform', description: 'Orchestration', active: true },
  ];

  const mockQuestions: AdminQuestion[] = [
    {
      id: 101,
      skillId: 1,
      difficulty: 2,
      prompt: 'Which command lists running containers?',
      options: ['docker ps', 'docker run', 'docker build', 'docker stop'],
      correctOptionIndexes: [0],
      explanation: 'docker ps lists containers.',
    },
  ];

  beforeEach(async () => {
    questionApiSpy = jasmine.createSpyObj<QuestionApiService>('QuestionApiService', ['list']);
    frameworkApiSpy = jasmine.createSpyObj<FrameworkApiService>('FrameworkApiService', ['skills']);

    questionApiSpy.list.and.returnValue(of(mockQuestions));
    frameworkApiSpy.skills.and.returnValue(of(mockSkills));

    await TestBed.configureTestingModule({
      imports: [QuestionBankComponent],
      providers: [
        provideRouter([]),
        provideNoopAnimations(),
        { provide: QuestionApiService, useValue: questionApiSpy },
        { provide: FrameworkApiService, useValue: frameworkApiSpy },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(QuestionBankComponent);
    component = fixture.componentInstance;
  });

  it('renders questions and resolves competency names in the table', () => {
    fixture.detectChanges();

    const element = fixture.nativeElement as HTMLElement;
    expect(element.textContent).toContain('Which command lists running containers?');
    expect(element.textContent).toContain('Docker');
    expect(component.skillNames().get(1)).toBe('Docker');
  });

  it('renders empty state when no questions exist', () => {
    questionApiSpy.list.and.returnValue(of([]));
    fixture = TestBed.createComponent(QuestionBankComponent);
    fixture.detectChanges();

    const element = fixture.nativeElement as HTMLElement;
    expect(element.textContent).toContain('No questions found');
  });

  it('renders error state and retries on action', () => {
    questionApiSpy.list.and.returnValue(throwError(() => new Error('Network error')));
    fixture = TestBed.createComponent(QuestionBankComponent);
    fixture.detectChanges();

    const element = fixture.nativeElement as HTMLElement;
    expect(element.textContent).toContain('Could not load questions');

    questionApiSpy.list.and.returnValue(of(mockQuestions));
    const retryButton = element.querySelector<HTMLButtonElement>('app-error-state button');
    retryButton?.click();
    fixture.detectChanges();

    expect(questionApiSpy.list).toHaveBeenCalled();
  });
});
