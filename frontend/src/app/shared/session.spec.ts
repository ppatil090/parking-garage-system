import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { App } from '../app';
import { routes } from '../app.routes';
import { GarageApi, Role, SessionState, messageOf } from './garage-api';
import { provideIcons } from './icons';
import { Session, signInWhenAsked } from './session';
import { Toasts } from './toasts';

const wait = (ms = 0) => new Promise((done) => setTimeout(done, ms));
const as = (role: Role | null): SessionState => ({
  loginRequired: true,
  canBeSwitched: true,
  user: role && { username: 'sam', role },
});
const off: SessionState = { loginRequired: false, canBeSwitched: true, user: null };

describe('Session', () => {
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([signInWhenAsked])),
        provideHttpClientTesting(),
        provideRouter(routes),
        provideIcons(),
      ],
    });
    http = TestBed.inject(HttpTestingController);
  });

  async function start(state: SessionState) {
    const loading = TestBed.inject(Session).load();
    http.expectOne('/api/v1/session').flush(state);
    await loading;
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();
    const page: HTMLElement = fixture.nativeElement;
    return {
      links: [...page.querySelectorAll('nav a')].map((a) => a.textContent?.trim()),
      hasSwitch: page.querySelector('[role=switch]') !== null,
    };
  }

  async function open(address: string) {
    const router = TestBed.inject(Router);
    await router.navigateByUrl(address);
    return router.url;
  }

  it('shows every working page and the switch while login is off', async () => {
    expect(await start(off)).toEqual({
      links: ['Garage', 'History', 'Payments', 'Layout setup'],
      hasSwitch: true,
    });
    expect(await open('/setup')).toBe('/setup');
    expect(await open('/audit')).toBe('/');
  });

  it('shows only the sign-in page to someone who is not signed in', async () => {
    expect(await start(as(null))).toEqual({ links: [], hasSwitch: false });
    expect(await open('/history')).toBe('/sign-in?from=%2Fhistory');
  });

  it.each<[Role, string[], boolean, string, string]>([
    ['attendant', ['Garage', 'History', 'Payments'], false, '/', '/'],
    [
      'admin',
      ['Garage', 'History', 'Payments', 'Layout setup', 'Audit log'],
      true,
      '/setup',
      '/audit',
    ],
  ])('gives the %s the right pages', async (role, links, hasSwitch, setup, audit) => {
    expect(await start(as(role))).toEqual({ links, hasSwitch });
    expect(await open('/setup')).toBe(setup);
    expect(await open('/audit')).toBe(audit);
  });

  it('asks for a sign-in when the server no longer knows the person', async () => {
    await start(as('attendant'));
    await open('/history');
    http
      .match((r) => r.url === '/api/v1/parking-records')
      .at(-1)!
      .flush(
        { code: 'sign_in_required', detail: 'Sign in to continue.' },
        { status: 401, statusText: '' },
      );
    http.expectOne('/api/v1/session').flush(as(null));
    await wait(20);
    expect(TestBed.inject(Router).url).toBe('/sign-in?from=%2Fhistory');
    expect(TestBed.inject(Session).user()).toBeNull();
  });

  it('opens the garage when login was switched off elsewhere', async () => {
    await start(as('admin'));
    await open('/audit');
    http
      .match((r) => r.url === '/api/v1/audit-events')
      .at(-1)!
      .flush({ code: 'sign_in_required', detail: '' }, { status: 401, statusText: '' });
    http.expectOne('/api/v1/session').flush(off);
    await wait(20);
    expect(TestBed.inject(Router).url).toBe('/');
    expect(TestBed.inject(Session).loginRequired()).toBe(false);
  });

  it('has no sign-in page while login is off', async () => {
    await start(off);
    expect(await open('/sign-in')).toBe('/');
  });

  it('tries reading again when the service is away for a moment', async () => {
    const reading = TestBed.inject(GarageApi).session();
    http.expectOne('/api/v1/session').error(new ProgressEvent('error'));
    await wait(600);
    http.expectOne('/api/v1/session').flush(off);
    expect(await reading).toEqual(off);
  });

  it('never repeats a change, and says the result is unknown', async () => {
    const changing = TestBed.inject(GarageApi).checkOut('DEMO1').catch(messageOf);
    http.expectOne('/api/v1/check-outs').flush(null, { status: 502, statusText: '' });
    expect(await changing).toContain('may not be saved');
    await wait(600);
    http.expectNone('/api/v1/check-outs');
  });

  it('keeps problems on screen, and at most three messages', () => {
    const toasts = TestBed.inject(Toasts);
    ['a', 'b', 'b', 'c', 'd'].forEach((text) => toasts.problem(text));
    expect(toasts.all().map((t) => t.text)).toEqual(['b', 'c', 'd']);
    toasts.close(toasts.all()[0].id);
    expect(toasts.all()).toHaveLength(2);
  });
});
