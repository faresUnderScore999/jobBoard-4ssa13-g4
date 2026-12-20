import { Component, signal } from '@angular/core';
import { Page, Feedback } from '../../shared/page';
import { Icon } from '../../shared/icon';

interface GameSummary {
  totalGameSessions: number;
  averageGameScore: number | null;
}

@Component({
  selector: 'ac-resource-game-summary',
  imports: [Feedback, Icon],
  template: `

    <section class="panel">

      <div class="row">

        <h2>My game summary</h2>

        <button
          class="plain"
          [disabled]="busy()"
          (click)="load()"
        >
          <ac-icon name="refresh" />
          Refresh
        </button>

      </div>

      <p>Track your educational game performance.</p>

      <app-feedback [page]="this" />

      @if (summary(); as result) {

        <div class="grid">

          <article>

            <span class="badge">
              <ac-icon name="games" />
            </span>

            <p>Total game sessions</p>

            <h2>{{ result.totalGameSessions }}</h2>

          </article>

          <article>

            <p>Average game score</p>

            <h2>
              {{ result.averageGameScore ?? 'Unavailable' }}
            </h2>

          </article>

        </div>

      }

    </section>

  `,
})
export class ResourceGameSummary extends Page {

  summary = signal<GameSummary | null>(null);

  ngOnInit() {
    this.load();
  }

  load() {

    this.run(async () => {

      this.summary.set(
        await this.api.request<GameSummary>(
          'GET',
          '/api/resources/game-summary/me'
        )
      );

    });
  }
}
