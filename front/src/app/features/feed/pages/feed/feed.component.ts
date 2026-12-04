import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { BehaviorSubject, catchError, of, switchMap, tap } from 'rxjs';

import { Post, SortOrder } from '../../../../core/models/post.model';
import { PostService } from '../../../../core/services/post.service';
import { apiErrorMessage } from '../../../../core/utils/api-error';

/** Home page once logged in: posts of the followed topics, newest first by default. */
@Component({
  selector: 'app-feed',
  templateUrl: './feed.component.html',
  styleUrls: ['./feed.component.css'],
  imports: [RouterLink, DatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class FeedComponent {
  private readonly postService = inject(PostService);

  protected readonly sort = signal<SortOrder>('desc');
  protected readonly posts = signal<Post[]>([]);
  protected readonly loading = signal(true);
  protected readonly errorMessage = signal<string | null>(null);

  /** switchMap drops the answer of a previous sort if the user toggles quickly. */
  private readonly sortChanges = new BehaviorSubject<SortOrder>(this.sort());

  /** Reloads the feed each time the sort order changes (and once at start). */
  constructor() {
    this.sortChanges
      .pipe(
        tap(() => {
          this.loading.set(true);
          this.errorMessage.set(null);
        }),
        switchMap((sort) =>
          this.postService.getFeed(sort).pipe(
            catchError((error: unknown) => {
              this.errorMessage.set(apiErrorMessage(error, 'Impossible de charger le fil d’actualité.'));
              return of(null);
            }),
          ),
        ),
        takeUntilDestroyed(),
      )
      .subscribe((posts) => {
        if (posts) {
          this.posts.set(posts);
        }
        this.loading.set(false);
      });
  }

  /** Switches between newest first and oldest first. */
  protected toggleSort(): void {
    this.sort.update((sort) => (sort === 'desc' ? 'asc' : 'desc'));
    this.sortChanges.next(this.sort());
  }
}
