import { Component, inject, signal } from '@angular/core';
import { Bay, Floor, GarageApi, Spot, messageOf } from '../shared/garage-api';
import { NameForm } from './name-form';

interface BaySetup extends Bay {
  spots: Spot[];
}

interface FloorSetup extends Floor {
  bays: BaySetup[];
}

/** The manager's screen for floors, bays and spots. */
@Component({
  selector: 'app-setup',
  imports: [NameForm],
  template: `
    <h1>Layout setup</h1>
    <p class="soft">
      Delete from the inside out: spots, then the bay, then the floor. A spot that has been used
      stays, to protect its history.
    </p>
    <div class="messages">
      <p class="message good" role="status">{{ done() }}</p>
      <p class="message bad" role="alert">{{ problem() }}</p>
    </div>

    @if (floors(); as list) {
      @for (floor of list; track floor.id) {
        <section>
          <div class="heading">
            <h2>{{ floor.name }}</h2>
            <button
              type="button"
              [attr.aria-expanded]="renaming() === 'floor' + floor.id"
              (click)="toggle('floor' + floor.id)"
            >
              Rename<span class="hidden"> {{ floor.name }}</span>
            </button>
            <button type="button" (click)="removeFloor(floor)">
              Delete<span class="hidden"> {{ floor.name }}</span>
            </button>
          </div>
          @if (renaming() === 'floor' + floor.id) {
            <app-name-form
              label="New name"
              action="Save"
              [current]="floor.name"
              (saved)="renameFloor(floor, $event)"
            />
          }

          @for (bay of floor.bays; track bay.id) {
            <div class="bay">
              <div class="heading">
                <h3>{{ bay.name }}</h3>
                <button
                  type="button"
                  [attr.aria-expanded]="renaming() === 'bay' + bay.id"
                  (click)="toggle('bay' + bay.id)"
                >
                  Rename<span class="hidden"> {{ bay.name }} on {{ floor.name }}</span>
                </button>
                <button type="button" (click)="removeBay(bay)">
                  Delete<span class="hidden"> {{ bay.name }} on {{ floor.name }}</span>
                </button>
              </div>
              @if (renaming() === 'bay' + bay.id) {
                <app-name-form
                  label="New name"
                  action="Save"
                  [current]="bay.name"
                  (saved)="renameBay(bay, $event)"
                />
              }
              <ul>
                @for (spot of bay.spots; track spot.id) {
                  <li>
                    Spot {{ spot.number }}
                    <button type="button" (click)="removeSpot(spot)">
                      Delete<span class="hidden">
                        spot {{ spot.number }}, {{ bay.name }}, {{ floor.name }}</span
                      >
                    </button>
                  </li>
                } @empty {
                  <li>No spots yet.</li>
                }
              </ul>
              <app-name-form
                [label]="'New spot number in ' + bay.name"
                action="Add spot"
                [maxLength]="10"
                (saved)="addSpot(bay, $event)"
              />
            </div>
          }
          <app-name-form
            [label]="'New bay on ' + floor.name"
            action="Add bay"
            (saved)="addBay(floor, $event)"
          />
        </section>
      } @empty {
        <p>There are no floors yet. Add the first one.</p>
      }
      <section>
        <app-name-form label="New floor" action="Add floor" (saved)="addFloor($event)" />
      </section>
    } @else if (!problem()) {
      <p role="status">Loading the layout.</p>
    }
  `,
  styles: `
    /* Stays in view, because the change may be far down the page. */
    .messages {
      position: sticky;
      top: 0.5rem;
      z-index: 1;
      min-height: 2.875rem;
    }
    section {
      display: grid;
      gap: 1rem;
      margin-top: 1.5rem;
      padding-top: 1rem;
      border-top: 1px solid var(--ink-soft);
    }
    .bay {
      display: grid;
      gap: 0.5rem;
      padding-left: clamp(0rem, 3vw, 1.5rem);
    }
    .heading {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 0.5rem;
    }
    .heading > :first-child {
      margin-right: 0.5rem;
    }
    ul {
      display: flex;
      flex-wrap: wrap;
      gap: 0.5rem 1.5rem;
      margin: 0;
      padding: 0;
      list-style: none;
    }
    .hidden {
      position: absolute;
      width: 1px;
      height: 1px;
      overflow: hidden;
      clip-path: inset(50%);
      white-space: nowrap;
    }
  `,
})
export class Setup {
  private readonly api = inject(GarageApi);

  protected readonly floors = signal<FloorSetup[] | null>(null);
  protected readonly renaming = signal('');
  protected readonly done = signal('');
  protected readonly problem = signal('');

  constructor() {
    void this.load();
  }

  protected toggle(what: string): void {
    this.renaming.set(this.renaming() === what ? '' : what);
  }

  protected addFloor = (name: string) => this.act(this.api.addFloor(name), `${name} is added.`);
  protected renameFloor = (f: Floor, name: string) =>
    this.act(this.api.renameFloor(f.id, name), `${f.name} is now ${name}.`);
  protected removeFloor = (f: Floor) =>
    this.act(this.api.deleteFloor(f.id), `${f.name} is deleted.`);

  protected addBay = (f: Floor, name: string) =>
    this.act(this.api.addBay(f.id, name), `${name} is added to ${f.name}.`);
  protected renameBay = (b: Bay, name: string) =>
    this.act(this.api.renameBay(b.id, name), `${b.name} is now ${name}.`);
  protected removeBay = (b: Bay) => this.act(this.api.deleteBay(b.id), `${b.name} is deleted.`);

  protected addSpot = (b: Bay, number: string) =>
    this.act(this.api.addSpot(b.id, number), `Spot ${number} is added to ${b.name}.`);
  protected removeSpot = (s: Spot) =>
    this.act(this.api.deleteSpot(s.id), `Spot ${s.number} in ${s.bay} is deleted.`);

  private async act(change: Promise<unknown>, success: string): Promise<void> {
    this.done.set('');
    this.problem.set('');
    try {
      await change;
      this.renaming.set('');
      this.done.set(success);
    } catch (error) {
      this.problem.set(messageOf(error));
      return;
    }
    await this.load();
  }

  private async load(): Promise<void> {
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
      this.problem.set(messageOf(error));
    }
  }
}
