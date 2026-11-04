import { Component, OnInit } from '@angular/core';
import { RouterLink, RouterOutlet } from '@angular/router';
import { Menubar } from 'primeng/menubar';
import { Button } from 'primeng/button';
import { Tag } from 'primeng/tag';
import { MenuItem, PrimeTemplate, ConfirmationService } from 'primeng/api';
import { ConfirmDialogHostComponent } from './shared/ui/confirm-dialog/confirm-dialog-host.component';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, RouterLink, Menubar, Button, Tag, PrimeTemplate, ConfirmDialogHostComponent],
  providers: [ConfirmationService],
  templateUrl: './app.component.html'
})
export class AppComponent implements OnInit {
  title = 'SkillGap';
  menuItems: MenuItem[] = [];

  ngOnInit(): void {
    this.menuItems = [
      { label: 'Home', icon: 'pi pi-home', routerLink: '/' },
      { label: 'Careers', icon: 'pi pi-briefcase', routerLink: '/jobs' },
      { label: 'Assessments', icon: 'pi pi-check-circle', routerLink: '/assessments' },
      { label: 'Learning Path', icon: 'pi pi-compass', routerLink: '/learning-path' },
      { label: 'UI Showcase', icon: 'pi pi-palette', routerLink: '/ui-showcase' },
      { label: 'Framework', icon: 'pi pi-cog', routerLink: '/admin/framework' }
    ];
  }
}
