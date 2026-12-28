import { useState } from 'react';
import { api, label, type ClaimDetail } from './api';
import { useSubmit } from './useSubmit';

interface Props { claim: ClaimDetail; adjusterId: string; onSaved: (c: ClaimDetail) => void; reload: () => void }

export function StatusForm({ claim, adjusterId, onSaved, reload }: Props) {
  // The draft keeps the version that was on screen when the status was chosen.
  const [draft, setDraft] = useState<{ toStatus: string; version: number }>();
  const [note, setNote] = useState('');
  const { busy, error, submit } = useSubmit(() => { setDraft(undefined); reload(); });
  const outdated = draft !== undefined && draft.version !== claim.version;
  const choice = outdated ? undefined : claim.allowedTransitions.find((t) => t.toStatus === draft?.toStatus);

  if (claim.allowedTransitions.length === 0) return <p>This claim is closed.</p>;

  return (
    <form className="panel" noValidate onSubmit={(e) => {
      e.preventDefault();
      if (!draft || !choice) return;
      void submit(async () => {
        if (choice.noteRequired && !note.trim()) throw new Error('A note is required.');
        onSaved(await api.changeStatus(claim.summary.id, adjusterId, draft.toStatus, draft.version, note));
        setDraft(undefined);
        setNote('');
      });
    }}>
      <label htmlFor="next">Move to</label>
      <select id="next" value={choice?.toStatus ?? ''} onChange={(e) =>
        setDraft(e.target.value ? { toStatus: e.target.value, version: claim.version } : undefined)}>
        <option value="">Choose a status</option>
        {claim.allowedTransitions.map((t) => <option key={t.toStatus} value={t.toStatus}>{label(t.toStatus)}</option>)}
      </select>
      <label htmlFor="note">{choice?.noteRequired ? 'Note (required)' : 'Note (optional)'}</label>
      <textarea id="note" maxLength={500} value={note} onChange={(e) => setNote(e.target.value)} />
      <button className="primary" disabled={!choice || busy}>{busy ? 'Saving…' : 'Save status'}</button>
      {outdated && <p role="alert" className="error">This claim changed while you were working. Choose again.</p>}
      {error && <p role="alert" className="error">{error}</p>}
    </form>
  );
}
