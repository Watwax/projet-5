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

  getFeed(sort: SortOrder): Observable<Post[]> {
    return this.http.get<Post[]>(this.baseUrl, { params: new HttpParams().set('sort', sort) });
  }

  getById(id: number): Observable<PostDetail> {
    return this.http.get<PostDetail>(`${this.baseUrl}/${id}`);
  }

  create(request: CreatePostRequest): Observable<Post> {
    return this.http.post<Post>(this.baseUrl, request);
  }

  addComment(postId: number, request: CreateCommentRequest): Observable<PostComment> {
    return this.http.post<PostComment>(`${this.baseUrl}/${postId}/comments`, request);
  }
}
