import { Component, Injectable, inject, signal } from '@angular/core';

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
  template: `
    <!-- Both regions are always on the page, so screen readers notice what appears in them. -->
    @for (good of [true, false]; track good) {
      <div [attr.role]="good ? 'status' : 'alert'">
        @for (toast of toasts.all(); track toast.id) {
          @if (toast.good === good) {
            <p class="message" [class.good]="good" [class.bad]="!good">
              <span>{{ toast.text }}</span>
              <button type="button" (click)="toasts.close(toast.id)">
                Close<span class="hidden"> message: {{ toast.text }}</span>
              </button>
            </p>
          }
        }
      </div>
    }
  `,
  styles: `
    :host {
      position: fixed;
      right: var(--gutter);
      bottom: 1rem;
      left: var(--gutter);
      z-index: 10;
      display: grid;
      justify-items: end;
      pointer-events: none;
    }
    div {
      width: min(26rem, 100%);
    }
    p {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 0.75rem;
      margin-top: 0.5rem;
      border-width: 2px;
      pointer-events: auto;
    }
    button {
      flex: none;
      border-color: currentColor;
      color: inherit;
    }
  `,
})
export class ToastList {
  protected readonly toasts = inject(Toasts);
}
