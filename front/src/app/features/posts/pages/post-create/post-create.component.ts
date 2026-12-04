import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';

import { Topic } from '../../../../core/models/topic.model';
import { PostService } from '../../../../core/services/post.service';
import { TopicService } from '../../../../core/services/topic.service';
import { apiErrorMessage } from '../../../../core/utils/api-error';
import { BackLinkComponent } from '../../../../shared/components/back-link/back-link.component';

/** Same limit as the API (CreatePostRequest). */
export const POST_TITLE_MAX_LENGTH = 255;
/** Same limit as the API (CreatePostRequest). */
export const POST_CONTENT_MAX_LENGTH = 10000;

/** Form to write a post: topic, title and content. The author and the date are set by the server. */
@Component({
  selector: 'app-post-create',
  templateUrl: './post-create.component.html',
  styleUrls: ['./post-create.component.css'],
  imports: [ReactiveFormsModule, BackLinkComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PostCreateComponent {
  private readonly postService = inject(PostService);
  private readonly router = inject(Router);

  protected readonly titleMax = POST_TITLE_MAX_LENGTH;
  protected readonly contentMax = POST_CONTENT_MAX_LENGTH;
  protected readonly topics = signal<Topic[]>([]);
  protected readonly submitting = signal(false);
  protected readonly errorMessage = signal<string | null>(null);

  private readonly fb = inject(FormBuilder).nonNullable;
  protected readonly form = this.fb.group({
    topicId: this.fb.control<number | null>(null, Validators.required),
    title: ['', [Validators.required, Validators.maxLength(POST_TITLE_MAX_LENGTH), Validators.pattern(/\S/)]],
    content: ['', [Validators.required, Validators.maxLength(POST_CONTENT_MAX_LENGTH), Validators.pattern(/\S/)]],
  });

  /** Loads every topic for the select (a post can be written in any topic). */
  constructor() {
    inject(TopicService)
      .getAll()
      .pipe(takeUntilDestroyed())
      .subscribe({
        next: (topics) => this.topics.set(topics),
        error: (error: unknown) => this.errorMessage.set(apiErrorMessage(error, 'Impossible de charger les thèmes.')),
      });
  }

  /** Creates the post, then opens its page. */
  protected submit(): void {
    const { topicId, title, content } = this.form.getRawValue();
    if (this.form.invalid || topicId === null || this.submitting()) {
      return;
    }
    this.submitting.set(true);
    this.errorMessage.set(null);
    this.postService.create({ topicId, title, content }).subscribe({
      next: (post) => this.router.navigate(['/posts', post.id]),
      error: (error: unknown) => {
        this.errorMessage.set(apiErrorMessage(error));
        this.submitting.set(false);
      },
    });
  }
}
