import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';

import { BackLinkComponent } from '../../../../shared/components/back-link/back-link.component';

/**
 * Frame shared by the login and register pages: logo header on desktop, back arrow, and
 * large centred logo on mobile (see the mockups). The form is projected inside.
 */
@Component({
  selector: 'app-auth-layout',
  templateUrl: './auth-layout.component.html',
  styleUrls: ['./auth-layout.component.css'],
  imports: [RouterLink, BackLinkComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AuthLayoutComponent {
  /** Page heading ("Se connecter", "Inscription"). */
  readonly title = input.required<string>();
}
