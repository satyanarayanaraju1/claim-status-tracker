import { useCallback, useState } from 'react';
import { api, label, money } from './api';
import { ClaimPanel } from './ClaimPanel';
import { StatusBadge } from './StatusBadge';
import { useResource } from './useResource';

const STATUSES = ['LODGED', 'UNDER_ASSESSMENT', 'AWAITING_DOCUMENTS', 'APPROVED',
  'REPAIR_IN_PROGRESS', 'SETTLED', 'REJECTED'];
const MARKETS = ['AU', 'HK', 'ID', 'MY', 'SG', 'TH'];

export function Workbench() {
  const [chosen, setChosen] = useState('');
  const [status, setStatus] = useState('');
  const [market, setMarket] = useState('');
  const [q, setQ] = useState('');
  const [selected, setSelected] = useState<string>();
  const adjusters = useResource(api.adjusters);
  const me = chosen || adjusters.data?.[0]?.id || '';
  const claims = useResource(useCallback(
    () => me ? api.caseload({ assignee: me, status, market, q }) : new Promise<never>(() => {}),
    [me, status, market, q]));
  const exposure = useResource(useCallback(() => me ? api.exposure(me) : new Promise<never>(() => {}), [me]));
  const refresh = useCallback(() => { void claims.reload(); void exposure.reload(); }, [claims.reload, exposure.reload]);
  const overdue = claims.data?.filter((c) => c.overdue).length ?? 0;

  return (
    <>
      <header className="topbar">
        <h1>Claims Workbench</h1>
        <div className="acting">
          <label htmlFor="adjuster">Acting as</label>
          <select id="adjuster" value={me} onChange={(e) => { setChosen(e.target.value); setSelected(undefined); }}>
            {adjusters.data?.map((a) => <option key={a.id} value={a.id}>{a.name}</option>)}
          </select>
        </div>
      </header>

      <section className="exposure" aria-label="My outstanding liability">
        {exposure.error && <p role="alert" className="error">Liability figures could not be refreshed.</p>}
        {exposure.data?.map((x) => (
          <div className="tile" key={x.market + x.currency}>
            <span>{x.market} outstanding</span>
            <strong>{money(x.outstanding, x.currency)}</strong>
            <small>{x.openClaims} open claim{x.openClaims === 1 ? '' : 's'}</small>
          </div>
        ))}
      </section>

      <main className="workspace">
        <nav className="card" aria-label="My caseload">
          <h2>My caseload</h2>
          <p><small>{claims.data?.length ?? 0} shown, {overdue} overdue</small></p>
          <label htmlFor="search">Claim ID or claimant</label>
          <input id="search" type="search" value={q} onChange={(e) => setQ(e.target.value)} />
          <label htmlFor="status">Status</label>
          <select id="status" value={status} onChange={(e) => setStatus(e.target.value)}>
            <option value="">All</option>
            {STATUSES.map((s) => <option key={s} value={s}>{label(s)}</option>)}
          </select>
          <label htmlFor="market">Market</label>
          <select id="market" value={market} onChange={(e) => setMarket(e.target.value)}>
            <option value="">All</option>
            {MARKETS.map((m) => <option key={m}>{m}</option>)}
          </select>
          {claims.error && <p role="alert" className="error">
            {claims.error.message} <button onClick={claims.reload}>Try again</button></p>}
          {!claims.data && !claims.error && <p role="status">Loading claims…</p>}
          {claims.data?.length === 0 && <p>No claims match.</p>}
          <ul className="claims">{claims.data?.map((c) => (
            <li key={c.id}>
              <button aria-current={c.id === selected} onClick={() => setSelected(c.id)}>
                <strong>{c.claimantName}</strong>
                <small>{c.id}, {c.market}</small>
                <StatusBadge status={c.status} />
                {c.overdue && <em>Action overdue</em>}
              </button>
            </li>
          ))}</ul>
        </nav>
        {selected && adjusters.data
          ? <ClaimPanel key={selected} claimId={selected} adjusters={adjusters.data} adjusterId={me}
              onChanged={refresh} />
          : <div className="card empty"><p>Select a claim. Overdue actions are listed first.</p></div>}
      </main>
    </>
  );
}
