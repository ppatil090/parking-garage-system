import { Component, input, linkedSignal, output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { NzButtonModule } from 'ng-zorro-antd/button';
import { NzInputDirective } from 'ng-zorro-antd/input';

let nextId = 1;

/** One field with its rule written under it, and a button. Used to add and to rename. */
@Component({
  selector: 'app-name-form',
  imports: [FormsModule, NzButtonModule, NzInputDirective],
  template: `
    <form class="grid gap-2" (ngSubmit)="submit()">
      <label [for]="id">{{ label() }}</label>
      <input
        nz-input
        [id]="id"
        name="value"
        autocomplete="off"
        required
        [attr.aria-describedby]="id + '-help'"
        [maxLength]="maxLength()"
        [(ngModel)]="value"
      />
      <p class="text-sm text-ink-soft" [id]="id + '-help'">{{ help() }}</p>
      <button
        nz-button
        nzType="primary"
        [disabled]="!value().trim() || value().trim() === unchanged()"
      >
        {{ action() }}
      </button>
    </form>
  `,
})
export class NameForm {
  readonly label = input.required<string>();
  readonly help = input.required<string>();
  readonly action = input.required<string>();
  /** What the field holds at first. */
  readonly start = input('');
  /** The present name, when renaming: saving it again would change nothing. */
  readonly unchanged = input('');
  /** A new value puts the field back to how it starts, ready for one more. */
  readonly round = input(0);
  readonly maxLength = input(50);
  readonly saved = output<string>();

  protected readonly id = `name-${nextId++}`;
  protected readonly value = linkedSignal({
    source: () => ({ start: this.start(), round: this.round() }),
    computation: ({ start }) => start,
  });

  /** What was typed stays, so it can be corrected if it is refused. */
  protected submit(): void {
    const value = this.value().trim();
    if (value && value !== this.unchanged()) {
      this.saved.emit(value);
    }
  }
}
