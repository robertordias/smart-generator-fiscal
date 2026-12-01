import { clearFiscalDrafts } from '../utils/storage.js';
import { useMemo, useState, useEffect, useCallback, useRef } from 'react';
import { createHttpClient } from '../services/httpClient.js';
import { createServices } from '../services/createServices.js';
import { AuthService } from '../services/AuthService.js';
const publicAuth = new AuthService(createHttpClient());
export function useAuthController() {
  const [session, setSession] = useState(null);
  const [authConfig, setAuthConfig] = useState({
    mode: 'legacy'
  });
  const can = useCallback(permission => session?.user?.can(permission) ?? false, [session]);
  const [initializing, setInitializing] = useState(true);
  const [restoreError, setRestoreError] = useState(null);
  const [expired, setExpired] = useState(false);
  const [loggingOut, setLoggingOut] = useState(false);
  const operation = useRef(0);
  const channel = useRef(null);
  const expire = useCallback(() => {
    operation.current++;
    setSession(null);
    setExpired(true);
    setInitializing(false);
    setRestoreError(null);
  }, []);
  const services = useMemo(() => session ? createServices(createHttpClient(session.csrfToken, expire)) : null, [session?.csrfToken, expire]);
  const restore = useCallback(async signal => {
    const current = ++operation.current;
    setInitializing(true);
    setRestoreError(null);
    try {
      const result = await publicAuth.session({
        signal
      });
      if (current === operation.current && !signal?.aborted) {
        setSession(!result.isExpired() ? result : null);
      }
    } catch (error) {
      if (current !== operation.current || signal?.aborted) return;
      if (error.status === 401) setSession(null);else setRestoreError(error);
    } finally {
      if (current === operation.current && !signal?.aborted) setInitializing(false);
    }
  }, []);
  useEffect(() => {
    const controller = new AbortController();
    publicAuth.configuration({
      signal: controller.signal
    }).then(setAuthConfig).catch(() => {});
    restore(controller.signal);
    return () => controller.abort();
  }, [restore]);
  useEffect(() => {
    if (!('BroadcastChannel' in window)) return;
    const current = new BroadcastChannel('sa-trindade-session');
    channel.current = current;
    current.onmessage = () => restore();
    return () => {
      current.close();
      channel.current = null;
    };
  }, [restore]);
  useEffect(() => {
    if (!session) return;
    const deadline = Date.parse(session.expiresAt);
    const check = () => {
      if (Date.now() >= deadline) expire();
    };
    const timer = setTimeout(check, Math.max(0, deadline - Date.now()));
    window.addEventListener('focus', check);
    window.addEventListener('pageshow', check);
    document.addEventListener('visibilitychange', check);
    return () => {
      clearTimeout(timer);
      window.removeEventListener('focus', check);
      window.removeEventListener('pageshow', check);
      document.removeEventListener('visibilitychange', check);
    };
  }, [session, expire]);
  async function login(username, password) {
    const current = ++operation.current;
    const result = await publicAuth.login({
      username,
      password
    });
    if (current === operation.current) {
      setSession(result);
      setExpired(false);
      setRestoreError(null);
      setInitializing(false);
    }
    channel.current?.postMessage('changed');
  }
  async function logout() {
    if (!services || loggingOut) return;
    setLoggingOut(true);
    try {
      const result = await services.auth.logout();
      clearFiscalDrafts();
      operation.current++;
      setSession(null);
      setExpired(false);
      channel.current?.postMessage('changed');
      if (result.logoutUrl) window.location.assign(result.logoutUrl);
    } catch (error) {
      if (error.status !== 401) throw error;
    } finally {
      setLoggingOut(false);
    }
  }
  async function selectCompany(issuerId) {
    if (session?.user?.mode !== 'OIDC_BFF') return;
    const result = await services.auth.selectCompany(issuerId);
    setSession(result);
  }
  return {
    user: session?.user,
    services,
    login,
    logout,
    authConfig,
    can,
    selectCompany,
    initializing,
    restoreError,
    restore: () => restore(),
    expired,
    loggingOut
  };
}
