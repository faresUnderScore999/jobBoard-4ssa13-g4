import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Api } from '../../core/api';
import { member } from '../../core/testing';
import { Consultations } from '../consultations/consultations';
import { FollowUp } from './follow-up';

const specialist = { id: 'abc', firstName: 'Sam', lastName: 'Test', specialty: 'Speech', modes: ['EN_LIGNE'] };

it('fetches the follow-up only on demand and links to the course and specialist', async () => {
  const request = vi.fn(async () => ({
    eventId: 42, course: { id: 8, title: 'Drawing' }, specialists: [specialist],
  }));
  TestBed.configureTestingModule({
    providers: [provideRouter([]), { provide: Api, useValue: { request } }],
  });
  const fixture = TestBed.createComponent(FollowUp);
  fixture.componentRef.setInput('eventId', 42);
  fixture.detectChanges();
  expect(request).not.toHaveBeenCalled();
  await fixture.componentInstance.toggle();
  fixture.detectChanges();
  expect(request).toHaveBeenCalledWith('GET', '/events/events/42/follow-up');
  const links = fixture.nativeElement.querySelectorAll('a');
  expect(links[0].getAttribute('href')).toBe('/cours?courseId=8');
  expect(links[1].getAttribute('href')).toBe('/consultations?specialistId=abc');
});

it('opens an unsubmitted appointment with the requested specialist and no assumed child', async () => {
  const api = { session: member, list: vi.fn(async () => [{ ...specialist, id: 'other' }, specialist]), request: vi.fn() };
  TestBed.configureTestingModule({ providers: [{ provide: Api, useValue: api }] });
  const original = location.href;
  try {
    history.replaceState(null, '', '/consultations?specialistId=abc');
    const fixture = TestBed.createComponent(Consultations);
    fixture.detectChanges();
    await vi.waitFor(() => expect(fixture.componentInstance.draft()).toMatchObject({
      specialistId: 'abc', childId: '', mode: 'EN_LIGNE',
    }));
    expect(api.request).not.toHaveBeenCalled();
  } finally {
    history.replaceState(null, '', original);
  }
});
