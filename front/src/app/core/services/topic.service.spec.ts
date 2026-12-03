import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { Topic } from '../models/topic.model';
import { TopicService } from './topic.service';

describe('TopicService', () => {
  let service: TopicService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(TopicService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('gets all the topics', () => {
    const topics: Topic[] = [{ id: 1, name: 'Java', description: 'JVM', subscribed: true }];
    let result: Topic[] | undefined;
    service.getAll().subscribe((t) => (result = t));

    const req = httpMock.expectOne('/api/topics');
    expect(req.request.method).toBe('GET');
    req.flush(topics);
    expect(result).toEqual(topics);
  });

  it('subscribes with POST /api/topics/{id}/subscription', () => {
    let done = false;
    service.subscribe(3).subscribe(() => (done = true));

    const req = httpMock.expectOne('/api/topics/3/subscription');
    expect(req.request.method).toBe('POST');
    req.flush(null, { status: 204, statusText: 'No Content' });
    expect(done).toBe(true);
  });

  it('unsubscribes with DELETE /api/topics/{id}/subscription', () => {
    service.unsubscribe(3).subscribe();

    const req = httpMock.expectOne('/api/topics/3/subscription');
    expect(req.request.method).toBe('DELETE');
    req.flush(null, { status: 204, statusText: 'No Content' });
  });
});
