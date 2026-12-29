import { Component, computed, input, output } from '@angular/core';
import { NzAlertComponent } from 'ng-zorro-antd/alert';
import { NzButtonModule } from 'ng-zorro-antd/button';
import { NzIconDirective } from 'ng-zorro-antd/icon';

/** Shown while a page reads its data. */
@Component({
  selector: 'app-loading',
  imports: [NzIconDirective],
  template: `<p role="status" class="mt-4">
    <nz-icon nzType="loading" aria-hidden="true" /> {{ text() }}
  </p>`,
})
export class Loading {
  readonly text = input.required<string>();
}

/** Shown in place of a page or list that could not be read. */
@Component({
  selector: 'app-load-problem',
  imports: [NzAlertComponent, NzButtonModule, NzIconDirective],
  template: `
    <div role="alert" class="my-4">
      <nz-alert nzType="error" nzShowIcon [nzMessage]="text()" />
    </div>
    <button nz-button type="button" (click)="retry.emit()">
      <nz-icon nzType="reload" aria-hidden="true" />Try again
    </button>
  `,
})
export class LoadProblem {
  readonly text = input.required<string>();
  readonly retry = output();
}

/** Steps through a list that is sorted newest first. Hidden when everything fits on one page. */
@Component({
  selector: 'app-pager',
  imports: [NzButtonModule, NzIconDirective],
  template: `
    @if (pages() > 1) {
      <nav class="mt-4 flex items-center gap-4" aria-label="Pages">
        <button nz-button type="button" [disabled]="page() === 0" (click)="show.emit(page() - 1)">
          <nz-icon nzType="left" aria-hidden="true" />Newer
        </button>
        Page {{ page() + 1 }} of {{ pages() }}
        <button
          nz-button
          type="button"
          [disabled]="page() + 1 >= pages()"
          (click)="show.emit(page() + 1)"
        >
          Older<nz-icon nzType="right" aria-hidden="true" />
        </button>
      </nav>
    }
  `,
})
export class Pager {
  readonly page = input.required<number>();
  readonly size = input.required<number>();
  readonly total = input.required<number>();
  readonly show = output<number>();
  protected readonly pages = computed(() => Math.ceil(this.total() / this.size()));
}
