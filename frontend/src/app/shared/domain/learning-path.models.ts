import { ModelOperationalStatus, RecommendationSource } from './provenance-indicator/provenance-indicator.component';

/** A learning path is only ever produced by a real inference; RULE_ENGINE is not valid here. */
export type LearningPathSource = Extract<RecommendationSource, 'ML_MODEL'>;

export interface RecommendedCourse {
  readonly courseId: string;
  readonly title: string;
  readonly provider: string;
  readonly targetSkillId: number;
  readonly estimatedHours: number;
  readonly difficulty: string;
  readonly confidenceScore: number;
}

export interface LearningPathResponse {
  readonly learnerId: number;
  readonly recommendationSource: LearningPathSource;
  readonly modelStatus: ModelOperationalStatus;
  readonly modelVersion: string;
  readonly recommendations: readonly RecommendedCourse[];
}
