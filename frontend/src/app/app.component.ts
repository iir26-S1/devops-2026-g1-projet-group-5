import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterLink, RouterOutlet } from '@angular/router';
import { MenuItem, PrimeTemplate } from 'primeng/api';
import { Button } from 'primeng/button';
import { Menubar } from 'primeng/menubar';
import { Tag } from 'primeng/tag';
import { filter, map } from 'rxjs';
import { ConfirmDialogHostComponent } from './shared/ui/confirm-dialog/confirm-dialog-host.component';
import { AuthSessionService } from './features/auth/data-access/auth-session.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, RouterLink, Menubar, Button, Tag, PrimeTemplate, ConfirmDialogHostComponent],
  templateUrl: './app.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AppComponent {
  private readonly router = inject(Router);
  readonly authSession = inject(AuthSessionService);
  readonly title = 'SkillGap';
  private readonly currentUrl = toSignal(
    this.router.events.pipe(
      filter((event): event is NavigationEnd => event instanceof NavigationEnd),
      map((event) => event.urlAfterRedirects)
    ),
    { initialValue: this.router.url }
  );
  readonly focusMode = computed(() => {
    const url = this.currentUrl();
    return url === '/assessments/start' || url.startsWith('/assessments/sessions/');
  });

  readonly menuItems = computed<MenuItem[]>(() => {
    const items: MenuItem[] = [
      { label: 'Home', icon: 'pi pi-home', routerLink: '/' },
      { label: 'Careers', icon: 'pi pi-briefcase', routerLink: '/jobs' },
      { label: 'Assessments', icon: 'pi pi-check-circle', routerLink: '/assessments' },
      { label: 'Learning Path', icon: 'pi pi-compass', routerLink: '/learning-path' },
      { label: 'UI Showcase', icon: 'pi pi-palette', routerLink: '/ui-showcase' },
    ];

    if (this.authSession.role() === 'ADMIN') {
      items.push({
        label: 'Administration',
        icon: 'pi pi-shield',
        items: [
          { label: 'Users and access', icon: 'pi pi-users', routerLink: '/admin/users' },
          { label: 'Framework', icon: 'pi pi-cog', routerLink: '/admin/framework' },
          { label: 'Resources', icon: 'pi pi-book', routerLink: '/admin/resources' },
          { label: 'Question Bank', icon: 'pi pi-list-check', routerLink: '/admin/questions' },
        ],
      });
    }

    return items;
  });

  signOut(): void {
    this.authSession.end();
    void this.router.navigate(['/login']);
  }
}
