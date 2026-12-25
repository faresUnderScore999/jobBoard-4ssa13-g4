import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { HttpErrorResponse } from '@angular/common/http';
import { Api } from '../../core/api';
import { Communication } from './communication';

const water = { id: 'p1', label: 'Water', category: 'BESOIN', imageUrl: null, level: 1 };
const help = { id: 'p2', label: 'Help', category: 'URGENCE', imageUrl: null, level: 1 };
const board = {
  id: 'b1',
  childId: '1',
  title: 'Daily needs',
  level: 1,
  maxItems: 8,
  pictograms: [water, help],
};

function setup(role: string, request = vi.fn(async (..._: unknown[]): Promise<unknown> => ({}))) {
  const api = {
    session: {
      subject: signal('user-1'),
      child: signal(role === 'child'),
      staff: signal(role === 'specialist'),
      professional: signal(role === 'specialist' || role === 'educator'),
    },
    list: vi.fn(async (path: string) => (path.includes('/boards/') ? [board] : [])),
    request,
  };
  TestBed.configureTestingModule({ providers: [{ provide: Api, useValue: api }] });
  const fixture = TestBed.createComponent(Communication);
  return { api, fixture, page: fixture.componentInstance };
}

describe('communication', () => {
  it('sends the tapped pictograms in order', async () => {
    const { page, fixture, api } = setup(
      'child',
      vi.fn(async () => ({ sentence: 'Help Water', priority: 'URGENT' })),
    );
    fixture.detectChanges();
    await vi.waitFor(() => expect(page.board()?.id).toBe('b1'));
    await vi.waitFor(() => expect(page.busy()).toBe(false));
    fixture.detectChanges();
    const tiles = fixture.nativeElement.querySelectorAll('.picto');
    tiles[1].click();
    tiles[0].click();
    expect(page.sentenceText()).toBe('Help Water');
    page.send(page.board()!);
    await vi.waitFor(() => expect(page.busy()).toBe(false));
    expect(api.request).toHaveBeenCalledWith('POST', '/communications/boards/b1/requests', {
      childId: '1',
      pictogramIds: ['p2', 'p1'],
    });
    expect(page.sentence()).toHaveLength(0);
    expect(page.notice()).toContain('Urgent');
  });

  it('shows each role only its own tabs', () => {
    expect(setup('child').page.tabs()).toEqual(['Board', 'Requests']);
    TestBed.resetTestingModule();
    expect(setup('parent').page.tabs()).toEqual(['Board', 'Requests', 'Notifications']);
    TestBed.resetTestingModule();
    expect(setup('educator').page.tabs()).toContain('Pictograms');
    TestBed.resetTestingModule();
    expect(setup('specialist').page.tabs()).toContain('Child report');
  });

  it('keeps the report when the schedule fails', async () => {
    const report = {
      communication: {
        totalRequests: 2,
        urgentRequests: 1,
        pendingRequests: 1,
        averageAcknowledgeMinutes: null,
        mostUsedPictograms: [],
      },
      consultations: null,
      games: null,
      alerts: [],
      unavailableSources: ['game-service'],
    };
    const { page, fixture } = setup(
      'specialist',
      vi.fn(async (_method: unknown, path: unknown) => {
        if (String(path).endsWith('/schedule')) throw new HttpErrorResponse({ status: 503 });
        return report;
      }),
    );
    page.change('Child report');
    await vi.waitFor(() => expect(page.busy()).toBe(false));
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Unavailable: game-service');
    expect(page.error()).toContain('schedule');
  });

  it('advances a request one step at a time', async () => {
    const { page, api } = setup('parent');
    const r = { id: 'r1', sentence: 'Water', priority: 'NORMAL', status: 'SENT', sentAt: '' };
    page.advance(r);
    await vi.waitFor(() => expect(page.busy()).toBe(false));
    expect(api.request).toHaveBeenCalledWith('PATCH', '/communications/requests/r1/status', {
      status: 'ACKNOWLEDGED',
    });
  });
});
