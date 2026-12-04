import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  Injector,
  afterNextRender,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { filter } from 'rxjs';

import { AuthService } from '../../../core/services/auth.service';

/**
 * Frame of the logged-in pages: header with the logo and the navigation (logout, Articles,
 * Thèmes, profile). Desktop: inline links. Mobile: a burger button opens the same links in a
 * side drawer (closed by Escape, by the backdrop or by any navigation).
 */
@Component({
  selector: 'app-main-layout',
  templateUrl: './main-layout.component.html',
  styleUrls: ['./main-layout.component.css'],
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: { '(document:keydown.escape)': 'closeMenu(true)' },
})
export class MainLayoutComponent {
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);
  private readonly injector = inject(Injector);

  private readonly menuToggle = viewChild.required<ElementRef<HTMLButtonElement>>('menuToggle');
  private readonly nav = viewChild.required<ElementRef<HTMLElement>>('nav');
  private readonly main = viewChild.required<ElementRef<HTMLElement>>('main');

  protected readonly menuOpen = signal(false);

  /** Closes the mobile drawer after every navigation. */
  constructor() {
    this.router.events
      .pipe(
        filter((event) => event instanceof NavigationEnd),
        takeUntilDestroyed(),
      )
      .subscribe(() => this.closeMenu());
  }

  /** Opens or closes the mobile drawer. */
  protected toggleMenu(): void {
    if (this.menuOpen()) {
      this.closeMenu(true);
      return;
    }
    this.menuOpen.set(true);
    // Moves the keyboard focus into the drawer once it is displayed.
    afterNextRender(() => this.nav().nativeElement.querySelector<HTMLElement>('a, button')?.focus(), {
      injector: this.injector,
    });
  }

  /**
   * Closes the mobile drawer.
   *
   * @param restoreFocus gives the focus back to the burger button (keyboard close).
   */
  protected closeMenu(restoreFocus = false): void {
    if (!this.menuOpen()) {
      return;
    }
    this.menuOpen.set(false);
    if (restoreFocus) {
      this.menuToggle().nativeElement.focus();
    }
  }

  /** Skip link: moves the keyboard focus to the main content. */
  protected skipToContent(): void {
    this.main().nativeElement.focus();
  }

  /** Client-side logout: forgets the token and goes back to the public home page. */
  protected logout(): void {
    this.authService.logout();
    this.router.navigateByUrl('/');
  }
}
