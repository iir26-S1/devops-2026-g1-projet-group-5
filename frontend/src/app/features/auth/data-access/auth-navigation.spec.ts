import { resolvePostLoginRedirect } from './auth-navigation';

describe('resolvePostLoginRedirect', () => {
  it('preserves an internal application destination', () => {
    expect(resolvePostLoginRedirect('/assessments/42')).toBe('/assessments/42');
    expect(resolvePostLoginRedirect('/jobs/1')).toBe('/jobs/1');
  });

  it('rejects protocol-relative and external destinations', () => {
    expect(resolvePostLoginRedirect('//malicious.example')).toBe('/dashboard');
    expect(resolvePostLoginRedirect('https://malicious.example')).toBe('/dashboard');
    expect(resolvePostLoginRedirect('http://malicious.example')).toBe('/dashboard');
    expect(resolvePostLoginRedirect('javascript:alert(1)')).toBe('/dashboard');
  });

  it('rejects backslashes and encoded open redirect variants', () => {
    expect(resolvePostLoginRedirect('/\\malicious.example')).toBe('/dashboard');
    expect(resolvePostLoginRedirect('\\\\malicious.example')).toBe('/dashboard');
    expect(resolvePostLoginRedirect('/%2fmalicious.example')).toBe('/dashboard');
    expect(resolvePostLoginRedirect('/%5cmalicious.example')).toBe('/dashboard');
  });

  it('rejects authentication routes to avoid redirect loops', () => {
    expect(resolvePostLoginRedirect('/login')).toBe('/dashboard');
    expect(resolvePostLoginRedirect('/register')).toBe('/dashboard');
  });

  it('uses the dashboard when no destination is supplied or blank', () => {
    expect(resolvePostLoginRedirect(null)).toBe('/dashboard');
    expect(resolvePostLoginRedirect('')).toBe('/dashboard');
    expect(resolvePostLoginRedirect('   ')).toBe('/dashboard');
  });
});
