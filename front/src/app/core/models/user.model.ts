import { Topic } from './topic.model';

/** Profile of the current user (mirror of UserProfileDto). */
export interface UserProfile {
  id: number;
  email: string;
  username: string;
  subscriptions: Topic[];
}

/** Body of PUT /api/users/me (mirror of UpdateProfileRequest): a null password keeps the current one. */
export interface UpdateProfileRequest {
  email: string;
  username: string;
  password: string | null;
}
