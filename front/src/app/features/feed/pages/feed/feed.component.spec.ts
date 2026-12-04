import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';

import { Post } from '../../../../core/models/post.model';
import { PostService } from '../../../../core/services/post.service';
import { FeedComponent } from './feed.component';

const posts: Post[] = [
  { id: 2, title: 'Récent', content: 'B', createdAt: '2026-12-02T10:00:00', topicName: 'Java', authorUsername: 'bob' },
  { id: 1, title: 'Ancien', content: 'A', createdAt: '2026-12-01T10:00:00', topicName: 'Spring', authorUsername: 'alice' },
];

describe('FeedComponent', () => {
  let fixture: ComponentFixture<FeedComponent>;
  let el: HTMLElement;
  const postService = { getFeed: jest.fn() };

  async function create(): Promise<void> {
    await TestBed.configureTestingModule({
      imports: [FeedComponent],
      providers: [provideRouter([]), { provide: PostService, useValue: postService }],
    }).compileComponents();
    fixture = TestBed.createComponent(FeedComponent);
    el = fixture.nativeElement;
    fixture.detectChanges();
  }

  beforeEach(() => jest.clearAllMocks());

  it('loads the feed newest first and links each post to its page', async () => {
    postService.getFeed.mockReturnValue(of(posts));
    await create();

    expect(postService.getFeed).toHaveBeenCalledWith('desc');
    const items = el.querySelectorAll('li.post');
    expect(items.length).toBe(2);
    const link = items[0].querySelector('h2 a.post-link')!;
    expect(link.textContent).toBe('Récent');
    expect(link.getAttribute('href')).toBe('/posts/2');
    expect(items[0].querySelector('time')?.textContent).toBe('02/12/2026');
    expect(items[0].textContent).toContain('bob');
    expect(el.querySelector('a.btn-primary')?.getAttribute('href')).toBe('/posts/new');
  });

  it('toggles the sort order and reloads the feed', async () => {
    postService.getFeed.mockReturnValue(of(posts));
    await create();
    const sortButton = el.querySelector<HTMLButtonElement>('button.sort')!;
    expect(sortButton.textContent).toContain('Trier par');
    expect(sortButton.getAttribute('aria-label')).toContain('plus récents d’abord');

    postService.getFeed.mockReturnValue(of([...posts].reverse()));
    sortButton.click();
    fixture.detectChanges();

    expect(postService.getFeed).toHaveBeenLastCalledWith('asc');
    expect(sortButton.getAttribute('aria-label')).toContain('plus anciens d’abord');
    expect(sortButton.querySelector('svg')?.classList).toContain('asc');
    expect(el.querySelector('li.post h2')?.textContent?.trim()).toBe('Ancien');

    sortButton.click();
    fixture.detectChanges();
    expect(postService.getFeed).toHaveBeenLastCalledWith('desc');
  });

  it('shows a message when the feed is empty', async () => {
    postService.getFeed.mockReturnValue(of([]));
    await create();

    expect(el.querySelector('.empty')?.textContent).toContain('Aucun article');
  });

  it('shows the API error', async () => {
    postService.getFeed.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 0 })));
    await create();

    expect(el.querySelector('.form-error')?.textContent).toContain('Le serveur est injoignable.');
    expect(el.querySelectorAll('a.post').length).toBe(0);
  });
});
