import { Component, signal, computed } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DatePipe } from '@angular/common';
import { Page, Feedback } from '../../shared/page';
import { Icon } from '../../shared/icon';
import { SignIn } from '../../shared/sign-in';
import { FollowUp } from './follow-up';
import { LinkPicker } from './link-picker';
import { id, problem, UserError } from '../../core/api';

interface ActivityPack {
  eventId: number;
  course: { id: number; title: string };
  game: { id: number; title: string; active: boolean };
}
interface Activity {
  hasActivityPack?: boolean;
  id: number;
  title: string;
  startAt: string;
  location: string;
  capacity: number;
  eventTypeId: number;
  linkedGameIds: number[];
}
interface Registration {
  id: number;
  eventId: number;
  userId: string;
  status: string;
}
interface EventType {
  id: number;
  name: string;
}
const events = '/events/events';
const registrations = '/events/registrations';
const mine = registrations + '/me';
@Component({
  imports: [FormsModule, Feedback, Icon, SignIn, DatePipe, LinkPicker, FollowUp],
  templateUrl: './events.html',
})
export class Events extends Page {
  pack = signal<ActivityPack | null>(null);
  packError = signal('');
  openedId = signal<number | null>(null);

  async togglePack(eventId: number) {
    this.pack.set(null);
    this.packError.set('');
    if (this.openedId() === eventId) {
      this.openedId.set(null);
      return;
    }
    this.openedId.set(eventId);
    try {
      const data = await this.api.request<ActivityPack>('GET', events + '/' + eventId + '/activity-pack');
      if (data?.eventId !== eventId || !data.course?.title || !data.game?.title ||
          typeof data.game.active !== 'boolean') {
        throw new UserError('Activity details are incomplete. Refresh the events and try again.');
      }
      if (this.openedId() === eventId) this.pack.set(data);
    } catch (error) {
      if (this.openedId() === eventId) this.packError.set(problem(error));
    }
  }

  tab = signal('Browse');
  activities = signal<Activity[]>([]);
  bookings = signal<Registration[]>([]);
  followUpBookings = computed(() => this.bookings().filter(r => this.canFollowUp(r)));
  canFollowUp(r: Registration) {
    return !['CANCELLED', 'CANCELED', 'DELETED'].includes(r.status.trim().toUpperCase());
  }
  roster = signal<Registration[]>([]);
  types = signal<EventType[]>([]);
  selected = signal<Activity | null>(null);
  draft = signal<Partial<Activity> | null>(null);
  search = signal('');
  typeName = '';
  filtered = computed(() =>
    this.activities().filter((a) =>
      (this.tab() !== 'Activity Packs' || a.hasActivityPack) &&
      a.title.toLowerCase().includes(this.search().trim().toLowerCase()),
    ),
  );
  ngOnInit() {
    this.load();
  }
  isPast(a: Activity) {
    return Date.parse(a.startAt) <= Date.now();
  }
  eventFor(r: Registration) {
    return this.activities().find((a) => a.id === r.eventId);
  }
  booked(a: Activity) {
    return this.bookings().some((r) => r.eventId === a.id && r.status !== 'CANCELLED');
  }
  change(tab: string) {
    this.tab.set(tab);
    this.selected.set(null);
    this.draft.set(null);
    this.activities.set([]);
    this.search.set('');
    this.load();
  }
  getRegistrations(path: string) {
    return this.api.list<Registration>(
      path,
      (r) => Number.isInteger(r.id) && Number.isInteger(r.eventId) && typeof r.status === 'string',
    );
  }
  private async refresh() {
    this.openedId.set(null);
    const a = this.selected();
    if (a) {
      this.roster.set(await this.getRegistrations(events + '/' + a.id + '/registrations'));
      return;
    }
    const path =
      this.tab() === 'Recommended'
        ? '/events/recommendations/' + id(this.session.subject())
        : events;
    const data = await this.api.list<Activity>(
      path,
      (e) =>
        Number.isInteger(e.id) &&
        typeof e.title === 'string' &&
        Number.isFinite(Date.parse(e.startAt)),
    );
    this.activities.set(data.sort((a, b) => Date.parse(a.startAt) - Date.parse(b.startAt)));
    this.bookings.set(await this.getRegistrations(mine));
  }
  load() {
    if (this.session.subject()) this.run(() => (this.draft() ? this.getTypes() : this.refresh()));
  }
  register(activity: Activity) {
    this.run(async () => {
      await this.api.request('POST', mine, { eventId: activity.id });
      await this.refresh();
      this.notice.set('Registered. Your schedule may take a few seconds to update.');
    }, true);
  }
  cancel(r: Registration) {
    if (confirm('Cancel this registration?'))
      this.run(async () => {
        await this.api.request('DELETE', mine + '/' + r.id);
        await this.refresh();
        this.notice.set('Registration cancelled.');
      }, true);
  }
  private async getTypes() {
    this.types.set(
      await this.api.list<EventType>(
        '/events/event-types',
        (t) => Number.isInteger(t.id) && typeof t.name === 'string',
      ),
    );
  }
  edit(a?: Activity) {
    this.draft.set(a ? { ...a, startAt: a.startAt.slice(0, 16) } : { capacity: 10 });
    this.load();
  }
  addType() {
    const name = this.typeName.trim();
    if (name)
      this.run(async () => {
        await this.api.request('POST', '/events/event-types', { name });
        this.typeName = '';
        await this.getTypes();
      }, true);
  }
  save(a: Partial<Activity>) {
    if (
      !a.title?.trim() ||
      !a.location?.trim() ||
      !a.startAt ||
      !a.eventTypeId ||
      !a.capacity ||
      !Number.isInteger(a.capacity)
    )
      return;
    const { title, location, capacity, startAt, eventTypeId } = a;
    this.run(async () => {
      await this.api.request(a.id ? 'PUT' : 'POST', events + (a.id ? '/' + a.id : ''), {
        title,
        location,
        capacity,
        startAt,
        eventTypeId,
      });
      this.draft.set(null);
      await this.refresh();
      this.notice.set('Event saved.');
    }, true);
  }
  remove(a: Activity) {
    if (confirm('Permanently delete this event and its registrations?'))
      this.run(async () => {
        await this.api.request('DELETE', events + '/' + a.id);
        await this.refresh();
      }, true);
  }
  manage(a: Activity) {
    this.roster.set([]);
    this.selected.set(a);
    this.load();
  }
  update(r: Registration, status: string) {
    this.run(async () => {
      await this.api.request('PUT', registrations + '/' + r.id, {
        eventId: r.eventId,
        userId: r.userId,
        status,
      });
      await this.refresh();
    }, true);
  }
}
