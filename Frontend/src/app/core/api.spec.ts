import { TestBed } from '@angular/core/testing';
import { HttpTestingController } from '@angular/common/http/testing';
import { HttpErrorResponse } from '@angular/common/http';
import { Api, problem } from './api';
import { setupApi } from './testing';
describe('core requests', () => {
  let http: HttpTestingController;
  beforeEach(() => {
    http = setupApi();
  });
  afterEach(() => http.verify());
  it('uses the gateway and rejects an invalid collection', async () => {
    const result = TestBed.inject(Api).list('/games/games', () => true);
    await Promise.resolve();
    const req = http.expectOne('/backend/games/games');
    expect(req.request.headers.get('Authorization')).toBe('Bearer test-token');
    req.flush({ invalid: true });
    await expect(result).rejects.toThrow('incomplete data');
  });
  it('explains denied access, outage and lost connections', () => {
    for (const [status, text] of [
      [403, 'permission'],
      [503, 'unavailable'],
      [0, 'Connection'],
    ] as const) {
      expect(problem(new HttpErrorResponse({ status }))).toContain(text);
    }
  });
});
