import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { GarageApi, Page, ParkingRecord, messageOf } from '../shared/garage-api';

const PAGE_SIZE = 20;

@Component({
  selector: 'app-history',
  imports: [FormsModule, DatePipe],
  template: `
    <h1>History</h1>
    <form (ngSubmit)="show(0)">
      <label for="plate">Licence plate</label>
      <input id="plate" name="plate" class="plate" autocomplete="off" [(ngModel)]="plate" />
      <label for="which">Show</label>
      <select id="which" name="which" [(ngModel)]="which">
        <option value="all">All records</option>
        <option value="true">Parked now</option>
        <option value="false">Checked out</option>
      </select>
      <button class="main">Search</button>
    </form>

    @if (problem()) {
      <p class="message bad" role="alert">{{ problem() }}</p>
    } @else if (result(); as r) {
      <p role="status">{{ r.total }} {{ r.total === 1 ? 'record' : 'records' }}</p>
      @if (r.items.length) {
        <div class="scroll" tabindex="0" role="region" aria-label="Parking records">
          <table>
            <thead>
              <tr>
                <th scope="col">Licence plate</th>
                <th scope="col">Spot</th>
                <th scope="col">Checked in</th>
                <th scope="col">Checked out</th>
              </tr>
            </thead>
            <tbody>
              @for (record of r.items; track record.id) {
                <tr>
                  <th scope="row">{{ record.licensePlate }}</th>
                  <td>{{ record.spot }}</td>
                  <td>{{ record.checkedInAt | date: 'd MMM y, HH:mm' }}</td>
                  <td>
                    {{
                      record.checkedOutAt
                        ? (record.checkedOutAt | date: 'd MMM y, HH:mm')
                        : 'Still parked'
                    }}
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
        @if (pages() > 1) {
          <nav aria-label="Pages">
            <button type="button" [disabled]="r.page === 0" (click)="show(r.page - 1)">
              Newer
            </button>
            Page {{ r.page + 1 }} of {{ pages() }}
            <button type="button" [disabled]="r.page + 1 >= pages()" (click)="show(r.page + 1)">
              Older
            </button>
          </nav>
        }
      } @else {
        <p>No records match this search.</p>
      }
    } @else {
      <p role="status">Loading the history.</p>
    }
  `,
  styles: `
    form {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 0.5rem 0.75rem;
      margin: 1rem 0;
    }
    .scroll {
      overflow-x: auto;
    }
    table {
      width: 100%;
      border-collapse: collapse;
    }
    th,
    td {
      padding: 0.625rem 0.75rem 0.625rem 0;
      border-bottom: 1px solid var(--concrete-dark);
      text-align: left;
      white-space: nowrap;
    }
    thead th {
      border-color: var(--ink);
    }
    nav {
      display: flex;
      align-items: center;
      gap: 1rem;
      margin-top: 1rem;
    }
  `,
})
export class History {
  private readonly api = inject(GarageApi);

  protected readonly plate = signal('');
  protected readonly which = signal<'all' | 'true' | 'false'>('all');
  protected readonly result = signal<Page<ParkingRecord> | null>(null);
  protected readonly problem = signal('');
  protected readonly pages = computed(() => Math.ceil((this.result()?.total ?? 0) / PAGE_SIZE));

  constructor() {
    void this.show(0);
  }

  protected async show(page: number): Promise<void> {
    const which = this.which();
    try {
      this.result.set(
        await this.api.records({
          page,
          size: PAGE_SIZE,
          ...(this.plate().trim() ? { plate: this.plate().trim() } : {}),
          ...(which === 'all' ? {} : { active: which }),
        }),
      );
      this.problem.set('');
    } catch (error) {
      this.problem.set(messageOf(error));
    }
  }
}
