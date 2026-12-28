import { label } from './api';

/** Colour supports the text and never replaces it. An unknown status gets the neutral style. */
export function StatusBadge({ status }: { status: string }) {
  return <span className={`badge ${status}`}>{label(status)}</span>;
}
