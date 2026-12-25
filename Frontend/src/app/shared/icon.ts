import { Component, ElementRef, inject, input, effect } from '@angular/core';
import {
  createElement,
  CalendarDays,
  House,
  CalendarCheck,
  Gamepad2,
  ArrowRight,
  ChevronLeft,
  ChevronRight,
  Menu,
  LogIn,
  LogOut,
  RefreshCw,
  UserRound,
  Sun,
  CircleHelp,
  BookOpen,
  MessageCircle,
} from 'lucide';
const shapes = {
  overview: House,
  schedule: CalendarDays,
  events: CalendarCheck,
  games: Gamepad2,
  arrow: ArrowRight,
  left: ChevronLeft,
  right: ChevronRight,
  menu: Menu,
  login: LogIn,
  logout: LogOut,
  refresh: RefreshCw,
  user: UserRound,
  sun: Sun,
  help: CircleHelp,
  resources: BookOpen,
  communication: MessageCircle,
};
@Component({ selector: 'ac-icon', template: '', host: { 'aria-hidden': 'true' } })
export class Icon {
  name = input.required<string>();
  private el = inject(ElementRef);
  constructor() {
    effect(() =>
      this.el.nativeElement.replaceChildren(
        createElement(shapes[this.name() as keyof typeof shapes] || House, {
          width: '1em',
          height: '1em',
          'stroke-width': 1.85,
        }),
      ),
    );
  }
}
