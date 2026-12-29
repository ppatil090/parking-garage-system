import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { NzButtonModule } from 'ng-zorro-antd/button';
import { NzIconDirective } from 'ng-zorro-antd/icon';
import { NzInputDirective } from 'ng-zorro-antd/input';
import { NzTableModule } from 'ng-zorro-antd/table';
import { AuditEvent, GarageApi, Page, messageOf } from '../shared/garage-api';
import { LoadProblem, Loading, Pager } from '../shared/page-parts';

const PAGE_SIZE = 20;

const ACTIONS: Record<string, string> = {
  signed_in: 'Signed in',
  sign_in_failed: 'Sign-in failed',
  signed_out: 'Signed out',
  access_refused: 'Access refused',
  login_switched_on: 'Login switched on',
  login_switched_off: 'Login switched off',
  car_checked_in: 'Car checked in',
  car_checked_out: 'Car checked out',
  payment_taken: 'Payment taken',
  payment_declined: 'Payment declined',
  payments_switched_on: 'Payments switched on',
  payments_switched_off: 'Payments switched off',
  spot_status_changed: 'Spot status changed',
  plate_searched: 'Licence plate searched',
  layout_added: 'Layout added',
  layout_changed: 'Layout changed',
  layout_deleted: 'Layout deleted',
};

/** The admin's screen: who did what, and when. */
@Component({
  selector: 'app-audit',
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
    <h1>Audit log</h1>
    <p class="mt-2 text-ink-soft">
      What people did while login was on. Entries cannot be changed or deleted here.
    </p>
    <form class="my-6 flex flex-wrap items-center gap-x-3 gap-y-2" (ngSubmit)="show(0)">
      <label for="who">User name</label>
      <input
        nz-input
        class="w-40!"
        id="who"
        name="who"
        autocomplete="off"
        autocapitalize="none"
        [(ngModel)]="who"
      />
      <label for="action">Show</label>
      <select class="ant-input w-auto!" id="action" name="action" [(ngModel)]="action">
        <option value="">Everything</option>
        @for (a of actions; track a[0]) {
          <option [value]="a[0]">{{ a[1] }}</option>
        }
      </select>
      <button nz-button nzType="primary">
        <nz-icon nzType="search" aria-hidden="true" />Search
      </button>
    </form>

    @if (problem()) {
      <app-load-problem [text]="problem()" (retry)="show(0)" />
    } @else if (result(); as r) {
      <p role="status">{{ r.total }} {{ r.total === 1 ? 'entry' : 'entries' }}</p>
      @if (r.items.length) {
        <div
          class="panel mt-3 overflow-x-auto"
          tabindex="0"
          role="region"
          aria-label="Audit entries"
        >
          <nz-table nzTemplateMode [nzShowPagination]="false" class="whitespace-nowrap">
            <thead>
              <tr>
                <th scope="col">When</th>
                <th scope="col">Who</th>
                <th scope="col">Role</th>
                <th scope="col">What happened</th>
                <th scope="col">Details</th>
              </tr>
            </thead>
            <tbody>
              @for (event of r.items; track event.id) {
                <tr>
                  <td>{{ event.happenedAt | date: 'd MMM y, HH:mm:ss' }}</td>
                  <td>{{ event.username }}</td>
                  <td>{{ event.role ?? 'None' }}</td>
                  <td>{{ nameOf(event.action) }}</td>
                  <td>{{ event.subject }}</td>
                </tr>
              }
            </tbody>
          </nz-table>
        </div>
        <app-pager [page]="r.page" [size]="r.size" [total]="r.total" (show)="show($event)" />
      } @else {
        <p>No entries match this search.</p>
      }
    } @else {
      <app-loading text="Loading the audit log." />
    }
  `,
})
export class Audit {
  private readonly api = inject(GarageApi);

  protected readonly actions = Object.entries(ACTIONS);
  protected readonly nameOf = (action: string) => ACTIONS[action] ?? action;

  protected readonly who = signal('');
  protected readonly action = signal('');
  protected readonly result = signal<Page<AuditEvent> | null>(null);
  protected readonly problem = signal('');

  constructor() {
    void this.show(0);
  }

  protected async show(page: number): Promise<void> {
    try {
      this.result.set(
        await this.api.auditEvents({
          page,
          size: PAGE_SIZE,
          ...(this.who().trim() ? { username: this.who().trim() } : {}),
          ...(this.action() ? { action: this.action() } : {}),
        }),
      );
      this.problem.set('');
    } catch (error) {
      this.problem.set(messageOf(error));
    }
  }
}
