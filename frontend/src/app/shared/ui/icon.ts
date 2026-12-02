import { Component, input } from '@angular/core';
const paths: Record<string, string> = {
  search: 'm21 21-4.5-4.5 M19 10.5a8.5 8.5 0 1 1-17 0 8.5 8.5 0 0 1 17 0',
  sun: 'M16 12a4 4 0 1 1-8 0 4 4 0 0 1 8 0 M12 2v2 M12 20v2 M2 12h2 M20 12h2 M5 5l1.5 1.5 M17.5 17.5 19 19 M5 19l1.5-1.5 M17.5 6.5 19 5',
  moon: 'M20.6 14.4A9 9 0 0 1 9.6 3.4a9 9 0 1 0 11 11Z',
  user: 'M20 21v-2a7 7 0 0 0-14 0v2 M17 7a4 4 0 1 1-8 0 4 4 0 0 1 8 0',
  support: 'M4 14v-3a8 8 0 0 1 16 0v3 M4 12H2v7h4v-7H4 M20 12h2v7h-4v-7h2 M18 19v2h-5',
  cart: 'M3 3h2l3 13h12l2-9H6 M10 21h.01 M19 21h.01',
  menu: 'M4 6h16 M4 12h16 M4 18h16',
  close: 'm6 6 12 12 M18 6 6 18',
  arrow: 'M4 12h16 m-6-6 6 6-6 6',
  chevron: 'm9 5 7 7-7 7',
  box: 'm12 2 10 5v10l-10 5-10-5V7l10-5 M2 7l10 5 10-5 M12 12v10 M7 4.5l10 5',
  grid: 'M3 3h7v7H3z M14 3h7v7h-7z M3 14h7v7H3z M14 14h7v7h-7z',
  check: 'm5 12 4 4L19 6',
  truck: 'M1 4h13v13H1z M14 9h4l4 5v3h-8 M4 20h3 M17 20h3',
  shield: 'M12 2 3 6v6c0 5 9 10 9 10s9-5 9-10V6l-9-4 m-4 10 3 3 5-6',
  plus: 'M12 5v14 M5 12h14',
  minus: 'M5 12h14',
};
@Component({
  selector: 'app-icon',
  template:
    '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" focusable="false"><path [attr.d]="path()" /></svg>',
  styles: [
    ':host{display:inline-flex;flex-shrink:0;width:1.35em;height:1.35em;vertical-align:middle}svg{width:100%;height:100%}',
  ],
})
export class Icon {
  name = input('box');
  path() {
    return paths[this.name()] ?? paths['box'];
  }
}
