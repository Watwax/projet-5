import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';

import { Topic } from '../../../../core/models/topic.model';
import { TopicService } from '../../../../core/services/topic.service';
import { apiErrorMessage } from '../../../../core/utils/api-error';

/** Every topic, with a button to subscribe (disabled and reading "Déjà abonné" once subscribed). */
@Component({
  selector: 'app-topic-list',
  templateUrl: './topic-list.component.html',
  styleUrls: ['./topic-list.component.css'],
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class TopicListComponent {
  private readonly topicService = inject(TopicService);

  protected readonly topics = signal<Topic[]>([]);
  protected readonly loading = signal(true);
  protected readonly errorMessage = signal<string | null>(null);
  /** Ids of the topics whose subscription request is in progress. */
  protected readonly pending = signal<ReadonlySet<number>>(new Set());

  /** Loads every topic with its subscription state. */
  constructor() {
    this.topicService
      .getAll()
      .pipe(takeUntilDestroyed())
      .subscribe({
        next: (topics) => {
          this.topics.set(topics);
          this.loading.set(false);
        },
        error: (error: unknown) => {
          this.errorMessage.set(apiErrorMessage(error, 'Impossible de charger les thèmes.'));
          this.loading.set(false);
        },
      });
  }

  /** Subscribes to a topic (one request at a time per topic); the button then reads "Déjà abonné". */
  protected subscribe(topic: Topic): void {
    if (topic.subscribed || this.pending().has(topic.id)) {
      return;
    }
    this.setPending(topic.id, true);
    this.errorMessage.set(null);
    this.topicService.subscribe(topic.id).subscribe({
      next: () => {
        this.topics.update((topics) => topics.map((t) => (t.id === topic.id ? { ...t, subscribed: true } : t)));
        this.setPending(topic.id, false);
      },
      error: (error: unknown) => {
        this.errorMessage.set(apiErrorMessage(error, 'L’abonnement a échoué, veuillez réessayer.'));
        this.setPending(topic.id, false);
      },
    });
  }

  /** Adds or removes a topic from the in-progress set (a new Set, so that the signal notifies). */
  private setPending(id: number, pending: boolean): void {
    this.pending.update((ids) => {
      const next = new Set(ids);
      if (pending) {
        next.add(id);
      } else {
        next.delete(id);
      }
      return next;
    });
  }
}
