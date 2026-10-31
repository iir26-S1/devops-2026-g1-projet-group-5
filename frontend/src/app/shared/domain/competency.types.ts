export type CompetencyLevel = 1 | 2 | 3 | 4 | 5;

export type TargetLevel = CompetencyLevel;

export type ObservedLevel = CompetencyLevel | null;

export type LevelDescriptor =
  | 'Novice'
  | 'Advanced Beginner'
  | 'Competent'
  | 'Proficient'
  | 'Expert';

export type GapSeverity = 'critical' | 'moderate' | 'ready' | 'unassessed';

export interface LevelMetadata {
  readonly level: CompetencyLevel;
  readonly code: `L${CompetencyLevel}`;
  readonly label: LevelDescriptor;
  readonly description: string;
}

export const COMPETENCY_LEVEL_METADATA: Readonly<Record<CompetencyLevel, LevelMetadata>> = {
  1: {
    level: 1,
    code: 'L1',
    label: 'Novice',
    description: 'Understands fundamental definitions, terminology, and high-level concepts; requires step-by-step guidance.'
  },
  2: {
    level: 2,
    code: 'L2',
    label: 'Advanced Beginner',
    description: 'Demonstrates basic syntax familiarity, common CLI workflows, and routine operational tasks with reference documentation.'
  },
  3: {
    level: 3,
    code: 'L3',
    label: 'Competent',
    description: 'Independently builds, configures, and debugs standard production services; diagnoses common incidents.'
  },
  4: {
    level: 4,
    code: 'L4',
    label: 'Proficient',
    description: 'Deep production mastery; handles edge cases, resilience patterns, scaling, and security posture.'
  },
  5: {
    level: 5,
    code: 'L5',
    label: 'Expert',
    description: 'Sets architectural direction, defines platform governance standards, leads complex incident investigations, and mentors engineering teams.'
  }
};
