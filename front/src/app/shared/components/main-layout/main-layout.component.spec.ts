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
});
