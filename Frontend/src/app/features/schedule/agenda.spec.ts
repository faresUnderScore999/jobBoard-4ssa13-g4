import { TestBed } from '@angular/core/testing';
import { HttpTestingController } from '@angular/common/http/testing';
import { Agenda } from './agenda';
import { setupApi } from '../../core/testing';
describe('schedule requests', () => {
  let http: HttpTestingController;
  beforeEach(() => {
    http = setupApi();
  });
  afterEach(() => http.verify());
  it('encodes schedule IDs and filters by calendar day', async () => {
    const fixture = TestBed.createComponent(Agenda);
    const page = fixture.componentInstance;
    page.selected.set(new Date(2030, 0, 1));
    fixture.detectChanges();
    await Promise.resolve();
    http
      .expectOne('/backend/schedule/child%2F1')
      .flush([{ start_at: '2030-01-01T10:30:00', entry_type: 'event', title: 'Art' }]);
    await vi.waitFor(() => expect(fixture.componentInstance.busy()).toBe(false));
    expect(page.visible().length).toBe(1);
    page.move(1);
    expect(page.visible().length).toBe(0);
  });
});
