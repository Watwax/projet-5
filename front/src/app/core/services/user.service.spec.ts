import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { UserProfile } from '../models/user.model';
import { UserService } from './user.service';

const profile: UserProfile = { id: 1, email: 'alice@test.fr', username: 'alice', subscriptions: [] };

describe('UserService', () => {
  let service: UserService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(UserService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('gets the profile', () => {
    let result: UserProfile | undefined;
    service.getProfile().subscribe((p) => (result = p));

    const req = httpMock.expectOne('/api/users/me');
    expect(req.request.method).toBe('GET');
    req.flush(profile);
    expect(result).toEqual(profile);
  });

  it('updates the profile with PUT', () => {
    const body = { email: 'new@test.fr', username: 'alice', password: null };
    let result: UserProfile | undefined;
    service.updateProfile(body).subscribe((p) => (result = p));

    const req = httpMock.expectOne('/api/users/me');
    expect(req.request.method).toBe('PUT');
    expect(req.request.body).toEqual(body);
    req.flush({ ...profile, email: 'new@test.fr' });
    expect(result?.email).toBe('new@test.fr');
  });
});
