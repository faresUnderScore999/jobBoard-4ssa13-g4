import { Component, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DatePipe } from '@angular/common';
import { Page, Feedback } from '../../shared/page';
import { SignIn } from '../../shared/sign-in';
import { Icon } from '../../shared/icon';
import { id } from '../../core/api';

// Données renvoyées par consultation-service
interface Specialist {
  id: string;
  firstName: string;
  lastName: string;
  specialty: string;
  modes: string[];
}
interface Appointment {
  id: string;
  childId: string;
  parentId: string;
  startAt: string;
  endAt: string;
  mode: string;
  status: string;
  reason: string;
  specialist: Specialist | null;
}
interface Note {
  id: string;
  authorId: string;
  content: string;
  visibleToParent: boolean;
}
interface Draft {
  specialistId: string;
  childId: string;
  startAt: string;
  endAt: string;
  mode: string;
  reason: string;
}
interface Recommendation {
  recommendedSpecialty: string | null;
  priority: string;
  reasons: string[];
  availableSpecialists: { id: string; name: string; modes: string[] }[];
}
interface Dossier {
  totalAppointments: number;
  attendanceRate: number;
  nextAppointment: string | null;
  averageMastery: number;
  gameSessions: number;
  averageGameScore: number;
  globalStatus: string;
}
interface ActivityReport {
  sessionsCount: number;
  distinctGames: number;
  averageScore: number;
  trend: string;
  comment: string;
}

const base = '/consultations';

@Component({
  imports: [FormsModule, DatePipe, Feedback, Icon, SignIn],
  templateUrl: './consultations.html',
})
export class Consultations extends Page {
  tab = signal('Appointments');
  appointments = signal<Appointment[]>([]);
  specialists = signal<Specialist[]>([]);
  notes = signal<Note[]>([]);
  selected = signal<Appointment | null>(null);
  draft = signal<Draft | null>(null);

  // annulation (A2) et note de suivi (A3)
  cancelReason = '';
  noteContent = '';
  noteVisible = true;

  // suivi de l'enfant (S2, S3, S4)
  childId = '1';
  recommendation = signal<Recommendation | null>(null);
  dossier = signal<Dossier | null>(null);
  activity = signal<ActivityReport | null>(null);

  // le suivi de l'enfant est réservé au personnel (admin / specialist)
  tabs() {
    return this.session.staff()
      ? ['Appointments', 'Specialists', 'Child follow-up']
      : ['Appointments', 'Specialists'];
  }

  private requestedSpecialist = new URLSearchParams(location.search).get('specialistId');

  ngOnInit() {
    this.load();
  }

  change(tab: string) {
    this.tab.set(tab);
    this.selected.set(null);
    this.draft.set(null);
    this.error.set('');
    this.notice.set('');
    this.load();
  }

  load() {
    if (this.tab() === 'Child follow-up') return;
    this.run(async () => {
      this.specialists.set(
        await this.api.list<Specialist>(base + '/specialists', (s) => typeof s.id === 'string'),
      );
      if (this.requestedSpecialist) {
        const specialist = this.specialists().find(s => s.id === this.requestedSpecialist);
        this.requestedSpecialist = null;
        if (specialist) {
          this.newAppointment(specialist);
          return;
        }
        this.notice.set('This specialist is no longer listed. Choose another specialist.');
      }
      if (this.tab() === 'Appointments') {
        this.appointments.set(
          await this.api.list<Appointment>(base + '/appointments', (a) => typeof a.id === 'string'),
        );
        const current = this.selected();
        if (current) await this.openDetails(current.id);
      }
    });
  }

  name(s: Specialist | null) {
    return s ? s.firstName + ' ' + s.lastName : 'Unknown specialist';
  }

  // ---------- Prise de rendez-vous ----------
  newAppointment(specialist?: Specialist) {
    this.selected.set(null);
    this.draft.set({
      specialistId: specialist?.id || this.specialists()[0]?.id || '',
      childId: specialist ? '' : '1',
      startAt: '',
      endAt: '',
      mode: specialist?.modes?.[0] || 'PRESENTIEL',
      reason: '',
    });
  }

  book(d: Draft) {
    this.run(async () => {
      await this.api.request('POST', base + '/appointments', {
        ...d,
        parentId: this.session.subject(),
        startAt: d.startAt + ':00',
        endAt: d.endAt + ':00',
      });
      this.draft.set(null);
      this.notice.set('Appointment requested. Status: EN_ATTENTE.');
      this.appointments.set(
        await this.api.list<Appointment>(base + '/appointments', (a) => typeof a.id === 'string'),
      );
    }, true);
  }

  // ---------- Détail d'un rendez-vous ----------
  open(a: Appointment) {
    this.draft.set(null);
    this.cancelReason = '';
    this.noteContent = '';
    this.noteVisible = true;
    this.run(() => this.openDetails(a.id));
  }

  private async openDetails(appointmentId: string) {
    const a = await this.api.request<Appointment>('GET', base + '/appointments/' + id(appointmentId));
    this.selected.set(a);
    this.notes.set(
      await this.api.list<Note>(
        base + '/appointments/' + id(appointmentId) + '/notes',
        (n) => typeof n.content === 'string',
      ),
    );
  }

  // A1 (CONFIRME), A2 (ANNULE + motif), TERMINE
  setStatus(a: Appointment, status: string) {
    this.run(async () => {
      const body =
        status === 'ANNULE' ? { status, cancelReason: this.cancelReason.trim() } : { status };
      await this.api.request('PATCH', base + '/appointments/' + id(a.id) + '/status', body);
      this.notice.set('Status changed to ' + status + '.');
      this.cancelReason = '';
      await this.openDetails(a.id);
      this.appointments.set(
        await this.api.list<Appointment>(base + '/appointments', (x) => typeof x.id === 'string'),
      );
    }, true);
  }

  // A3 : note de suivi (message envoyé si visible par le parent)
  addNote(a: Appointment) {
    this.run(async () => {
      await this.api.request('POST', base + '/appointments/' + id(a.id) + '/notes', {
        authorId: this.session.name(),
        content: this.noteContent.trim(),
        visibleToParent: this.noteVisible,
      });
      this.noteContent = '';
      this.notice.set(this.noteVisible ? 'Note added and shared with the parent.' : 'Private note added.');
      await this.openDetails(a.id);
    }, true);
  }

  // ---------- Suivi de l'enfant : S2, S3, S4 ----------
  followUp() {
    const child = this.childId.trim();
    this.run(async () => {
      const path = base + '/children/' + id(child);
      const [rec, dos, act] = await Promise.allSettled([
        this.api.request<Recommendation>('GET', path + '/recommendation'),
        this.api.request<Dossier>('GET', path + '/dossier'),
        this.api.request<ActivityReport>('GET', path + '/activity-report'),
      ]);
      this.recommendation.set(rec.status === 'fulfilled' ? rec.value : null);
      this.dossier.set(dos.status === 'fulfilled' ? dos.value : null);
      this.activity.set(act.status === 'fulfilled' ? act.value : null);
      if ([rec, dos, act].some((r) => r.status === 'rejected'))
        this.error.set('Some follow-up data is unavailable. Try again shortly.');
    });
  }
}
