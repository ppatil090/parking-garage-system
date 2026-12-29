import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { ParkingRecord, Spot } from '../shared/garage-api';
import { Toasts } from '../shared/toasts';
import { Garage } from './garage';

const spot = (id: number, status: Spot['status']): Spot => ({
  id,
  floorId: 1,
  floor: 'Level 1',
  bayId: 1,
  bay: 'Bay A',
  number: String(id),
  status,
});
const car: ParkingRecord = {
  id: 9,
  licensePlate: 'DEMO1',
  spotId: 2,
  spot: 'Level 1, Bay A, spot 2',
  checkedInAt: '2026-01-01T10:00:00Z',
  checkedOutAt: null,
};

describe('Garage', () => {
  let fixture: ComponentFixture<Garage>;
  let http: HttpTestingController;
  let page: HTMLElement;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(Garage);
    page = fixture.nativeElement;
  });

  afterEach(() => http.verify());

  async function settle() {
    await new Promise((done) => setTimeout(done));
    await fixture.whenStable();
    fixture.detectChanges();
  }

  async function answerLoad(spots: Spot[], records: ParkingRecord[] = []) {
    const all = <T>(items: T[]) => ({ items, page: 0, size: 500, total: items.length });
    http.expectOne((r) => r.url === '/api/v1/spots').flush(all(spots));
    http.expectOne((r) => r.url === '/api/v1/parking-records').flush(all(records));
    await settle();
  }

  const toasts = () => TestBed.inject(Toasts).all();
  const stalls = () => [...page.querySelectorAll<HTMLButtonElement>('.stall')];
  const button = (text: string) =>
    [...page.querySelectorAll('button')].find((b) => b.textContent?.trim() === text)!;

  function type(selector: string, value: string) {
    const field = page.querySelector<HTMLInputElement>(selector)!;
    field.value = value;
    field.dispatchEvent(new Event('input'));
  }

  it('shows each spot with its status in words, and matching counts', async () => {
    await answerLoad([spot(1, 'available'), spot(2, 'occupied')], [car]);
    expect(stalls().map((s) => s.textContent)).toEqual(['1available', '2occupiedDEMO1']);
    expect(page.querySelector('.counts')?.textContent).toContain('1 available');
  });

  it('hides occupied spots when only available ones are wanted', async () => {
    await answerLoad([spot(1, 'available'), spot(2, 'occupied')], [car]);
    page.querySelector<HTMLInputElement>('input[type=checkbox]')!.click();
    await settle();
    expect(stalls()).toHaveLength(1);
    expect(stalls()[0].textContent).toContain('available');
  });

  it('checks a car in to the chosen spot, then shows the garage again', async () => {
    await answerLoad([spot(1, 'available')]);
    stalls()[0].click();
    type('#plate-in', 'demo1');
    await settle();
    button('Check in').click();
    await settle();

    const request = http.expectOne('/api/v1/check-ins');
    expect(request.request.body).toEqual({ licensePlate: 'demo1', spotId: 1 });
    request.flush({ ...car, spotId: 1 });
    await settle();
    await answerLoad([spot(1, 'occupied')], [{ ...car, spotId: 1 }]);
    expect(toasts()).toMatchObject([
      { good: true, text: 'DEMO1 is checked in to Level 1, Bay A, spot 2.' },
    ]);
    expect(stalls()[0].textContent).toContain('occupied');
  });

  it('asks for a spot instead of sending a check-in without one', async () => {
    await answerLoad([spot(1, 'available')]);
    type('#plate-in', 'demo1');
    button('Check in').click();
    await settle();
    expect(toasts()).toMatchObject([{ good: false, text: 'Choose an available spot.' }]);
  });

  it('shows the reason when the API refuses, and refreshes', async () => {
    await answerLoad([spot(1, 'available')]);
    type('#plate-out', 'none');
    await settle();
    button('Check out').click();
    await settle();
    http
      .expectOne('/api/v1/check-outs')
      .flush(
        { detail: 'No car with this plate is parked here.' },
        { status: 404, statusText: 'Not Found' },
      );
    await settle();
    await answerLoad([spot(1, 'available')]);
    expect(toasts()).toMatchObject([
      { good: false, text: 'No car with this plate is parked here.' },
    ]);
  });

  it('offers no way to free a spot by hand while a car is parked in it', async () => {
    await answerLoad([spot(2, 'occupied')], [car]);
    stalls()[0].click();
    await settle();
    expect(button('Mark available')).toBeUndefined();
    expect(page.querySelector<HTMLInputElement>('#plate-out')!.value).toBe('DEMO1');
    expect(page.querySelector<HTMLSelectElement>('#spot')!.selectedIndex).toBe(0);
  });

  it('moves to the plate field when a free spot is chosen', async () => {
    document.body.append(page);
    await answerLoad([spot(1, 'available')]);
    stalls()[0].click();
    await settle();
    expect(document.activeElement?.id).toBe('plate-in');
    page.remove();
  });

  it('says how many spots are free on each floor', async () => {
    await answerLoad([spot(1, 'available'), spot(2, 'occupied')], [car]);
    expect(page.querySelector('.floor h2')?.textContent).toContain('1 of 2 available');
  });

  it('explains an empty garage', async () => {
    await answerLoad([]);
    expect(page.textContent).toContain('There are no spots yet');
  });

  it('explains when the service cannot be reached, and offers to try again', async () => {
    const refuse = { status: 500, statusText: 'Error' };
    http.expectOne((r) => r.url === '/api/v1/spots').flush(null, refuse);
    http.expectOne((r) => r.url === '/api/v1/parking-records').flush(null, refuse);
    await settle();
    expect(page.querySelector('[role=alert]')?.textContent).toContain('did not answer');
    button('Try again').click();
    await answerLoad([spot(1, 'available')]);
    expect(stalls()).toHaveLength(1);
  });
});
