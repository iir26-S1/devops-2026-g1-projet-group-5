export function resolvePostLoginRedirect(redirect: string | null): string {
  if (!redirect) {
    return '/dashboard';
  }

  const trimmed = redirect.trim();

  if (
    !trimmed.startsWith('/') ||
    trimmed.startsWith('//') ||
    trimmed.startsWith('/\\') ||
    trimmed.includes('\\') ||
    trimmed.startsWith('/login') ||
    trimmed.startsWith('/register')
  ) {
    return '/dashboard';
  }

  try {
    const base = 'http://localhost';
    const parsed = new URL(trimmed, base);
    if (parsed.origin !== base || !parsed.pathname.startsWith('/')) {
      return '/dashboard';
    }

    const decoded = decodeURIComponent(trimmed);
    if (
      decoded.startsWith('//') ||
      decoded.startsWith('/\\') ||
      decoded.includes('\\') ||
      decoded.startsWith('/login') ||
      decoded.startsWith('/register')
    ) {
      return '/dashboard';
    }

    return parsed.pathname + parsed.search + parsed.hash;
  } catch {
    return '/dashboard';
  }
}
