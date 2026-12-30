import { TestBed } from '@angular/core/testing';
import { HttpTestingController } from '@angular/common/http/testing';
import { Api } from '../../core/api';
import { Events } from './events';
import { setupApi, member } from '../../core/testing';
describe('events requests', () => {
  let http: HttpTestingController;
  beforeEach(() => {
    http = setupApi();
  });
  afterEach(() => http.verify());
  it('posts only eventId on personal registration', async () => {
    const page = TestBed.createComponent(Events).componentInstance;
    page.register({
      id: 5,
      title: 'Art',
      location: 'Room',
      capacity: 5,
      startAt: '2030-01-01T12:00',
      eventTypeId: 3,
      linkedGameIds: [],
    });
    await Promise.resolve();
    const req = http.expectOne('/backend/events/registrations/me');
    expect(req.request.body).toEqual({ eventId: 5 });
    req.flush({}, { status: 409, statusText: 'Conflict' });
  });
});
describe('events screen', () => {
  it('shows registrations and refreshes after a cancellation', async () => {
    const registration = { id: 91, eventId: 42, userId: 'child/1', status: 'PENDING' };
    const api = {
      session: member,
      list: vi.fn(async (path: string) =>
        path.endsWith('/me')
          ? [registration]
          : [{ id: 42, title: 'Music', startAt: '2030-05-01T10:00:00' }],
      ),
      request: vi.fn(async () => {
        registration.status = 'CANCELLED';
      }),
    };
    TestBed.configureTestingModule({ providers: [{ provide: Api, useValue: api }] });
    const fixture = TestBed.createComponent(Events);
    fixture.detectChanges();
    const page = fixture.componentInstance;
    await vi.waitFor(() => expect(page.busy()).toBe(false));
    page.change('My registrations');
    await vi.waitFor(() => expect(page.busy()).toBe(false));
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Music');
    const confirm = vi.spyOn(window, 'confirm').mockReturnValue(true);
    try {
      page.cancel(registration);
      await vi.waitFor(() => expect(page.busy()).toBe(false));
      expect(api.request).toHaveBeenCalledWith('DELETE', '/events/registrations/me/91');
      expect(page.booked(page.activities()[0])).toBe(false);
    } finally {
      confirm.mockRestore();
    }
  });
});

it('loads the activity pack only when an eligible card is expanded', async () => {
  const api = {
    session: member,
    list: vi.fn(async (path: string) => path.endsWith('/me') ? [] : [
      { id: 42, title: 'Art', hasActivityPack: true },
      { id: 43, title: 'Music', hasActivityPack: false },
    ]),
    request: vi.fn(async () => ({
      eventId: 42, course: { title: 'Drawing' }, game: { title: 'Colors', active: false },
    })),
  };
  TestBed.configureTestingModule({ providers: [{ provide: Api, useValue: api }] });
  const fixture = TestBed.createComponent(Events);
  fixture.detectChanges();
  await vi.waitFor(() => expect(fixture.componentInstance.busy()).toBe(false));
  fixture.detectChanges();
  const buttons = fixture.nativeElement.querySelectorAll('article button[aria-expanded]');
  expect(buttons.length).toBe(1);
  expect(fixture.nativeElement.textContent).toContain('Not ready');
  expect(fixture.nativeElement.textContent).toContain('Activity Packs');
  expect(api.request).not.toHaveBeenCalled();
  buttons[0].click();
  await fixture.whenStable();
  fixture.detectChanges();
  expect(api.request).toHaveBeenCalledWith('GET', '/events/events/42/activity-pack');
  expect(fixture.nativeElement.textContent).toContain('Drawing');
  expect(fixture.nativeElement.textContent).toContain('Colors');
  expect(fixture.nativeElement.textContent).toContain('Inactive');
  buttons[0].click();
  fixture.detectChanges();
  expect(fixture.nativeElement.textContent).not.toContain('Drawing');
  fixture.componentInstance.change('Activity Packs');
  await fixture.whenStable();
  fixture.detectChanges();
  expect(fixture.nativeElement.querySelectorAll('article').length).toBe(1);
  expect(fixture.nativeElement.querySelector('article h3').textContent).toContain('Art');
});

it('shows registered events in the Follow-up Plans tab for parents and skips cancellations', async () => {
  const api = {
    session: { ...member, parent: () => true },
    list: vi.fn(async (path: string) => path.endsWith('/me')
      ? [{ id: 1, eventId: 42, status: 'PENDING' }, { id: 2, eventId: 43, status: 'CANCELLED' }]
      : [{ id: 42, title: 'Music' }, { id: 43, title: 'Drawing' }]),
    request: vi.fn(),
  };
  TestBed.configureTestingModule({ providers: [{ provide: Api, useValue: api }] });
  const fixture = TestBed.createComponent(Events);
  fixture.detectChanges();
  await vi.waitFor(() => expect(fixture.componentInstance.busy()).toBe(false));
  fixture.detectChanges();
  const tabs = Array.from<HTMLButtonElement>(fixture.nativeElement.querySelectorAll('.tabs button'));
  tabs.find(t => t.textContent.trim() === 'Follow-up Plans')!.click();
  await vi.waitFor(() => expect(fixture.componentInstance.busy()).toBe(false));
  fixture.detectChanges();
  expect(fixture.nativeElement.querySelectorAll('ac-follow-up').length).toBe(1);
  expect(fixture.nativeElement.textContent).toContain('Music');
  expect(fixture.nativeElement.textContent).not.toContain('Drawing');
  expect(api.request).not.toHaveBeenCalled();
});
