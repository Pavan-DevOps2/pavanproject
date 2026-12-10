import { useCallback, useEffect, useState } from 'react';

export function readStoredTab(storageKey, validTabs = null) {
  if (!storageKey || typeof window === 'undefined' || !window.localStorage) {
    return null;
  }
  try {
    const val = window.localStorage.getItem(storageKey);
    if (!val) return null;
    if (Array.isArray(validTabs) && !validTabs.includes(val)) {
      return null;
    }
    return val;
  } catch {
    return null;
  }
}

export function writeStoredTab(storageKey, value) {
  if (!storageKey || !value || typeof window === 'undefined' || !window.localStorage) {
    return;
  }
  try {
    window.localStorage.setItem(storageKey, value);
  } catch {
    // ignore storage errors
  }
}

export function usePersistedTab(storageKey, defaultValue, validTabs = null) {
  const [tab, setTabState] = useState(() => {
    const stored = readStoredTab(storageKey, validTabs);
    if (stored !== null) return stored;
    return typeof defaultValue === 'function' ? defaultValue() : defaultValue;
  });

  useEffect(() => {
    if (tab) {
      writeStoredTab(storageKey, tab);
    }
  }, [storageKey, tab]);

  const setTab = useCallback(
    next => {
      setTabState(prev => {
        const resolved = typeof next === 'function' ? next(prev) : next;
        if (resolved) {
          writeStoredTab(storageKey, resolved);
        }
        return resolved;
      });
    },
    [storageKey]
  );

  return [tab, setTab];
}
