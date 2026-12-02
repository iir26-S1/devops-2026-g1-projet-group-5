import { CompetencyLevel } from './competency.types';
import { ModelOperationalStatus, RecommendationSource } from './provenance-indicator/provenance-indicator.component';

export type DiagnosticGapSeverity = 'CRITICAL_GAP' | 'MODERATE_GAP' | 'BENCHMARK_MET';

export interface DiagnosticProvenance {
  readonly recommendationId?: string | null;
  readonly recommendationSource: RecommendationSource;
  readonly modelStatus: ModelOperationalStatus;
  readonly modelVersion?: string | null;
  readonly confidenceScore?: number | null;
  readonly summary?: string | null;
}

export interface SkillScore {
  readonly skillId: number;
  readonly skillName: string;
  readonly currentLevel: CompetencyLevel;
  readonly targetLevel: CompetencyLevel;
  readonly gap: number;
  readonly severity: DiagnosticGapSeverity;
  readonly rationale: string;
}

export interface AssessmentResultResponse {
  readonly assessmentId: number;
  readonly targetJobId: number;
  readonly targetJobTitle: string;
  readonly completedAt: string;
  readonly questionCount: number;
  readonly overallScorePercent: number;
  readonly overallReadinessIndex: number;
  readonly atTargetCount: number;
  readonly criticalGapsCount: number;
  readonly moderateGapsCount: number;
  readonly metBenchmarksCount: number;
  readonly provenance?: DiagnosticProvenance | null;
  readonly skillScores: readonly SkillScore[];
}

