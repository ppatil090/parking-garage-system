import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, firstValueFrom, retry, throwError, timeout, timer } from 'rxjs';

export type SpotStatus = 'available' | 'occupied';

export interface Floor {
  id: number;
  name: string;
}

export interface Bay {
  id: number;
  floorId: number;
  name: string;
}

export interface Spot {
  id: number;
  floorId: number;
  floor: string;
  bayId: number;
  bay: string;
  number: string;
  status: SpotStatus;
}

export interface ParkingRecord {
  id: number;
  licensePlate: string;
  spotId: number;
  spot: string;
  checkedInAt: string;
  checkedOutAt: string | null;
}

export type TestCard = 'test_approved' | 'test_declined' | 'test_no_answer';

/** Amounts are in paise: 100 paise are 1 rupee. */
export interface PaymentSetting {
  required: boolean;
  freeMinutes: number;
  pricePerHourPaise: number;
  maxPerDayPaise: number;
}

export interface Payment {
  id: number;
  parkingRecordId: number;
  licensePlate: string;
  spot: string;
  amountPaise: number;
  method: TestCard;
  status: 'pending' | 'approved' | 'declined';
  createdAt: string;
  settledAt: string | null;
}

export interface Page<T> {
  items: T[];
  page: number;
  size: number;
  total: number;
}

export type Role = 'attendant' | 'admin';

export interface SessionState {
  loginRequired: boolean;
  canBeSwitched: boolean;
  user: { username: string; role: Role } | null;
}

export interface AuditEvent {
  id: number;
  happenedAt: string;
  username: string;
  role: Role | null;
  action: string;
  subject: string | null;
}

/** A change was sent, but no answer came back. */
class NoAnswer extends Error {}

type Query = Record<string, string | number | boolean>;

const API = '/api/v1';
const LARGEST_PAGE = 500;
const WAIT_MS = 10_000;
const RETRIES = 2;
const FIRST_RETRY_MS = 500;

/** The only place that talks to the web API. */
@Injectable({ providedIn: 'root' })
export class GarageApi {
  private readonly http = inject(HttpClient);

  session = () => read(this.http.get<SessionState>(API + '/session'));
  signIn = (username: string, password: string) =>
    this.post<SessionState>('/session', { username, password });
  signOut = () => this.delete('/session');
  setLogin = (required: boolean) =>
    change(this.http.put<SessionState>(API + '/login-setting', { required }));
  auditEvents = (query: Query) => this.page<AuditEvent>('/audit-events', query);

  floors = () => this.all<Floor>('/floors');
  addFloor = (name: string) => this.post<Floor>('/floors', { name });
  renameFloor = (id: number, name: string) => this.patch<Floor>(`/floors/${id}`, { name });
  deleteFloor = (id: number) => this.delete(`/floors/${id}`);

  bays = (floorId: number) => this.all<Bay>(`/floors/${floorId}/bays`);
  addBay = (floorId: number, name: string) => this.post<Bay>(`/floors/${floorId}/bays`, { name });
  renameBay = (id: number, name: string) => this.patch<Bay>(`/bays/${id}`, { name });
  deleteBay = (id: number) => this.delete(`/bays/${id}`);

  spots = () => this.all<Spot>('/spots');
  addSpot = (bayId: number, number: string) => this.post<Spot>(`/bays/${bayId}/spots`, { number });
  renameSpot = (id: number, number: string) => this.patch<Spot>(`/spots/${id}`, { number });
  setStatus = (id: number, status: SpotStatus) => this.patch<Spot>(`/spots/${id}`, { status });
  deleteSpot = (id: number) => this.delete(`/spots/${id}`);

  checkIn = (licensePlate: string, spotId: number) =>
    this.post<ParkingRecord>('/check-ins', { licensePlate, spotId });
  /** Without a payment, a stay that costs money is refused with the amount due: see amountDue. */
  checkOut = (licensePlate: string, payment?: { method: TestCard; amountPaise: number }) =>
    this.post<ParkingRecord>('/check-outs', { licensePlate, ...(payment ? { payment } : {}) });

  paymentSetting = () => read(this.http.get<PaymentSetting>(API + '/payment-setting'));
  setPayments = (required: boolean) =>
    change(this.http.put<PaymentSetting>(API + '/payment-setting', { required }));
  payments = (query: Query) => this.page<Payment>('/payments', query);

  parkedNow = () => this.all<ParkingRecord>('/parking-records', { active: true });
  records = (query: Query) => this.page<ParkingRecord>('/parking-records', query);

  /** Reads every page of a list. */
  private async all<T>(path: string, query: Query = {}): Promise<T[]> {
    const items: T[] = [];
    for (let page = 0; ; page++) {
      const next = await this.page<T>(path, { ...query, page, size: LARGEST_PAGE });
      items.push(...next.items);
      if (next.items.length === 0 || items.length >= next.total) {
        return items;
      }
    }
  }

  private page<T>(path: string, query: Query): Promise<Page<T>> {
    const params = new HttpParams({ fromObject: query });
    return read(this.http.get<Page<T>>(API + path, { params }));
  }

  private post<T>(path: string, body: object): Promise<T> {
    return change(this.http.post<T>(API + path, body));
  }

  private patch<T>(path: string, body: object): Promise<T> {
    return change(this.http.patch<T>(API + path, body));
  }

  private delete(path: string): Promise<void> {
    return change(this.http.delete<void>(API + path));
  }
}

/** Reading twice does no harm, so it is tried again when the service is away or busy for a moment. */
function read<T>(call: Observable<T>): Promise<T> {
  return firstValueFrom(
    call.pipe(
      timeout(WAIT_MS),
      retry({
        count: RETRIES,
        delay: (error, attempt) =>
          isAway(error) ? timer(FIRST_RETRY_MS * 2 ** (attempt - 1)) : throwError(() => error),
      }),
    ),
  );
}

/** A change is sent once. Without an answer, only a person can tell whether to send it again. */
function change<T>(call: Observable<T>): Promise<T> {
  return firstValueFrom(
    call.pipe(
      timeout(WAIT_MS),
      catchError((error: unknown) => throwError(() => (hasReason(error) ? error : new NoAnswer()))),
    ),
  );
}

function isAway(error: unknown): boolean {
  return error instanceof HttpErrorResponse && [0, 502, 503, 504].includes(error.status);
}

function hasReason(error: unknown): error is HttpErrorResponse {
  return error instanceof HttpErrorResponse && typeof error.error?.detail === 'string';
}

/** The amount the API asks for, or null when it refused for another reason. */
export function amountDue(error: unknown): number | null {
  return error instanceof HttpErrorResponse && error.error?.code === 'payment_due'
    ? error.error.amountPaise
    : null;
}

/** 15000 paise is ₹150. */
export function rupees(paise: number): string {
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    minimumFractionDigits: paise % 100 ? 2 : 0,
  }).format(paise / 100);
}

/** The API explains its refusals in plain words. Anything else means we could not reach it. */
export function messageOf(error: unknown): string {
  if (hasReason(error)) {
    return error.error.detail;
  }
  if (error instanceof NoAnswer) {
    return 'No answer came back, so this may not be saved. Check the page before you try again.';
  }
  return 'The parking service did not answer. Check that it is running, then try again.';
}
