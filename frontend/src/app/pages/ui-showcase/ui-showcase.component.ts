import { Component, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Button } from 'primeng/button';
import { ConfirmationService } from 'primeng/api';

import { PageHeaderComponent } from '../../shared/ui/page-header/page-header.component';
import { StatusIndicatorComponent } from '../../shared/ui/status-indicator/status-indicator.component';
import { FormFieldComponent } from '../../shared/ui/form-field/form-field.component';
import { EmptyStateComponent } from '../../shared/ui/empty-state/empty-state.component';
import { ErrorStateComponent } from '../../shared/ui/error-state/error-state.component';

import { SkillLevelIndicatorComponent } from '../../shared/domain/skill-level/skill-level-indicator.component';
import { CompetencyStepperComponent } from '../../shared/domain/competency-stepper/competency-stepper.component';
import { SkillGapIndicatorComponent } from '../../shared/domain/skill-gap/skill-gap-indicator.component';
import { CompetencyResultRowComponent } from '../../shared/domain/competency-result-row/competency-result-row.component';

import { AssessmentProgressComponent } from '../../shared/domain/assessment-progress/assessment-progress.component';
import {
  AssessmentSaveStatusComponent,
  AssessmentSaveState
} from '../../shared/domain/assessment-save-status/assessment-save-status.component';
import {
  ProvenanceIndicatorComponent,
  RecommendationSource
} from '../../shared/domain/provenance-indicator/provenance-indicator.component';
import {
  LearningMilestoneComponent,
  LearningMilestoneData
} from '../../shared/domain/learning-milestone/learning-milestone.component';

@Component({
  selector: 'app-ui-showcase',
  standalone: true,
  imports: [
    CommonModule,
    Button,
    PageHeaderComponent,
    StatusIndicatorComponent,
    FormFieldComponent,
    EmptyStateComponent,
    ErrorStateComponent,
    SkillLevelIndicatorComponent,
    CompetencyStepperComponent,
    SkillGapIndicatorComponent,
    CompetencyResultRowComponent,
    AssessmentProgressComponent,
    AssessmentSaveStatusComponent,
    ProvenanceIndicatorComponent,
    LearningMilestoneComponent
  ],
  templateUrl: './ui-showcase.component.html'
})
export class UiShowcaseComponent {
  // Navigation active section
  readonly activeSection = signal<string>('group-c');

  // Interactive Assessment Save Status state
  readonly liveSaveStatus = signal<AssessmentSaveState>('saved');
  readonly liveLastSaved = signal<string | null>('14:32:05');
  readonly liveErrorMessage = signal<string>('Save failed: Network connection interrupted');
  readonly liveAllowRetry = signal<boolean>(true);

  // Interactive Learning Milestones
  readonly milestone1 = signal<LearningMilestoneData>({
    competencyId: 101,
    competencyName: 'Container Orchestration (Kubernetes)',
    targetLevel: 4,
    observedLevel: 2,
    prerequisiteFor: ['CI/CD Deployment Pipelines', 'Cloud Native Architecture'],
    resources: [
      {
        courseId: 'k8s-pod-lifecycle',
        title: 'Kubernetes Pod Lifecycle & Rolling Updates',
        provider: 'Kubernetes Documentation',
        url: 'https://kubernetes.io/docs/concepts/workloads/pods/pod-lifecycle/',
        difficulty: 'INTERMEDIATE',
        access: 'OPEN_ACCESS',
        completed: false
      },
      {
        courseId: 'k8s-networking-cni',
        title: 'Container Network Interface (CNI) Architecture',
        provider: 'Linux Foundation',
        url: 'https://training.linuxfoundation.org',
        difficulty: 'ADVANCED',
        access: 'PAID',
        completed: false
      }
    ]
  });

  readonly milestone2 = signal<LearningMilestoneData>({
    competencyId: 102,
    competencyName: 'Infrastructure as Code (Terraform)',
    targetLevel: 4,
    observedLevel: null,
    prerequisiteFor: ['Automated Staging Environments'],
    resources: [
      {
        courseId: 'tf-state-locking',
        title: 'Remote State Management & State Locking with DynamoDB',
        provider: 'HashiCorp Learn',
        url: 'https://developer.hashicorp.com/terraform',
        difficulty: 'INTERMEDIATE',
        access: 'FREE',
        completed: true
      },
      {
        courseId: 'tf-module-pattern',
        title: 'Reusable Terraform Module Patterns & Testing',
        provider: 'HashiCorp Documentation',
        url: 'https://developer.hashicorp.com/terraform',
        difficulty: 'ADVANCED',
        access: 'OPEN_ACCESS',
        completed: false
      }
    ]
  });

  // Interactive assessment progress slider
  readonly progressIndex = signal<number>(7);
  readonly progressTotal = signal<number>(18);

  // Form field demonstration state
  readonly emailInput = signal<string>('candidate@skillgap.dev');
  readonly invalidInput = signal<string>('invalid-format');

  constructor(private readonly confirmationService: ConfirmationService) {}

  setSaveState(status: AssessmentSaveState): void {
    this.liveSaveStatus.set(status);
    if (status === 'saved') {
      const now = new Date();
      const timeStr = now.toTimeString().split(' ')[0];
      this.liveLastSaved.set(timeStr);
    }
  }

  onRetrySave(): void {
    this.liveSaveStatus.set('saving');
    setTimeout(() => {
      this.setSaveState('saved');
    }, 900);
  }

  onMilestone1Toggle(event: { courseId: string; completed: boolean }): void {
    const current = this.milestone1();
    const updated = {
      ...current,
      resources: current.resources.map((r) =>
        r.courseId === event.courseId ? { ...r, completed: event.completed } : r
      )
    };
    this.milestone1.set(updated);
  }

  onMilestone2Toggle(event: { courseId: string; completed: boolean }): void {
    const current = this.milestone2();
    const updated = {
      ...current,
      resources: current.resources.map((r) =>
        r.courseId === event.courseId ? { ...r, completed: event.completed } : r
      )
    };
    this.milestone2.set(updated);
  }

  triggerConfirmDemo(): void {
    this.confirmationService.confirm({
      header: 'Pause Assessment Session?',
      message: 'Your progress has been autosaved. You can resume this session at any time within 30 days.',
      icon: 'pi pi-exclamation-triangle',
      acceptLabel: 'Pause Session',
      rejectLabel: 'Continue Assessment',
      accept: () => {
        this.setSaveState('saved');
      }
    });
  }
}
