/** Feed sort order (query parameter of GET /api/posts). */
export type SortOrder = 'desc' | 'asc';

/** A post of the feed (mirror of PostDto). Dates are ISO strings. */
export interface Post {
  id: number;
  title: string;
  content: string;
  createdAt: string;
  topicName: string;
  authorUsername: string;
}

/** A comment of a post (mirror of CommentDto). */
export interface PostComment {
  id: number;
  content: string;
  createdAt: string;
  authorUsername: string;
}

/** A post with its comments (mirror of PostDetailDto). */
export interface PostDetail extends Post {
  comments: PostComment[];
}

/** Body of POST /api/posts (mirror of CreatePostRequest): no author nor date, set by the server. */
export interface CreatePostRequest {
  topicId: number;
  title: string;
  content: string;
}

/** Body of POST /api/posts/{id}/comments (mirror of CreateCommentRequest). */
export interface CreateCommentRequest {
  content: string;
}
