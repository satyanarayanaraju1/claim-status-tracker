import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, expect, test, vi } from 'vitest';
import type { ClaimDetail } from './api';
import { ClaimPanel } from './ClaimPanel';
import { TrackerScreen } from './TrackerScreen';

const claim: ClaimDetail = {
  id: 'CLM-1002', customerName: 'Marcus T.', status: 'UNDER_ASSESSMENT', updatedAt: '2026-12-28T10:00:00Z',
  version: 0, trackingToken: 't', history: [], notifications: [],
  allowedTransitions: [
    { toStatus: 'APPROVED', noteRequired: false, notifiesCustomer: true },
    { toStatus: 'REJECTED', noteRequired: true, notifiesCustomer: true },
  ],
};

const reply = (status: number, body: unknown) => new Response(JSON.stringify(body), { status });

function panel(...replies: Response[]) {
  const fetch = vi.fn();
  replies.forEach((r) => fetch.mockResolvedValueOnce(r));
  vi.stubGlobal('fetch', fetch);
  render(<ClaimPanel claimId="CLM-1002" adjusters={[]} adjusterId="adj-1" onChanged={() => {}} />);
  return fetch;
}

async function choose(status: string) {
  fireEvent.change(await screen.findByLabelText('Move to'), { target: { value: status } });
}

const save = () => fireEvent.click(screen.getByRole('button', { name: 'Save status' }));

afterEach(() => { cleanup(); vi.unstubAllGlobals(); });

test('offers only the statuses the server allows', async () => {
  panel(reply(200, claim));
  await screen.findByLabelText('Move to');
  const options = [...(screen.getByLabelText('Move to') as HTMLSelectElement).options].map((o) => o.value);
  expect(options).toEqual(['', 'APPROVED', 'REJECTED']);
});

test('does not send a rejection without a reason', async () => {
  const fetch = panel(reply(200, claim));
  await choose('REJECTED');
  save();
  expect((await screen.findByRole('alert')).textContent).toContain('A note is required');
  expect(fetch).toHaveBeenCalledTimes(1);
});

test('on a conflict, says so and shows the current claim', async () => {
  const current = { ...claim, status: 'APPROVED', version: 1, allowedTransitions: [] };
  const fetch = panel(reply(200, claim), reply(409, { detail: 'stale', current }));
  await choose('REJECTED');
  fireEvent.change(screen.getByLabelText(/Note/), { target: { value: 'Not covered' } });
  save();

  expect((await screen.findByRole('alert')).textContent).toContain('Someone else changed this claim');
  expect(screen.getByText('This claim is closed.')).toBeTruthy();
  expect(JSON.parse(fetch.mock.calls[1][1].body).expectedVersion).toBe(0);
});

test('makes an undeliverable notification visible', async () => {
  panel(reply(200, { ...claim, notifications: [
    { id: 'n', status: 'AWAITING_DOCUMENTS', state: 'UNDELIVERABLE', attempts: 0 },
  ] }));
  expect(await screen.findByText('Cannot be delivered, contact the customer')).toBeTruthy();
});

test('keeps the last known status when the customer page cannot refresh', async () => {
  const tracking = { claimId: 'CLM-1002', status: 'APPROVED', headline: 'Your claim is approved',
    nextStep: 'Next', updatedAt: '2026-12-28T10:00:00Z', timeline: [] };
  vi.stubGlobal('fetch', vi.fn().mockResolvedValueOnce(reply(200, tracking)).mockRejectedValue(new Error('down')));
  render(<TrackerScreen token="t" />);
  await screen.findByText('Your claim is approved');

  fireEvent.focus(window);

  expect((await screen.findByRole('alert')).textContent).toContain('what we last knew');
  expect(screen.getByText('Your claim is approved')).toBeTruthy();
});
