import { Component, input, linkedSignal, output } from '@angular/core';
import { FormsModule } from '@angular/forms';

/** One labelled field and a button, used to add and to rename. */
@Component({
  selector: 'app-name-form',
  imports: [FormsModule],
  template: `
    <form (ngSubmit)="submit()">
      <label
        >{{ label() }}
        <input
          name="value"
          autocomplete="off"
          required
          [maxLength]="maxLength()"
          [(ngModel)]="value"
        />
      </label>
      <button>{{ action() }}</button>
    </form>
  `,
  styles: `
    form {
      display: flex;
      flex-wrap: wrap;
      align-items: end;
      gap: 0.5rem;
    }
    input {
      display: block;
      width: 12rem;
      max-width: 100%;
    }
  `,
})
export class NameForm {
  readonly label = input.required<string>();
  readonly action = input.required<string>();
  readonly current = input('');
  readonly maxLength = input(50);
  readonly saved = output<string>();

  protected readonly value = linkedSignal(() => this.current());

  protected submit(): void {
    const value = this.value().trim();
    if (value) {
      this.saved.emit(value);
      this.value.set(this.current());
    }
  }
}
