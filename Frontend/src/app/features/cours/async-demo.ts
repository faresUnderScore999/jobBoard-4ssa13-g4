import { Component, inject, input, output, signal } from '@angular/core';
import { JsonPipe } from '@angular/common';
import { Api, problem, UserError } from '../../core/api';
import { Icon } from '../../shared/icon';

type Publication = { exchange: string; routingKey: string; json: string; sent: boolean };
type Assignment = { id: number; courseId: number; childId: number; publication: Publication };
type EventResult = {
  eventId: number;
  title: string;
  assignmentId: number;
  childId: number;
  courseIds: number[];
  startAt: string;
};
type Game = { id: number; title: string; category: string; active: boolean };
type Flow = 'events' | 'games';
type Evidence = {
  status: 'Ready' | 'Preparing' | 'Waiting' | 'Verified' | 'Unconfirmed';
  trigger?: string;
  messages?: Publication[];
  source?: string;
  result?: EventResult | Game;
  summary?: string;
  error?: string;
  check?: () => Promise<EventResult | Game | null>;
};

@Component({
  selector: 'app-async-demo',
  imports: [JsonPipe, Icon],
  templateUrl: './async-demo.html',
  styleUrl: './async-demo.css',
})
export class AsyncDemo {
  readonly api = inject(Api);
  readonly courses = input.required<{ id: number; title: string }[]>();
  readonly changed = output<void>();
  readonly childId = 900000000 + (crypto.getRandomValues(new Uint32Array(1))[0] % 100000000);
  readonly running = signal(false);
  readonly flows = [
    {
      key: 'events',
      code: 'A3',
      name: 'Course assignment',
      action: 'Assign course',
      receiver: 'event-server',
      trigger: 'Save a course assignment in MongoDB.',
      route: 'course.assigned',
      queue: 'event.course-assigned.queue',
      outcome: 'Create one event linked to the assignment, child and course.',
    },
    {
      key: 'games',
      code: 'A2',
      name: 'Game unlock',
      action: 'Unlock demo game',
      receiver: 'game-service',
      trigger: 'Raise a demo skill from 24% to 25%. Level 0 becomes level 1.',
      route: 'competence.level.changed',
      queue: 'game-activation-queue',
      outcome: 'Activate the new matching game. Existing games keep their current status.',
    },
  ] as const;
  // Captured from the isolated RabbitMQ integration run with synthetic records.
  // These examples never enter the live verification state.
  readonly examples = {
    events: {
      trigger: 'Assignment #1 · Course #11',
      messages: [{ assignmentId: 1, courseId: 11, childId: 542 }],
      outcome: 'Event #1 saved in PostgreSQL',
      result: { id: 1, course_assignment_id: 1, assigned_child_id: 542, course_id: 11 },
    },
    games: {
      trigger: 'Game #1 · Locked',
      messages: [
        {
          childId: 542,
          competenceId: 1,
          name: 'Demo-c7e862de-f149-4a92-9d4a-9c448089d7f3',
          oldLevel: 0,
          newLevel: 1,
        },
        { gameIds: [1] },
      ],
      outcome: 'Game #1 changed from locked to active',
      result: {
        id: 1,
        title: 'Demo game',
        category: 'Demo-c7e862de-f149-4a92-9d4a-9c448089d7f3',
        minLevel: 1,
        active: true,
      },
    },
  };

  readonly state = {
    events: signal<Evidence>({ status: 'Ready' }),
    games: signal<Evidence>({ status: 'Ready' }),
  };

  async runDemo(flow: Flow, courseId: number, recheck = false) {
    if (!this.api.session.staff() || this.running()) return;
    const state = this.state[flow];
    this.running.set(true);
    try {
      if (!recheck) {
        state.set({ status: 'Preparing' });
        if (flow === 'events') await this.assign(courseId);
        else await this.unlock();
      }
      const check = state().check;
      if (!check) throw new UserError('No result to check.');
      state.update((s) => ({
        ...s,
        status: 'Waiting',
        error: undefined,
        result: undefined,
        summary: undefined,
      }));
      for (let attempt = 0; attempt < 12; attempt++) {
        if (attempt) await new Promise((resolve) => setTimeout(resolve, 1000));
        const result = await check();
        if (result) {
          const summary =
            'eventId' in result
              ? 'Event #' + result.eventId + ' saved for assignment #' + result.assignmentId
              : 'Game #' + result.id + ' changed from locked to active';
          state.update((s) => ({ ...s, status: 'Verified', result, summary }));
          return;
        }
      }
      throw new UserError('No matching result yet. Check again without sending another message.');
    } catch (e) {
      state.update((s) => ({ ...s, status: 'Unconfirmed', error: problem(e) }));
    } finally {
      this.running.set(false);
      if (!recheck) this.changed.emit();
    }
  }

  private async assign(courseId: number) {
    if (!this.courses().some((c) => c.id === courseId))
      throw new UserError('Select an existing course.');
    const a = await this.api.request<Assignment>('POST', '/cours/course-assignments', {
      courseId,
      childId: this.childId,
      status: 'ASSIGNED',
      progress: 0,
    });
    const source = '/events/assignments/' + a.id;
    this.state.events.set({
      status: 'Waiting',
      trigger: 'Assignment #' + a.id + ' · Course #' + courseId,
      messages: [a.publication],
      source,
      check: async () => {
        const row = await this.api.request<EventResult | null>('GET', source);
        return row?.eventId &&
          row.assignmentId === a.id &&
          row.childId === this.childId &&
          row.courseIds.includes(courseId)
          ? row
          : null;
      },
    });
    if (!a.publication.sent)
      throw new UserError('Assignment saved, but RabbitMQ publishing failed.');
  }

  private async unlock() {
    const runId = crypto.randomUUID();
    const category = 'Demo-' + runId;
    const game = await this.api.request<Game>('POST', '/games/games', {
      title: 'Demo game ' + runId.slice(0, 8),
      category,
      minLevel: 1,
      active: false,
    });
    if (!game.id || game.active !== false || game.category !== category)
      throw new UserError('Could not verify the locked game.');
    const source = '/games/games/' + game.id;
    this.state.games.set({
      status: 'Preparing',
      trigger: 'Game #' + game.id + ' · Locked',
      source,
    });
    const response = await this.api.request<{ level: Publication; activation: Publication | null }>(
      'POST',
      '/cours/demo/game-unlock',
      { runId, childId: this.childId },
    );
    const activation = response.activation;
    this.state.games.update((s) => ({
      ...s,
      messages: activation ? [response.level, activation] : [response.level],
    }));
    if (!activation || !JSON.parse(activation.json).gameIds.includes(game.id))
      throw new UserError(
        'No activation message for this game. Check the game catalog connection.',
      );
    if (!activation.sent) throw new UserError('Game activation failed to publish.');
    this.state.games.update((s) => ({
      ...s,
      check: async () => {
        const row = await this.api.request<Game>('GET', source);
        return row.id === game.id && row.category === category && row.active === true ? row : null;
      },
    }));
  }

  payload(message: Publication) {
    return JSON.parse(message.json);
  }
}
