import { TestBed } from '@angular/core/testing';
import { Api } from '../../core/api';
import { AsyncDemo } from './async-demo';
import { vi } from 'vitest';

describe('Course message demo', () => {
  const request = vi.fn();
  function create(staff = true) {
    request.mockReset();
    TestBed.configureTestingModule({
      providers: [{ provide: Api, useValue: { request, session: { staff: () => staff } } }],
    });
    const fixture = TestBed.createComponent(AsyncDemo);
    fixture.componentRef.setInput('courses', [{ id: 3, title: 'Communication' }]);
    fixture.detectChanges();
    return fixture;
  }
  it('requires a matching event and checks again without posting twice', async () => {
    const fixture = create();
    const page = fixture.componentInstance;
    const childId = page.childId;
    const event = { eventId: 7, assignmentId: 9, courseIds: [3], childId };
    request
      .mockResolvedValueOnce({
        id: 9,
        childId,
        courseId: 3,
        publication: { json: '{"assignmentId":9}', sent: true, routingKey: 'course.assigned' },
      })
      .mockResolvedValueOnce({ ...event, childId: 1 })
      .mockResolvedValueOnce(event)
      .mockResolvedValueOnce(event);
    await page.runDemo('events', 3);
    expect(request).toHaveBeenCalledTimes(3);
    expect(page.state.events().status).toBe('Verified');
    await page.runDemo('events', 0, true);
    expect(request.mock.calls.map((c) => c[0])).toEqual(['POST', 'GET', 'GET', 'GET']);
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Event #7 saved for assignment #9');
  });
  it('checks the new game after sending both messages', async () => {
    const fixture = create();
    const page = fixture.componentInstance;
    let game: Record<string, unknown> = {};
    request
      .mockImplementationOnce((_method, _url, body) => (game = { ...body, id: 42 }))
      .mockResolvedValueOnce({
        level: { sent: true, json: '{"newLevel":1}', routingKey: 'competence.level.changed' },
        activation: { sent: true, json: '{"gameIds":[42]}', routingKey: 'game-activation-queue' },
      })
      .mockImplementationOnce(() => ({ ...game, active: true }));
    await page.runDemo('games', 0);
    expect(request.mock.calls[2]).toEqual(['GET', '/games/games/42']);
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Game #42 changed from locked to active');
  });
  it('does not claim success on publish failure', async () => {
    const page = create().componentInstance;
    request.mockResolvedValueOnce({ id: 10, publication: { sent: false, json: '{}' } });
    await page.runDemo('events', 3);
    expect(page.state.events().status).toBe('Unconfirmed');
    expect(request).toHaveBeenCalledTimes(1);
  });
  it('keeps preview read-only', async () => {
    const page = create(false).componentInstance;
    await page.runDemo('games', 0);
    expect(request).not.toHaveBeenCalled();
  });
});
