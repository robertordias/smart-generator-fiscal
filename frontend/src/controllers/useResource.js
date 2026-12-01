import { useState, useEffect, useCallback, useRef } from 'react';
import { useServices } from '../contexts/AuthContext.js';

/** Queries use stable keys, cancellation and a latest-loader ref, not freshly-created callbacks as dependencies. */
export function useResource(resource) {
  const services = useServices();
  const [data, setData] = useState(null);
  const [error, setError] = useState(null);
  const [loading, setLoading] = useState(true);
  const [version, setVersion] = useState(0);
  const current = useRef(resource);
  current.current = resource;
  const key = resource?.key ?? null;
  const reload = useCallback(() => setVersion(v => v + 1), []);
  useEffect(() => {
    if (!services || key === null) {
      setData(null);
      setError(null);
      setLoading(false);
      return;
    }
    const controller = new AbortController();
    const request = current.current;
    setLoading(true);
    setError(null);
    setData(null);
    request.execute({
      signal: controller.signal
    }).then(result => {
      if (!controller.signal.aborted) setData(result);
    }).catch(e => {
      if (!controller.signal.aborted) setError(e);
    }).finally(() => {
      if (!controller.signal.aborted) setLoading(false);
    });
    return () => controller.abort();
  }, [services, key, version]);
  return {
    data,
    error,
    loading,
    reload
  };
}
