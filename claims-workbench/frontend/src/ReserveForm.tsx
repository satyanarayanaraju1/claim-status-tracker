import { useState } from 'react';
import { api, money, type ClaimDetail } from './api';
import { useSubmit } from './useSubmit';

interface Props { claim: ClaimDetail; adjusterId: string; onSaved: (c: ClaimDetail) => void; reload: () => void }

export function ReserveForm({ claim, adjusterId, onSaved, reload }: Props) {
  const [draft, setDraft] = useState<{ amount: string; version: number }>();
  const [reason, setReason] = useState('');
  const { busy, error, submit } = useSubmit(() => { setDraft(undefined); reload(); });
  const outdated = draft !== undefined && draft.version !== claim.version;
  const { currency, status } = claim.summary;
  const closed = status === 'SETTLED' || status === 'REJECTED';

  return (
    <>
      <dl className="figures">
        <div><dt>Reserve</dt><dd>{money(claim.reserve, currency)}</dd></div>
        <div><dt>Paid</dt><dd>{money(claim.paid, currency)}</dd></div>
        <div><dt>Outstanding</dt><dd>{money(claim.summary.outstanding, currency)}</dd></div>
      </dl>
      {!closed && (
        <form className="panel" noValidate onSubmit={(e) => {
          e.preventDefault();
          if (!draft || outdated) return;
          void submit(async () => {
            if (!(Number(draft.amount) >= 0) || !draft.amount) throw new Error('Enter an amount of zero or more.');
            if (!reason.trim()) throw new Error('A reason is required.');
            onSaved(await api.changeReserve(claim.summary.id, adjusterId, Number(draft.amount), draft.version, reason));
            setDraft(undefined);
            setReason('');
          });
        }}>
          <label htmlFor="amount">New reserve ({currency})</label>
          <input id="amount" type="number" min="0" step="0.01" value={draft?.amount ?? ''}
            onChange={(e) => setDraft({ amount: e.target.value, version: draft?.version ?? claim.version })} />
          <label htmlFor="reason">Reason</label>
          <input id="reason" maxLength={500} value={reason} onChange={(e) => setReason(e.target.value)} />
          <button className="primary" disabled={!draft?.amount || outdated || busy}>Update reserve</button>
          {outdated && <p role="alert" className="error">
            This claim changed while you were typing.{' '}
            <button type="button" onClick={() => setDraft(undefined)}>Start again</button></p>}
          {error && <p role="alert" className="error">{error}</p>}
        </form>
      )}
    </>
  );
}
