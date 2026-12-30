import { Component, inject, input, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { RouterLink } from '@angular/router';
import { Api, problem, UserError } from '../../core/api';

interface Plan {
  eventId: number;
  course: { id: number; title: string };
  specialists: { id: string; firstName: string; lastName: string; specialty: string }[];
}

@Component({
  selector: 'ac-follow-up',
  imports: [RouterLink],
  template: `
    <button class="plain" [disabled]="busy()" [attr.aria-expanded]="open()" (click)="toggle()">
      {{ open() ? 'Hide follow-up plan' : 'Follow-up plan' }}
    </button>
    @if (open()) {
      <section aria-label="Follow-up plan" aria-live="polite">
        @if (busy()) {
          <p role="status">Loading course and specialists…</p>
        } @else if (error()) {
          <p role="alert">{{ error() }}</p>
        } @else if (plan(); as data) {
          <h3>Continue learning</h3>
          <a routerLink="/cours" [queryParams]="{ courseId: data.course.id }">{{ data.course.title }}</a>
          <h3>Specialist directory</h3>
          @for (s of data.specialists; track s.id) {
            <div class="row">
              <p>{{ s.firstName }} {{ s.lastName }} · {{ s.specialty }}</p>
              <a routerLink="/consultations" [queryParams]="{ specialistId: s.id }">Request appointment</a>
            </div>
          } @empty {
            <p>No specialists are listed yet.</p>
          }
        }
      </section>
    }
  `,
})
export class FollowUp {
  readonly eventId = input.required<number>();
  private readonly api = inject(Api);
  readonly open = signal(false);
  readonly busy = signal(false);
  readonly error = signal('');
  readonly plan = signal<Plan | null>(null);

  async toggle() {
    this.open.update(value => !value);
    if (!this.open()) return;
    this.busy.set(true);
    this.error.set('');
    try {
      const data = await this.api.request<Plan>('GET', '/events/events/' + this.eventId() + '/follow-up');
      if (data?.eventId !== this.eventId() || !data.course?.title || !Number.isInteger(data.course.id)
          || !Array.isArray(data.specialists)) {
        throw new UserError('Incomplete follow-up details. Please try again.');
      }
      this.plan.set(data);
    } catch (error) {
      this.error.set(error instanceof HttpErrorResponse && error.status === 409
        ? 'No course is linked to this event yet. Staff can add one under Browse → Manage.'
        : problem(error));
    } finally {
      this.busy.set(false);
    }
  }
}
