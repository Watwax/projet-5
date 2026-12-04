import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Subject, of, throwError } from 'rxjs';

import { UserProfile } from '../../../../core/models/user.model';
import { TopicService } from '../../../../core/services/topic.service';
import { UserService } from '../../../../core/services/user.service';
import { ProfileComponent } from './profile.component';

const profile: UserProfile = {
  id: 1,
  email: 'alice@test.fr',
  username: 'alice',
  subscriptions: [
    { id: 1, name: 'Java', description: 'JVM', subscribed: true },
    { id: 3, name: 'Angular', description: 'Front', subscribed: true },
  ],
};

describe('ProfileComponent', () => {
  let fixture: ComponentFixture<ProfileComponent>;
  let el: HTMLElement;
  const userService = { getProfile: jest.fn(), updateProfile: jest.fn() };
  const topicService = { unsubscribe: jest.fn() };

  beforeEach(async () => {
    jest.clearAllMocks();
    userService.getProfile.mockReturnValue(of(profile));
    await TestBed.configureTestingModule({
      imports: [ProfileComponent],
      providers: [
        { provide: UserService, useValue: userService },
        { provide: TopicService, useValue: topicService },
      ],
    }).compileComponents();
    fixture = TestBed.createComponent(ProfileComponent);
    el = fixture.nativeElement;
    fixture.detectChanges();
  });

  const input = (id: string) => el.querySelector<HTMLInputElement>(`#${id}`)!;
  const saveButton = () => el.querySelector<HTMLButtonElement>('button[type="submit"]')!;

  function type(id: string, value: string): void {
    input(id).value = value;
    input(id).dispatchEvent(new Event('input'));
    input(id).dispatchEvent(new Event('blur'));
    fixture.detectChanges();
  }

  function submit(): void {
    el.querySelector('form')!.dispatchEvent(new Event('submit'));
    fixture.detectChanges();
  }

  it('shows the email, the username and the subscriptions', () => {
    expect(input('email').value).toBe('alice@test.fr');
    expect(input('username').value).toBe('alice');
    expect(input('password').value).toBe('');
    const topics = el.querySelectorAll('.topic');
    expect(topics.length).toBe(2);
    expect(topics[0].querySelector('h3')?.textContent).toBe('Java');
    expect(topics[0].querySelector('button')?.textContent).toContain('Se désabonner');
  });

  it('saves without password when the field is left empty', () => {
    userService.updateProfile.mockReturnValue(of({ ...profile, email: 'new@test.fr' }));
    type('email', 'new@test.fr');
    submit();

    expect(userService.updateProfile).toHaveBeenCalledWith({ email: 'new@test.fr', username: 'alice', password: null });
    expect(el.querySelector('.form-success')?.textContent).toContain('Profil mis à jour');
    expect(input('email').value).toBe('new@test.fr');
  });

  it('sends the new password when it follows the rule', () => {
    userService.updateProfile.mockReturnValue(of(profile));
    type('password', 'Nouveau1!');
    submit();

    expect(userService.updateProfile).toHaveBeenCalledWith({
      email: 'alice@test.fr',
      username: 'alice',
      password: 'Nouveau1!',
    });
    expect(input('password').value).toBe('');
  });

  it('refuses a weak password or an invalid username', () => {
    type('password', 'faible');
    expect(saveButton().disabled).toBe(true);
    expect(el.querySelector('.field-error')?.textContent).toContain('8 caractères');

    type('password', '');
    type('username', 'al ice');
    expect(saveButton().disabled).toBe(true);
  });

  it('shows the conflict returned by the API', () => {
    userService.updateProfile.mockReturnValue(
      throwError(() => new HttpErrorResponse({ status: 409, error: { detail: 'Cet e-mail est déjà utilisé' } })),
    );
    type('email', 'bob@test.fr');
    submit();

    expect(el.querySelector('.form-error')?.textContent).toContain('Cet e-mail est déjà utilisé');
    expect(el.querySelector('.form-success')).toBeNull();
  });

  it('does not save an invalid form, even if submitted', () => {
    type('email', 'pas-un-email');
    submit();

    expect(userService.updateProfile).not.toHaveBeenCalled();
  });

  it('saves only once on a double submit', () => {
    userService.updateProfile.mockReturnValue(new Subject());
    submit();
    submit();

    expect(userService.updateProfile).toHaveBeenCalledTimes(1);
    expect(saveButton().disabled).toBe(true);
  });

  it('shows an error when the profile cannot be loaded', () => {
    userService.getProfile.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 500 })));
    fixture = TestBed.createComponent(ProfileComponent);
    el = fixture.nativeElement;
    fixture.detectChanges();

    expect(el.querySelector('.form-error')?.textContent).toContain('Impossible de charger le profil.');
    expect(el.querySelectorAll('.topic').length).toBe(0);
  });

  it('unsubscribes and removes the topic from the list', () => {
    topicService.unsubscribe.mockReturnValue(of(undefined));
    el.querySelector<HTMLButtonElement>('.topic button')!.click();
    fixture.detectChanges();

    expect(topicService.unsubscribe).toHaveBeenCalledWith(1);
    const names = Array.from(el.querySelectorAll('.topic h3')).map((h) => h.textContent);
    expect(names).toEqual(['Angular']);
  });

  it('keeps the topic and shows an error when unsubscribing fails', () => {
    topicService.unsubscribe.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 0 })));
    el.querySelector<HTMLButtonElement>('.topic button')!.click();
    fixture.detectChanges();

    expect(el.querySelectorAll('.topic').length).toBe(2);
    expect(el.querySelector('.subscriptions .form-error')?.textContent).toContain('injoignable');
  });
});
