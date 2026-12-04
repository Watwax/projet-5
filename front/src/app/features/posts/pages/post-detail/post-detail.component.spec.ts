import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Subject, of, throwError } from 'rxjs';

import { PostDetail } from '../../../../core/models/post.model';
import { PostService } from '../../../../core/services/post.service';
import { PostDetailComponent } from './post-detail.component';

const post: PostDetail = {
  id: 5,
  title: 'Les signals',
  content: 'Ligne 1\n<script>alert(1)</script>',
  createdAt: '2026-12-01T10:00:00',
  topicName: 'Angular',
  authorUsername: 'alice',
  comments: [{ id: 1, content: 'Premier', createdAt: '2026-12-01T11:00:00', authorUsername: 'bob' }],
};

describe('PostDetailComponent', () => {
  let fixture: ComponentFixture<PostDetailComponent>;
  let el: HTMLElement;
  const postService = { getById: jest.fn(), addComment: jest.fn() };

  async function create(): Promise<void> {
    await TestBed.configureTestingModule({
      imports: [PostDetailComponent],
      providers: [provideRouter([]), { provide: PostService, useValue: postService }],
    }).compileComponents();
    fixture = TestBed.createComponent(PostDetailComponent);
    fixture.componentRef.setInput('id', '5');
    el = fixture.nativeElement;
    fixture.detectChanges();
  }

  const textarea = () => el.querySelector<HTMLTextAreaElement>('#comment')!;
  const sendButton = () => el.querySelector<HTMLButtonElement>('.comment-form button')!;

  function typeComment(value: string): void {
    textarea().value = value;
    textarea().dispatchEvent(new Event('input'));
    fixture.detectChanges();
  }

  beforeEach(() => jest.clearAllMocks());

  it('shows topic, title, author, date, content (as text) and comments', async () => {
    postService.getById.mockReturnValue(of(post));
    await create();

    expect(postService.getById).toHaveBeenCalledWith(5);
    expect(el.querySelector('h1')?.textContent).toBe('Les signals');
    const meta = el.querySelector('article .meta')?.textContent;
    expect(meta).toContain('01/12/2026');
    expect(meta).toContain('alice');
    expect(meta).toContain('Angular');
    // User content is interpolated, never interpreted as HTML.
    expect(el.querySelector('article .content')?.textContent).toContain('<script>alert(1)</script>');
    expect(el.querySelector('article script')).toBeNull();
    expect(el.querySelectorAll('.comment').length).toBe(1);
    expect(el.querySelector('.comment')?.textContent).toContain('bob');
  });

  it('adds a comment to the list and clears the form', async () => {
    postService.getById.mockReturnValue(of(post));
    postService.addComment.mockReturnValue(
      of({ id: 2, content: 'Super article', createdAt: '2026-12-01T12:00:00', authorUsername: 'carol' }),
    );
    await create();
    expect(sendButton().disabled).toBe(true);

    typeComment('Super article');
    expect(sendButton().disabled).toBe(false);
    el.querySelector('.comment-form')!.dispatchEvent(new Event('submit'));
    fixture.detectChanges();

    expect(postService.addComment).toHaveBeenCalledWith(5, { content: 'Super article' });
    const comments = el.querySelectorAll('.comment');
    expect(comments.length).toBe(2);
    expect(comments[1].textContent).toContain('carol');
    expect(textarea().value).toBe('');
  });

  it('does not send a blank comment', async () => {
    postService.getById.mockReturnValue(of(post));
    await create();

    typeComment('   ');
    expect(sendButton().disabled).toBe(true);
  });

  it('does not send an empty comment, even if submitted', async () => {
    postService.getById.mockReturnValue(of(post));
    await create();

    el.querySelector('.comment-form')!.dispatchEvent(new Event('submit'));

    expect(postService.addComment).not.toHaveBeenCalled();
  });

  it('sends the comment only once on a double submit', async () => {
    postService.getById.mockReturnValue(of(post));
    postService.addComment.mockReturnValue(new Subject());
    await create();

    typeComment('Un avis');
    el.querySelector('.comment-form')!.dispatchEvent(new Event('submit'));
    el.querySelector('.comment-form')!.dispatchEvent(new Event('submit'));
    fixture.detectChanges();

    expect(postService.addComment).toHaveBeenCalledTimes(1);
    expect(sendButton().disabled).toBe(true);
  });

  it('shows the error when the comment is refused', async () => {
    postService.getById.mockReturnValue(of(post));
    postService.addComment.mockReturnValue(
      throwError(() => new HttpErrorResponse({ status: 404, error: { detail: 'Article introuvable' } })),
    );
    await create();

    typeComment('Un avis');
    el.querySelector('.comment-form')!.dispatchEvent(new Event('submit'));
    fixture.detectChanges();

    expect(el.querySelector('.form-error')?.textContent).toContain('Article introuvable');
    expect(textarea().value).toBe('Un avis');
  });

  it('shows the error when the post does not exist', async () => {
    postService.getById.mockReturnValue(
      throwError(() => new HttpErrorResponse({ status: 404, error: { detail: 'Article introuvable' } })),
    );
    await create();

    expect(el.querySelector('.form-error')?.textContent).toContain('Article introuvable');
    expect(el.querySelector('article')).toBeNull();
  });
});
