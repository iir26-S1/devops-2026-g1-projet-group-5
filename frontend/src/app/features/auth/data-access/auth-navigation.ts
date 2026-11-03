export function resolvePostLoginRedirect(redirect: string | null): string {
  if (redirect?.startsWith('/') && !redirect.startsWith('//')) {
    return redirect;
  }
  return '/dashboard';
}
