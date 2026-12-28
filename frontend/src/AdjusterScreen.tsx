import { useCallback, useState } from 'react';
import { getAdjusters, label, searchClaims } from './api';
import { ClaimPanel } from './ClaimPanel';
import { useResource } from './useResource';

const STATUSES = ['LODGED', 'UNDER_ASSESSMENT', 'AWAITING_DOCUMENTS', 'APPROVED',
  'REPAIR_IN_PROGRESS', 'SETTLED', 'REJECTED'];

export function AdjusterScreen() {
  const [q, setQ] = useState('');
  const [status, setStatus] = useState('');
  const [selected, setSelected] = useState<string>();
  const [chosenAdjuster, setChosenAdjuster] = useState('');
  const adjusters = useResource(getAdjusters);
  const claims = useResource(useCallback(() => searchClaims(q, status), [q, status]));
  const adjusterId = chosenAdjuster || adjusters.data?.[0]?.id || '';

  return (
    <main>
      <h1>Claims</h1>
      <label htmlFor="adjuster">Acting as</label>
      <select id="adjuster" value={adjusterId} onChange={(e) => setChosenAdjuster(e.target.value)}>
        {adjusters.data?.map((a) => <option key={a.id} value={a.id}>{a.name}</option>)}
      </select>

      <div className="columns">
        <nav aria-label="Claims">
          <label htmlFor="search">Claim ID or customer</label>
          <input id="search" type="search" value={q} onChange={(e) => setQ(e.target.value)} />
          <label htmlFor="filter">Status</label>
          <select id="filter" value={status} onChange={(e) => setStatus(e.target.value)}>
            <option value="">All</option>
            {STATUSES.map((s) => <option key={s} value={s}>{label(s)}</option>)}
          </select>

          {claims.error && <p role="alert" className="error">
            {claims.error.message} <button onClick={claims.reload}>Try again</button></p>}
          {!claims.data && !claims.error && <p role="status">Loading claims…</p>}
          {claims.data?.length === 0 && <p>No claims match.</p>}
          <ul className="claims">
            {claims.data?.map((c) => (
              <li key={c.id}>
                <button aria-current={c.id === selected} onClick={() => setSelected(c.id)}>
                  {c.id}, {c.customerName}<br /><small>{label(c.status)}</small>
                </button>
              </li>
            ))}
          </ul>
        </nav>
        {selected && adjusters.data
          ? <ClaimPanel key={selected} claimId={selected} adjusters={adjusters.data}
              adjusterId={adjusterId} onChanged={claims.reload} />
          : <p>Select a claim.</p>}
      </div>
    </main>
  );
}
