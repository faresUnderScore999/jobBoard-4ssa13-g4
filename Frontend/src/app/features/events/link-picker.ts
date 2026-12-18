import { Component, computed, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { Feedback, Page } from '../../shared/page';
import { UserError } from '../../core/api';

interface CatalogItem {
  id: number;
  title: string;
  category?: string;
  level?: string;
  minLevel?: number;
  active?: boolean;
}

function normalize(text: string) {
  return text.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase().trim();
}

@Component({
  selector: 'ac-link-picker',
  imports: [FormsModule, Feedback],
  templateUrl: './link-picker.html',
  styleUrl: './link-picker.css',
})
export class LinkPicker extends Page {
  kind = input.required<'games' | 'courses'>();
  eventId = input.required<number>();
  initialGames = input<number[] | null>(null);
  games = computed(() => this.kind() === 'games');
  items = signal<CatalogItem[]>([]);
  search = signal('');
  category = signal('');
  selected = signal<number[]>([]);
  saved = signal<number[]>([]);
  loaded = signal(false);
  categories = computed(() =>
    [
      ...new Set(
        this.items()
          .map((item) => item.category)
          .filter((c): c is string => !!c),
      ),
    ].sort(),
  );
  matches = computed(() => {
    const query = normalize(this.search());
    return this.items().filter(
      (item) =>
        (!this.category() || this.category() === item.category) &&
        normalize(
          [item.title, item.category, item.level, item.minLevel, item.id].join(' '),
        ).includes(query),
    );
  });
  changed = computed(
    () =>
      this.selected().length !== this.saved().length ||
      this.selected().some((i) => !this.saved().includes(i)),
  );
  ngOnInit() {
    const games = this.initialGames();
    if (this.games() && Array.isArray(games)) {
      const ids = [...new Set(games)];
      this.saved.set(ids);
      this.selected.set(ids);
    }
    this.load();
  }
  load() {
    this.run(async () => {
      const path = this.games() ? '/games/games' : '/cours/courses';
      const data = await this.api.list<CatalogItem>(
        path,
        (item) => Number.isSafeInteger(item.id) && item.id > 0 && typeof item.title === 'string',
      );
      this.items.set(data.sort((a, b) => a.title.localeCompare(b.title)));
      if (!this.categories().includes(this.category())) this.category.set('');
      this.loaded.set(true);
    });
  }
  title(id: number) {
    return this.items().find((item) => item.id === id)?.title || 'Unavailable';
  }
  toggle(id: number) {
    this.notice.set('');
    this.selected.update((ids) =>
      ids.includes(id) ? ids.filter((value) => value !== id) : [...ids, id],
    );
  }
  saveGames() {
    if (!this.changed()) return;
    const ids = this.selected();
    if (
      this.saved().some((i) => !ids.includes(i)) &&
      !confirm('Remove unchecked games from this event and save the selection?')
    )
      return;
    this.run(async () => {
      await this.api.request('POST', '/events/events/' + this.eventId() + '/games', ids);
      this.saved.set(ids);
      this.notice.set('Game links saved.');
    }, true);
  }
  linkCourse(course: CatalogItem) {
    this.run(async () => {
      try {
        const result = await this.api.request<{ linkedCourseIds: number[] }>(
          'POST',
          '/events/events/' + this.eventId() + '/courses',
          { courseId: course.id },
        );
        if (!Array.isArray(result?.linkedCourseIds) || !result.linkedCourseIds.includes(course.id))
          throw new UserError('Could not confirm the course link.');
        this.selected.set(result.linkedCourseIds);
        this.notice.set(course.title + ' linked.');
      } catch (error) {
        if (!(error instanceof HttpErrorResponse) || error.status !== 409) throw error;
        this.selected.update((ids) => [...new Set([...ids, course.id])]);
        this.notice.set(course.title + ' is already linked.');
      }
    }, true);
  }
}
