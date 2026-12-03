/** A topic as seen by the current user (mirror of TopicDto). */
export interface Topic {
  id: number;
  name: string;
  description: string;
  subscribed: boolean;
}
