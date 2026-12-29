import { Component, Injectable, inject, signal } from '@angular/core';
import { NzAlertComponent } from 'ng-zorro-antd/alert';
import { NzButtonModule } from 'ng-zorro-antd/button';
import { NzIconDirective } from 'ng-zorro-antd/icon';

export interface Toast {
  id: number;
  text: string;
  good: boolean;
}

const GOOD_STAYS_MS = 6_000;
const MOST_AT_ONCE = 3;

/** Short messages about what just happened. Problems stay until they are closed or replaced. */
@Injectable({ providedIn: 'root' })
export class Toasts {
  private nextId = 1;
  private readonly list = signal<Toast[]>([]);
  readonly all = this.list.asReadonly();

  done(text: string): void {
    const id = this.add(text, true);
    setTimeout(() => this.close(id), GOOD_STAYS_MS);
  }

  problem(text: string): void {
    this.add(text, false);
  }

  close(id: number): void {
    this.list.update((list) => list.filter((t) => t.id !== id));
  }

  clear(): void {
    this.list.set([]);
  }

  private add(text: string, good: boolean): number {
    const id = this.nextId++;
    this.list.update((list) =>
      [...list.filter((t) => t.text !== text), { id, text, good }].slice(-MOST_AT_ONCE),
    );
    return id;
  }
}

@Component({
  selector: 'app-toasts',
  imports: [NzAlertComponent, NzButtonModule, NzIconDirective],
  host: {
    class:
      'pointer-events-none fixed inset-x-gutter bottom-4 z-10 grid min-[56rem]:justify-items-start',
  },
  template: `
    <!-- Both regions are always on the page, so screen readers notice what appears in them. -->
    @for (good of [true, false]; track good) {
      <div class="w-[min(26rem,100%)]" [attr.role]="good ? 'status' : 'alert'">
        @for (toast of toasts.all(); track toast.id) {
          @if (toast.good === good) {
            <nz-alert
              class="pointer-events-auto mt-2 block rounded-[10px] shadow-lg"
              nzShowIcon
              [nzType]="good ? 'success' : 'error'"
              [nzMessage]="toast.text"
              [nzAction]="close"
            />
            <ng-template #close>
              <button nz-button nzType="text" type="button" (click)="toasts.close(toast.id)">
                <nz-icon nzType="close" aria-hidden="true" />
                <span class="sr-only">Close message: {{ toast.text }}</span>
              </button>
            </ng-template>
          }
        }
      </div>
    }
  `,
})
export class ToastList {
  protected readonly toasts = inject(Toasts);
}
