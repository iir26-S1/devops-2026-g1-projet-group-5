---
name: angular-primeng-standards
description: >-
  Use this skill when creating, refactoring, or reviewing Angular 18 frontend components,
  views, services, forms, or layouts using PrimeNG Aura, Tailwind CSS, and tailwindcss-primeui in the SkillGap application.
---

# Angular 18, PrimeNG Aura & Tailwind CSS Standards

## 1. Architectural Invariants
- Standalone Components: Every component must set `standalone: true` and declare explicit dependencies in `imports: [...]`.
- Signal-First Reactivity: Prefer Angular Signals (`signal()`, `computed()`, `input()`, `output()`) for local component state.
- RxJS Subscriptions: For HTTP requests or event streams, consume streams via `toSignal()` or the `async` pipe. Never leave unmanaged subscriptions; always use `takeUntilDestroyed()`.
- Strict Typing: Never use `any` or loose objects. Define explicit TypeScript interfaces or models for all DTOs and view models.
- Typed Reactive Forms: Always use strictly typed `FormGroup<{ field: FormControl<type> }>` models matching API contracts.

## 2. PrimeNG Component Guidelines
Always prioritize official PrimeNG components over raw HTML tags or custom CSS widgets:

| Feature | PrimeNG Component | Import Path |
| :--- | :--- | :--- |
| Navigation Header | `p-menubar`, `p-toolbar` | `primeng/menubar`, `primeng/toolbar` |
| Actions & Triggers | `p-button` | `primeng/button` |
| Cards & Panels | `p-card`, `p-panel` | `primeng/card`, `primeng/panel` |
| Text Inputs | `p-inputtext` | `primeng/inputtext` |
| Passwords | `p-password` | `primeng/password` |
| Select & Dropdown | `p-dropdown`, `p-select` | `primeng/dropdown` |
| Badges & Tags | `p-tag`, `p-badge` | `primeng/tag`, `primeng/badge` |
| Progress & Gauges | `p-progressbar`, `p-metergroup` | `primeng/progressbar`, `primeng/metergroup` |
| Tabular Data | `p-table` | `primeng/table` |
| Modals | `p-dialog`, `p-confirmdialog` | `primeng/dialog`, `primeng/confirmdialog` |

- **PrimeTemplate for Slots**: When using `<ng-template pTemplate="...">` (such as `header`, `footer`, `start`, `end`), always import `PrimeTemplate` from `primeng/api` in the standalone component's `imports` array.

## 3. Styling Invariant: Zero Ad-Hoc CSS (Tailwind CSS + tailwindcss-primeui)
- **Zero Component CSS**: Do not write custom CSS in `*.component.css` files. Component CSS files should remain empty.
- **Tailwind Utility Classes**: Use standard Tailwind utilities for layouts, spacing, flexbox, and grid (`flex`, `grid`, `grid-cols-*`, `gap-*`, `p-*`, `m-*`, `max-w-*`).
- **PrimeUI Design Tokens**: Use `tailwindcss-primeui` color utility classes (`text-surface-900`, `text-surface-600`, `bg-primary`, `bg-surface-0`, `border-surface-200`) to guarantee seamless alignment with the PrimeNG Aura theme.
- **PrimeIcons**: Use `<i class="pi pi-<name>"></i>` with standard icon names (`pi-check`, `pi-user`, `pi-chart-line`, `pi-briefcase`, `pi-book`).
