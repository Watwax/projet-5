import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';

/** Long left arrow of the mockups, linking back to the previous screen. */
@Component({
  selector: 'app-back-link',
  imports: [RouterLink],
  template: `
    <a [routerLink]="link()" class="back-link" [attr.aria-label]="label()">
      <svg viewBox="0 0 32 16" width="32" height="16" aria-hidden="true" focusable="false">
        <path d="M31 8H2M9 1 2 8l7 7" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" />
      </svg>
    </a>
  `,
  styles: `
    :host {
      display: inline-block;
    }

    .back-link {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      min-width: 2.75rem;
      min-height: 2.75rem;
      border-radius: var(--radius);
      color: var(--color-text);
    }

    .back-link:hover {
      color: var(--color-primary);
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class BackLinkComponent {
  /** Target route of the arrow. */
  readonly link = input.required<string>();
  /** Accessible name: the arrow alone says nothing to a screen reader. */
  readonly label = input.required<string>();
}
