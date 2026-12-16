import { CompetencyLevel } from './competency.types';

export type MilestoneAccessBadge = 'FREE' | 'PAID' | 'SUBSCRIPTION';

export type ResourceDifficulty = 'BEGINNER' | 'INTERMEDIATE' | 'ADVANCED';

export type RecommendationSource = 'ML_MODEL' | 'RULE_ENGINE';

export type CurriculumModelStatus = 'ONLINE' | 'UNAVAILABLE';

export interface CurriculumMilestone {
  readonly milestoneId: number;
  readonly order: number;
  readonly resourceId: number;
  readonly title: string;
  readonly provider: string;
  readonly resourceUrl: string;
  readonly accessBadge: MilestoneAccessBadge;
  readonly estimatedHours: number;
  readonly difficulty: ResourceDifficulty;
  readonly targetSkillId: number;
  readonly targetSkillName: string;
  readonly observedLevel: CompetencyLevel | null;
  readonly targetLevel: CompetencyLevel;
  readonly completed: boolean;
  readonly completedAt: string | null;
}

export interface LearningCurriculum {
  readonly curriculumId: number;
  readonly targetJobId: number;
  readonly targetJobTitle: string;
  readonly generatedAt: string;
  readonly recommendationSource: RecommendationSource;
  readonly modelStatus: CurriculumModelStatus;
  readonly modelVersion: string;
  readonly completedMilestones: number;
  readonly totalMilestones: number;
  readonly progressPercentage: number;
  readonly milestones: readonly CurriculumMilestone[];
}

export interface MilestoneCompletionRequest {
  readonly completed: boolean;
}
