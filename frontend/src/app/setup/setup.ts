import {
  Component,
  ElementRef,
  Injector,
  afterNextRender,
  computed,
  inject,
  signal,
} from '@angular/core';
import { NzButtonModule } from 'ng-zorro-antd/button';
import { NzIconDirective } from 'ng-zorro-antd/icon';
import { Bay, Floor, GarageApi, Spot, messageOf } from '../shared/garage-api';
import { LoadProblem, Loading } from '../shared/page-parts';
import { Toasts } from '../shared/toasts';
import { NameForm } from './name-form';

interface BaySetup extends Bay {
  spots: Spot[];
}

interface FloorSetup extends Floor {
  bays: BaySetup[];
}

type Kind = 'floor' | 'bay' | 'spot' | 'add-floor' | 'add-bay' | 'add-spot';

/** What the side panel shows, with the record as it now is. */
type Panel =
  | { kind: 'add-floor'; title: string }
  | { kind: 'floor' | 'add-bay'; title: string; floor: FloorSetup }
  | { kind: 'bay' | 'add-spot'; title: string; bay: BaySetup }
  | { kind: 'spot'; title: string; spot: Spot };

/** For an admin while login is on. Choose something on the plan, then change it in the panel beside it. */
@Component({
  selector: 'app-setup',
  imports: [NameForm, Loading, LoadProblem, NzButtonModule, NzIconDirective],
  templateUrl: './setup.html',
})
export class Setup {
  private readonly api = inject(GarageApi);
  private readonly toasts = inject(Toasts);
  private readonly injector = inject(Injector);
  private readonly page: HTMLElement = inject<ElementRef<HTMLElement>>(ElementRef).nativeElement;

  protected readonly floors = signal<FloorSetup[] | null>(null);
  protected readonly loadError = signal('');
  private readonly chosen = signal<{ kind: Kind; id: number } | null>(null);

  /** Empty when nothing is chosen, or when what was chosen no longer exists. */
  protected readonly panel = computed<Panel | null>(() => {
    const chosen = this.chosen();
    if (!chosen) {
      return null;
    }
    const { kind, id } = chosen;
    const floors = this.floors() ?? [];
    const bays = floors.flatMap((f) => f.bays);
    const nameOf = (bay: Bay) => `${floors.find((f) => f.id === bay.floorId)!.name}, ${bay.name}`;
    switch (kind) {
      case 'add-floor':
        return { kind, title: 'Add a floor' };
      case 'floor':
      case 'add-bay': {
        const floor = floors.find((f) => f.id === id);
        const title = kind === 'floor' ? floor?.name : `Add a bay to ${floor?.name}`;
        return floor ? { kind, title: title!, floor } : null;
      }
      case 'bay':
      case 'add-spot': {
        const bay = bays.find((b) => b.id === id);
        return bay
          ? { kind, title: kind === 'bay' ? nameOf(bay) : `Add a spot to ${nameOf(bay)}`, bay }
          : null;
      }
      case 'spot': {
        const spot = bays.flatMap((b) => b.spots).find((s) => s.id === id);
        return spot
          ? { kind, title: `${spot.floor}, ${spot.bay}, spot ${spot.number}`, spot }
          : null;
      }
    }
  });

  constructor() {
    void this.load();
  }

  protected isChosen(kind: Kind, id: number): boolean {
    return this.chosen()?.kind === kind && this.chosen()?.id === id;
  }

  protected choose(kind: Kind, id: number): void {
    this.toasts.clear();
    this.open(kind, id);
  }

  /** Opens the panel and moves there: to the field when adding, otherwise to the title. */
  private open(kind: Kind, id: number): void {
    this.chosen.set({ kind, id });
    this.focus(kind.startsWith('add') ? 'aside input' : 'aside h2');
  }

  protected close(): void {
    const { kind, id } = this.chosen()!;
    this.chosen.set(null);
    this.focus(`#${kind}-${id}`);
  }

  protected addFloor = (name: string) =>
    this.act(this.api.addFloor(name), `${name} is added. Now add its first bay.`, (floor) =>
      this.open('add-bay', floor.id),
    );
  protected renameFloor = (f: Floor, name: string) =>
    this.act(this.api.renameFloor(f.id, name), `${f.name} is now ${name}.`);
  protected removeFloor = (f: Floor) =>
    this.act(this.api.deleteFloor(f.id), `${f.name} is deleted.`, () => this.leave('#add-floor-0'));

  protected addBay = (f: Floor, name: string) =>
    this.act(
      this.api.addBay(f.id, name),
      `${name} is added to ${f.name}. Now add its spots.`,
      (bay) => this.open('add-spot', bay.id),
    );
  protected renameBay = (b: Bay, name: string) =>
    this.act(this.api.renameBay(b.id, name), `${b.name} is now ${name}.`);
  protected removeBay = (b: Bay) =>
    this.act(this.api.deleteBay(b.id), `${b.name} is deleted.`, () =>
      this.leave(`#add-bay-${b.floorId}`),
    );

  protected addSpot = (b: Bay, number: string) =>
    this.act(this.api.addSpot(b.id, number), `Spot ${number} is added to ${b.name}.`, () =>
      this.focus('aside input'),
    );
  protected renameSpot = (s: Spot, number: string) =>
    this.act(this.api.renameSpot(s.id, number), `Spot ${s.number} is now spot ${number}.`);
  protected removeSpot = (s: Spot) =>
    this.act(this.api.deleteSpot(s.id), `Spot ${s.number} in ${s.bay} is deleted.`, () =>
      this.leave(`#add-spot-${s.bayId}`),
    );

  /** One more than the highest number in the bay: 8 gives 9, A09 gives A10. */
  protected nextNumber(bay: BaySetup): string {
    let highest = { before: '', digits: '0' };
    for (const { number } of bay.spots) {
      const [, before, digits] = /^(.*?)(\d+)$/.exec(number) ?? [];
      if (digits && Number(digits) > Number(highest.digits)) {
        highest = { before, digits };
      }
    }
    const next = String(Number(highest.digits) + 1).padStart(highest.digits.length, '0');
    return (highest.before + next).slice(0, 10);
  }

  private leave(focusOn: string): void {
    this.chosen.set(null);
    this.focus(focusOn);
  }

  private focus(selector: string): void {
    afterNextRender(() => this.page.querySelector<HTMLElement>(selector)?.focus(), {
      injector: this.injector,
    });
  }

  private async act<T>(
    change: Promise<T>,
    success: string,
    next: (result: T) => void = () => undefined,
  ): Promise<void> {
    this.toasts.clear();
    try {
      const result = await change;
      await this.load();
      this.toasts.done(success);
      next(result);
    } catch (error) {
      this.toasts.problem(messageOf(error));
      await this.load();
    }
  }

  protected async load(): Promise<void> {
    this.loadError.set('');
    try {
      const [floors, spots] = await Promise.all([this.api.floors(), this.api.spots()]);
      const bays = await Promise.all(floors.map((f) => this.api.bays(f.id)));
      this.floors.set(
        floors.map((floor, i) => ({
          ...floor,
          bays: bays[i].map((bay) => ({ ...bay, spots: spots.filter((s) => s.bayId === bay.id) })),
        })),
      );
    } catch (error) {
      if (this.floors()) {
        this.toasts.problem(messageOf(error));
      } else {
        this.loadError.set(messageOf(error));
      }
    }
  }
}
