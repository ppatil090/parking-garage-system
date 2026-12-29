import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Spot } from '../shared/garage-api';
import { provideIcons } from '../shared/icons';
import { Toasts } from '../shared/toasts';
import { Setup } from './setup';

const spot = (id: number, number: string, status: Spot['status'] = 'available'): Spot => ({
  id,
  floorId: 1,
  floor: 'Level 1',
  bayId: 1,
  bay: 'Bay A',
  number,
  status,
});

describe('Setup', () => {
  let fixture: ComponentFixture<Setup>;
  let http: HttpTestingController;
  let page: HTMLElement;

  beforeEach(async () => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideIcons()],
    });
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(Setup);
    page = fixture.nativeElement;
    document.body.append(page);
    await answerLoad([spot(1, '1'), spot(2, '9'), spot(3, '10', 'occupied')]);
  });

  afterEach(() => {
    page.remove();
    http.verify();
  });

  async function settle() {
    await new Promise((done) => setTimeout(done));
    await fixture.whenStable();
    fixture.detectChanges();
  }

  async function answerLoad(spots: Spot[]) {
    const all = <T>(items: T[]) => ({ items, page: 0, size: 500, total: items.length });
    http.expectOne((r) => r.url === '/api/v1/floors').flush(all([{ id: 1, name: 'Level 1' }]));
    http.expectOne((r) => r.url === '/api/v1/spots').flush(all(spots));
    await settle();
    http
      .expectOne((r) => r.url === '/api/v1/floors/1/bays')
      .flush(all([{ id: 1, floorId: 1, name: 'Bay A' }]));
    await settle();
  }

  const words = (e: Element | null) => e?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const button = (text: string) =>
    [...page.querySelectorAll('button')].find((b) => words(b) === text);
  const panel = () => page.querySelector('aside')!;
  const field = () => panel().querySelector('input')!;

  async function choose(text: string) {
    button(text)!.click();
    await settle();
  }

  async function save(value: string, action: string) {
    field().value = value;
    field().dispatchEvent(new Event('input'));
    await settle();
    button(action)!.click();
    await settle();
  }

  it('explains how to add, rename and delete', () => {
    expect([...page.querySelectorAll('.guide dt')].map(words)).toEqual(['Add', 'Rename', 'Delete']);
  });

  it('renames a spot from the panel', async () => {
    await choose('Spot 1');
    expect(words(panel().querySelector('h2'))).toBe('Level 1, Bay A, spot 1');
    expect(field().value).toBe('1');
    await save('1B', 'Save new number');
    const request = http.expectOne('/api/v1/spots/1');
    expect(request.request.method).toBe('PATCH');
    expect(request.request.body).toEqual({ number: '1B' });
    request.flush(spot(1, '1B'));
    await settle();
    await answerLoad([spot(1, '1B')]);
    expect(TestBed.inject(Toasts).all()).toMatchObject([
      { good: true, text: 'Spot 1 is now spot 1B.' },
    ]);
  });

  it('keeps what was typed when the name is refused', async () => {
    await choose('Spot 1');
    await save('9', 'Save new number');
    http
      .expectOne('/api/v1/spots/1')
      .flush({ detail: 'Bay A already has a spot 9.' }, { status: 409, statusText: '' });
    await settle();
    await answerLoad([spot(1, '1'), spot(2, '9')]);
    expect(field().value).toBe('9');
  });

  it('suggests the next number when adding, and is ready for one more', async () => {
    await choose('Add spot to Bay A');
    expect(document.activeElement).toBe(field());
    expect(field().value).toBe('11');
    button('Add this spot')!.click();
    await settle();
    http.expectOne('/api/v1/bays/1/spots').flush(spot(4, '11'));
    await settle();
    await answerLoad([spot(3, '10'), spot(4, '11')]);
    expect(field().value).toBe('12');
  });

  it('drops an old message when something else is chosen', async () => {
    TestBed.inject(Toasts).problem('Old problem.');
    await choose('Spot 1');
    expect(TestBed.inject(Toasts).all()).toEqual([]);
  });

  it('says why something cannot be deleted, instead of offering it', async () => {
    await choose('Edit Level 1');
    expect(words(panel())).toContain('Level 1 has 1 bay. Delete it first');
    await choose('Edit Bay A');
    expect(words(panel())).toContain('Bay A has 3 spots. Delete them first');
    await choose('Spot 10, occupied');
    expect(words(panel())).toContain('occupied, so it cannot be deleted');
    expect(
      [...panel().querySelectorAll('button')].filter((b) => words(b).startsWith('Delete')),
    ).toEqual([]);
  });

  it('deletes a free spot and closes the panel', async () => {
    await choose('Spot 1');
    button('Delete spot 1')!.click();
    await settle();
    http.expectOne('/api/v1/spots/1').flush(null);
    await settle();
    await answerLoad([spot(2, '9')]);
    expect(button('Delete spot 1')).toBeUndefined();
  });
});
