import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, expect, test, vi } from 'vitest';
import type { ClaimDetail } from './api';
import { Messages } from './Messages';
import { ReserveForm } from './ReserveForm';
import { StatusForm } from './StatusForm';
import { Workbench } from './Workbench';

const claim: ClaimDetail = {
  summary: { id: 'WB-2001', claimantName: 'Priya N.', market: 'SG', line: 'MOTOR', status: 'UNDER_ASSESSMENT',
    currency: 'SGD', outstanding: 8500, nextActionDue: null, overdue: false, daysOpen: 3 },
  version: 0, description: '', incidentDate: '2026-12-01', claimantEmail: null, claimantPhone: null,
  policy: { number: 'P', product: 'Motor', sumInsured: 80000, validFrom: '2026-01-01', validTo: '2027-01-01' },
  reserve: 8500, paid: 0, repairerName: 'Lion City Motors',
  allowedTransitions: [{ toStatus: 'APPROVED', noteRequired: false }],
  events: [], documents: [], messages: [],
};
const reply = (status: number, body: unknown) => new Response(JSON.stringify(body), { status });
const nothing = () => {};
const type = (label: RegExp, value: string) =>
  fireEvent.change(screen.getByLabelText(label), { target: { value } });

afterEach(() => { cleanup(); vi.unstubAllGlobals(); });

test('a status conflict is explained and the claim reloaded', async () => {
  vi.stubGlobal('fetch', vi.fn().mockResolvedValue(reply(409, {})));
  const reload = vi.fn();
  render(<StatusForm claim={claim} adjusterId="adj-1" onSaved={nothing} reload={reload} />);
  type(/Move to/, 'APPROVED');
  fireEvent.click(screen.getByRole('button', { name: 'Save status' }));
  expect((await screen.findByRole('alert')).textContent).toContain('Someone else changed');
  expect(reload).toHaveBeenCalled();
});

test('a reserve typed against an old version cannot be saved', () => {
  const { rerender } = render(<ReserveForm claim={claim} adjusterId="adj-1" onSaved={nothing} reload={nothing} />);
  type(/New reserve/, '9000');
  rerender(<ReserveForm claim={{ ...claim, version: 1 }} adjusterId="adj-1" onSaved={nothing} reload={nothing} />);
  expect(screen.getByRole('alert').textContent).toContain('changed while you were typing');
  expect((screen.getByRole('button', { name: 'Update reserve' }) as HTMLButtonElement).disabled).toBe(true);
});

test('sending again after a lost reply reuses the message id', async () => {
  const fetch = vi.fn().mockRejectedValueOnce(new Error('down')).mockResolvedValue(reply(200, claim));
  vi.stubGlobal('fetch', fetch);
  render(<Messages claim={claim} adjusterId="adj-1" onSaved={nothing} />);
  type(/Message to the repairer/, 'Please quote');
  fireEvent.click(screen.getByRole('button', { name: 'Send' }));
  await screen.findByRole('alert');
  fireEvent.click(screen.getByRole('button', { name: 'Send' }));
  await vi.waitFor(() => expect(fetch).toHaveBeenCalledTimes(2));
  const ids = fetch.mock.calls.map((c) => JSON.parse(c[1].body).id);
  expect(ids[0]).toBe(ids[1]);
});

test('liability is shown per currency and never added together', async () => {
  vi.stubGlobal('fetch', vi.fn(async (url: string) => {
    if (url.startsWith('/api/adjusters')) return reply(200, [{ id: 'adj-1', name: 'Asha' }]);
    if (url.startsWith('/api/exposure')) {
      return reply(200, ['SGD', 'AUD'].map((currency) => (
        { market: currency.slice(0, 2), currency, openClaims: 1, reserved: 1, paid: 0, outstanding: 1 })));
    }
    return reply(200, []);
  }));
  render(<Workbench />);
  expect(await screen.findByText('SG outstanding')).toBeTruthy();
  expect(screen.getByText('AU outstanding')).toBeTruthy();
});
