import { TestBed } from '@angular/core/testing';
import { HttpTestingController } from '@angular/common/http/testing';
import { setupApi } from '../../core/testing';
import { LinkPicker } from './link-picker';

describe('Manage event catalogs', () => {
  let http: HttpTestingController;
  beforeEach(() => {
    http = setupApi();
  });
  afterEach(() => http.verify());
  async function open(kind: 'games' | 'courses') {
    const fixture = TestBed.createComponent(LinkPicker);
    fixture.componentRef.setInput('eventId', 42);
    fixture.componentRef.setInput('kind', kind);
    if (kind === 'games') fixture.componentRef.setInput('initialGames', [9]);
    fixture.detectChanges();
    await Promise.resolve();
    http.expectOne('/backend/' + (kind === 'games' ? 'games/games' : 'cours/courses')).flush([
      { id: 9, title: 'Music', category: 'Sound' },
      { id: 3, title: 'Émotions', category: 'Skills' },
      { id: 5, title: 'Émotions', category: 'Art' },
    ]);
    const picker = fixture.componentInstance;
    await vi.waitFor(() => expect(picker.busy()).toBe(false));
    return picker;
  }
  it('keeps hidden links when saving games from filtered results', async () => {
    const picker = await open('games');
    picker.search.set('emotions');
    picker.category.set('Skills');
    expect(picker.matches().map((item) => item.id)).toEqual([3]);
    picker.toggle(3);
    picker.saveGames();
    await Promise.resolve();
    const request = http.expectOne('/backend/events/events/42/games');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual([9, 3]);
    request.flush(null);
    await vi.waitFor(() => expect(picker.changed()).toBe(false));
  });
  it('links the selected course and shows all links returned by the server', async () => {
    const picker = await open('courses');
    picker.category.set('Art');
    picker.linkCourse(picker.matches()[0]);
    await Promise.resolve();
    const request = http.expectOne('/backend/events/events/42/courses');
    expect(request.request.body).toEqual({ courseId: 5 });
    request.flush({ linkedCourseIds: [3, 5] });
    await vi.waitFor(() => expect(picker.selected()).toEqual([3, 5]));
  });
  it('marks a duplicate course as linked', async () => {
    const picker = await open('courses');
    const course = picker.matches()[0];
    picker.linkCourse(course);
    await Promise.resolve();
    http
      .expectOne('/backend/events/events/42/courses')
      .flush({}, { status: 409, statusText: 'Conflict' });
    await vi.waitFor(() => expect(picker.selected()).toContain(course.id));
  });
});
