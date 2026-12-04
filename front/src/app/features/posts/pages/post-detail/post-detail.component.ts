import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, DestroyRef, OnInit, inject, input, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';

import { PostDetail } from '../../../../core/models/post.model';
import { PostService } from '../../../../core/services/post.service';
import { apiErrorMessage } from '../../../../core/utils/api-error';
import { BackLinkComponent } from '../../../../shared/components/back-link/back-link.component';

/** Same limit as the API (CreateCommentRequest). */
export const COMMENT_MAX_LENGTH = 2000;

/** A post (topic, title, author, date, content), its comments and the form to add one. */
@Component({
  selector: 'app-post-detail',
  templateUrl: './post-detail.component.html',
  styleUrls: ['./post-detail.component.css'],
  imports: [ReactiveFormsModule, DatePipe, BackLinkComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PostDetailComponent implements OnInit {
  private readonly postService = inject(PostService);
  private readonly destroyRef = inject(DestroyRef);

  /** Route parameter :id (bound by withComponentInputBinding). */
  readonly id = input.required<string>();

  protected readonly commentMax = COMMENT_MAX_LENGTH;
  protected readonly post = signal<PostDetail | null>(null);
  protected readonly loadError = signal<string | null>(null);
  protected readonly commentError = signal<string | null>(null);
  protected readonly submitting = signal(false);

  protected readonly commentForm = inject(FormBuilder).nonNullable.group({
    content: ['', [Validators.required, Validators.maxLength(COMMENT_MAX_LENGTH), Validators.pattern(/\S/)]],
  });

  /** Loads the post in ngOnInit: the :id input is not set yet in the constructor. */
  ngOnInit(): void {
    this.postService
      .getById(Number(this.id()))
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (post) => this.post.set(post),
        error: (error: unknown) => this.loadError.set(apiErrorMessage(error, 'Impossible de charger l’article.')),
      });
  }

  /** Sends the comment and appends the server's answer (author and date set by the API) to the list. */
  protected addComment(): void {
    const post = this.post();
    if (!post || this.commentForm.invalid || this.submitting()) {
      return;
    }
    this.submitting.set(true);
    this.commentError.set(null);
    this.postService.addComment(post.id, this.commentForm.getRawValue()).subscribe({
      next: (comment) => {
        this.post.set({ ...post, comments: [...post.comments, comment] });
        this.commentForm.reset();
        this.submitting.set(false);
      },
      error: (error: unknown) => {
        this.commentError.set(apiErrorMessage(error));
        this.submitting.set(false);
      },
    });
  }
}
