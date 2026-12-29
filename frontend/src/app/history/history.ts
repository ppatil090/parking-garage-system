import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { NzButtonModule } from 'ng-zorro-antd/button';
import { NzIconDirective } from 'ng-zorro-antd/icon';
import { NzInputDirective } from 'ng-zorro-antd/input';
import { NzTableModule } from 'ng-zorro-antd/table';
import { GarageApi, Page, ParkingRecord, messageOf } from '../shared/garage-api';
import { LoadProblem, Loading, Pager } from '../shared/page-parts';

const PAGE_SIZE = 20;

@Component({
  selector: 'app-history',
  imports: [
    FormsModule,
    DatePipe,
    Loading,
    LoadProblem,
    Pager,
    NzButtonModule,
    NzIconDirective,
    NzInputDirective,
    NzTableModule,
  ],
  template: `
    <h1>History</h1>
    <form class="my-6 flex flex-wrap items-center gap-x-3 gap-y-2" (ngSubmit)="show(0)">
      <label for="plate">Licence plate</label>
      <input
        nz-input
        id="plate"
        name="plate"
        class="w-40! uppercase"
        autocomplete="off"
        [(ngModel)]="plate"
      />
      <label for="which">Show</label>
      <select class="ant-input w-auto!" id="which" name="which" [(ngModel)]="which">
        <option value="all">All records</option>
        <option value="true">Parked now</option>
        <option value="false">Checked out</option>
      </select>
      <button nz-button nzType="primary">
        <nz-icon nzType="search" aria-hidden="true" />Search
      </button>
    </form>

    @if (problem()) {
      <app-load-problem [text]="problem()" (retry)="show(0)" />
    } @else if (result(); as r) {
      <p role="status">{{ r.total }} {{ r.total === 1 ? 'record' : 'records' }}</p>
      @if (r.items.length) {
        <div
          class="panel mt-3 overflow-x-auto"
          tabindex="0"
          role="region"
          aria-label="Parking records"
        >
          <nz-table nzTemplateMode [nzShowPagination]="false" class="whitespace-nowrap">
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
          </nz-table>
        </div>
        <app-pager [page]="r.page" [size]="r.size" [total]="r.total" (show)="show($event)" />
      } @else {
        <p>No records match this search.</p>
      }
    } @else {
      <app-loading text="Loading the history." />
    }
  `,
})
export class History {
  private readonly api = inject(GarageApi);

  protected readonly plate = signal('');
  protected readonly which = signal<'all' | 'true' | 'false'>('all');
  protected readonly result = signal<Page<ParkingRecord> | null>(null);
  protected readonly problem = signal('');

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
