import { useCallback } from 'react';
import { api, label, money, when, type Adjuster, type ClaimDetail } from './api';
import { Documents } from './Documents';
import { Messages } from './Messages';
import { ReserveForm } from './ReserveForm';
import { StatusBadge } from './StatusBadge';
import { StatusForm } from './StatusForm';
import { usePolling, useResource } from './useResource';

interface Props { claimId: string; adjusters: Adjuster[]; adjusterId: string; onChanged: () => void }

export function ClaimPanel({ claimId, adjusters, adjusterId, onChanged }: Props) {
  const { data: claim, error, reload, replace } = useResource(useCallback(() => api.claim(claimId), [claimId]));
  usePolling(reload, claim?.messages.some((m) => m.state === 'PENDING') ? 3000 : null);

  if (!claim) {
    return error
      ? <p role="alert" className="card error">{error.message} <button onClick={reload}>Try again</button></p>
      : <p role="status" className="card">Loading claim…</p>;
  }
  const saved = (next: ClaimDetail) => { replace(next); onChanged(); };
  const { summary, policy } = claim;
  const nameOf = (id: string) => adjusters.find((a) => a.id === id)?.name ?? id;

  return (
    <div className="detail">
      {error && <p role="alert" className="error">Could not refresh. This may be out of date.</p>}
      <section className="card">
        <h2>{summary.id}, {summary.claimantName}</h2>
        <p><StatusBadge status={summary.status} /> {summary.market}, {label(summary.line)}, open {summary.daysOpen} days</p>
        <p>{claim.description}</p>
        <p><small>Incident {claim.incidentDate}. Contact: {claim.claimantEmail ?? claim.claimantPhone ?? 'none on file'}.</small></p>
        <p><small>Policy {policy.number}, {policy.product}, insured {money(policy.sumInsured, summary.currency)},
          {' '}valid {policy.validFrom} to {policy.validTo}.</small></p>
      </section>
      <section className="card"><h3>Status</h3>
        <StatusForm claim={claim} adjusterId={adjusterId} onSaved={saved} reload={reload} /></section>
      <section className="card"><h3>Liability</h3>
        <ReserveForm claim={claim} adjusterId={adjusterId} onSaved={saved} reload={reload} /></section>
      <section className="card"><h3>Documents</h3>
        <Documents claim={claim} adjusterId={adjusterId} onSaved={saved} /></section>
      <section className="card"><h3>Repairer</h3>
        <Messages claim={claim} adjusterId={adjusterId} onSaved={saved} /></section>
      <section className="card"><h3>Timeline</h3>
        <ol className="timeline">{claim.events.map((e, i) => (
          <li key={i}><strong>{label(e.type)}</strong>: {e.detail}<br />
            <small>{nameOf(e.actor)}, {when(e.at)}</small></li>
        ))}</ol>
      </section>
    </div>
  );
}
