import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, firstValueFrom, timeout } from 'rxjs';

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

export interface Page<T> {
  items: T[];
  page: number;
  size: number;
  total: number;
}

type Query = Record<string, string | number | boolean>;

const API = '/api/v1';
const LARGEST_PAGE = 500;
const WAIT_MS = 10_000;

/** The only place that talks to the web API. */
@Injectable({ providedIn: 'root' })
export class GarageApi {
  private readonly http = inject(HttpClient);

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
  setStatus = (id: number, status: SpotStatus) => this.patch<Spot>(`/spots/${id}`, { status });
  deleteSpot = (id: number) => this.delete(`/spots/${id}`);

  checkIn = (licensePlate: string, spotId: number) =>
    this.post<ParkingRecord>('/check-ins', { licensePlate, spotId });
  checkOut = (licensePlate: string) => this.post<ParkingRecord>('/check-outs', { licensePlate });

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
    return answer(this.http.get<Page<T>>(API + path, { params }));
  }

  private post<T>(path: string, body: object): Promise<T> {
    return answer(this.http.post<T>(API + path, body));
  }

  private patch<T>(path: string, body: object): Promise<T> {
    return answer(this.http.patch<T>(API + path, body));
  }

  private delete(path: string): Promise<void> {
    return answer(this.http.delete<void>(API + path));
  }
}

function answer<T>(call: Observable<T>): Promise<T> {
  return firstValueFrom(call.pipe(timeout(WAIT_MS)));
}

/** The API explains its refusals in plain words. Anything else means we could not reach it. */
export function messageOf(error: unknown): string {
  if (error instanceof HttpErrorResponse && typeof error.error?.detail === 'string') {
    return error.error.detail;
  }
  return 'The parking service did not answer. Check that it is running, then try again.';
}
