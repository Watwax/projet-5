import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';

import { Topic } from '../../../../core/models/topic.model';
import { UserProfile } from '../../../../core/models/user.model';
import { TopicService } from '../../../../core/services/topic.service';
import { UserService } from '../../../../core/services/user.service';
import { apiErrorMessage } from '../../../../core/utils/api-error';
import {
  PASSWORD_MAX_LENGTH,
  PASSWORD_PATTERN,
  PASSWORD_RULE_MESSAGE,
  USERNAME_PATTERN,
} from '../../../../core/validators/password.validator';

/** Profile page: edit email, username and password; list of subscriptions with "Se désabonner". */
@Component({
  selector: 'app-profile',
  templateUrl: './profile.component.html',
  styleUrls: ['./profile.component.css'],
  imports: [ReactiveFormsModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ProfileComponent {
  private readonly userService = inject(UserService);
  private readonly topicService = inject(TopicService);

  protected readonly passwordRule = PASSWORD_RULE_MESSAGE;
  protected readonly subscriptions = signal<Topic[]>([]);
  protected readonly loading = signal(true);
  protected readonly saving = signal(false);
  protected readonly errorMessage = signal<string | null>(null);
  protected readonly successMessage = signal<string | null>(null);
  protected readonly subscriptionError = signal<string | null>(null);

  /** The password is optional here: left empty, it is not changed. */
  protected readonly form = inject(FormBuilder).nonNullable.group({
    username: ['', [Validators.required, Validators.minLength(3), Validators.maxLength(50), Validators.pattern(USERNAME_PATTERN)]],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(255)]],
    password: ['', [Validators.pattern(PASSWORD_PATTERN), Validators.maxLength(PASSWORD_MAX_LENGTH)]],
  });

  constructor() {
    this.userService
      .getProfile()
      .pipe(takeUntilDestroyed())
      .subscribe({
        next: (profile) => {
          this.show(profile);
          this.loading.set(false);
        },
        error: (error: unknown) => {
          this.errorMessage.set(apiErrorMessage(error, 'Impossible de charger le profil.'));
          this.loading.set(false);
        },
      });
  }

  protected save(): void {
    if (this.form.invalid || this.saving()) {
      return;
    }
    const { email, username, password } = this.form.getRawValue();
    this.saving.set(true);
    this.errorMessage.set(null);
    this.successMessage.set(null);
    this.userService.updateProfile({ email, username, password: password === '' ? null : password }).subscribe({
      next: (profile) => {
        this.show(profile);
        this.successMessage.set('Profil mis à jour.');
        this.saving.set(false);
      },
      error: (error: unknown) => {
        this.errorMessage.set(apiErrorMessage(error));
        this.saving.set(false);
      },
    });
  }

  protected unsubscribe(topic: Topic): void {
    this.subscriptionError.set(null);
    this.topicService.unsubscribe(topic.id).subscribe({
      next: () => this.subscriptions.update((topics) => topics.filter((t) => t.id !== topic.id)),
      error: (error: unknown) =>
        this.subscriptionError.set(apiErrorMessage(error, 'Le désabonnement a échoué, veuillez réessayer.')),
    });
  }

  private show(profile: UserProfile): void {
    this.form.reset({ email: profile.email, username: profile.username, password: '' });
    this.subscriptions.set(profile.subscriptions);
  }
}
