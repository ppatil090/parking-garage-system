import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <header>
      <span class="name">Parking garage</span>
      <nav aria-label="Main">
        <a
          routerLink="/"
          routerLinkActive="here"
          ariaCurrentWhenActive="page"
          [routerLinkActiveOptions]="{ exact: true }"
          >Garage</a
        >
        <a routerLink="/history" routerLinkActive="here" ariaCurrentWhenActive="page">History</a>
        <a routerLink="/setup" routerLinkActive="here" ariaCurrentWhenActive="page">Layout setup</a>
      </nav>
    </header>
    <main><router-outlet /></main>
  `,
  styles: `
    header {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 0.25rem 2rem;
      padding: 0.5rem var(--gutter);
      background: var(--sign);
      color: var(--paint);
    }
    .name {
      font: 700 1.375rem var(--sign-font);
    }
    nav {
      display: flex;
      flex-wrap: wrap;
    }
    a {
      padding: 0.625rem 0.75rem;
      color: inherit;
      text-decoration: none;
      border-bottom: 3px solid transparent;
    }
    a:hover {
      text-decoration: underline;
    }
    a.here {
      border-color: var(--marking);
    }
    a:focus-visible {
      outline-color: var(--marking);
    }
    main {
      padding: 1.5rem var(--gutter) 3rem;
      max-width: 82rem;
    }
  `,
})
export class App {}
