import { CompetencyLevel } from './competency.types';

export interface AdminQuestionRequest {
  skillId: number;
  prompt: string;
  difficulty: CompetencyLevel;
  options: string[];
  correctOptionIndexes: number[];
  explanation: string;
}

export interface AdminQuestion extends AdminQuestionRequest {
  id: number;
}
