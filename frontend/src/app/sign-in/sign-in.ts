import { Component, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { messageOf } from '../shared/garage-api';
import { Session } from '../shared/session';
import { Toasts } from '../shared/toasts';

@Component({
  selector: 'app-sign-in',
  imports: [FormsModule],
  template: `
    <h1>Sign in</h1>
    <form (ngSubmit)="signIn()">
      <label for="username">User name</label>
      <input
        id="username"
        name="username"
        autocomplete="username"
        autocapitalize="none"
        required
        [(ngModel)]="username"
      />
      <label for="password">Password</label>
      <input
        id="password"
        name="password"
        type="password"
        autocomplete="current-password"
        required
        [(ngModel)]="password"
      />
      <button class="main" [disabled]="busy()">Sign in</button>
    </form>
  `,
  styles: `
    form {
      display: grid;
      gap: 0.5rem;
      max-width: 20rem;
      margin-top: 1rem;
    }
    button {
      margin-top: 0.5rem;
    }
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
