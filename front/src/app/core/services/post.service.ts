import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import {
  CreateCommentRequest,
  CreatePostRequest,
  Post,
  PostComment,
  PostDetail,
  SortOrder,
} from '../models/post.model';

/** Feed, posts and comments. */
@Injectable({ providedIn: 'root' })
export class PostService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/posts';

  /** `GET /api/posts`: posts of the subscribed topics, sorted by date. */
  getFeed(sort: SortOrder): Observable<Post[]> {
    return this.http.get<Post[]>(this.baseUrl, { params: new HttpParams().set('sort', sort) });
  }

  /** `GET /api/posts/{id}`: a post with its comments (oldest first). */
  getById(id: number): Observable<PostDetail> {
    return this.http.get<PostDetail>(`${this.baseUrl}/${id}`);
  }

  /** `POST /api/posts`: creates a post; author and date are set by the API. */
  create(request: CreatePostRequest): Observable<Post> {
    return this.http.post<Post>(this.baseUrl, request);
  }

  /** `POST /api/posts/{id}/comments`: adds a comment to a post. */
  addComment(postId: number, request: CreateCommentRequest): Observable<PostComment> {
    return this.http.post<PostComment>(`${this.baseUrl}/${postId}/comments`, request);
  }
}
