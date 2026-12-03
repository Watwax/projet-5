import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { AuthLayoutComponent } from './auth-layout.component';

describe('AuthLayoutComponent', () => {
  it('renders the title, the logo header and a back link to the home page', async () => {
    await TestBed.configureTestingModule({
      imports: [AuthLayoutComponent],
      providers: [provideRouter([])],
    }).compileComponents();

    const fixture = TestBed.createComponent(AuthLayoutComponent);
    fixture.componentRef.setInput('title', 'Inscription');
    fixture.detectChanges();
    const element = fixture.nativeElement as HTMLElement;

    expect(element.querySelector('h1')?.textContent).toBe('Inscription');
    expect(element.querySelector('header img')?.getAttribute('src')).toBe('assets/logo.svg');
    expect(element.querySelector('.back-link')?.getAttribute('href')).toBe('/');
  });
});
