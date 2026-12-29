import { Component, input, output } from '@angular/core';

/** Ant's switch, built by hand because Ant's own does not tell screen readers whether it is on. */
@Component({
  selector: 'app-switch',
  template: `
    <button
      type="button"
      role="switch"
      class="flex min-h-11 cursor-pointer items-center gap-2 font-semibold disabled:cursor-default disabled:opacity-60"
      [attr.aria-checked]="on()"
      [disabled]="disabled()"
      (click)="change.emit()"
    >
      {{ text() }}
      <span
        aria-hidden="true"
        class="ant-switch border border-paint"
        [class]="on() ? 'ant-switch-checked bg-go' : 'bg-ink-soft'"
        ><span class="ant-switch-handle"></span
      ></span>
      <span aria-hidden="true">{{ on() ? 'On' : 'Off' }}</span>
    </button>
  `,
})
export class Switch {
  readonly text = input.required<string>();
  readonly on = input.required<boolean>();
  readonly disabled = input(false);
  readonly change = output();
}
