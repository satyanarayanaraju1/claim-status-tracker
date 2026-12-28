import { useCallback } from 'react';
import { getTracking, when } from './api';
import { usePolling, useResource } from './useResource';

/** Customer view. 30 seconds is fresh enough for a claim, and polling stops while the tab is hidden. */
export function TrackerScreen({ token }: { token: string }) {
  const { data, error, reload } = useResource(useCallback(() => getTracking(token), [token]));
  usePolling(reload, data?.status === 'SETTLED' || data?.status === 'REJECTED' ? null : 30_000);

  if (!data) {
    if (!error) return <main className="tracker card"><p role="status">Loading your claim…</p></main>;
    return (
      <main className="tracker card"><p role="alert">{error.status === 404 || error.status === 400
        ? 'We could not find that claim. Please check your link.'
        : 'We cannot show your claim right now. Please try again shortly.'}</p>
        <button onClick={reload}>Try again</button></main>
    );
  }

  return (
    <main className="tracker card">
      <p>Claim {data.claimId}</p>
      {error && <p role="alert" className="error">
        We cannot check for updates right now. This is what we last knew.</p>}
      <div className={`hero ${data.status}`} aria-live="polite">
        <h1>{data.headline}</h1>
        <p>{data.nextStep}</p>
        {data.customerNote && <p className="note">{data.customerNote}</p>}
      </div>
      <h2>Progress</h2>
      <ol className="timeline">{data.timeline.map((step, i) => (
        <li key={i} aria-current={i === data.timeline.length - 1 ? 'step' : undefined}>
          {step.label}<br /><small>{when(step.at)}</small>
        </li>
      ))}</ol>
      <p><small>Last updated {when(data.updatedAt)}</small></p>
    </main>
  );
}
