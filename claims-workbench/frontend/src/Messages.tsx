import { useState } from 'react';
import { api, when, type ClaimDetail } from './api';
import { useSubmit } from './useSubmit';

interface Props { claim: ClaimDetail; adjusterId: string; onSaved: (c: ClaimDetail) => void }

const DELIVERY: Record<string, string> = { PENDING: 'Waiting to send', SENT: 'Sent', FAILED: 'Failed' };

/** randomUUID needs a secure context; localhost is one. */
export function Messages({ claim, adjusterId, onSaved }: Props) {
  const [body, setBody] = useState('');
  // Kept until the send succeeds, so pressing Send again after a lost reply cannot send twice.
  const [messageId, setMessageId] = useState(() => crypto.randomUUID());
  const { busy, error, submit } = useSubmit();
  const id = claim.summary.id;

  if (!claim.repairerName) return <p>No repairer is assigned to this claim.</p>;

  return (
    <>
      <p>With <strong>{claim.repairerName}</strong></p>
      <ul className="rows">{claim.messages.map((m) => (
        <li key={m.id} className={m.state}>
          <span>{m.body}</span>
          <small>{DELIVERY[m.state] ?? m.state}, {when(m.createdAt)}
            {m.state !== 'SENT' && m.attempts > 0 && `, attempts: ${m.attempts}`}</small>
          {m.state === 'FAILED' && (
            <button type="button" disabled={busy} onClick={() => void submit(async () =>
              onSaved(await api.retryMessage(id, adjusterId, m.id)))}>Send again</button>
          )}
        </li>
      ))}</ul>
      <form noValidate onSubmit={(e) => {
        e.preventDefault();
        void submit(async () => {
          onSaved(await api.sendMessage(id, adjusterId, messageId, body));
          setBody('');
          setMessageId(crypto.randomUUID());
        });
      }}>
        <label htmlFor="message">Message to the repairer</label>
        <textarea id="message" maxLength={1000} value={body} onChange={(e) => {
          setBody(e.target.value);
          if (error) setMessageId(crypto.randomUUID()); // edited text is a new message
        }} />
        <button className="primary" disabled={!body.trim() || busy}>Send</button>
        {error && <p role="alert" className="error">{error}</p>}
      </form>
    </>
  );
}
