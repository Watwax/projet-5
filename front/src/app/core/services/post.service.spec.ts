import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { Post, PostComment, PostDetail } from '../models/post.model';
import { PostService } from './post.service';

const post: Post = {
  id: 7,
  title: 'Titre',
  content: 'Contenu',
  createdAt: '2026-12-01T10:00:00',
  topicName: 'Java',
  authorUsername: 'alice',
};

describe('PostService', () => {
  let service: PostService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(PostService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it.each(['desc', 'asc'] as const)('gets the feed sorted %s', (sort) => {
    let result: Post[] | undefined;
    service.getFeed(sort).subscribe((p) => (result = p));

    const req = httpMock.expectOne((r) => r.url === '/api/posts');
    expect(req.request.method).toBe('GET');
    expect(req.request.params.get('sort')).toBe(sort);
    req.flush([post]);
    expect(result).toEqual([post]);
  });

  it('gets one post with its comments', () => {
    const detail: PostDetail = { ...post, comments: [] };
    let result: PostDetail | undefined;
    service.getById(7).subscribe((p) => (result = p));

    const req = httpMock.expectOne('/api/posts/7');
    expect(req.request.method).toBe('GET');
    req.flush(detail);
    expect(result).toEqual(detail);
  });

  it('creates a post without author nor date', () => {
    const body = { topicId: 1, title: 'Titre', content: 'Contenu' };
    let result: Post | undefined;
    service.create(body).subscribe((p) => (result = p));

    const req = httpMock.expectOne('/api/posts');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(body);
    req.flush(post, { status: 201, statusText: 'Created' });
    expect(result).toEqual(post);
  });

  it('adds a comment to a post', () => {
    const comment: PostComment = { id: 2, content: 'Bravo', createdAt: '2026-12-01T11:00:00', authorUsername: 'bob' };
    let result: PostComment | undefined;
    service.addComment(7, { content: 'Bravo' }).subscribe((c) => (result = c));

    const req = httpMock.expectOne('/api/posts/7/comments');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ content: 'Bravo' });
    req.flush(comment, { status: 201, statusText: 'Created' });
    expect(result).toEqual(comment);
  });
});
