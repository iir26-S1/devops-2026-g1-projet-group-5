import { TestBed } from '@angular/core/testing';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { ActivatedRoute, Router, convertToParamMap, provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { FrameworkApiService } from '../../shared/data-access/framework-api.service';
import { QuestionApiService } from '../../shared/data-access/question-api.service';
import { AdminQuestion } from '../../shared/domain/question.models';
import { QuestionEditorComponent } from './question-editor.component';

describe('QuestionEditorComponent', () => {
  it('renders validation errors and preserves the first answer when switching modes', async () => {
    const request: AdminQuestion = {
      id: 23, skillId: 7, difficulty: 2, prompt: 'Which commands list containers?',
      options: ['docker ps', 'docker run', 'docker pull', 'docker rm'],
      correctOptionIndexes: [0], explanation: 'Explanation.',
    };
    const api = jasmine.createSpyObj<QuestionApiService>('QuestionApiService', ['get', 'update']);
    api.get.and.returnValue(of(request));
    api.update.and.returnValue(of(request));
    await TestBed.configureTestingModule({
      imports: [QuestionEditorComponent],
      providers: [
        provideRouter([]), provideNoopAnimations(),
        { provide: ActivatedRoute, useValue: { snapshot: { paramMap: convertToParamMap({ id: 23 }) } } },
        { provide: FrameworkApiService, useValue: { skills: () => of([{ id: 7, name: 'Docker', active: true }]) } },
        { provide: QuestionApiService, useValue: api },
      ],
    }).compileComponents();
    spyOn(TestBed.inject(Router), 'navigate').and.resolveTo(true);
    const fixture = TestBed.createComponent(QuestionEditorComponent);
    const editor = fixture.componentInstance;
    const page = fixture.nativeElement as HTMLElement;
    fixture.detectChanges();
    expect(page.querySelector<HTMLInputElement>('#correct-0')?.checked).toBeTrue();
    page.querySelector<HTMLInputElement>('#multiple-answers')!.click();
    fixture.detectChanges();
    editor.save();
    fixture.detectChanges();
    expect(page.querySelector('#correct-choice-error')?.textContent).toContain('Select at least two correct answers.');
    expect(api.update).not.toHaveBeenCalled();
    page.querySelector<HTMLInputElement>('#correct-2')!.click();
    editor.form.controls.options.at(1).setValue(' docker ps ');
    editor.save();
    fixture.detectChanges();
    expect(page.querySelector('#choice-1')?.getAttribute('aria-describedby')).toBe('choice-1-error');
    expect(page.querySelector('#choice-1-error')?.textContent).toContain('Enter a different answer choice.');
    editor.form.controls.options.at(1).setValue(request.options[1]);
    editor.save();
    const { id, ...body } = request;
    expect(api.update).toHaveBeenCalledOnceWith(id, { ...body, correctOptionIndexes: [0, 2] });
  });
});
