import { UserResponse } from '../../features/auth/data-access/auth.models';
import { AssessmentResultResponse, SkillScore } from './assessment-results.models';
import { ActiveAssessmentSessionResponse } from './assessment-session.models';
import { JobDetail } from './framework.models';

export type DashboardOnboardingState =
  | 'SELECT_TARGET_PROFESSION'
  | 'START_FIRST_ASSESSMENT'
  | 'RESUME_FIRST_ASSESSMENT'
  | 'ACTIVE_ANALYTICS';

export type TargetProfessionStatus = 'NONE' | 'ACTIVE' | 'ARCHIVED';

export type LearningPathAvailability = 'AVAILABLE' | 'UNAVAILABLE';

export type LearningModuleDifficulty = 'BEGINNER' | 'INTERMEDIATE' | 'ADVANCED';

export interface DashboardAssessmentSummary {
  readonly assessmentId: number;
  readonly targetJobId: number;
  readonly targetJobTitle: string;
  readonly completedAt: string;
  readonly questionCount: number;
  readonly overallScorePercent: number;
  readonly overallReadinessIndex: number;
  readonly criticalGapsCount: number;
  readonly moderateGapsCount: number;
  readonly metBenchmarksCount: number;
}

export interface DashboardAssessmentAnalytics {
  readonly completedAssessmentsCount: number;
  readonly latestAssessment: AssessmentResultResponse;
  readonly previousReadinessIndex: number | null;
  readonly readinessDelta: number | null;
  readonly prioritySkills: readonly SkillScore[];
  readonly recentAssessments: readonly DashboardAssessmentSummary[];
}

export interface DashboardLearningModule {
  readonly moduleId: string;
  readonly title: string;
  readonly skillId: number;
  readonly skillName: string;
  readonly provider: string | null;
  readonly difficulty: LearningModuleDifficulty;
  readonly completed: boolean;
}

export interface DashboardMilestone {
  readonly competencyId: number;
  readonly competencyName: string;
  readonly targetLevel: number;
  readonly observedLevel: number | null;
  readonly completedResourcesCount: number;
  readonly totalResourcesCount: number;
}

export interface DashboardLearningPathSummary {
  readonly availability: LearningPathAvailability;
  readonly statusDetail: string;
  readonly completionPercent: number | null;
  readonly completedModulesCount: number;
  readonly totalModulesCount: number;
  readonly activeModules: readonly DashboardLearningModule[];
  readonly nextMilestones: readonly DashboardMilestone[];
}

export interface LearnerDashboardResponse {
  readonly learner: UserResponse;
  readonly onboardingState: DashboardOnboardingState;
  readonly targetProfessionStatus: TargetProfessionStatus;
  readonly targetProfession: JobDetail | null;
  readonly activeSession: ActiveAssessmentSessionResponse | null;
  readonly assessmentAnalytics: DashboardAssessmentAnalytics | null;
  readonly learningPath: DashboardLearningPathSummary;
}
