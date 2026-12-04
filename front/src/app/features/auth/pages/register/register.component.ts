import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';

import { AuthLayoutComponent } from '../../components/auth-layout/auth-layout.component';
import { LOGGED_IN_HOME } from '../../../../core/guards/auth.guard';
import { AuthService } from '../../../../core/services/auth.service';
import { apiErrorMessage } from '../../../../core/utils/api-error';
import {
  EMAIL_VALIDATORS,
  PASSWORD_RULE_MESSAGE,
  PASSWORD_VALIDATORS,
  USERNAME_VALIDATORS,
} from '../../../../core/validators/password.validator';

/** Registration form (same rules as the API); the user is logged in right after. */
@Component({
  selector: 'app-register',
  templateUrl: './register.component.html',
  imports: [ReactiveFormsModule, AuthLayoutComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class RegisterComponent {
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  protected readonly passwordRule = PASSWORD_RULE_MESSAGE;
  protected readonly submitting = signal(false);
  protected readonly errorMessage = signal<string | null>(null);

  protected readonly form = inject(FormBuilder).nonNullable.group({
    username: ['', USERNAME_VALIDATORS],
    email: ['', EMAIL_VALIDATORS],
    password: ['', [Validators.required, ...PASSWORD_VALIDATORS]],
  });

  /** Creates the account (ignored while invalid or already sending); the API error is shown on failure. */
  protected submit(): void {
    if (this.form.invalid || this.submitting()) {
      return;
    }
    this.submitting.set(true);
    this.errorMessage.set(null);
    this.authService.register(this.form.getRawValue()).subscribe({
      next: () => this.router.navigateByUrl(LOGGED_IN_HOME),
      error: (error: unknown) => {
        this.errorMessage.set(apiErrorMessage(error));
        this.submitting.set(false);
      },
    });
  }
}
