import { useState } from 'react';
import { ApiError } from './api';

/** Busy and error state for one form, so a failure shows next to the thing that failed. */
export function useSubmit(onConflict?: () => void) {
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  async function submit(action: () => Promise<void>) {
    setBusy(true);
    setError('');
    try {
      await action();
    } catch (e) {
      const failure = e as ApiError;
      if (failure.status === 409) {
        setError('Someone else changed this claim, so yours was not saved. Check it and try again.');
        onConflict?.();
      } else if (failure.status === 0 || failure.status >= 500) {
        setError('We do not know whether that worked. Check the claim before trying again.');
        onConflict?.();
      } else {
        setError(failure.message);
      }
    } finally {
      setBusy(false);
    }
  }

  return { busy, error, submit };
}
