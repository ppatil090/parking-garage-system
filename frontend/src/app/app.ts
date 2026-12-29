import { Component, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { messageOf } from './shared/garage-api';
import { Session } from './shared/session';
import { ToastList, Toasts } from './shared/toasts';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, ToastList],
  template: `
    <header>
      <span class="name">Parking garage</span>
      <nav aria-label="Main">
        @if (session.can('attendant')) {
          <a
            routerLink="/"
            routerLinkActive="here"
            ariaCurrentWhenActive="page"
            [routerLinkActiveOptions]="{ exact: true }"
            >Garage</a
          >
          <a routerLink="/history" routerLinkActive="here" ariaCurrentWhenActive="page">History</a>
        }
        @if (session.can('manager')) {
          <a routerLink="/setup" routerLinkActive="here" ariaCurrentWhenActive="page"
            >Layout setup</a
          >
        }
        @if (session.loginRequired() && session.can('admin')) {
          <a routerLink="/audit" routerLinkActive="here" ariaCurrentWhenActive="page">Audit log</a>
        }
      </nav>
      <div class="login">
        @if (session.canSwitch()) {
          <button
            type="button"
            role="switch"
            class="switch"
            [attr.aria-checked]="session.loginRequired()"
            [disabled]="busy()"
            (click)="switchLogin()"
          >
            Login <span class="track"></span>
            <span aria-hidden="true">{{ session.loginRequired() ? 'On' : 'Off' }}</span>
          </button>
        }
        @if (session.user(); as user) {
          <span
            >{{ user.username }}
            @if (user.username !== user.role) {
              , {{ user.role }}
            }
          </span>
          <button type="button" [disabled]="busy()" (click)="signOut()">Sign out</button>
        }
      </div>
    </header>
    <main><router-outlet /></main>
    <app-toasts />
  `,
  styles: `
    header {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 0.25rem 2rem;
      min-height: 4rem;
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
    .login {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 0.25rem 1rem;
      margin-left: auto;
    }
    .login button {
      border-color: transparent;
      color: inherit;
    }
    .login button:hover {
      text-decoration: underline;
    }
    .switch {
      display: flex;
      align-items: center;
      gap: 0.5rem;
    }
    .track {
      width: 2.5rem;
      height: 1.25rem;
      padding: 0.1875rem;
      border: 1px solid currentColor;
    }
    .track::before {
      content: '';
      display: block;
      width: 0.875rem;
      height: 100%;
      background: currentColor;
    }
    [aria-checked='true'] .track::before {
      margin-left: auto;
      background: var(--marking);
    }
    .login button:focus-visible,
    a:focus-visible {
      outline-color: var(--marking);
    }
    main {
      padding: 1.5rem var(--gutter) 3rem;
      max-width: 82rem;
    }
  `,
})
export class App {
  protected readonly session = inject(Session);
  protected readonly busy = signal(false);
  private readonly toasts = inject(Toasts);
  private readonly router = inject(Router);

  protected switchLogin(): Promise<void> {
    const on = !this.session.loginRequired();
    return this.act(async () => {
      await this.session.switchLogin(on);
      if (on) {
        await this.router.navigate(['/sign-in'], { queryParams: { from: this.router.url } });
        return 'Login is on. Sign in to continue.';
      }
      if (this.router.url.startsWith('/audit')) {
        await this.router.navigateByUrl('/');
      }
      return 'Login is off. Anyone who opens this website can use it.';
    });
  }

  protected signOut(): Promise<void> {
    return this.act(async () => {
      await this.session.signOut();
      await this.router.navigateByUrl('/sign-in');
      return 'You are signed out.';
    });
  }

  private async act(change: () => Promise<string>): Promise<void> {
    this.busy.set(true);
    this.toasts.clear();
    try {
      this.toasts.done(await change());
    } catch (error) {
      this.toasts.problem(messageOf(error));
      await this.session.load();
    }
    this.busy.set(false);
  }
}
