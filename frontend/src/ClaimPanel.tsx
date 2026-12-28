import { useCallback, useState, type FormEvent } from 'react';
import { ApiError, changeStatus, getClaim, label, when, type Adjuster, type Notification } from './api';
import { StatusBadge } from './StatusBadge';
import { usePolling, useResource } from './useResource';

const DELIVERY: Record<string, string> = {
  PENDING: 'Waiting to send',
  SENT: 'Sent to provider',
  FAILED: 'Failed, contact the customer',
  UNDELIVERABLE: 'Cannot be delivered, contact the customer',
};

export function ClaimPanel({ claimId, adjusters, adjusterId, onChanged }: {
  claimId: string; adjusters: Adjuster[]; adjusterId: string; onChanged: () => void;
}) {
  const load = useCallback(() => getClaim(claimId), [claimId]);
  const { data: claim, error, reload, replace } = useResource(load);
  // The draft remembers the version the adjuster was looking at when they chose a status.
  const [draft, setDraft] = useState<{ toStatus: string; version: number }>();
  const [note, setNote] = useState('');
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState<{ kind: 'ok' | 'error'; text: string }>();

  usePolling(reload, claim?.notifications.some((n) => n.state === 'PENDING') ? 5000 : null);

  if (!claim) {
    return error
      ? <p role="alert" className="error">{error.message} <button onClick={reload}>Try again</button></p>
      : <p role="status">Loading claim…</p>;
  }

  const changedSinceChoosing = draft !== undefined && draft.version !== claim.version;
  const transition = changedSinceChoosing
    ? undefined
    : claim.allowedTransitions.find((t) => t.toStatus === draft?.toStatus);
  const nameOf = (id: string) => adjusters.find((a) => a.id === id)?.name ?? id;

  async function submit(event: FormEvent) {
    event.preventDefault();
    if (!claim || !draft || !transition) return;
    if (transition.noteRequired && !note.trim()) {
      setMessage({ kind: 'error', text: `A note is required for ${label(transition.toStatus)}.` });
      return;
    }
    setSaving(true);
    setMessage(undefined);
    try {
      replace(await changeStatus(claim.id, adjusterId, draft.toStatus, draft.version, note));
      setDraft(undefined);
      setNote('');
      setMessage({ kind: 'ok', text: 'Status saved.' });
      onChanged();
    } catch (e) {
      const failure = e as ApiError;
      if (failure.status === 409 && failure.current) {
        replace(failure.current);
        setDraft(undefined);
        setMessage({ kind: 'error', text:
          'Someone else changed this claim, so yours was not saved. Check the new status and choose again.' });
        onChanged();
      } else if (failure.status === 0 || failure.status >= 500) {
        setMessage({ kind: 'error', text:
          'We do not know whether that was saved. Check the history before trying again.' });
        void reload();
      } else {
        setMessage({ kind: 'error', text: failure.message });
      }
    } finally {
      setSaving(false);
    }
  }

  return (
    <section className="card" aria-labelledby="claim-title">
      <h2 id="claim-title">{claim.id}, {claim.customerName}</h2>
      <p className="summary">
        <StatusBadge status={claim.status} />
        <a href={`/track/${claim.trackingToken}`} target="_blank" rel="noreferrer">Open customer view ↗</a>
      </p>
      {error && <p role="alert" className="error">Could not refresh. This may be out of date.</p>}

      {claim.allowedTransitions.length === 0 ? <p>This claim is closed.</p> : (
        <form className="change" onSubmit={submit} noValidate>
          <label htmlFor="next">Move to</label>
          <select id="next" value={transition?.toStatus ?? ''} onChange={(e) => {
            setDraft(e.target.value ? { toStatus: e.target.value, version: claim.version } : undefined);
            setMessage(undefined);
          }}>
            <option value="">Choose a status</option>
            {claim.allowedTransitions.map((t) =>
              <option key={t.toStatus} value={t.toStatus}>{label(t.toStatus)}</option>)}
          </select>

          <label htmlFor="note">{transition?.noteRequired
            ? 'Note (required, the customer will see this)' : 'Internal note (optional)'}</label>
          <textarea id="note" maxLength={500} value={note} required={transition?.noteRequired}
            onChange={(e) => setNote(e.target.value)} />

          {transition && <p>{transition.notifiesCustomer
            ? 'The customer will be notified.' : 'The customer will not be notified.'}</p>}
          <button className="primary" disabled={!transition || saving}>{saving ? 'Saving…' : 'Save status'}</button>
        </form>
      )}

      {changedSinceChoosing && <p role="alert" className="error">
        This claim changed while you were working. Check it and choose a status again.</p>}
      {message && <p role={message.kind === 'ok' ? 'status' : 'alert'} className={message.kind}>
        {message.text}</p>}

      <h3>Notifications</h3>
      {claim.notifications.length === 0 ? <p>None yet.</p> : (
        <ul className="notices">{claim.notifications.map((n: Notification) => (
          <li key={n.id} className={n.state}>
            {label(n.status)}{n.channel && `, ${n.channel === 'SMS' ? 'SMS' : 'email'}`}:{' '}
            <strong>{DELIVERY[n.state] ?? n.state}</strong>
            {n.lastError && ` (${n.lastError}${n.attempts ? `, attempts: ${n.attempts}` : ''})`}
          </li>
        ))}</ul>
      )}

      <h3>History</h3>
      <ol className="timeline">{claim.history.map((h, i) => (
        <li key={i}>
          {h.fromStatus ? `${label(h.fromStatus)} → ` : ''}{label(h.toStatus)} by {nameOf(h.changedBy)},{' '}
          {when(h.changedAt)}{h.note && <><br />Note: {h.note}</>}
        </li>
      ))}</ol>
    </section>
  );
}
