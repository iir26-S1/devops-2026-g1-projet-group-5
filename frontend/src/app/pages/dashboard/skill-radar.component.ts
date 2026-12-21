import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { SkillScore } from '../../shared/domain/assessment-results.models';

@Component({
  selector: 'app-skill-radar',
  standalone: true,
  templateUrl: './skill-radar.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SkillRadarComponent {
  readonly skills = input.required<readonly SkillScore[]>();

  readonly axes = computed(() => {
    const skills = this.skills();
    return skills.map((skill, index) => {
      const angle = (2 * Math.PI * index) / skills.length - Math.PI / 2;
      const x = Math.cos(angle);
      const y = Math.sin(angle);
      const observedX = 120 + 17 * skill.currentLevel * x;
      const observedY = 120 + 17 * skill.currentLevel * y;
      return {
        skill,
        number: index + 1,
        endX: 120 + 85 * x,
        endY: 120 + 85 * y,
        labelX: 120 + 104 * x,
        labelY: 120 + 104 * y,
        observedX,
        observedY,
        observed: `${observedX},${observedY}`,
        target: `${120 + 17 * skill.targetLevel * x},${120 + 17 * skill.targetLevel * y}`,
        rings: [1, 2, 3, 4, 5].map((level) =>
          `${120 + 17 * level * x},${120 + 17 * level * y}`
        ),
      };
    });
  });

  readonly rings = computed(() =>
    [0, 1, 2, 3, 4].map((index) => this.axes().map((axis) => axis.rings[index]).join(' '))
  );
  readonly observedPoints = computed(() => this.axes().map((axis) => axis.observed).join(' '));
  readonly targetPoints = computed(() => this.axes().map((axis) => axis.target).join(' '));
}
