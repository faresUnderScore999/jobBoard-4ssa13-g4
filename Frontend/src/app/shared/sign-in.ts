import { Component, inject, input } from '@angular/core';
import { Session } from '../core/session';
import { Icon } from './icon';
@Component({
  selector: 'ac-sign-in',
  imports: [Icon],
  template: ` <div class="signin">
    <span class="badge"><ac-icon name="user" /></span>
    <h3>Sign in to {{ action() }}</h3>
    <p>Use your AutismCare account to access your personal records.</p>
    <button [disabled]="session.busy()" (click)="session.authenticate()">
      Sign in <ac-icon name="arrow" />
    </button>
  </div>`,
})
export class SignIn {
  action = input.required<string>();
  session = inject(Session);
}
