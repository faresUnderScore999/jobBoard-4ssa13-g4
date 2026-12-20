import { Component, signal } from '@angular/core';

type Course = {
  id: number;
  title: string;
  category: string;
  level: string;
  ageMin: number;
  ageMax: number;
};
type Competence = { id: number; childId: number; name: string; mastery: number };
type Assignment = {
  id: number;
  courseId: number;
  childId: number;
  status: string;
  progress: number;
};

const API = '/backend/cours';

@Component({
  selector: 'app-cours',
  template: `
    <div class="content">
      <p class="kicker">Learning</p>
      <h1>Courses</h1>
      <p>Courses, skills and assignments, served by the cours-service through the gateway.</p>

      @if (error()) {
        <div class="alert">{{ error() }}</div>
      }
      @if (message()) {
        <div class="success">{{ message() }}</div>
      }

      <div class="tabs">
        <button [class.active]="tab() === 'courses'" (click)="tab.set('courses')">Courses</button>
        <button [class.active]="tab() === 'competences'" (click)="tab.set('competences')">
          Skills
        </button>
        <button [class.active]="tab() === 'assignments'" (click)="tab.set('assignments')">
          Assignments
        </button>
        <button [class.active]="tab() === 'balance'" (click)="tab.set('balance')">
          Load balancing
        </button>
      </div>

      @if (tab() === 'courses') {
        <div class="panel">
          <h3>New course</h3>
          <div class="tools">
            <label>Title <input #t placeholder="Basic communication" /></label>
            <label>Category <input #c value="communication" /></label>
            <label>
              Level
              <select #l>
                <option>FACILE</option>
                <option>MOYEN</option>
                <option>DIFFICILE</option>
              </select>
            </label>
            <label>Age min <input #a1 type="number" value="4" /></label>
            <label>Age max <input #a2 type="number" value="8" /></label>
            <button (click)="addCourse(t.value, c.value, l.value, a1.value, a2.value)">Add</button>
          </div>
        </div>
        <h2>All courses</h2>
        @if (courses().length === 0) {
          <div class="panel empty"><p>No course yet.</p></div>
        }
        <div class="grid">
          @for (x of courses(); track x.id) {
            <article>
              <h3>{{ x.title }}</h3>
              <p>
                <span class="chip">{{ x.category }}</span>
                <span class="chip">{{ x.level }}</span>
                <span class="chip">{{ x.ageMin }}–{{ x.ageMax }} years</span>
              </p>
              <div class="tools">
                <button class="danger" (click)="remove('/courses/' + x.id)">Delete</button>
              </div>
            </article>
          }
        </div>
      }

      @if (tab() === 'competences') {
        <div class="panel">
          <h3>New skill</h3>
          <div class="tools">
            <label>Child id <input #ch type="number" value="7" /></label>
            <label>Name <input #n value="communication" /></label>
            <label>Mastery (0-100) <input #m type="number" value="40" /></label>
            <button (click)="addCompetence(ch.value, n.value, m.value)">Add</button>
          </div>
        </div>
        <h2>All skills</h2>
        @if (competences().length === 0) {
          <div class="panel empty"><p>No skill yet.</p></div>
        }
        <div class="grid">
          @for (x of competences(); track x.id) {
            <article>
              <h3>{{ x.name }}</h3>
              <p>Child {{ x.childId }} · mastery {{ x.mastery }}%</p>
              <div class="tools">
                <button class="danger" (click)="remove('/competences/' + x.id)">Delete</button>
              </div>
            </article>
          }
        </div>
      }

      @if (tab() === 'assignments') {
        <div class="panel">
          <h3>New assignment</h3>
          <div class="tools">
            <label>Course id <input #co type="number" value="1" /></label>
            <label>Child id <input #ch2 type="number" value="7" /></label>
            <label>
              Status
              <select #s>
                <option>assigned</option>
                <option>IN_PROGRESS</option>
                <option>DONE</option>
              </select>
            </label>
            <label>Progress <input #p type="number" value="0" /></label>
            <button (click)="addAssignment(co.value, ch2.value, s.value, p.value)">Add</button>
          </div>
        </div>
        <h2>All assignments</h2>
        @if (assignments().length === 0) {
          <div class="panel empty"><p>No assignment yet.</p></div>
        }
        <div class="grid">
          @for (x of assignments(); track x.id) {
            <article>
              <h3>Course {{ x.courseId }} → child {{ x.childId }}</h3>
              <p><span class="chip">{{ x.status }}</span> {{ x.progress }}%</p>
              <div class="tools">
                <button class="danger" (click)="remove('/course-assignments/' + x.id)">
                  Delete
                </button>
              </div>
            </article>
          }
        </div>
      }

      @if (tab() === 'balance') {
        <div class="panel">
          <h3>Which instance answers?</h3>
          <p>Calls /cours/whoami six times through the gateway (round robin between instances).</p>
          <div class="tools"><button (click)="testBalance()">Run the test</button></div>
          @for (i of instances(); track $index) {
            <div class="entry">{{ $index + 1 }}. {{ i }}</div>
          }
        </div>
      }
    </div>
  `,
})
export class Cours {
  tab = signal<'courses' | 'competences' | 'assignments' | 'balance'>('courses');
  courses = signal<Course[]>([]);
  competences = signal<Competence[]>([]);
  assignments = signal<Assignment[]>([]);
  instances = signal<string[]>([]);
  error = signal('');
  message = signal('');

  constructor() {
    void this.loadAll();
  }

  private async call<T>(path: string, init?: RequestInit): Promise<T> {
    const res = await fetch(API + path, {
      headers: { 'Content-Type': 'application/json' },
      ...init,
    });
    if (!res.ok) throw new Error('Request failed (' + res.status + ')');
    return (res.status === 204 ? undefined : await res.json()) as T;
  }

  async loadAll() {
    try {
      this.error.set('');
      this.courses.set(await this.call<Course[]>('/courses'));
      this.competences.set(await this.call<Competence[]>('/competences'));
      this.assignments.set(await this.call<Assignment[]>('/course-assignments'));
    } catch (e) {
      this.error.set('Cannot reach the courses service. ' + (e as Error).message);
    }
  }

  private async send(path: string, method: string, body?: unknown, ok = 'Saved.') {
    try {
      this.error.set('');
      await this.call(path, { method, body: body ? JSON.stringify(body) : undefined });
      this.message.set(ok);
      await this.loadAll();
    } catch (e) {
      this.message.set('');
      this.error.set((e as Error).message);
    }
  }

  addCourse(title: string, category: string, level: string, a1: string, a2: string) {
    return this.send(
      '/courses',
      'POST',
      { title, category, level, ageMin: +a1, ageMax: +a2, resourceIds: [] },
      'Course added.',
    );
  }

  addCompetence(childId: string, name: string, mastery: string) {
    return this.send(
      '/competences',
      'POST',
      { childId: +childId, name, mastery: +mastery },
      'Skill added.',
    );
  }

  addAssignment(courseId: string, childId: string, status: string, progress: string) {
    return this.send(
      '/course-assignments',
      'POST',
      { courseId: +courseId, childId: +childId, status, progress: +progress },
      'Assignment added.',
    );
  }

  remove(path: string) {
    return this.send(path, 'DELETE', undefined, 'Deleted.');
  }

  async testBalance() {
    const seen: string[] = [];
    for (let i = 0; i < 6; i++) {
      try {
        const r = await this.call<{ instance: string }>('/whoami');
        seen.push(r.instance);
      } catch {
        seen.push('no answer');
      }
    }
    this.instances.set(seen);
  }
}