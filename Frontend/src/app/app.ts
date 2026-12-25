import { Component, signal, inject } from '@angular/core';
import { RouterOutlet, RouterLink, RouterLinkActive } from '@angular/router';
import { Icon } from './shared/icon';
import { Session } from './core/session';
import { Unexpected } from './core/api';
@Component({
  imports: [RouterOutlet, RouterLink, RouterLinkActive, Icon],
  selector: 'app-root',
  templateUrl: './app.html',
  host: { '(document:keydown.escape)': 'menu.set(false)' },
})
export class App {
  menu = signal(false);
  session = inject(Session);
  unexpected = inject(Unexpected);
  links = [
    ['overview', 'Overview', '/'],
    ['events', 'Events', '/events'],
    ['games', 'Games', '/games'],
    ['schedule', 'Schedule', '/schedule'],
    ['resources', 'Resources', '/resources'],
    ['user', 'Consultations', '/consultations'],
    ['communication', 'Communication', '/communication'],
    ['resources', 'Courses', '/cours'],
  ];
  today = new Date().toLocaleDateString('en-US', {
    weekday: 'long',
    month: 'long',
    day: 'numeric',
    year: 'numeric',
  });
  reload() {
    location.reload();
  }
}
