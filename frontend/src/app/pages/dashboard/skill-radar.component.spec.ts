import { TestBed } from '@angular/core/testing';
import { SkillScore } from '../../shared/domain/assessment-results.models';
import { SkillRadarComponent } from './skill-radar.component';

describe('SkillRadarComponent', () => {
  const skills: readonly SkillScore[] = [
    { skillId: 1, skillName: 'Docker', currentLevel: 2, targetLevel: 4, gap: -2, severity: 'CRITICAL_GAP', rationale: 'Docker assessment' },
    { skillId: 2, skillName: 'Terraform', currentLevel: 3, targetLevel: 3, gap: 0, severity: 'BENCHMARK_MET', rationale: 'Terraform assessment' },
    { skillId: 3, skillName: 'Kubernetes', currentLevel: 1, targetLevel: 4, gap: -3, severity: 'CRITICAL_GAP', rationale: 'Kubernetes assessment' },
  ];

  it('plots observed and target levels and exposes exact values including met skills', () => {
    const fixture = TestBed.createComponent(SkillRadarComponent);
    fixture.componentRef.setInput('skills', skills);
    fixture.detectChanges();
    const chart = fixture.componentInstance;
    expect(chart.axes()[0].observedX).toBeCloseTo(120);
    expect(chart.axes()[0].observedY).toBeCloseTo(86);
    expect(chart.observedPoints().split(' ')[0]).toBe(chart.axes()[0].observed);
    expect(Number(chart.targetPoints().split(' ')[0].split(',')[1])).toBeCloseTo(52);
    expect(chart.observedPoints()).not.toEqual(chart.targetPoints());
    expect(chart.axes().map((axis) => axis.skill.skillId)).toEqual([1, 2, 3]);
    const element = fixture.nativeElement as HTMLElement;
    expect(element.querySelectorAll('svg polygon').length).toBe(7);
    expect(element.textContent).toContain('Terraform');
    expect(element.textContent).toContain('Observed L3 · Target L3');
    expect(element.textContent).toContain('Observed L2 · Target L4');
  });

  it('shows exact values without a polygon for fewer than three skills', () => {
    const fixture = TestBed.createComponent(SkillRadarComponent);
    fixture.componentRef.setInput('skills', skills.slice(0, 2));
    fixture.detectChanges();
    const element = fixture.nativeElement as HTMLElement;
    expect(element.querySelector('svg')).toBeNull();
    expect(element.textContent).toContain('Docker');
    expect(element.textContent).toContain('Observed L2 · Target L4');
  });
});
