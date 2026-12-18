import { Component } from '@angular/core';
import { Agenda } from './agenda';
@Component({
  imports: [Agenda],
  template:
    '<h1>My schedule</h1><p>Appointments, event registrations and recorded game activity.</p><ac-agenda/>',
})
export class Schedule {}
