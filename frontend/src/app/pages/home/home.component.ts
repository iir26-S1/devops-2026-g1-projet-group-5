import { Component, computed, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Button } from 'primeng/button';
import { Tag } from 'primeng/tag';
import { ProgressBar } from 'primeng/progressbar';

export interface SkillDelta {
  name: string;
  category: string;
  currentLevel: number;
  targetLevel: number;
  status: 'proficient' | 'moderate-gap' | 'critical-gap';
  gapDescription: string;
}

export interface RoleBenchmark {
  id: string;
  title: string;
  track: string;
  illustrativeProfile: string;
  readinessPercentage: number;
  totalCompetencies: number;
  identifiedGapsCount: number;
  coreCompetencies: string[];
  skillMatrix: SkillDelta[];
  recommendedAction: string;
}

export interface RadarAxis {
  label: string;
  x: number;
  y: number;
  anchor: 'start' | 'middle' | 'end';
}

@Component({
  selector: 'app-home',
  standalone: true,
  imports: [RouterLink, Button, Tag, ProgressBar],
  templateUrl: './home.component.html'
})
export class HomeComponent {
  readonly teamName = 'DevOps Group 5';
  readonly platformVersion = '1.0.0-PROD';

  readonly selectedTrackId = signal<string>('devops');

  readonly benchmarks: RoleBenchmark[] = [
    {
      id: 'devops',
      title: 'DevOps & Site Reliability Engineer',
      track: 'Cloud & Infrastructure',
      illustrativeProfile: 'Candidate Sample: Junior Infrastructure Engineer',
      readinessPercentage: 74,
      totalCompetencies: 8,
      identifiedGapsCount: 2,
      coreCompetencies: ['Kubernetes', 'Terraform', 'CI/CD Pipelines', 'Prometheus', 'Docker'],
      skillMatrix: [
        {
          name: 'Container Orchestration (Kubernetes)',
          category: 'Runtime',
          currentLevel: 4,
          targetLevel: 5,
          status: 'proficient',
          gapDescription: 'Demonstrates strong deployment, service discovery, and pod lifecycle management skills.'
        },
        {
          name: 'Infrastructure as Code (Terraform)',
          category: 'Provisioning',
          currentLevel: 2,
          targetLevel: 4,
          status: 'critical-gap',
          gapDescription: 'Needs hands-on practice with remote state management, workspace isolation, and custom modules.'
        },
        {
          name: 'Continuous Delivery (GitLab / GitHub Actions)',
          category: 'Automation',
          currentLevel: 3,
          targetLevel: 4,
          status: 'moderate-gap',
          gapDescription: 'Comfortable with lint/test steps; needs automated staging promotion and rollback experience.'
        },
        {
          name: 'Observability & Metrics (Prometheus / Grafana)',
          category: 'Operations',
          currentLevel: 4,
          targetLevel: 4,
          status: 'proficient',
          gapDescription: 'Meets target requirements for PromQL queries, alert manager rules, and dashboard design.'
        }
      ],
      recommendedAction: 'Focus on Terraform module architecture and remote backend locking to bridge the largest gap.'
    },
    {
      id: 'fullstack',
      title: 'Full-Stack TypeScript Engineer',
      track: 'Application Development',
      illustrativeProfile: 'Candidate Sample: Frontend Developer advancing to Full-Stack',
      readinessPercentage: 82,
      totalCompetencies: 8,
      identifiedGapsCount: 1,
      coreCompetencies: ['Angular 18', 'TypeScript', 'Node.js', 'PostgreSQL', 'Tailwind CSS'],
      skillMatrix: [
        {
          name: 'Reactive Architecture (Angular Signals)',
          category: 'Frontend',
          currentLevel: 4,
          targetLevel: 5,
          status: 'proficient',
          gapDescription: 'Solid command of signal primitives, computed states, and standalone component boundaries.'
        },
        {
          name: 'Relational Schemas & SQL Optimization',
          category: 'Database',
          currentLevel: 3,
          targetLevel: 4,
          status: 'moderate-gap',
          gapDescription: 'Understands basic queries; requires practical index tuning and transaction isolation handling.'
        },
        {
          name: 'Clean API Contracts & OpenAPI 3.0',
          category: 'Backend',
          currentLevel: 4,
          targetLevel: 4,
          status: 'proficient',
          gapDescription: 'Consistently implements type-safe schemas matching strict API contracts.'
        },
        {
          name: 'Component Design Tokens & PrimeUI',
          category: 'UI Architecture',
          currentLevel: 5,
          targetLevel: 5,
          status: 'proficient',
          gapDescription: 'Fully aligned with Aura design tokens and zero ad-hoc CSS principles.'
        }
      ],
      recommendedAction: 'Master PostgreSQL execution plans and relational indexing to achieve full-stack role readiness.'
    },
    {
      id: 'cloud',
      title: 'Cloud Solutions Architect',
      track: 'Cloud & Infrastructure',
      illustrativeProfile: 'Candidate Sample: Systems Administrator transitioning to Cloud',
      readinessPercentage: 68,
      totalCompetencies: 7,
      identifiedGapsCount: 2,
      coreCompetencies: ['AWS / Azure Architecture', 'Zero Trust IAM', 'Microservices', 'Disaster Recovery'],
      skillMatrix: [
        {
          name: 'Cloud Security & Least Privilege IAM',
          category: 'Security',
          currentLevel: 3,
          targetLevel: 5,
          status: 'critical-gap',
          gapDescription: 'Requires deeper implementation experience with cross-account roles and conditional IAM policies.'
        },
        {
          name: 'Resilient Microservices Topology',
          category: 'Architecture',
          currentLevel: 4,
          targetLevel: 5,
          status: 'moderate-gap',
          gapDescription: 'Understands service meshes and load balancing; needs distributed circuit-breaker experience.'
        },
        {
          name: 'Multi-Region Disaster Recovery',
          category: 'Reliability',
          currentLevel: 3,
          targetLevel: 4,
          status: 'moderate-gap',
          gapDescription: 'Familiar with pilot-light architectures; needs hands-on automated failover testing.'
        }
      ],
      recommendedAction: 'Prioritize AWS IAM policy evaluation logic and least-privilege boundary configurations.'
    },
    {
      id: 'mlops',
      title: 'MLOps & Machine Learning Platform Engineer',
      track: 'Data & Applied AI',
      illustrativeProfile: 'Candidate Sample: Software Engineer transitioning to MLOps',
      readinessPercentage: 62,
      totalCompetencies: 8,
      identifiedGapsCount: 3,
      coreCompetencies: ['Python 3.11', 'FastAPI', 'MLflow', 'DVC', 'Kubernetes'],
      skillMatrix: [
        {
          name: 'Data Pipeline Versioning (DVC)',
          category: 'Data Engineering',
          currentLevel: 2,
          targetLevel: 4,
          status: 'critical-gap',
          gapDescription: 'Needs practical workflow with remote S3 storage caches and reproducible data hashes.'
        },
        {
          name: 'Model Serving & Inference APIs (FastAPI)',
          category: 'Serving',
          currentLevel: 4,
          targetLevel: 4,
          status: 'proficient',
          gapDescription: 'Strong asynchronous request handling and Pydantic validation structure.'
        },
        {
          name: 'Model Registry & Tracking (MLflow)',
          category: 'Governance',
          currentLevel: 2,
          targetLevel: 4,
          status: 'critical-gap',
          gapDescription: 'Requires hands-on experience setting up metric logging gates and artifact staging workflows.'
        }
      ],
      recommendedAction: 'Work through end-to-end MLflow model registry promotion gates and reproducible DVC pipelines.'
    }
  ];

  readonly currentBenchmark = computed<RoleBenchmark>(() => {
    const selected = this.benchmarks.find(b => b.id === this.selectedTrackId());
    return selected ?? this.benchmarks[0];
  });

  readonly readyCount = computed<number>(() => {
    return this.currentBenchmark().skillMatrix.filter(s => s.status === 'proficient').length;
  });

  readonly gapCount = computed<number>(() => {
    return this.currentBenchmark().skillMatrix.filter(s => s.status !== 'proficient').length;
  });

  readonly levelTicks = [1, 2, 3, 4, 5];
  readonly radarCenter = 120;
  readonly radarRadius = 75;

  readonly radarGridRings = computed<string[]>(() => {
    const skills = this.currentBenchmark().skillMatrix;
    const count = skills.length;
    if (count < 3) return [];
    const rings: string[] = [];
    for (let k = 1; k <= 5; k++) {
      const r = (this.radarRadius * k) / 5;
      const points = skills.map((_, i) => {
        const angle = -Math.PI / 2 + (2 * Math.PI * i) / count;
        const x = (this.radarCenter + r * Math.cos(angle)).toFixed(1);
        const y = (this.radarCenter + r * Math.sin(angle)).toFixed(1);
        return `${x},${y}`;
      });
      rings.push(points.join(' '));
    }
    return rings;
  });

  readonly radarAxes = computed<RadarAxis[]>(() => {
    const skills = this.currentBenchmark().skillMatrix;
    const count = skills.length;
    if (count === 0) return [];
    return skills.map((skill, i) => {
      const angle = -Math.PI / 2 + (2 * Math.PI * i) / count;
      const labelRadius = this.radarRadius + 18;
      const x = Number((this.radarCenter + labelRadius * Math.cos(angle)).toFixed(1));
      const y = Number((this.radarCenter + labelRadius * Math.sin(angle)).toFixed(1));
      let anchor: 'start' | 'middle' | 'end' = 'middle';
      const cosVal = Math.cos(angle);
      if (cosVal < -0.2) {
        anchor = 'end';
      } else if (cosVal > 0.2) {
        anchor = 'start';
      }
      return {
        label: this.extractShortName(skill.name),
        x,
        y,
        anchor
      };
    });
  });

  readonly radarSpokes = computed<{ x1: number; y1: number; x2: number; y2: number }[]>(() => {
    const count = this.currentBenchmark().skillMatrix.length;
    if (count === 0) return [];
    return this.currentBenchmark().skillMatrix.map((_, i) => {
      const angle = -Math.PI / 2 + (2 * Math.PI * i) / count;
      return {
        x1: this.radarCenter,
        y1: this.radarCenter,
        x2: Number((this.radarCenter + this.radarRadius * Math.cos(angle)).toFixed(1)),
        y2: Number((this.radarCenter + this.radarRadius * Math.sin(angle)).toFixed(1))
      };
    });
  });

  readonly radarTargetPoints = computed<string>(() => {
    const skills = this.currentBenchmark().skillMatrix;
    const count = skills.length;
    if (count < 3) return '';
    return skills.map((s, i) => {
      const angle = -Math.PI / 2 + (2 * Math.PI * i) / count;
      const r = (this.radarRadius * s.targetLevel) / 5;
      const x = (this.radarCenter + r * Math.cos(angle)).toFixed(1);
      const y = (this.radarCenter + r * Math.sin(angle)).toFixed(1);
      return `${x},${y}`;
    }).join(' ');
  });

  readonly radarCurrentPoints = computed<string>(() => {
    const skills = this.currentBenchmark().skillMatrix;
    const count = skills.length;
    if (count < 3) return '';
    return skills.map((s, i) => {
      const angle = -Math.PI / 2 + (2 * Math.PI * i) / count;
      const r = (this.radarRadius * s.currentLevel) / 5;
      const x = (this.radarCenter + r * Math.cos(angle)).toFixed(1);
      const y = (this.radarCenter + r * Math.sin(angle)).toFixed(1);
      return `${x},${y}`;
    }).join(' ');
  });

  readonly radarCurrentDots = computed<{ x: number; y: number }[]>(() => {
    const skills = this.currentBenchmark().skillMatrix;
    const count = skills.length;
    if (count < 3) return [];
    return skills.map((s, i) => {
      const angle = -Math.PI / 2 + (2 * Math.PI * i) / count;
      const r = (this.radarRadius * s.currentLevel) / 5;
      return {
        x: Number((this.radarCenter + r * Math.cos(angle)).toFixed(1)),
        y: Number((this.radarCenter + r * Math.sin(angle)).toFixed(1))
      };
    });
  });

  getLevelPercent(level: number): number {
    return ((level - 1) / 4) * 100;
  }

  getGapLeft(current: number, target: number): number {
    return ((Math.min(current, target) - 1) / 4) * 100;
  }

  getGapWidth(current: number, target: number): number {
    return (Math.abs(target - current) / 4) * 100;
  }

  extractShortName(name: string): string {
    const match = name.match(/\(([^)]+)\)/);
    if (match) {
      return match[1];
    }
    const words = name.split(' ');
    return words.slice(0, 2).join(' ');
  }

  selectTrack(id: string): void {
    this.selectedTrackId.set(id);
  }

  inspectTrack(id: string): void {
    this.selectTrack(id);
    if (typeof document !== 'undefined') {
      const el = document.getElementById('competency-matrix-sandbox');
      if (el) {
        el.scrollIntoView({ behavior: 'smooth', block: 'start' });
      }
    }
  }

  getLevelSegments(currentLevel: number, targetLevel: number): { index: number; state: 'current' | 'delta' | 'unreached' }[] {
    const segments: { index: number; state: 'current' | 'delta' | 'unreached' }[] = [];
    for (let i = 1; i <= 5; i++) {
      if (i <= currentLevel) {
        segments.push({ index: i, state: 'current' });
      } else if (i <= targetLevel) {
        segments.push({ index: i, state: 'delta' });
      } else {
        segments.push({ index: i, state: 'unreached' });
      }
    }
    return segments;
  }

  getStatusSeverity(status: SkillDelta['status']): 'success' | 'warn' | 'danger' {
    switch (status) {
      case 'proficient':
        return 'success';
      case 'moderate-gap':
        return 'warn';
      case 'critical-gap':
        return 'danger';
    }
  }

  getStatusLabel(status: SkillDelta['status']): string {
    switch (status) {
      case 'proficient':
        return 'Role Ready';
      case 'moderate-gap':
        return 'Moderate Gap';
      case 'critical-gap':
        return 'Priority Gap';
    }
  }
}

