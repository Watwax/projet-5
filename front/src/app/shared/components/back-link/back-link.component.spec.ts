import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { BackLinkComponent } from './back-link.component';

@Component({
  imports: [BackLinkComponent],
  template: `<app-back-link link="/feed" label="Retour au fil d’actualité" />`,
})
class HostComponent {}

describe('BackLinkComponent', () => {
  it('renders a labelled link whose icon is hidden from assistive technologies', async () => {
    await TestBed.configureTestingModule({ imports: [HostComponent], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(HostComponent);
    fixture.detectChanges();
    await fixture.whenStable();

    const link: HTMLAnchorElement = fixture.nativeElement.querySelector('a.back-link');
    expect(link.getAttribute('href')).toBe('/feed');
    expect(link.getAttribute('aria-label')).toBe('Retour au fil d’actualité');
    expect(link.querySelector('svg')?.getAttribute('aria-hidden')).toBe('true');
  });
});
