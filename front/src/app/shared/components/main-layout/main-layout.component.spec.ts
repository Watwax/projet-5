import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';

import { AuthService } from '../../../core/services/auth.service';
import { MainLayoutComponent } from './main-layout.component';

describe('MainLayoutComponent', () => {
  let fixture: ComponentFixture<MainLayoutComponent>;
  let el: HTMLElement;
  let router: Router;
  const authService = { logout: jest.fn() };

  beforeEach(async () => {
    jest.clearAllMocks();
    await TestBed.configureTestingModule({
      imports: [MainLayoutComponent],
      providers: [provideRouter([]), { provide: AuthService, useValue: authService }],
    }).compileComponents();

    router = TestBed.inject(Router);
    jest.spyOn(router, 'navigateByUrl').mockResolvedValue(true);
    fixture = TestBed.createComponent(MainLayoutComponent);
    el = fixture.nativeElement;
    fixture.detectChanges();
  });

  it('shows the navigation links and the router outlet', () => {
    const links = Array.from(el.querySelectorAll('nav a')).map((a) => [a.textContent?.trim(), a.getAttribute('href')]);
    expect(links).toEqual([
      ['Articles', '/feed'],
      ['Thèmes', '/topics'],
      ['Profil', '/me'],
    ]);
    expect(el.querySelector('router-outlet')).not.toBeNull();
  });

  it('logs out and goes back to the public home page', () => {
    const button = el.querySelector<HTMLButtonElement>('button.logout')!;
    expect(button.textContent).toContain('Se déconnecter');

    button.click();

    expect(authService.logout).toHaveBeenCalledTimes(1);
    expect(router.navigateByUrl).toHaveBeenCalledWith('/');
  });

  describe('mobile menu', () => {
    const toggle = () => el.querySelector<HTMLButtonElement>('button.menu-toggle')!;
    const nav = () => el.querySelector<HTMLElement>('nav')!;

    it('opens the drawer, exposes its state and moves the focus inside', async () => {
      expect(toggle().getAttribute('aria-expanded')).toBe('false');
      expect(toggle().getAttribute('aria-controls')).toBe(nav().id);
      expect(toggle().getAttribute('aria-label')).toBe('Ouvrir le menu');

      toggle().click();
      fixture.detectChanges();
      await fixture.whenStable();

      expect(toggle().getAttribute('aria-expanded')).toBe('true');
      expect(toggle().getAttribute('aria-label')).toBe('Fermer le menu');
      expect(nav().classList).toContain('open');
      expect(el.querySelector('.backdrop')).not.toBeNull();
      expect(document.activeElement).toBe(el.querySelector('button.logout'));
    });

    it('closes on Escape and gives the focus back to the burger button', async () => {
      toggle().click();
      fixture.detectChanges();

      document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }));
      fixture.detectChanges();

      expect(nav().classList).not.toContain('open');
      expect(el.querySelector('.backdrop')).toBeNull();
      expect(document.activeElement).toBe(toggle());
    });

    it('closes when the burger button is clicked again', () => {
      toggle().click();
      fixture.detectChanges();

      toggle().click();
      fixture.detectChanges();

      expect(nav().classList).not.toContain('open');
      expect(toggle().getAttribute('aria-expanded')).toBe('false');
      expect(document.activeElement).toBe(toggle());
    });

    it('ignores Escape while the drawer is closed', () => {
      const skipLink = el.querySelector<HTMLButtonElement>('button.skip-link')!;
      skipLink.focus();

      document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }));
      fixture.detectChanges();

      expect(document.activeElement).toBe(skipLink);
    });

    it('closes when the backdrop is clicked', () => {
      toggle().click();
      fixture.detectChanges();

      el.querySelector<HTMLElement>('.backdrop')!.click();
      fixture.detectChanges();

      expect(nav().classList).not.toContain('open');
    });

    it('closes after a navigation', async () => {
      toggle().click();
      fixture.detectChanges();

      jest.mocked(router.navigateByUrl).mockRestore();
      await router.navigateByUrl('/');
      fixture.detectChanges();

      expect(nav().classList).not.toContain('open');
    });
  });

  it('marks the profile link with an accessible name and the skip link focuses the main content', () => {
    expect(el.querySelector('a.profile-link svg')?.getAttribute('aria-hidden')).toBe('true');

    el.querySelector<HTMLButtonElement>('button.skip-link')!.click();

    expect(document.activeElement).toBe(el.querySelector('main#main-content'));
  });
});
