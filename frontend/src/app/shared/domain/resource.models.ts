export type ResourceType = 'COURSE' | 'VIDEO' | 'ARTICLE' | 'DOCUMENTATION' | 'WORKSHOP';

export type ResourceDifficulty = 'BEGINNER' | 'INTERMEDIATE' | 'ADVANCED';

export type ResourceAccessType =
  | 'FREE'
  | 'OPEN_ACCESS'
  | 'REGISTRATION_REQUIRED'
  | 'SUBSCRIPTION'
  | 'PAID';

export interface ResourceSkill {
  skillId: number;
  name: string;
}

export interface LearningResource {
  id: number;
  title: string;
  url: string;
  provider: string;
  description: string | null;
  type: ResourceType;
  difficulty: ResourceDifficulty;
  language: string;
  accessType: ResourceAccessType;
  estimatedHours: number;
  active: boolean;
  verificationDate: string;
  skills: ResourceSkill[];
}

export interface ResourceRequest {
  title: string;
  url: string;
  provider: string;
  description: string | null;
  type: ResourceType;
  difficulty: ResourceDifficulty;
  language: string;
  accessType: ResourceAccessType;
  estimatedHours: number;
  targetSkillIds: number[];
}
