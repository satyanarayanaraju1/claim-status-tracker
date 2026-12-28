import { api, when, type ClaimDetail } from './api';
import { useSubmit } from './useSubmit';

interface Props { claim: ClaimDetail; adjusterId: string; onSaved: (c: ClaimDetail) => void }

export function Documents({ claim, adjusterId, onSaved }: Props) {
  const { busy, error, submit } = useSubmit();
  const id = claim.summary.id;

  return (
    <>
      {claim.documents.length === 0 ? <p>No documents yet.</p> : (
        <ul className="rows">{claim.documents.map((d) => (
          <li key={d.id}>
            <a href={api.documentUrl(id, d.id)}>{d.fileName}</a>
            <small>{Math.ceil(d.sizeBytes / 1024)} KB, {when(d.uploadedAt)}</small>
          </li>
        ))}</ul>
      )}
      <label htmlFor="file">Add a PDF or image (up to 10 MB)</label>
      <input id="file" type="file" accept="application/pdf,image/png,image/jpeg" disabled={busy}
        onChange={(e) => {
          const input = e.target;
          const file = input.files?.[0];
          if (!file) return;
          void submit(async () => {
            if (file.size > 10 * 1024 * 1024) throw new Error('That file is larger than 10 MB.');
            onSaved(await api.upload(id, adjusterId, file));
          }).finally(() => { input.value = ''; });
        }} />
      {busy && <p role="status">Uploading…</p>}
      {error && <p role="alert" className="error">{error}</p>}
    </>
  );
}
