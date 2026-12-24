import { Component, computed, input, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { Feedback, Page } from '../../shared/page';
import { SignIn } from '../../shared/sign-in';
import { Icon } from '../../shared/icon';
import { id } from '../../core/api';
type Entry = {
  entry_type: string;
  start_at?: string;
  played_at?: string;
  status?: string;
  title?: string;
  specialist?: string;
  game_id?: string;
  score?: number;
  location?: string;
  mode?: string;
};
function timestamp(row: Entry) {
  return new Date(row.start_at || row.played_at || '');
}
@Component({
  selector: 'ac-agenda',
  imports: [DatePipe, Icon, Feedback, SignIn],
  styleUrl: './agenda.css',
  templateUrl: './agenda.html',
})
export class Agenda extends Page {
  compact = input(false);
  today = new Date();
  selected = signal(this.today);
  month = computed(() => {
    const d = this.selected();
    return new Date(d.getFullYear(), d.getMonth(), 1);
  });
  days = computed(() => {
    const first = this.month();
    const start = (first.getDay() + 6) % 7;
    const length = new Date(first.getFullYear(), first.getMonth() + 1, 0).getDate();
    return Array.from(
      { length: Math.ceil((start + length) / 7) * 7 },
      (_, i) => new Date(first.getFullYear(), first.getMonth(), i - start + 1),
    );
  });
  tab = signal('All');
  rows = signal<Entry[]>([]);
  visible = computed(() =>
    this.rows().filter((row) => timestamp(row).toDateString() === this.selected().toDateString()),
  );
  marked = computed(() => new Set(this.rows().map((row) => timestamp(row).toDateString())));
  ngOnInit() {
    this.load();
  }
  move(step: number) {
    const first = this.month();
    this.selected.set(new Date(first.getFullYear(), first.getMonth() + step, 1));
  }
  load() {
    const user = this.session.subject();
    if (!user) return;
    this.run(async () => {
      const prefix = this.tab() === 'All' ? '' : this.tab().toLowerCase() + '/';
      const data = await this.api.list<Entry>('/schedule/' + prefix + id(user), (row) =>
        Number.isFinite(timestamp(row).getTime()),
      );
      this.rows.set(data);
    });
  }
  change(tab: string) {
    this.tab.set(tab);
    this.rows.set([]);
    this.load();
  }
}
