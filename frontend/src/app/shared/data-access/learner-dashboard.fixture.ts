import { UserResponse } from '../../features/auth/data-access/auth.models';
import { AssessmentResultResponse } from '../domain/assessment-results.models';
import { JobDetail } from '../domain/framework.models';
import { LearnerDashboardResponse } from '../domain/learner-dashboard.models';

export const LEARNER: UserResponse = {
  id: 42,
  email: 'candidate@engineering.org',
  fullName: 'Candidate User',
  role: 'LEARNER',
  targetJobId: 1,
};

export const TARGET_PROFESSION: JobDetail = {
  id: 1,
  title: 'DevOps Engineer',
  description: 'Platform delivery and operations.',
  category: 'Platform',
  active: true,
  skills: [
    { skillId: 10, name: 'Docker', targetLevel: 4 },
    { skillId: 11, name: 'Kubernetes', targetLevel: 3 },
  ],
};

const LATEST_ASSESSMENT: AssessmentResultResponse = {
  assessmentId: 501,
  targetJobId: 1,
  targetJobTitle: 'DevOps Engineer',
  completedAt: '2026-12-01T10:00:00Z',
  questionCount: 12,
  overallScorePercent: 62.5,
  overallReadinessIndex: 0.55,
  atTargetCount: 1,
  criticalGapsCount: 1,
  moderateGapsCount: 0,
  metBenchmarksCount: 1,
  skillScores: [
    {
      skillId: 10,
      skillName: 'Docker',
      currentLevel: 2,
      targetLevel: 4,
      gap: -2,
      severity: 'CRITICAL_GAP',
      rationale: 'Container packaging not demonstrated.',
    },
    {
      skillId: 11,
      skillName: 'Kubernetes',
      currentLevel: 3,
      targetLevel: 3,
      gap: 0,
      severity: 'BENCHMARK_MET',
      rationale: 'Baseline orchestration knowledge confirmed.',
    },
  ],
};

export const ANALYTICS_DASHBOARD: LearnerDashboardResponse = {
  learner: LEARNER,
  onboardingState: 'ACTIVE_ANALYTICS',
  targetProfessionStatus: 'ACTIVE',
  targetProfession: TARGET_PROFESSION,
  activeSession: null,
  assessmentAnalytics: {
    completedAssessmentsCount: 2,
    latestAssessment: LATEST_ASSESSMENT,
    previousReadinessIndex: 0.3,
    readinessDelta: 0.25,
    prioritySkills: [LATEST_ASSESSMENT.skillScores[0]],
    recentAssessments: [
      {
        ...LATEST_ASSESSMENT,
      },
    ],
  },
  learningPath: {
    availability: 'UNAVAILABLE',
    statusDetail: 'Learning path generation ships with US-10 and US-11.',
    completionPercent: null,
    completedModulesCount: 0,
    totalModulesCount: 0,
    activeModules: [],
    nextMilestones: [],
  },
};
