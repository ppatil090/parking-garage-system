import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { PaymentSetting, SessionState } from '../shared/garage-api';
import { provideIcons } from '../shared/icons';
import { Session } from '../shared/session';
import { Payments } from './payments';

const setting = (required: boolean): PaymentSetting => ({
  required,
  freeMinutes: 15,
  pricePerHourPaise: 5_000,
  maxPerDayPaise: 40_000,
});

describe('Payments', () => {
  let fixture: ComponentFixture<Payments>;
  let http: HttpTestingController;
  let page: HTMLElement;

  async function settle() {
    await new Promise((done) => setTimeout(done));
    await fixture.whenStable();
    fixture.detectChanges();
  }

  async function open(session: SessionState) {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideIcons()],
    });
    http = TestBed.inject(HttpTestingController);
    const loading = TestBed.inject(Session).load();
    http.expectOne('/api/v1/session').flush(session);
    await loading;
    fixture = TestBed.createComponent(Payments);
    page = fixture.nativeElement;
    http.expectOne('/api/v1/payment-setting').flush(setting(false));
    http
      .expectOne((r) => r.url === '/api/v1/payments')
      .flush({
        items: [
          {
            id: 1,
            parkingRecordId: 9,
            licensePlate: 'DEMO1',
            spot: 'Level 1, Bay A, spot 2',
            amountPaise: 15_000,
            method: 'test_no_answer',
            status: 'pending',
            createdAt: '2026-01-01T10:00:00Z',
            settledAt: null,
          },
        ],
        page: 0,
        size: 20,
        total: 1,
      });
    await settle();
  }

  afterEach(() => http.verify());

  it('explains the prices and lists payments with their state in words', async () => {
    await open({ loginRequired: false, canBeSwitched: true, user: null });
    const text = page.textContent!.replace(/\s+/g, ' ');
    expect(text).toContain('first 15 minutes are free');
    expect(text).toContain('₹50 for each started hour');
    expect(text).toContain('at most ₹400');
    const row = page.querySelector('tbody')!.textContent!;
    expect(row).toContain('DEMO1');
    expect(row).toContain('₹150');
    expect(row).toContain('Not confirmed');
  });

  it('switches payments on', async () => {
    await open({ loginRequired: false, canBeSwitched: true, user: null });
    const button = page.querySelector<HTMLButtonElement>('[role=switch]')!;
    expect(button.getAttribute('aria-checked')).toBe('false');
    button.click();
    const request = http.expectOne('/api/v1/payment-setting');
    expect(request.request.body).toEqual({ required: true });
    request.flush(setting(true));
    await settle();
    expect(button.getAttribute('aria-checked')).toBe('true');
  });

  it('shows an attendant the state, but no switch', async () => {
    const user = { username: 'sam', role: 'attendant' } as const;
    await open({ loginRequired: true, canBeSwitched: true, user });
    expect(page.querySelector('[role=switch]')).toBeNull();
    expect(page.textContent).toContain('Payments are off');
  });
});
