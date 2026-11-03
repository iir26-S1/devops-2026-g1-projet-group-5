import { resolvePostLoginRedirect } from './auth-navigation';

describe('resolvePostLoginRedirect', () => {
  it('preserves an internal application destination', () => {
    expect(resolvePostLoginRedirect('/assessments/42')).toBe('/assessments/42');
  });

  it('rejects protocol-relative and external destinations', () => {
    expect(resolvePostLoginRedirect('//malicious.example')).toBe('/dashboard');
    expect(resolvePostLoginRedirect('https://malicious.example')).toBe('/dashboard');
  });

  it('uses the dashboard when no destination is supplied', () => {
    expect(resolvePostLoginRedirect(null)).toBe('/dashboard');
  });
});
