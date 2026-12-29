import { Component, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { NzButtonModule } from 'ng-zorro-antd/button';
import { NzIconDirective } from 'ng-zorro-antd/icon';
import { NzInputDirective } from 'ng-zorro-antd/input';
import { messageOf } from '../shared/garage-api';
import { Session } from '../shared/session';
import { Toasts } from '../shared/toasts';

@Component({
  selector: 'app-sign-in',
  imports: [FormsModule, NzButtonModule, NzInputDirective, NzIconDirective],
  template: `
    <form class="panel mx-auto mt-[8vh] grid max-w-96 gap-2 p-8" (ngSubmit)="signIn()">
      <h1 class="mb-3">Sign in</h1>
      <label for="username">User name</label>
      <input
        nz-input
        id="username"
        name="username"
        autocomplete="username"
        autocapitalize="none"
        required
        [(ngModel)]="username"
      />
      <label for="password">Password</label>
      <input
        nz-input
        id="password"
        name="password"
        type="password"
        autocomplete="current-password"
        required
        [(ngModel)]="password"
      />
      <button nz-button nzType="primary" class="mt-2" [disabled]="busy()">
        <nz-icon nzType="login" aria-hidden="true" />Sign in
      </button>
    </form>
  `,
})
export class SignIn {
  private readonly session = inject(Session);
  private readonly router = inject(Router);
  private readonly toasts = inject(Toasts);

  /** The page the person wanted, taken from the address. */
  readonly from = input<string>();

  protected readonly username = signal('');
  protected readonly password = signal('');
  protected readonly busy = signal(false);

  protected async signIn(): Promise<void> {
    this.busy.set(true);
    this.toasts.clear();
    try {
      await this.session.signIn(this.username(), this.password());
      await this.router.navigateByUrl(this.from() ?? '/');
    } catch (error) {
      this.toasts.problem(messageOf(error));
      this.password.set('');
      await this.session.load();
      if (!this.session.mustSignIn()) {
        await this.router.navigateByUrl('/');
      }
    }
    this.busy.set(false);
  }
}
