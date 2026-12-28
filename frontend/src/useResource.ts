import { useCallback, useEffect, useRef, useState } from 'react';
import { ApiError } from './api';

/**
 * Loads data and reloads when the tab becomes visible again. A failed reload keeps the old data.
 * `load` must be stable (wrap it in useCallback).
 */
export function useResource<T>(load: () => Promise<T>) {
  const [data, setData] = useState<T>();
  const [error, setError] = useState<ApiError>();
  const latest = useRef(0);

  const reload = useCallback(async () => {
    const ticket = ++latest.current;
    try {
      const result = await load();
      if (ticket === latest.current) { setData(result); setError(undefined); }
    } catch (e) {
      if (ticket === latest.current) setError(e as ApiError);
    }
  }, [load]);

  /** Use a newer value we already have, and ignore any reload still in flight. */
  const replace = useCallback((value: T) => {
    latest.current++;
    setData(value);
    setError(undefined);
  }, []);

  useEffect(() => {
    void reload();
    const onVisible = () => { if (!document.hidden) void reload(); };
    document.addEventListener('visibilitychange', onVisible);
    window.addEventListener('focus', onVisible);
    return () => {
      latest.current++;
      document.removeEventListener('visibilitychange', onVisible);
      window.removeEventListener('focus', onVisible);
    };
  }, [reload]);

  return { data, error, reload, replace };
}

/** Repeats while the tab is visible. A delay of null switches it off. */
export function usePolling(action: () => void, delayMs: number | null) {
  useEffect(() => {
    if (delayMs === null) return;
    const timer = setInterval(() => { if (!document.hidden) action(); }, delayMs);
    return () => clearInterval(timer);
  }, [action, delayMs]);
}
