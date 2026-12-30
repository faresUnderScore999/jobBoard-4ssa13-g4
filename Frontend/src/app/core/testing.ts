import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { signal } from '@angular/core';
import { Session } from './session';

export const member = {
  name: signal('Member'),
  subject: signal('child/1'),
  staff: signal(false),
  parent: signal(false),
  token: async () => 'test-token',
};
export function setupApi() {
  TestBed.configureTestingModule({
    providers: [
      provideHttpClient(),
      provideHttpClientTesting(),
      { provide: Session, useValue: member },
    ],
  });
  return TestBed.inject(HttpTestingController);
}
