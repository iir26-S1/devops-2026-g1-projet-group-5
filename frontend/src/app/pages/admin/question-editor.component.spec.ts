import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { ActivatedRoute, Router, convertToParamMap, provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { FrameworkApiService } from '../../shared/data-access/framework-api.service';
import { QuestionApiService } from '../../shared/data-access/question-api.service';
import { Skill } from '../../shared/domain/framework.models';
import { AdminQuestion } from '../../shared/domain/question.models';
import { QuestionEditorComponent } from './question-editor.component';

describe('QuestionEditorComponent', () => {
  const skill: Skill = { id: 7, name: 'Docker', category: 'DevOps', description: null, active: true };
  const question: AdminQuestion = {
    id: 23,
    skillId: skill.id,
    difficulty: 2,
    prompt: 'Which command lists containers?',
    options: ['docker ps', 'docker run', 'docker pull', 'docker rm'],
    correctOptionIndexes: [0],
    explanation: 'Docker ps lists running containers.',
  };
  let fixture: ComponentFixture<QuestionEditorComponent>;
  let api: jasmine.SpyObj<QuestionApiService>;
  let framework: jasmine.SpyObj<FrameworkApiService>;
  let route: { snapshot: { paramMap: ReturnType<typeof convertToParamMap> } };
  let navigate: jasmine.Spy;

  beforeEach(async () => {
    api = jasmine.createSpyObj<QuestionApiService>('QuestionApiService', ['get', 'create', 'update']);
    framework = jasmine.createSpyObj<FrameworkApiService>('FrameworkApiService', ['skills']);
    framework.skills.and.returnValue(of([skill]));
    api.get.and.returnValue(of(question));
    api.create.and.returnValue(of(question));
    api.update.and.returnValue(of(question));
    route = { snapshot: { paramMap: convertToParamMap({}) } };

    await TestBed.configureTestingModule({
      imports: [QuestionEditorComponent],
      providers: [
        provideRouter([]),
        provideNoopAnimations(),
        { provide: ActivatedRoute, useValue: route },
        { provide: FrameworkApiService, useValue: framework },
        { provide: QuestionApiService, useValue: api },
      ],
    }).compileComponents();
    navigate = spyOn(TestBed.inject(Router), 'navigate').and.resolveTo(true);
  });

  it('creates a question with trimmed text and preserves the selected first choice', () => {
    fixture = TestBed.createComponent(QuestionEditorComponent);
    fixture.detectChanges();
    const { id, ...request } = question;
    fixture.componentInstance.form.patchValue({ ...request, prompt: `  ${request.prompt} `, correctOptionIndex: 0 });

    fixture.componentInstance.save();

    expect(api.create).toHaveBeenCalledOnceWith(request);
    expect(api.update).not.toHaveBeenCalled();
    expect(navigate).toHaveBeenCalledOnceWith(['/admin/questions']);
  });

  it('blocks missing answers and choices that become duplicates after trimming', () => {
    fixture = TestBed.createComponent(QuestionEditorComponent);
    fixture.detectChanges();
    const editor = fixture.componentInstance;
    const { id, ...request } = question;
    editor.form.patchValue({ ...request, correctOptionIndex: null });
    editor.save();

    expect(editor.form.controls.correctOptionIndex.touched).toBeTrue();
    expect(api.create).not.toHaveBeenCalled();

    editor.form.controls.correctOptionIndex.setValue(0);
    editor.form.controls.options.at(1).setValue(' docker ps ');
    editor.save();

    expect(editor.saveError()).toBe('Enter four distinct answer choices.');
    expect(api.create).not.toHaveBeenCalled();
  });

  it('loads an existing question and saves its edited answer to the same ID', () => {
    route.snapshot.paramMap = convertToParamMap({ id: question.id });
    fixture = TestBed.createComponent(QuestionEditorComponent);
    fixture.detectChanges();
    const editor = fixture.componentInstance;
    const { id, ...request } = question;

    expect(api.get).toHaveBeenCalledOnceWith(id);
    expect(editor.form.controls.prompt.value).toBe(request.prompt);
    expect(editor.form.controls.correctOptionIndex.value).toBe(0);
    editor.form.controls.correctOptionIndex.setValue(1);
    editor.save();

    expect(api.update).toHaveBeenCalledOnceWith(id, { ...request, correctOptionIndexes: [1] });
    expect(api.create).not.toHaveBeenCalled();
  });

  it('uses checkboxes and requires a second answer in multiple-answer mode', () => {
    fixture = TestBed.createComponent(QuestionEditorComponent);
    fixture.detectChanges();
    const { id, ...request } = question;
    const editor = fixture.componentInstance;
    editor.form.patchValue({ ...request, correctOptionIndex: 0 });
    const page = fixture.nativeElement as HTMLElement;
    page.querySelector<HTMLInputElement>('#multiple-answers')!.click();
    fixture.detectChanges();

    expect(page.querySelector<HTMLInputElement>('#correct-0')?.type).toBe('checkbox');
    editor.save();
    expect(editor.answerError()).toBe('Select at least two correct answers.');
    expect(api.create).not.toHaveBeenCalled();

    page.querySelector<HTMLInputElement>('#correct-2')!.click();
    editor.save();
    expect(api.create).toHaveBeenCalledOnceWith({ ...request, correctOptionIndexes: [0, 2] });
  });

  it('checks every saved answer when reopening a multiple-answer question', () => {
    api.get.and.returnValue(of({ ...question, correctOptionIndexes: [1, 3] }));
    route.snapshot.paramMap = convertToParamMap({ id: question.id });
    fixture = TestBed.createComponent(QuestionEditorComponent);
    fixture.detectChanges();
    const editor = fixture.componentInstance;

    expect(editor.form.controls.multipleAnswers.value).toBeTrue();
    expect(editor.isCorrectChoice(0)).toBeFalse();
    expect(editor.isCorrectChoice(1)).toBeTrue();
    expect(editor.isCorrectChoice(3)).toBeTrue();
  });

  it('requires a replacement when the saved competency is archived', () => {
    route.snapshot.paramMap = convertToParamMap({ id: question.id });
    framework.skills.and.returnValue(of([{ ...skill, active: false }]));
    fixture = TestBed.createComponent(QuestionEditorComponent);
    fixture.detectChanges();
    const editor = fixture.componentInstance;

    expect(editor.form.controls.skillId.value).toBeNull();
    editor.save();

    expect(fixture.nativeElement.textContent).toContain('Docker is archived');
    expect(api.update).not.toHaveBeenCalled();
  });
});
