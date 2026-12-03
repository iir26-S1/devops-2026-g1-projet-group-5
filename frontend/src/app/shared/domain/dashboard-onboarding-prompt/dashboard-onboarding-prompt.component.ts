import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Button } from 'primeng/button';
import { ActiveAssessmentSessionResponse } from '../../assessment-session.models';
import { JobDetail } from '../../framework.models';
import { DashboardOnboardingState, TargetProfessionStatus } from '../../learner-dashboard.models';
import { StatusIndicatorComponent } from '../../ui/status-indicator/status-indicator.component';

@Component({
  selector: 'app-dashboard-onboarding-prompt',
  standalone: true,
  imports: [RouterLink, Button, StatusIndicatorComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section
      aria-labelledby="onboarding-heading"
      class="border border-surface-200 bg-surface-0 rounded-sm p-5 sm:p-6 flex flex-col gap-5">
      <div class="flex flex-col gap-2">
        <div class="flex items-center gap-2 flex-wrap">
          <span class="text-[11px] font-mono font-medium uppercase tracking-wide text-primary">
            NEXT STEP
          </span>
          <app-status-indicator
            [variant]="statusVariant()"
            [label]="statusLabel()"
            [glyph]="statusGlyph()">
          </app-status-indicator>
        </div>
        <h2
          id="onboarding-heading"
          class="m-0 text-xl font-bold tracking-tight text-surface-900 font-sans">
          {{ heading() }}
        </h2>
        <p class="m-0 max-w-2xl text-[13px] sm:text-sm text-surface-600 font-sans leading-relaxed">
          {{ description() }}
        </p>
      </div>

      <ol class="m-0 flex list-none flex-col gap-3 p-0">
        @for (step of steps(); track step.label) {
          <li class="flex items-start gap-3">
            <span
              class="mt-0.5 inline-flex h-6 w-6 shrink-0 items-center justify-center rounded-xs border font-mono text-xs font-semibold"
              [class.border-primary]="step.state === 'current'"
              [class.text-primary]="step.state === 'current'"
              [class.bg-surface-0]="step.state === 'current'"
              [class.border-surface-200]="step.state !== 'current'"
              [class.text-surface-500]="step.state !== 'current'"
              [class.bg-surface-50]="step.state !== 'current'"
              aria-hidden="true">
              {{ step.index }}
            </span>
            <div class="flex flex-col gap-0.5 min-w-0">
              <span
                class="text-[13px] font-semibold font-sans"
                [class.text-surface-900]="step.state === 'current'"
                [class.text-surface-600]="step.state !== 'current'">
                {{ step.label }}
              </span>
              <span class="text-xs text-surface-600 font-sans leading-relaxed">
                {{ step.detail }}
              </span>
            </div>
          </li>
        }
      </ol>

      <div class="flex items-center gap-3 flex-wrap border-t border-surface-200 pt-4">
        @if (onboardingState() === 'RESUME_FIRST_ASSESSMENT' && activeSession(); as session) {
          <a
            [routerLink]="['/assessments/sessions', session.assessmentId]"
            class="no-underline">
            <p-button
              [label]="'Resume ' + session.targetJobTitle"
              icon="pi pi-play"
              severity="primary"
              size="small"
              styleClass="min-h-11 rounded-sm font-sans">
            </p-button>
          </a>
          <span class="font-mono text-xs text-surface-600">
            {{ session.answeredQuestionCount }}/{{ session.questionBudget }} answered
          </span>
        } @else if (onboardingState() === 'START_FIRST_ASSESSMENT') {
          <a routerLink="/assessments/start" class="no-underline">
            <p-button
              label="Start first assessment"
              icon="pi pi-arrow-right"
              iconPos="right"
              severity="primary"
              size="small"
              styleClass="min-h-11 rounded-sm font-sans">
            </p-button>
          </a>
          @if (targetProfession(); as job) {
            <a [routerLink]="['/jobs', job.id]" class="no-underline">
              <p-button
                label="Review competency expectations"
                icon="pi pi-list"
                severity="secondary"
                size="small"
                [outlined]="true"
                styleClass="min-h-11 rounded-sm font-sans">
              </p-button>
            </a>
          }
        } @else {
          <a routerLink="/jobs" class="no-underline">
            <p-button
              label="Choose target profession"
              icon="pi pi-arrow-right"
              iconPos="right"
              severity="primary"
              size="small"
              styleClass="min-h-11 rounded-sm font-sans">
            </p-button>
          </a>
        }
      </div>
    </section>
  `,
})
export class DashboardOnboardingPromptComponent {
  readonly onboardingState = input.required<DashboardOnboardingState>();
  readonly targetProfessionStatus = input.required<TargetProfessionStatus>();
  readonly targetProfession = input<JobDetail | null>(null);
  readonly activeSession = input<ActiveAssessmentSessionResponse | null>(null);

  readonly heading = computed<string>(() => {
    switch (this.onboardingState()) {
      case 'RESUME_FIRST_ASSESSMENT':
        return 'Resume your diagnostic assessment';
      case 'START_FIRST_ASSESSMENT':
        return 'Run your first diagnostic assessment';
      case 'SELECT_TARGET_PROFESSION':
      default:
        return this.targetProfessionStatus() === 'ARCHIVED'
          ? 'Select an active target profession'
          : 'Select your target profession';
    }
  });

  readonly description = computed<string>(() => {
    switch (this.onboardingState()) {
      case 'RESUME_FIRST_ASSESSMENT':
        return 'Your saved assessment is still open. Answer the remaining questions to generate your first competency diagnostic report.';
      case 'START_FIRST_ASSESSMENT':
        return 'Your target profession baseline is set. Complete a diagnostic assessment to measure observed competency levels against the role expectations.';
      case 'SELECT_TARGET_PROFESSION':
      default:
        return this.targetProfessionStatus() === 'ARCHIVED'
          ? 'Your previously selected profession is archived. Choose an active profession to establish the competency baseline for your assessments.'
          : 'Skill analytics are derived from diagnostic assessments scored against a profession baseline. Choose the engineering role you are preparing for to begin.';
    }
  });

  readonly statusVariant = computed<'info' | 'warning'>(() =>
    this.onboardingState() === 'SELECT_TARGET_PROFESSION' ? 'warning' : 'info'
  );

  readonly statusLabel = computed<string>(() => {
    switch (this.onboardingState()) {
      case 'RESUME_FIRST_ASSESSMENT':
        return 'ASSESSMENT IN PROGRESS';
      case 'START_FIRST_ASSESSMENT':
        return 'BASELINE READY';
      case 'SELECT_TARGET_PROFESSION':
      default:
        return 'BASELINE MISSING';
    }
  });

  readonly statusGlyph = computed<string>(() =>
    this.onboardingState() === 'SELECT_TARGET_PROFESSION' ? '[-]' : '[i]'
  );

  readonly steps = computed<readonly OnboardingStep[]>(() => {
    const state = this.onboardingState();
    const professionDone = this.targetProfessionStatus() === 'ACTIVE';
    const assessmentDone = state === 'ACTIVE_ANALYTICS';

    return [
      {
        index: '1',
        label: 'Select target profession',
        detail: professionDone
          ? 'Profession baseline confirmed.'
          : 'Defines the competency expectations used to score your assessment.',
        state: professionDone ? 'done' : 'current',
      },
      {
        index: '2',
        label: 'Complete a diagnostic assessment',
        detail: assessmentDone
          ? 'Diagnostic report generated.'
          : state === 'RESUME_FIRST_ASSESSMENT'
            ? 'Assessment started and saved. Resume to finish it.'
            : 'Scenario-based questions measure observed competency levels.',
        state: assessmentDone ? 'done' : professionDone ? 'current' : 'pending',
      },
      {
        index: '3',
        label: 'Review skill analytics',
        detail: 'Readiness index, priority gaps, and assessment history appear here once a report exists.',
        state: assessmentDone ? 'current' : 'pending',
      },
    ];
  });
}

interface OnboardingStep {
  readonly index: string;
  readonly label: string;
  readonly detail: string;
  readonly state: 'done' | 'current' | 'pending';
}
