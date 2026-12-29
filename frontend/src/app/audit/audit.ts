import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { AuditEvent, GarageApi, Page, messageOf } from '../shared/garage-api';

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
  spot_status_changed: 'Spot status changed',
  plate_searched: 'Licence plate searched',
  layout_added: 'Layout added',
  layout_changed: 'Layout changed',
  layout_deleted: 'Layout deleted',
};

/** The admin's screen: who did what, and when. */
@Component({
  selector: 'app-audit',
  imports: [FormsModule, DatePipe],
  template: `
    <h1>Audit log</h1>
    <p class="soft">
      What people did while login was on. Entries cannot be changed or deleted here.
    </p>
    <form class="search" (ngSubmit)="show(0)">
      <label for="who">User name</label>
      <input id="who" name="who" autocomplete="off" autocapitalize="none" [(ngModel)]="who" />
      <label for="action">Show</label>
      <select id="action" name="action" [(ngModel)]="action">
        <option value="">Everything</option>
        @for (a of actions; track a[0]) {
          <option [value]="a[0]">{{ a[1] }}</option>
        }
      </select>
      <button class="main">Search</button>
    </form>

    @if (problem()) {
      <p class="message bad" role="alert">{{ problem() }}</p>
    } @else if (result(); as r) {
      <p role="status">{{ r.total }} {{ r.total === 1 ? 'entry' : 'entries' }}</p>
      @if (r.items.length) {
        <div class="scroll" tabindex="0" role="region" aria-label="Audit entries">
          <table>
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
          </table>
        </div>
        @if (pages() > 1) {
          <nav class="pages" aria-label="Pages">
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
        <p>No entries match this search.</p>
      }
    } @else {
      <p role="status">Loading the audit log.</p>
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
  protected readonly pages = computed(() => Math.ceil((this.result()?.total ?? 0) / PAGE_SIZE));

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
