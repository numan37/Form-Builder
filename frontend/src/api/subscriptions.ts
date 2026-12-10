export interface SavedView {
  id: string;
  userId: string;
  name: string;
  filterDsl: unknown;
  createdAt: string;
}

export interface Subscription {
  id: string;
  targetUrl: string;
  secret: string;
  eventTypes: unknown;
  fieldAllowlist: unknown;
  active: boolean;
}
