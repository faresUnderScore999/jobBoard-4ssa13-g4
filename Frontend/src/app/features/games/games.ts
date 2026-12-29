import { Component, signal, computed } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DatePipe } from '@angular/common';
import { Page, Feedback } from '../../shared/page';
import { SignIn } from '../../shared/sign-in';
import { Icon } from '../../shared/icon';
interface Game {
  id: number;
  title: string;
  category: string;
  minLevel: number;
  active: boolean;
}
interface LearningItem {
  id: number | string;
  title: string;
  category?: string;
  description?: string;
  level: string | null;
  ageMin: number;
  ageMax: number;
  suggestedCourses?: string[];
  suggestedExercises?: string[];
}
interface Play {
  id: number;
  gameId: number;
  playedAt: string;
  score: number;
}
interface EventLink {
  id: number;
  title: string;
  startAt: string;
}
interface Level {
  id: number;
  difficulty: number;
}
interface Reward {
  id: number;
  label: string;
  threshold: number;
}
const catalog = '/games/games';
const history = '/games/sessions/me';
@Component({
  imports: [FormsModule, DatePipe, Feedback, Icon, SignIn],
  templateUrl: './games.html',
})
export class Games extends Page {
  tab = signal('Library');
  games = signal<Game[]>([]);
  learning = signal<LearningItem[]>([]);
  suggestedTitle = signal('');
  visibleLearning = computed(() => {
    const title = this.suggestedTitle();
    return title ? this.learning().filter((item) => item.title === title) : this.learning();
  });
  plays = signal<Play[]>([]);
  rewards = signal<Reward[]>([]);
  links = signal<EventLink[]>([]);
  levels = signal<Level[]>([]);
  selected = signal<Game | null>(null);
  search = signal('');
  filter = signal('Active');
  score: number | null = null;
  editor = signal<Partial<Game> | null>(null);
  filtered = computed(() =>
    this.games().filter(
      (g) =>
        (this.filter() === 'All' || g.active === (this.filter() === 'Active')) &&
        (g.title + ' ' + g.category).toLowerCase().includes(this.search().trim().toLowerCase()),
    ),
  );
  ngOnInit() {
    this.load();
  }
  title(gameId: number) {
    return this.games().find((g) => g.id === gameId)?.title || 'Game #' + gameId;
  }
  change(tab: string, suggestedTitle = '') {
    this.suggestedTitle.set(suggestedTitle);
    this.tab.set(tab);
    this.selected.set(null);
    this.editor.set(null);
    this.notice.set('');
    this.error.set('');
    this.load();
  }
  private async refresh() {
    if (this.tab() === 'Courses' || this.tab() === 'Exercises') {
      const exercises = this.tab() === 'Exercises';
      this.learning.set([]);
      if (!this.session.subject()) return;
      const suggestions = exercises ? 'suggestedCourses' : 'suggestedExercises';
      this.learning.set(
        await this.api.list<LearningItem>(
          exercises ? '/games/exercises' : '/games/courses',
          (item) =>
            (exercises ? typeof item.id === 'string' : Number.isInteger(item.id)) &&
            typeof item.title === 'string' &&
            Number.isInteger(item.ageMin) &&
            Number.isInteger(item.ageMax) &&
            Array.isArray(item[suggestions]) &&
            item[suggestions].every((title) => typeof title === 'string'),
        ),
      );
    } else if (this.tab() === 'My sessions') {
      if (this.session.subject())
        this.plays.set(
          await this.api.list<Play>(
            history,
            (p) => Number.isInteger(p.id) && Number.isFinite(Date.parse(p.playedAt)),
          ),
        );
    } else if (this.tab() === 'Rewards') {
      this.rewards.set(
        await this.api.list<Reward>('/games/rewards', (r) => typeof r.label === 'string'),
      );
    } else {
      this.games.set(
        await this.api.list<Game>(
          catalog,
          (g) =>
            Number.isInteger(g.id) && typeof g.title === 'string' && typeof g.active === 'boolean',
        ),
      );
    }
  }
  load() {
    this.run(async () => {
      await this.refresh();
      const game = this.selected();
      if (game) await this.details(game);
    });
  }
  private async details(game: Game) {
    const results = await Promise.allSettled([
      this.api.list<EventLink>(
        catalog + '/' + game.id + '/events',
        (e) => typeof e.title === 'string' && Number.isFinite(Date.parse(e.startAt)),
      ),
      this.api.list<Level>(catalog + '/' + game.id + '/levels', (l) =>
        Number.isInteger(l.difficulty),
      ),
    ]);
    const [links, levels] = results;
    this.links.set(links.status === 'fulfilled' ? links.value : []);
    this.levels.set(levels.status === 'fulfilled' ? levels.value : []);
    if (links.status === 'rejected' || levels.status === 'rejected')
      this.error.set('Some game details are unavailable. Refresh to try again.');
  }
  open(game: Game) {
    this.selected.set(game);
    this.links.set([]);
    this.levels.set([]);
    this.score = null;
    this.run(() => this.details(game));
  }
  record(game: Game) {
    const score = this.score;
    if (score === null || !Number.isInteger(score) || score < 0 || score > 2147483647) return;
    this.run(async () => {
      await this.api.request('POST', history, { gameId: game.id, score });
      this.score = null;
      this.notice.set('Session saved. View it in My sessions.');
    }, true);
  }
  remove(play: Play) {
    if (confirm('Permanently delete this session?'))
      this.run(async () => {
        await this.api.request('DELETE', history + '/' + play.id);
        await this.refresh();
      }, true);
  }
  edit(game?: Game) {
    this.editor.set(game ? { ...game } : { active: true, minLevel: 1 });
  }
  save(game: Partial<Game>) {
    if (!this.session.staff() || !game.title?.trim() || !game.category?.trim()) return;
    if (
      game.id &&
      !game.active &&
      this.games().find((g) => g.id === game.id)?.active &&
      !confirm('Deactivate this game and unlink it from events?')
    )
      return;
    const { title, category, minLevel, active } = game;
    this.run(async () => {
      await this.api.request(game.id ? 'PUT' : 'POST', catalog + (game.id ? '/' + game.id : ''), {
        title,
        category,
        minLevel,
        active,
      });
      this.editor.set(null);
      this.filter.set('All');
      this.search.set('');
      await this.refresh();
      this.notice.set('Game saved.');
    }, true);
  }
  deleteGame(game: Game) {
    if (
      this.session.staff() &&
      confirm(
        'Delete this game, its levels and sessions permanently? Linked games cannot be deleted.',
      )
    )
      this.run(async () => {
        await this.api.request('DELETE', catalog + '/' + game.id);
        await this.refresh();
      }, true);
  }
}
