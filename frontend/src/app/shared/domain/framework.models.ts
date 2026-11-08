import { CompetencyLevel } from './competency.types';

export interface Job {
  id: number;
  title: string;
  description: string | null;
  category: string;
  active: boolean;
}

export interface JobDetail extends Job {
  skills: SkillExpectation[];
}

export interface Skill {
  id: number;
  name: string;
  category: string;
  description: string | null;
  active: boolean;
}

export interface SkillExpectation {
  skillId: number;
  name: string;
  targetLevel: CompetencyLevel;
}

export interface JobRequest {
  title: string;
  description: string | null;
  category: string;
}

export interface SkillRequest {
  name: string;
  category: string;
  description: string | null;
}

export interface ActiveStatusRequest {
  active: boolean;
}

export interface JobSkillRequest {
  skillId: number;
  targetLevel: CompetencyLevel;
}

export interface JobSkillLevelRequest {
  targetLevel: CompetencyLevel;
}
