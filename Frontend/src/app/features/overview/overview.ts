import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Icon } from '../../shared/icon';
import { Session } from '../../core/session';
import { Agenda } from '../schedule/agenda';
@Component({
  imports: [Icon, RouterLink, Agenda],
  styleUrl: './overview.css',
  templateUrl: './overview.html',
})
export class Overview {
  session = inject(Session);
  cards = [
    ['events', 'Events', 'Find activities and register'],
    ['games', 'Games', 'Browse and log scores'],
    ['schedule', 'Schedule', 'Plan your day'],
    ['resources', 'Resources', 'Explore educational resources'],
  ];
}
