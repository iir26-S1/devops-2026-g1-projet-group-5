export type AssessmentSessionStatus = 'IN_PROGRESS' | 'COMPLETED';

export interface AssessmentQuestionOption {
  readonly id: number;
  readonly text: string;
}

export interface AssessmentQuestionItem {
  readonly id: number;
  readonly skillId: number;
  readonly skillName: string;
  readonly difficulty: number;
  readonly prompt: string;
  readonly options: readonly AssessmentQuestionOption[];
  readonly selectedOptionIds: readonly number[];
}

export interface AssessmentSessionResponse {
  readonly assessmentId: number;
  readonly jobId: number;
  readonly targetJobTitle: string;
  readonly status: AssessmentSessionStatus;
  readonly startedAt: string;
  readonly questionBudget: number;
  readonly questions: readonly AssessmentQuestionItem[];
}

export interface AssessmentAnswerSubmission {
  readonly questionId: number;
  readonly selectedOptionIds: readonly number[];
}

export interface AnswerSavedResponse extends AssessmentAnswerSubmission {
  readonly savedAt: string;
}

export interface ActiveAssessmentSessionResponse {
  readonly assessmentId: number;
  readonly jobId: number;
  readonly targetJobTitle: string;
  readonly startedAt: string;
  readonly questionBudget: number;
  readonly answeredQuestionCount: number;
}
