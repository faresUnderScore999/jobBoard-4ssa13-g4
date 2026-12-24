import { Component, computed, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DatePipe } from '@angular/common';
import { Page, Feedback } from '../../shared/page';
import { SignIn } from '../../shared/sign-in';
import { Icon } from '../../shared/icon';
import { id } from '../../core/api';

// Données renvoyées par communication-service
interface Pictogram {
  id: string;
  label: string;
  category: string;
  imageUrl: string | null;
  level: number;
  usageCount: number;
}
interface Board {
  id: string;
  childId: string;
  title: string;
  level: number;
  maxItems: number;
  pictograms: Pictogram[];
}
interface ChildRequest {
  id: string;
  sentence: string;
  priority: string;
  status: string;
  sentAt: string;
}
interface Notification {
  id: string;
  type: string;
  message: string;
  read: boolean;
  createdAt: string;
}
interface Adaptation {
  averageMastery: number;
  previousLevel: number;
  newLevel: number;
  removedPictogramIds: string[];
}
interface Report {
  communication: {
    totalRequests: number;
    urgentRequests: number;
    pendingRequests: number;
    averageAcknowledgeMinutes: number | null;
    mostUsedPictograms: { pictogramId: string; label: string; uses: number }[];
  };
  consultations: { totalAppointments: number; nextAppointment: { startAt: string } | null } | null;
  games: { sessionsLast30Days: number; averageScore: number | null; trend: string } | null;
  alerts: string[];
  unavailableSources: string[];
}
interface DailySchedule {
  items: {
    start: string;
    type: string;
    title: string;
    place: string | null;
    pictogram: { label: string; imageUrl: string | null } | null;
  }[];
}
interface BoardDraft {
  id: string;
  title: string;
  level: number;
  items: string[];
}
interface PictogramDraft {
  id: string;
  label: string;
  category: string;
  imageUrl: string;
  level: number;
}

const base = '/communications';

@Component({
  imports: [FormsModule, DatePipe, Feedback, Icon, SignIn],
  templateUrl: './communication.html',
  styleUrl: './communication.css',
})
export class Communication extends Page {
  readonly categories = ['BESOIN', 'EMOTION', 'ACTION', 'ACTIVITE', 'LIEU', 'PERSONNE', 'URGENCE'];
  tab = signal('Board');
  childId = '1';

  // tableau de l'enfant et phrase en cours
  boards = signal<Board[]>([]);
  board = signal<Board | null>(null);
  sentence = signal<Pictogram[]>([]);
  sentenceText = computed(() =>
    this.sentence()
      .map((p) => p.label)
      .join(' '),
  );
  boardDraft = signal<BoardDraft | null>(null);

  requests = signal<ChildRequest[]>([]);
  notifications = signal<Notification[]>([]);
  pictograms = signal<Pictogram[]>([]);
  pictogramDraft = signal<PictogramDraft | null>(null);
  report = signal<Report | null>(null);
  schedule = signal<DailySchedule | null>(null);

  // mêmes règles que SecurityConfig : le serveur reste celui qui décide
  tabs() {
    const tabs = ['Board', 'Requests'];
    if (!this.session.child()) tabs.push('Notifications');
    if (this.session.professional()) tabs.push('Pictograms');
    if (this.session.staff()) tabs.push('Child report');
    return tabs;
  }

  ngOnInit() {
    this.load();
  }

  change(tab: string) {
    this.tab.set(tab);
    this.boardDraft.set(null);
    this.pictogramDraft.set(null);
    this.load();
  }

  // un autre enfant : on efface les données affichées du précédent
  openChild() {
    this.boards.set([]);
    this.board.set(null);
    this.boardDraft.set(null);
    this.sentence.set([]);
    this.requests.set([]);
    this.notifications.set([]);
    this.report.set(null);
    this.schedule.set(null);
    this.load();
  }

  load() {
    if (!this.session.subject()) return;
    this.run(() => this.fetch());
  }

  private async fetch() {
    const child = id(this.childId.trim());
    switch (this.tab()) {
      case 'Board':
        return this.fetchBoards();
      case 'Requests':
        this.requests.set(
          await this.api.list<ChildRequest>(
            base + '/requests/child/' + child,
            (r) => typeof r.id === 'string',
          ),
        );
        return;
      case 'Notifications':
        this.notifications.set(
          await this.api.list<Notification>(
            base + '/notifications/child/' + child,
            (n) => typeof n.message === 'string',
          ),
        );
        return;
      case 'Pictograms':
        return this.fetchPictograms();
      default:
        return this.fetchReport(child);
    }
  }

  private async fetchBoards() {
    const boards = await this.api.list<Board>(
      base + '/boards/child/' + id(this.childId.trim()),
      (b) => typeof b.id === 'string' && Array.isArray(b.pictograms),
    );
    this.boards.set(boards);
    this.board.set(boards.find((b) => b.id === this.board()?.id) || boards[0] || null);
    // un pictogramme retiré du tableau ne peut plus être envoyé
    const available = new Set(this.board()?.pictograms.map((p) => p.id));
    this.sentence.update((s) => s.filter((p) => available.has(p.id)));
  }

  private async fetchPictograms() {
    this.pictograms.set(
      await this.api.list<Pictogram>(base + '/pictograms', (p) => typeof p.id === 'string'),
    );
  }

  private async fetchReport(child: string) {
    const path = base + '/children/' + child;
    const [report, schedule] = await Promise.allSettled([
      this.api.request<Report>('GET', path + '/report'),
      this.api.request<DailySchedule>('GET', path + '/schedule'),
    ]);
    this.report.set(report.status === 'fulfilled' ? report.value : null);
    this.schedule.set(schedule.status === 'fulfilled' ? schedule.value : null);
    if (report.status === 'rejected') throw report.reason;
    if (schedule.status === 'rejected')
      this.error.set("Today's schedule is unavailable. Try again shortly.");
  }

  // ---------- L'enfant compose et envoie sa demande ----------
  pick(b: Board) {
    this.board.set(b);
    this.sentence.set([]);
  }

  add(p: Pictogram) {
    this.notice.set('');
    this.sentence.update((s) => [...s, p]);
  }

  removeLast() {
    this.sentence.update((s) => s.slice(0, -1));
  }

  send(b: Board) {
    this.run(async () => {
      const sent = await this.api.request<ChildRequest>(
        'POST',
        base + '/boards/' + id(b.id) + '/requests',
        { childId: b.childId, pictogramIds: this.sentence().map((p) => p.id) },
      );
      this.sentence.set([]);
      this.notice.set(
        sent.priority === 'URGENT'
          ? 'Urgent request sent: “' + sent.sentence + '”. The adults are being alerted.'
          : 'Request sent: “' + sent.sentence + '”.',
      );
    }, true);
  }

  // ---------- Gestion des tableaux ----------
  editBoard(b: Board | null) {
    this.run(async () => {
      await this.fetchPictograms();
      this.boardDraft.set({
        id: b?.id || '',
        title: b?.title || '',
        level: b?.level || 1,
        items: b?.pictograms.map((p) => p.id) || [],
      });
    });
  }

  max(level: number) {
    return level === 1 ? 8 : level === 2 ? 16 : 32;
  }

  // un pictogramme plus complexe que le niveau du tableau est refusé par le service
  choices(d: BoardDraft) {
    return this.pictograms().filter((p) => p.level <= d.level);
  }

  toggle(d: BoardDraft, pictogramId: string) {
    const items = d.items.includes(pictogramId)
      ? d.items.filter((x) => x !== pictogramId)
      : [...d.items, pictogramId];
    this.boardDraft.set({ ...d, items });
  }

  setLevel(d: BoardDraft, level: number) {
    const allowed = new Set(
      this.pictograms()
        .filter((p) => p.level <= level)
        .map((p) => p.id),
    );
    this.boardDraft.set({ ...d, level, items: d.items.filter((x) => allowed.has(x)) });
  }

  saveBoard(d: BoardDraft) {
    this.run(async () => {
      const saved = d.id
        ? await this.api.request<Board>('PUT', base + '/boards/' + id(d.id) + '/items', {
            pictogramIds: d.items,
          })
        : await this.api.request<Board>('POST', base + '/boards', {
            childId: this.childId.trim(),
            title: d.title.trim(),
            level: d.level,
            pictogramIds: d.items,
          });
      this.boardDraft.set(null);
      this.board.set(saved);
      await this.fetchBoards();
      this.notice.set('Board saved.');
    }, true);
  }

  deleteBoard(b: Board) {
    if (!confirm('Delete the board “' + b.title + '”?')) return;
    this.run(async () => {
      await this.api.request('DELETE', base + '/boards/' + id(b.id));
      this.board.set(null);
      this.sentence.set([]);
      await this.fetchBoards();
      this.notice.set('Board deleted.');
    }, true);
  }

  // cours-service : le niveau du tableau suit la maîtrise de l'enfant
  adapt(b: Board) {
    this.run(async () => {
      const a = await this.api.request<Adaptation>(
        'POST',
        base + '/boards/' + id(b.id) + '/adapt-to-mastery',
      );
      await this.fetchBoards();
      this.notice.set(
        `Average mastery ${a.averageMastery}%: level ${a.previousLevel} → ${a.newLevel}, ` +
          `${a.removedPictogramIds.length} pictogram(s) removed.`,
      );
    }, true);
  }

  // ---------- Suivi des demandes et notifications ----------
  advance(r: ChildRequest) {
    const status = r.status === 'SENT' ? 'ACKNOWLEDGED' : 'RESOLVED';
    this.run(async () => {
      await this.api.request('PATCH', base + '/requests/' + id(r.id) + '/status', { status });
      await this.fetch();
      this.notice.set('Request marked as ' + status.toLowerCase() + '.');
    }, true);
  }

  markRead(n: Notification) {
    this.run(async () => {
      await this.api.request('PATCH', base + '/notifications/' + id(n.id) + '/read');
      await this.fetch();
    }, true);
  }

  // ---------- Bibliothèque de pictogrammes ----------
  editPictogram(p: Pictogram | null) {
    this.pictogramDraft.set({
      id: p?.id || '',
      label: p?.label || '',
      category: p?.category || 'BESOIN',
      imageUrl: p?.imageUrl || '',
      level: p?.level || 1,
    });
  }

  savePictogram(d: PictogramDraft) {
    this.run(async () => {
      await this.api.request(
        d.id ? 'PUT' : 'POST',
        base + '/pictograms' + (d.id ? '/' + id(d.id) : ''),
        {
          label: d.label.trim(),
          category: d.category,
          imageUrl: d.imageUrl.trim() || null,
          level: d.level,
        },
      );
      this.pictogramDraft.set(null);
      await this.fetchPictograms();
      this.notice.set('Pictogram saved.');
    }, true);
  }

  deletePictogram(p: Pictogram) {
    if (!confirm('Delete the pictogram “' + p.label + '”?')) return;
    this.run(async () => {
      await this.api.request('DELETE', base + '/pictograms/' + id(p.id));
      await this.fetchPictograms();
      this.notice.set('Pictogram deleted.');
    }, true);
  }
}
