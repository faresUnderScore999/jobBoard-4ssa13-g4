import { Component, inject, input, signal } from '@angular/core';
import { Api, problem } from '../core/api';
export abstract class Page {
  readonly api = inject(Api);
  readonly session = this.api.session;
  readonly busy = signal(false);
  readonly error = signal('');
  readonly notice = signal('');
  abstract load(): void;
  async run(task: () => Promise<void>, writing = false) {
    if (this.busy()) return;
    this.busy.set(true);
    this.error.set('');
    this.notice.set('');
    try {
      await task();
    } catch (e) {
      this.error.set(problem(e) + (writing ? ' Check the list before submitting again.' : ''));
    } finally {
      this.busy.set(false);
    }
  }
}
@Component({
  selector: 'app-feedback',
  template: ` @if (page().busy()) {
      <p role="status">Working…</p>
    }
    @if (page().error()) {
      <div role="alert" class="alert">
        {{ page().error() }} <button (click)="page().load()">Refresh</button>
      </div>
    }
    @if (page().notice()) {
      <p class="success" role="status">{{ page().notice() }}</p>
    }`,
})
export class Feedback {
  page = input.required<Page>();
}
