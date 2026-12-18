import { TestBed } from '@angular/core/testing';
import { HttpTestingController } from '@angular/common/http/testing';
import { HttpErrorResponse } from '@angular/common/http';
import { Api } from '../../core/api';
import { Games } from './games';
import { setupApi, member } from '../../core/testing';
describe('games requests', () => {
  let http: HttpTestingController;
  beforeEach(() => {
    http = setupApi();
  });
  afterEach(() => http.verify());
  it('allows retry after an outage', async () => {
    const fixture = TestBed.createComponent(Games);
    fixture.detectChanges();
    await Promise.resolve();
    http.expectOne('/backend/games/games').flush({}, { status: 503, statusText: 'Unavailable' });
    await vi.waitFor(() => expect(fixture.componentInstance.busy()).toBe(false));
    expect(fixture.componentInstance.error()).toContain('unavailable');
    fixture.componentInstance.load();
    await Promise.resolve();
    http
      .expectOne('/backend/games/games')
      .flush([{ id: 1, title: 'Colors', active: true, category: 'Skills', minLevel: 1 }]);
    await vi.waitFor(() => expect(fixture.componentInstance.busy()).toBe(false));
    expect(fixture.componentInstance.filtered().length).toBe(1);
    expect(fixture.componentInstance.error()).toBe('');
  });
  it('records one score without accepting an owner from the form', async () => {
    const fixture = TestBed.createComponent(Games);
    const game = { id: 4, category: 'Skills', title: 'Colors', active: true, minLevel: 1 };
    const page = fixture.componentInstance;
    page.score = 30;
    page.record(game);
    page.record(game);
    await Promise.resolve();
    const request = http.expectOne('/backend/games/sessions/me');
    expect(request.request.body).toEqual({ gameId: 4, score: 30 });
    request.flush({ id: 30 });
  });
});
describe('games screen', () => {
  it('keeps levels visible when associated events fail', async () => {
    const api = {
      session: member,
      list: vi.fn(async (path: string) => {
        if (path.endsWith('/events')) throw new HttpErrorResponse({ status: 503 });
        return [{ id: 1, difficulty: 2 }];
      }),
    };
    TestBed.configureTestingModule({ providers: [{ provide: Api, useValue: api }] });
    const page = TestBed.createComponent(Games).componentInstance;
    page.open({ id: 1, title: 'Colors', category: 'Skills', minLevel: 1, active: true });
    await vi.waitFor(() => expect(page.busy()).toBe(false));
    expect(page.levels()).toHaveLength(1);
    expect(page.error()).toContain('unavailable');
  });
});
