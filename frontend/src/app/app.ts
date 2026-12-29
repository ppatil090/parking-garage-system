import { Component, computed, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { NzButtonModule } from 'ng-zorro-antd/button';
import { NzIconDirective } from 'ng-zorro-antd/icon';
import { messageOf } from './shared/garage-api';
import { Session } from './shared/session';
import { Switch } from './shared/switch';
import { ToastList, Toasts } from './shared/toasts';

@Component({
  selector: 'app-root',
  imports: [
    RouterOutlet,
    RouterLink,
    RouterLinkActive,
    ToastList,
    Switch,
    NzButtonModule,
    NzIconDirective,
  ],
  template: `
    <header
      class="z-5 flex min-h-16 flex-wrap items-center gap-x-8 gap-y-1 border-b border-line bg-panel px-gutter py-2 min-[56rem]:sticky min-[56rem]:top-0"
    >
      <span class="flex items-center gap-2.5 font-sign text-xl font-bold"
        ><img src="favicon.svg" alt="" class="size-8" />Parking garage</span
      >
      <nav
        aria-label="Main"
        class="flex flex-wrap max-[56rem]:order-last max-[56rem]:-mx-2 max-[56rem]:w-[calc(100%+1rem)] min-[56rem]:gap-1"
      >
        @for (link of links(); track link.to) {
          <a
            class="flex min-h-11 items-center gap-2 rounded-lg px-2 text-ink-soft min-[56rem]:px-3 transition-colors hover:bg-concrete hover:text-ink"
            [routerLink]="link.to"
            routerLinkActive="bg-sign-light! font-semibold text-sign!"
            ariaCurrentWhenActive="page"
            [routerLinkActiveOptions]="{ exact: true }"
            ><nz-icon class="max-[56rem]:hidden!" [nzType]="link.icon" aria-hidden="true" />{{
              link.text
            }}</a
          >
        }
      </nav>
      <div class="ml-auto flex flex-wrap items-center gap-x-4 gap-y-1">
        @if (session.canSwitch()) {
          <app-switch
            text="Login"
            [on]="session.loginRequired()"
            [disabled]="busy()"
            (change)="switchLogin()"
          />
        }
        @if (session.user(); as user) {
          <span
            >{{ user.username }}
            @if (user.username !== user.role) {
              , {{ user.role }}
            }
          </span>
          <button nz-button type="button" [disabled]="busy()" (click)="signOut()">
            <nz-icon nzType="logout" aria-hidden="true" />Sign out
          </button>
        }
      </div>
    </header>
    <main class="mx-auto max-w-[86rem] px-gutter pt-8 pb-12"><router-outlet /></main>
    <app-toasts />
  `,
})
export class App {
  protected readonly session = inject(Session);
  protected readonly busy = signal(false);
  private readonly toasts = inject(Toasts);
  private readonly router = inject(Router);

  protected readonly links = computed(() => {
    const attendant = this.session.can('attendant');
    const admin = this.session.can('admin');
    return [
      { to: '/', text: 'Garage', icon: 'car', shown: attendant },
      { to: '/history', text: 'History', icon: 'history', shown: attendant },
      { to: '/payments', text: 'Payments', icon: 'credit-card', shown: attendant },
      { to: '/setup', text: 'Layout setup', icon: 'layout', shown: admin },
      {
        to: '/audit',
        text: 'Audit log',
        icon: 'audit',
        shown: admin && this.session.loginRequired(),
      },
    ].filter((link) => link.shown);
  });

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
