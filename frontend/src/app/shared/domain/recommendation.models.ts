import { CompetencyLevel } from './competency.types';
import { ResourceAccessType, ResourceDifficulty, ResourceType } from './resource.models';

export type RecommendationSource = 'ML_MODEL' | 'RULE_ENGINE';

export type ModelStatus = 'ONLINE' | 'DEGRADED' | 'FALLBACK';

export type GapSeverity = 'CRITICAL' | 'MODERATE' | 'LOW';

export interface RecommendedGap {
  skillId: number;
  skillName: string | null;
  currentLevel: CompetencyLevel;
  targetLevel: CompetencyLevel;
  deficit: number;
  severity: GapSeverity;
}

export interface RecommendedModule {
  resourceId: number;
  title: string;
  provider: string;
  url: string;
  resourceType: ResourceType;
  difficulty: ResourceDifficulty;
  language: string;
  accessType: ResourceAccessType;
  targetSkillId: number;
  targetSkillName: string | null;
  estimatedHours: number;
  gapSeverity: GapSeverity | null;
  relevanceScore: number;
  confidenceScore: number;
  justification: string;
}

export interface LearningPathResponse {
  targetJobId: number;
  recommendationSource: RecommendationSource;
  modelStatus: ModelStatus;
  modelVersion: string;
  confidenceScore: number;
  generatedAt: string;
  overallReadinessIndex: number;
  gaps: RecommendedGap[];
  recommendations: RecommendedModule[];
}

export interface SkillAssessmentInput {
  skillId: number;
  currentLevel: CompetencyLevel;
}

export interface RecommendationRequest {
  skillAssessments: SkillAssessmentInput[];
  maxRecommendations?: number;
}
