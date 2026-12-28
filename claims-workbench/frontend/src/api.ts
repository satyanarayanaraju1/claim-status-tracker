// Types mirror docs/openapi.yaml and the backend's response records.
export interface Adjuster { id: string; name: string }
export interface ClaimSummary {
  id: string; claimantName: string; market: string; line: string; status: string; currency: string;
  outstanding: number; nextActionDue: string | null; overdue: boolean; daysOpen: number;
}
export interface ClaimDetail {
  summary: ClaimSummary; version: number; description: string; incidentDate: string;
  claimantEmail: string | null; claimantPhone: string | null;
  policy: { number: string; product: string; sumInsured: number; validFrom: string; validTo: string };
  reserve: number; paid: number; repairerName: string | null;
  allowedTransitions: { toStatus: string; noteRequired: boolean }[];
  events: { type: string; detail: string; actor: string; at: string }[];
  documents: { id: string; fileName: string; sizeBytes: number; uploadedBy: string; uploadedAt: string }[];
  messages: { id: string; body: string; sentBy: string; state: string; attempts: number;
    lastError: string | null; createdAt: string }[];
}
export interface Exposure {
  market: string; currency: string; openClaims: number; reserved: number; paid: number; outstanding: number;
}

export class ApiError extends Error {
  constructor(public status: number, message: string) {
    super(message);
  }
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  let response: Response;
  try {
    response = await fetch(path, { signal: AbortSignal.timeout(20_000), ...init });
  } catch {
    throw new ApiError(0, 'Cannot reach the server.');
  }
  if (!response.ok) {
    const problem = await response.json().catch(() => ({}));
    throw new ApiError(response.status, problem.detail ?? 'Something went wrong.');
  }
  return response.json();
}

const claimPath = (id: string) => `/api/claims/${encodeURIComponent(id)}`;

const send = (method: string, path: string, adjuster: string, body?: unknown) =>
  request<ClaimDetail>(path, {
    method,
    headers: { 'Content-Type': 'application/json', 'X-Adjuster-Id': adjuster },
    body: body === undefined ? undefined : JSON.stringify(body),
  });

export const api = {
  adjusters: () => request<Adjuster[]>('/api/adjusters'),
  caseload: (filters: Record<string, string>) =>
    request<ClaimSummary[]>(`/api/claims?${new URLSearchParams(filters)}`),
  exposure: (assignee: string) => request<Exposure[]>(`/api/exposure?${new URLSearchParams({ assignee })}`),
  claim: (id: string) => request<ClaimDetail>(claimPath(id)),
  changeStatus: (id: string, who: string, toStatus: string, expectedVersion: number, note: string) =>
    send('POST', `${claimPath(id)}/status`, who, { toStatus, expectedVersion, note }),
  changeReserve: (id: string, who: string, amount: number, expectedVersion: number, reason: string) =>
    send('PUT', `${claimPath(id)}/reserve`, who, { amount, expectedVersion, reason }),
  upload: (id: string, who: string, file: File) => {
    const form = new FormData();
    form.append('file', file);
    return request<ClaimDetail>(`${claimPath(id)}/documents`,
      { method: 'POST', headers: { 'X-Adjuster-Id': who }, body: form });
  },
  documentUrl: (id: string, documentId: string) => `${claimPath(id)}/documents/${documentId}`,
  sendMessage: (id: string, who: string, messageId: string, body: string) =>
    send('POST', `${claimPath(id)}/messages`, who, { id: messageId, body }),
  retryMessage: (id: string, who: string, messageId: string) =>
    send('POST', `${claimPath(id)}/messages/${messageId}/retry`, who),
};

export const label = (value: string) =>
  value.charAt(0) + value.slice(1).toLowerCase().replaceAll('_', ' ');

export const money = (amount: number, currency: string) =>
  new Intl.NumberFormat(undefined, { style: 'currency', currency, maximumFractionDigits: 0 }).format(amount);

export const when = (iso: string) =>
  new Date(iso).toLocaleString(undefined, { dateStyle: 'medium', timeStyle: 'short' });
