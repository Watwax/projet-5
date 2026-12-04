import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { Topic } from '../models/topic.model';

/** Topics and subscriptions of the current user. */
@Injectable({ providedIn: 'root' })
export class TopicService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/topics';

  /** `GET /api/topics`: every topic, with whether the current user follows it. */
  getAll(): Observable<Topic[]> {
    return this.http.get<Topic[]>(this.baseUrl);
  }

  /** `POST /api/topics/{id}/subscription`: subscribes (idempotent). */
  subscribe(topicId: number): Observable<void> {
    return this.http.post<void>(`${this.baseUrl}/${topicId}/subscription`, null);
  }

  /** `DELETE /api/topics/{id}/subscription`: unsubscribes (idempotent). */
  unsubscribe(topicId: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${topicId}/subscription`);
  }
}
