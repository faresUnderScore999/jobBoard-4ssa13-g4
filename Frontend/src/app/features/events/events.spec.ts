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
