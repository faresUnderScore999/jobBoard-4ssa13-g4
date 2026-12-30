import { AsyncDemo } from './async-demo';
import { Component, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { Page, Feedback } from '../../shared/page';
import { SignIn } from '../../shared/sign-in';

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

type Game = { id: number; title: string; minLevel: number; active: boolean };
type LinkedEvent = { id: number; title: string; startAt: string; location: string };
type Follow = {
  games: { competence: string; mastery: number; level: number; games: Game[] };
  events: { activeCourses: number; maxEvents: number; events: LinkedEvent[] };
};
type Pack = { title: string; games: Game[]; events: LinkedEvent[] };
type Tab = 'courses' | 'competences' | 'assignments' | 'follow' | 'balance' | 'demo';
const API = '/cours';
const hasId = (row: { id: number }) => Number.isInteger(row.id);

@Component({
  selector: 'app-cours',
  imports: [DatePipe, Feedback, SignIn, AsyncDemo],
  template: `
    <div class="content">
      <p class="kicker">Learning</p>
      <h1>Courses</h1>
      <p>Courses, skills and assignments, served by the cours-service through the gateway.</p>

      @if (!session.subject()) {
        <ac-sign-in action="see your courses" />
        <app-async-demo [courses]="[]" />
      } @else {
        <app-feedback [page]="this" />

        <div class="tabs">
          <button [class.active]="tab() === 'courses'" (click)="tab.set('courses')">Courses</button>
          <button [class.active]="tab() === 'competences'" (click)="tab.set('competences')">
            Skills
          </button>
          <button [class.active]="tab() === 'assignments'" (click)="tab.set('assignments')">
            Assignments
          </button>
          <button [class.active]="tab() === 'follow'" (click)="tab.set('follow')">
            Child follow-up
          </button>
          <button [class.active]="tab() === 'balance'" (click)="tab.set('balance')">
            Load balancing
          </button>
          <button [class.active]="tab() === 'demo'" (click)="tab.set('demo')">Async demo</button>
        </div>

        <app-async-demo [hidden]="tab() !== 'demo'" [courses]="courses()" (changed)="load()" />

        @if (tab() === 'courses') {
          @if (session.staff()) {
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
                <button (click)="addCourse(t.value, c.value, l.value, a1.value, a2.value)">
                  Add
                </button>
              </div>
            </div>
          }
          @if (focusedCourse()) {
            <h2>Follow-up course</h2>
            <button class="plain" (click)="focusedCourse.set(0)">Show all courses</button>
          } @else {
            <h2>All courses</h2>
          }
          @if (courses().length === 0) {
            <div class="panel empty"><p>No course yet.</p></div>
          }
          <div class="grid">
            @for (x of visibleCourses(); track x.id) {
              <article>
                <h3>{{ x.title }}</h3>
                <p>
                  <span class="chip">{{ x.category }}</span>
                  <span class="chip">{{ x.level }}</span>
                  <span class="chip">{{ x.ageMin }}–{{ x.ageMax }} years</span>
                </p>
                <div class="tools">
                  <button class="plain" (click)="openPack(x)">Games and events</button>
                  @if (session.staff()) {
                    <button class="danger" (click)="remove('/courses/' + x.id)">Delete</button>
                  }
                </div>
                @if (pack(); as p) {
                  @if (packId() === x.id) {
                    <p>Games: {{ names(p.games) }}</p>
                    @for (e of p.events; track e.id) {
                      <p>{{ e.title }} · {{ e.startAt | date: 'medium' }} · {{ e.location }}</p>
                    } @empty {
                      <p>No upcoming event uses these games.</p>
                    }
                  }
                }
              </article>
            }
          </div>
        }

        @if (tab() === 'competences') {
          @if (session.staff()) {
            <div class="panel">
              <h3>New skill</h3>
              <div class="tools">
                <label>Child id <input #ch type="number" value="7" /></label>
                <label>Name <input #n value="communication" /></label>
                <label>Mastery (0-100) <input #m type="number" value="40" /></label>
                <button (click)="addCompetence(ch.value, n.value, m.value)">Add</button>
              </div>
            </div>
          }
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
                  @if (session.staff()) {
                    <button class="danger" (click)="remove('/competences/' + x.id)">Delete</button>
                  }
                </div>
              </article>
            }
          </div>
        }

        @if (tab() === 'assignments') {
          @if (session.staff()) {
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
          }
          <h2>All assignments</h2>
          @if (assignments().length === 0) {
            <div class="panel empty"><p>No assignment yet.</p></div>
          }
          <div class="grid">
            @for (x of assignments(); track x.id) {
              <article>
                <h3>Course {{ x.courseId }} → child {{ x.childId }}</h3>
                <p>
                  <span class="chip">{{ x.status }}</span> {{ x.progress }}%
                </p>
                <div class="tools">
                  @if (session.staff()) {
                    @if (x.status !== 'DONE') {
                      <button (click)="validate(x.id)">Validate with game scores</button>
                    }
                    <button class="danger" (click)="remove('/course-assignments/' + x.id)">
                      Delete
                    </button>
                  }
                </div>
              </article>
            }
          </div>
        }

        @if (tab() === 'follow') {
          <div class="panel">
            <h3>Child follow-up</h3>
            <div class="tools">
              <label>Child id <input #f type="number" min="1" value="7" /></label>
              <button (click)="openFollow(f.value)">Show</button>
            </div>
            @if (follow(); as x) {
              <p>
                Weakest skill: {{ x.games.competence }} ({{ x.games.mastery }}%, level
                {{ x.games.level }})
              </p>
              <p>Recommended games: {{ names(x.games.games) }}</p>
              <p>
                Courses in progress: {{ x.events.activeCourses }}, so at most
                {{ x.events.maxEvents }} event(s) suggested
              </p>
              @for (e of x.events.events; track e.id) {
                <p>{{ e.title }} · {{ e.startAt | date: 'medium' }} · {{ e.location }}</p>
              }
            }
          </div>
        }

        @if (tab() === 'balance') {
          <div class="panel">
            <h3>Which instance answers?</h3>
            <p>
              Calls /cours/whoami six times through the gateway (random choice between instances).
            </p>
            <div class="tools"><button (click)="testBalance()">Run the test</button></div>
            @for (i of instances(); track $index) {
              <div class="entry">{{ $index + 1 }}. {{ i }}</div>
            }
          </div>
        }
      }
    </div>
  `,
})
export class Cours extends Page {
  focusedCourse = signal(Number(new URLSearchParams(location.search).get('courseId')) || 0);
  tab = signal<Tab>(location.hash === '#demo' ? 'demo' : 'courses');
  courses = signal<Course[]>([]);
  competences = signal<Competence[]>([]);
  assignments = signal<Assignment[]>([]);
  instances = signal<string[]>([]);
  pack = signal<Pack | null>(null);
  packId = signal(0);
  follow = signal<Follow | null>(null);

  ngOnInit() {
    this.load();
  }

  visibleCourses() {
    return this.focusedCourse() ? this.courses().filter(c => c.id === this.focusedCourse()) : this.courses();
  }

  names(games: Game[]) {
    return games.map((g) => g.title + (g.active ? '' : ' (locked)')).join(', ') || 'none';
  }

  load() {
    if (this.session.subject()) this.run(() => this.refresh());
  }

  private async refresh() {
    this.courses.set(await this.api.list<Course>(API + '/courses', hasId));
    if (this.focusedCourse() && !this.visibleCourses().length) {
      this.focusedCourse.set(0);
      this.notice.set('The linked course is unavailable. Showing the full catalog.');
    }
    // cours-service only opens the catalog to the child role
    if (this.session.child()) return;
    this.competences.set(await this.api.list<Competence>(API + '/competences', hasId));
    this.assignments.set(await this.api.list<Assignment>(API + '/course-assignments', hasId));
  }

  private send(method: string, path: string, body: unknown, done: string) {
    return this.run(async () => {
      await this.api.request(method, API + path, body);
      await this.refresh();
      this.notice.set(done);
    }, true);
  }

  addCourse(title: string, category: string, level: string, a1: string, a2: string) {
    const body = { title, category, level, ageMin: +a1, ageMax: +a2, resourceIds: [] };
    return this.send('POST', '/courses', body, 'Course added.');
  }

  addCompetence(childId: string, name: string, mastery: string) {
    const body = { childId: +childId, name, mastery: +mastery };
    return this.send('POST', '/competences', body, 'Skill added.');
  }

  addAssignment(courseId: string, childId: string, status: string, progress: string) {
    const body = { courseId: +courseId, childId: +childId, status, progress: +progress };
    return this.send('POST', '/course-assignments', body, 'Assignment added.');
  }

  remove(path: string) {
    return this.send('DELETE', path, undefined, 'Deleted.');
  }

  validate(assignmentId: number) {
    return this.run(async () => {
      try {
        await this.api.request('POST', API + '/course-assignments/' + assignmentId + '/validate');
      } catch (e) {
        if ((e as { status?: number }).status !== 409) throw e;
        this.notice.set('Not validated: the child needs a game average of at least 60.');
        return;
      }
      await this.refresh();
      this.notice.set('Course validated.');
    });
  }

  openPack(course: Course) {
    return this.run(async () => {
      this.pack.set(
        await this.api.request<Pack>('GET', API + '/courses/' + course.id + '/activity-pack'),
      );
      this.packId.set(course.id);
    });
  }

  openFollow(childId: string) {
    this.follow.set(null);
    return this.run(async () => {
      const base = API + '/children/' + +childId;
      const [games, events] = await Promise.all([
        this.api.request<Follow['games']>('GET', base + '/recommended-games'),
        this.api.request<Follow['events']>('GET', base + '/recommended-events'),
      ]);
      this.follow.set({ games, events });
    });
  }

  testBalance() {
    return this.run(async () => {
      const seen: string[] = [];
      for (let i = 0; i < 6; i++)
        seen.push((await this.api.request<{ instance: string }>('GET', API + '/whoami')).instance);
      this.instances.set(seen);
    });
  }
}
