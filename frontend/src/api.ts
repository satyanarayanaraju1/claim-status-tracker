// Types mirror docs/openapi.yaml. Status is a plain string so a new one does not break the screen.
export type Status = string;

export interface Adjuster { id: string; name: string }
export interface ClaimSummary { id: string; customerName: string; status: Status; updatedAt: string }
export interface Transition { toStatus: Status; noteRequired: boolean; notifiesCustomer: boolean }
export interface HistoryEntry {
  fromStatus?: Status; toStatus: Status; note?: string; changedBy: string; changedAt: string;
}
export interface Notification {
  id: string; status: Status; channel?: string; state: string; attempts: number; lastError?: string;
}
export interface ClaimDetail extends ClaimSummary {
  version: number; trackingToken: string; allowedTransitions: Transition[];
  history: HistoryEntry[]; notifications: Notification[];
}
export interface Tracking {
  claimId: string; status: Status; headline: string; nextStep: string; customerNote?: string;
  updatedAt: string; timeline: { status: Status; label: string; at: string }[];
}

export class ApiError extends Error {
  constructor(public status: number, message: string, public current?: ClaimDetail) {
    super(message);
  }
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  let response: Response;
  try {
    // no-cache: always revalidate, so the browser sends If-None-Match and unchanged data costs a 304.
    response = await fetch(path, { cache: 'no-cache', signal: AbortSignal.timeout(10_000), ...init });
  } catch {
    throw new ApiError(0, 'Cannot reach the server.');
  }
  if (!response.ok) {
    const problem = await response.json().catch(() => ({}));
    throw new ApiError(response.status, problem.detail ?? 'Something went wrong.', problem.current);
  }
  return response.json();
}

export const getAdjusters = () => request<Adjuster[]>('/api/adjusters');

export const searchClaims = (q: string, status: string) =>
  request<ClaimSummary[]>(`/api/claims?${new URLSearchParams({ q, status })}`);

export const getClaim = (id: string) => request<ClaimDetail>(`/api/claims/${encodeURIComponent(id)}`);

export const changeStatus = (
  id: string, adjusterId: string, toStatus: Status, expectedVersion: number, note: string,
) =>
  request<ClaimDetail>(`/api/claims/${encodeURIComponent(id)}/status`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'X-Adjuster-Id': adjusterId },
    body: JSON.stringify({ toStatus, expectedVersion, note }),
  });

export const getTracking = (token: string) => request<Tracking>(`/api/track/${encodeURIComponent(token)}`);

export const label = (status: string) =>
  status.charAt(0) + status.slice(1).toLowerCase().replaceAll('_', ' ');

export const when = (iso: string) =>
  new Date(iso).toLocaleString(undefined, { dateStyle: 'medium', timeStyle: 'short' });
