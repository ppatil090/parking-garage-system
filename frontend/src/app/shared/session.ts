import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { GarageApi, Role, SessionState } from './garage-api';
import { Toasts } from './toasts';

const ROLES: Role[] = ['attendant', 'manager', 'admin'];

/**
 * Whether login is on, and who is signed in. It decides what the website shows. The API makes the
 * real decision on every call.
 */
@Injectable({ providedIn: 'root' })
export class Session {
  private readonly api = inject(GarageApi);
  private readonly state = signal<SessionState | null>(null);

  readonly loginRequired = computed(() => this.state()?.loginRequired ?? false);
  readonly user = computed(() => (this.loginRequired() ? this.state()!.user : null));
  readonly mustSignIn = computed(() => this.loginRequired() && this.user() === null);
  /** Anyone can switch login on. Only an admin can switch it off. */
  readonly canSwitch = computed(
    () => (this.state()?.canBeSwitched ?? false) && (!this.loginRequired() || this.has('admin')),
  );

  /** Whether the current person may do what this role may do. Everyone may while login is off. */
  can(role: Role): boolean {
    return !this.loginRequired() || this.has(role);
  }

  private has(role: Role): boolean {
    const user = this.user();
    return user !== null && ROLES.indexOf(user.role) >= ROLES.indexOf(role);
  }

  /** Asks the server. If it does not answer, each page says so itself. */
  async load(): Promise<void> {
    try {
      this.state.set(await this.api.session());
    } catch {
      this.state.set(null);
    }
  }

  async ready(): Promise<void> {
    if (!this.state()) {
      await this.load();
    }
  }

  async signIn(username: string, password: string): Promise<void> {
    this.state.set(await this.api.signIn(username, password));
  }

  async signOut(): Promise<void> {
    await this.api.signOut();
    await this.load();
  }

  async switchLogin(required: boolean): Promise<void> {
    this.state.set(await this.api.setLogin(required));
  }

  /** Asks once, however many calls were refused at the same moment. */
  recheck(): Promise<void> {
    this.checking ??= this.load().finally(() => (this.checking = undefined));
    return this.checking;
  }
  private checking?: Promise<void>;
}

/** Sends people to the sign-in page when the server asks for it. */
export const signInWhenAsked: HttpInterceptorFn = (request, next) => {
  const session = inject(Session);
  const router = inject(Router);
  return next(request).pipe(
    catchError((error: unknown) => {
      if (error instanceof HttpErrorResponse && error.error?.code === 'sign_in_required') {
        void session.recheck().then(() => leaveIfNeeded(session, router));
      }
      return throwError(() => error);
    }),
  );
};

/** The session ran out, or login was switched on or off elsewhere. */
function leaveIfNeeded(session: Session, router: Router): void {
  if (session.mustSignIn() && !router.url.startsWith('/sign-in')) {
    void router.navigate(['/sign-in'], { queryParams: { from: router.url } });
  } else if (!session.loginRequired() && router.url.startsWith('/audit')) {
    void router.navigateByUrl('/');
  }
}

/** Opens a page only for people whose role allows it. */
export function needs(role: Role, onlyWithLogin = false): CanActivateFn {
  return async (_route, target) => {
    const session = inject(Session);
    const router = inject(Router);
    const toasts = inject(Toasts);
    await session.ready();
    if (onlyWithLogin && !session.loginRequired()) {
      return router.createUrlTree(['/']);
    }
    if (session.can(role)) {
      return true;
    }
    if (!session.user()) {
      return router.createUrlTree(['/sign-in'], { queryParams: { from: target.url } });
    }
    toasts.problem('Your role does not allow this page.');
    return router.createUrlTree(['/']);
  };
}

/** There is no audit log to show while login is off, because nobody is known. */
export const auditPage = needs('admin', true);

export const signInPage: CanActivateFn = async () => {
  const session = inject(Session);
  const router = inject(Router);
  await session.ready();
  return session.mustSignIn() || router.createUrlTree(['/']);
};
