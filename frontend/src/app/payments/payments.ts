import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { NzTableModule } from 'ng-zorro-antd/table';
import { NzTagComponent } from 'ng-zorro-antd/tag';
import { GarageApi, Page, Payment, PaymentSetting, messageOf, rupees } from '../shared/garage-api';
import { LoadProblem, Loading, Pager } from '../shared/page-parts';
import { Session } from '../shared/session';
import { Switch } from '../shared/switch';
import { Toasts } from '../shared/toasts';

const PAGE_SIZE = 20;

/** What drivers pay, whether they pay at all, and the payments taken. */
@Component({
  selector: 'app-payments',
  imports: [
    DatePipe,
    FormsModule,
    LoadProblem,
    Loading,
    NzTableModule,
    NzTagComponent,
    Pager,
    Switch,
  ],
  template: `
    <h1>Payments</h1>
    @if (setting(); as s) {
      <div class="panel mt-6 p-5">
        <div class="flex flex-wrap items-center justify-between gap-x-6 gap-y-2">
          <p class="text-lg font-semibold">
            @if (s.required) {
              Payments are on. Drivers pay at check-out.
            } @else {
              Payments are off. Every check-out is free.
            }
          </p>
          @if (session.can('admin')) {
            <app-switch text="Payments" [on]="s.required" [disabled]="busy()" (change)="toggle()" />
          }
        </div>
        <p class="mt-2 max-w-prose text-ink-soft">
          While payments are on, the first {{ s.freeMinutes }} minutes are free. After that a stay
          costs {{ rupees(s.pricePerHourPaise) }} for each started hour, counted from check-in, and
          at most {{ rupees(s.maxPerDayPaise) }} for each 24 hours. The gateway is a dummy, so no
          money moves.
        </p>
      </div>
    }

    @if (problem()) {
      <app-load-problem [text]="problem()" (retry)="load()" />
    } @else if (result(); as r) {
      <label class="my-6 flex items-center gap-3"
        >Show
        <select
          class="ant-input w-auto! font-normal"
          name="status"
          [ngModel]="status()"
          (ngModelChange)="filter($event)"
        >
          <option value="">All payments</option>
          @for (s of states; track s[0]) {
            <option [value]="s[0]">{{ s[1].text }}</option>
          }
        </select>
      </label>
      <p role="status">{{ r.total }} {{ r.total === 1 ? 'payment' : 'payments' }}</p>
      @if (r.items.length) {
        <div class="panel mt-3 overflow-x-auto" tabindex="0" role="region" aria-label="Payments">
          <nz-table nzTemplateMode [nzShowPagination]="false" class="whitespace-nowrap">
            <thead>
              <tr>
                <th scope="col">Licence plate</th>
                <th scope="col">Spot</th>
                <th scope="col">Amount</th>
                <th scope="col">Status</th>
                <th scope="col">Sent</th>
              </tr>
            </thead>
            <tbody>
              @for (p of r.items; track p.id) {
                <tr>
                  <th scope="row">{{ p.licensePlate }}</th>
                  <td>{{ p.spot }}</td>
                  <td>{{ rupees(p.amountPaise) }}</td>
                  <td>
                    <nz-tag [nzColor]="look[p.status].color">{{ look[p.status].text }}</nz-tag>
                  </td>
                  <td>{{ p.createdAt | date: 'd MMM y, HH:mm' }}</td>
                </tr>
              }
            </tbody>
          </nz-table>
        </div>
        <app-pager [page]="r.page" [size]="r.size" [total]="r.total" (show)="show($event)" />
      } @else {
        <p>{{ status() ? 'No payments match.' : 'No payments yet.' }}</p>
      }
    } @else {
      <app-loading text="Loading the payments." />
    }
  `,
})
export class Payments {
  private readonly api = inject(GarageApi);
  private readonly toasts = inject(Toasts);
  protected readonly session = inject(Session);

  protected readonly rupees = rupees;
  protected readonly look: Record<Payment['status'], { text: string; color: string }> = {
    approved: { text: 'Paid', color: 'success' },
    declined: { text: 'Declined', color: 'error' },
    pending: { text: 'Not confirmed', color: 'warning' },
  };
  protected readonly states = Object.entries(this.look);

  protected readonly setting = signal<PaymentSetting | null>(null);
  protected readonly status = signal('');
  protected readonly result = signal<Page<Payment> | null>(null);
  protected readonly problem = signal('');
  protected readonly busy = signal(false);

  constructor() {
    void this.load();
  }

  protected async load(): Promise<void> {
    const list = this.show(0);
    try {
      this.setting.set(await this.api.paymentSetting());
    } catch (error) {
      this.problem.set(messageOf(error));
    }
    await list;
  }

  protected async show(page: number): Promise<void> {
    const status = this.status();
    try {
      this.result.set(
        await this.api.payments({ page, size: PAGE_SIZE, ...(status ? { status } : {}) }),
      );
      this.problem.set('');
    } catch (error) {
      this.problem.set(messageOf(error));
    }
  }

  protected filter(status: string): void {
    this.status.set(status);
    void this.show(0);
  }

  protected async toggle(): Promise<void> {
    this.busy.set(true);
    this.toasts.clear();
    try {
      this.setting.set(await this.api.setPayments(!this.setting()!.required));
      this.toasts.done(
        this.setting()!.required
          ? 'Payments are on. Drivers pay at check-out.'
          : 'Payments are off. Every check-out is free.',
      );
    } catch (error) {
      this.toasts.problem(messageOf(error));
    }
    this.busy.set(false);
  }
}
