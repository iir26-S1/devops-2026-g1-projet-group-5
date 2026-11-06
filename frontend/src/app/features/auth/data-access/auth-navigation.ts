export function resolvePostLoginRedirect(redirect: string | null): string {
  if (
    redirect?.startsWith('/') &&
    !redirect.startsWith('//') &&
    !redirect.startsWith('/login') &&
    !redirect.startsWith('/register')
  ) {
    return redirect;
  }
  return '/dashboard';
}
