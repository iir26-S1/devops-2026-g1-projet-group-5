import { Component, computed, inject } from '@angular/core';
import { RouterLink, RouterOutlet } from '@angular/router';
import { ConfirmationService, MenuItem, PrimeTemplate } from 'primeng/api';
import { Button } from 'primeng/button';
import { Menubar } from 'primeng/menubar';
import { Tag } from 'primeng/tag';
import { AuthService } from './core/services/auth.service';
import { ConfirmDialogHostComponent } from './shared/ui/confirm-dialog/confirm-dialog-host.component';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, RouterLink, Menubar, Button, Tag, PrimeTemplate, ConfirmDialogHostComponent],
  providers: [ConfirmationService],
  templateUrl: './app.component.html',
})
export class AppComponent {
  private readonly authService = inject(AuthService);

  readonly title = 'SkillGap';

  readonly menuItems = computed<MenuItem[]>(() => {
    const items: MenuItem[] = [
      { label: 'Home', icon: 'pi pi-home', routerLink: '/' },
      { label: 'Careers', icon: 'pi pi-briefcase', routerLink: '/jobs' },
      { label: 'Assessments', icon: 'pi pi-check-circle', routerLink: '/assessments' },
      { label: 'Learning Path', icon: 'pi pi-compass', routerLink: '/learning-path' },
      { label: 'UI Showcase', icon: 'pi pi-palette', routerLink: '/ui-showcase' },
    ];

    if (this.authService.isAdmin()) {
      items.push({ label: 'Framework', icon: 'pi pi-cog', routerLink: '/admin/framework' });
    }

    return items;
  });
}
