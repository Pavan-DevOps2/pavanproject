import React, { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react';
import {
  AUTH_ACTIVITY_KEY,
  fetchCurrentUser,
  getLastUserActivity,
  getStoredToken,
  loginUser,
  recordUserActivity,
  refreshSession,
  registerForbiddenHandler,
  registerUnauthorizedHandler,
  setStoredToken,
  setStoredUser
} from './api';

const AuthContext = createContext(null);

const IDLE_WARNING_WINDOW_MS = 60_000;
const SILENT_REFRESH_INTERVAL_MS = 10 * 60 * 1000;

export function resolveIdleTimeoutMs(roleCode) {
  const code = String(roleCode || '').trim().toUpperCase();
  if (code === 'ADMIN') return 10 * 60 * 1000;
  if (code === 'DOCTOR' || code === 'NURSE') return 30 * 60 * 1000;
  return 15 * 60 * 1000;
}

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [checking, setChecking] = useState(() => Boolean(getStoredToken()));
  const [forbiddenNotice, setForbiddenNotice] = useState('');
  const [idleWarningSeconds, setIdleWarningSeconds] = useState(null);
  const [idleReasonNotice, setIdleReasonNotice] = useState('');
  const lastRefreshAtRef = useRef(Date.now());
  const refreshingRef = useRef(false);

  const logout = useCallback((reason = '') => {
    setStoredToken(null);
    setStoredUser(null);
    setUser(null);
    setForbiddenNotice('');
    setIdleWarningSeconds(null);
    if (reason) setIdleReasonNotice(reason);
  }, []);

  const clearForbiddenNotice = useCallback(() => setForbiddenNotice(''), []);
  const clearIdleReasonNotice = useCallback(() => setIdleReasonNotice(''), []);

  const refreshUser = useCallback(async () => {
    if (!getStoredToken()) {
      setStoredUser(null);
      setUser(null);
      setChecking(false);
      return null;
    }
    try {
      const { data } = await fetchCurrentUser();
      setStoredUser(data);
      setUser(data);
      lastRefreshAtRef.current = Date.now();
      return data;
    } catch {
      setStoredToken(null);
      setStoredUser(null);
      setUser(null);
      return null;
    } finally {
      setChecking(false);
    }
  }, []);

  useEffect(() => {
    registerUnauthorizedHandler(() => logout(''));
    registerForbiddenHandler(msg => setForbiddenNotice(msg));
    refreshUser();
  }, [logout, refreshUser]);

  const stayLoggedIn = useCallback(() => {
    recordUserActivity(true);
    setIdleWarningSeconds(null);
  }, []);

  // Role-based idle timeout, cross-tab activity sync, and silent sliding token refresh
  useEffect(() => {
    if (!user) {
      setIdleWarningSeconds(null);
      return undefined;
    }

    const idleLimitMs = resolveIdleTimeoutMs(user.roleCode);
    recordUserActivity(true);

    const handleActivity = () => {
      // If countdown warning is already open, require explicit button click on modal
      if (idleWarningSeconds != null) return;
      recordUserActivity(false);
    };

    const events = ['keydown', 'mousedown', 'touchstart', 'scroll', 'mousemove'];
    events.forEach(evt => window.addEventListener(evt, handleActivity, { passive: true }));

    const handleStorage = e => {
      if (e.key === 'hms_auth_token' && !e.newValue) {
        logout('');
      } else if (e.key === AUTH_ACTIVITY_KEY && e.newValue) {
        setIdleWarningSeconds(null);
      }
    };
    window.addEventListener('storage', handleStorage);

    const interval = setInterval(async () => {
      if (!getStoredToken()) return;
      const now = Date.now();
      const idleMs = now - getLastUserActivity();
      const remainingMs = idleLimitMs - idleMs;

      if (remainingMs <= 0) {
        const mins = Math.round(idleLimitMs / 60000);
        logout(`Signed out automatically after ${mins} minutes of inactivity.`);
        return;
      }

      if (remainingMs <= IDLE_WARNING_WINDOW_MS) {
        setIdleWarningSeconds(Math.max(1, Math.ceil(remainingMs / 1000)));
        return;
      }

      setIdleWarningSeconds(null);

      // Silent sliding JWT refresh every 10 minutes while user is active
      if (!refreshingRef.current && now - lastRefreshAtRef.current >= SILENT_REFRESH_INTERVAL_MS) {
        refreshingRef.current = true;
        try {
          const { data } = await refreshSession();
          if (data?.token) {
            setStoredToken(data.token);
            setStoredUser(data.user);
            setUser(data.user);
            lastRefreshAtRef.current = Date.now();
          }
        } catch {
          // Handled by 401 interceptor if token already expired
        } finally {
          refreshingRef.current = false;
        }
      }
    }, 1000);

    return () => {
      clearInterval(interval);
      events.forEach(evt => window.removeEventListener(evt, handleActivity));
      window.removeEventListener('storage', handleStorage);
    };
  }, [user, idleWarningSeconds, logout]);

  const login = async credentials => {
    const { data } = await loginUser(credentials);
    setStoredToken(data.token);
    setStoredUser(data.user);
    setUser(data.user);
    setForbiddenNotice('');
    setIdleReasonNotice('');
    setIdleWarningSeconds(null);
    lastRefreshAtRef.current = Date.now();
    return data.user;
  };

  const hasPermission = code => {
    if (!user || !Array.isArray(user.permissions)) return false;
    return user.permissions.includes(code);
  };

  const hasAnyPermission = (...codes) => {
    if (!user || !Array.isArray(user.permissions)) return false;
    return codes.some(c => user.permissions.includes(c));
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        checking,
        forbiddenNotice,
        clearForbiddenNotice,
        idleWarningSeconds,
        idleTimeoutMinutes: user ? Math.round(resolveIdleTimeoutMs(user.roleCode) / 60000) : 15,
        idleReasonNotice,
        clearIdleReasonNotice,
        stayLoggedIn,
        login,
        logout,
        refreshUser,
        hasPermission,
        hasAnyPermission
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  return useContext(AuthContext);
}
