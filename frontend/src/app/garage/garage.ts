import { DatePipe } from '@angular/common';
import { Component, ElementRef, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { GarageApi, ParkingRecord, Spot, SpotStatus, messageOf } from '../shared/garage-api';
import { Session } from '../shared/session';
import { Toasts } from '../shared/toasts';

interface BayView {
  id: number;
  name: string;
  spots: Spot[];
}

interface FloorView {
  id: number;
  name: string;
  bays: BayView[];
}

/** The attendant's screen: what is free, and check-in and check-out beside it. */
@Component({
  selector: 'app-garage',
  imports: [FormsModule, RouterLink, DatePipe],
  templateUrl: './garage.html',
  styleUrls: ['../shared/plan.css', './garage.css'],
})
export class Garage {
  private readonly api = inject(GarageApi);
  private readonly toasts = inject(Toasts);
  protected readonly session = inject(Session);
  private readonly page: HTMLElement = inject<ElementRef<HTMLElement>>(ElementRef).nativeElement;

  protected readonly state = signal<'loading' | 'ready' | 'failed'>('loading');
  protected readonly loadError = signal('');
  protected readonly spots = signal<Spot[]>([]);
  private readonly parked = signal<ParkingRecord[]>([]);

  protected readonly floorId = signal<number | null>(null);
  protected readonly availableOnly = signal(false);
  protected readonly selectedId = signal<number | null>(null);

  protected readonly plateIn = signal('');
  protected readonly plateOut = signal('');
  protected readonly busy = signal(false);

  protected readonly available = computed(() =>
    this.spots().filter((s) => s.status === 'available'),
  );
  protected readonly occupiedCount = computed(() => this.spots().length - this.available().length);
  protected readonly floors = computed(() => groupByFloor(this.spots()));
  protected readonly shownFloors = computed(() =>
    groupByFloor(
      this.spots().filter(
        (s) =>
          (this.floorId() === null || s.floorId === this.floorId()) &&
          (!this.availableOnly() || s.status === 'available'),
      ),
    ),
  );
  protected readonly selected = computed(() =>
    this.spots().find((s) => s.id === this.selectedId()),
  );
  /** The spot list holds available spots only, so it is empty when the chosen spot is taken. */
  protected readonly checkInSpotId = computed(() =>
    this.selected()?.status === 'available' ? this.selectedId() : null,
  );
  private readonly carBySpot = computed(() => new Map(this.parked().map((r) => [r.spotId, r])));

  constructor() {
    void this.load();
  }

  protected async load(): Promise<void> {
    try {
      const [spots, parked] = await Promise.all([this.api.spots(), this.api.parkedNow()]);
      this.spots.set(spots);
      this.parked.set(parked);
      this.state.set('ready');
    } catch (error) {
      this.loadError.set(messageOf(error));
      this.state.set('failed');
    }
  }

  protected retry(): void {
    this.state.set('loading');
    void this.load();
  }

  protected carIn(spot: Spot): ParkingRecord | undefined {
    return this.carBySpot().get(spot.id);
  }

  protected freeOn(floorId: number): string {
    const spots = this.spots().filter((s) => s.floorId === floorId);
    return `${spots.filter((s) => s.status === 'available').length} of ${spots.length} available`;
  }

  /** Choosing a spot fills in the form that fits it and moves there, which also helps on a phone. */
  protected select(spot: Spot): void {
    this.selectedId.set(spot.id);
    const car = this.carIn(spot);
    if (car) {
      this.plateOut.set(car.licensePlate);
    }
    const field = car ? '#plate-out' : spot.status === 'available' ? '#plate-in' : null;
    if (field) {
      this.page.querySelector<HTMLElement>(field)?.focus();
    }
  }

  protected checkIn(): Promise<void> {
    const spot = this.selected();
    if (!spot || spot.status !== 'available') {
      this.toasts.clear();
      this.toasts.problem('Choose an available spot.');
      return Promise.resolve();
    }
    return this.act(async () => {
      const record = await this.api.checkIn(this.plateIn(), spot.id);
      this.plateIn.set('');
      return `${record.licensePlate} is checked in to ${record.spot}.`;
    });
  }

  protected checkOut(): Promise<void> {
    return this.act(async () => {
      const record = await this.api.checkOut(this.plateOut());
      this.plateOut.set('');
      return `${record.licensePlate} is checked out. ${record.spot} is available.`;
    });
  }

  protected mark(spot: Spot, status: SpotStatus): Promise<void> {
    return this.act(async () => {
      await this.api.setStatus(spot.id, status);
      return `${label(spot)} is marked ${status}.`;
    });
  }

  protected readonly label = label;

  /** Runs one change, reports the result and shows the garage as it now is, even after a refusal. */
  private async act(change: () => Promise<string>): Promise<void> {
    this.busy.set(true);
    this.toasts.clear();
    try {
      this.toasts.done(await change());
    } catch (error) {
      this.toasts.problem(messageOf(error));
    }
    await this.load();
    this.busy.set(false);
  }
}

function label(spot: Spot): string {
  return `${spot.floor}, ${spot.bay}, spot ${spot.number}`;
}

function groupByFloor(spots: Spot[]): FloorView[] {
  const floors = new Map<number, FloorView>();
  const bays = new Map<number, BayView>();
  for (const spot of spots) {
    let floor = floors.get(spot.floorId);
    if (!floor) {
      floor = { id: spot.floorId, name: spot.floor, bays: [] };
      floors.set(floor.id, floor);
    }
    let bay = bays.get(spot.bayId);
    if (!bay) {
      bay = { id: spot.bayId, name: spot.bay, spots: [] };
      bays.set(bay.id, bay);
      floor.bays.push(bay);
    }
    bay.spots.push(spot);
  }
  return [...floors.values()];
}
