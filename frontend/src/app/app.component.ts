import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { Router, RouterLink, RouterOutlet } from '@angular/router';
import { Menubar } from 'primeng/menubar';
import { Button } from 'primeng/button';
import { Tag } from 'primeng/tag';
import { MenuItem, PrimeTemplate, ConfirmationService } from 'primeng/api';
import { ConfirmDialogHostComponent } from './shared/ui/confirm-dialog/confirm-dialog-host.component';
import { AuthSessionService } from './features/auth/data-access/auth-session.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, RouterLink, Menubar, Button, Tag, PrimeTemplate, ConfirmDialogHostComponent],
  providers: [ConfirmationService],
  templateUrl: './app.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class AppComponent {
  private readonly router = inject(Router);
  readonly authSession = inject(AuthSessionService);
  readonly title = 'SkillGap';
  readonly menuItems: MenuItem[] = [
    { label: 'Home', icon: 'pi pi-home', routerLink: '/' },
    { label: 'Careers', icon: 'pi pi-briefcase', routerLink: '/jobs' },
    { label: 'Assessments', icon: 'pi pi-check-circle', routerLink: '/assessments' },
    { label: 'Learning Path', icon: 'pi pi-compass', routerLink: '/learning-path' },
    { label: 'UI Showcase', icon: 'pi pi-palette', routerLink: '/ui-showcase' }
  ];

  signOut(): void {
    this.authSession.end();
    void this.router.navigate(['/login']);
  }
}
