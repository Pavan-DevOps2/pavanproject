import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { ChevronDown } from 'lucide-react';

export function readStoredSpecializations(storageKey) {
  if (!storageKey || typeof window === 'undefined' || !window.localStorage) {
    return null;
  }
  try {
    const raw = window.localStorage.getItem(storageKey);
    if (raw === null) return null;
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? parsed.filter(item => typeof item === 'string') : null;
  } catch {
    return null;
  }
}

export function writeStoredSpecializations(storageKey, specs) {
  if (!storageKey || typeof window === 'undefined' || !window.localStorage) {
    return;
  }
  try {
    window.localStorage.setItem(storageKey, JSON.stringify(specs));
  } catch {
    // ignore storage quota errors
  }
}

export function usePersistedSpecializations(allNames = [], storageKey) {
  const [storedSpecs, setStoredSpecs] = useState(() => readStoredSpecializations(storageKey));

  const selectedSet = useMemo(() => {
    if (storedSpecs === null) {
      return new Set(allNames);
    }
    const valid = new Set(allNames);
    return new Set(storedSpecs.filter(name => valid.has(name)));
  }, [storedSpecs, allNames]);

  const persist = useCallback(
    nextList => {
      setStoredSpecs(nextList);
      writeStoredSpecializations(storageKey, nextList);
    },
    [storageKey]
  );

  const toggleSpec = useCallback(
    name => {
      const nextSet = new Set(selectedSet);
      if (nextSet.has(name)) {
        nextSet.delete(name);
      } else {
        nextSet.add(name);
      }
      const ordered = allNames.filter(n => nextSet.has(n));
      persist(ordered);
    },
    [allNames, selectedSet, persist]
  );

  const selectAll = useCallback(() => {
    persist([...allNames]);
  }, [allNames, persist]);

  const clearAll = useCallback(() => {
    persist([]);
  }, [persist]);

  const ensureSpecsIncluded = useCallback(
    extraNames => {
      if (storedSpecs === null || !extraNames?.length) return;
      const nextSet = new Set(selectedSet);
      let changed = false;
      for (const name of extraNames) {
        if (allNames.includes(name) && !nextSet.has(name)) {
          nextSet.add(name);
          changed = true;
        }
      }
      if (changed) {
        persist(allNames.filter(n => nextSet.has(n)));
      }
    },
    [storedSpecs, selectedSet, allNames, persist]
  );

  return {
    hasSavedSelection: storedSpecs !== null,
    selectedSet,
    toggleSpec,
    selectAll,
    clearAll,
    ensureSpecsIncluded
  };
}

export default function SpecializationSelector({
  names = [],
  selectedSet,
  onToggle,
  onSelectAll,
  onClearAll,
  label = 'Required Specializations',
  inGrid = false,
  searchable = false,
  itemNoun = 'specializations',
  emptyPlaceholder = 'Select required specializations...'
}) {
  const [open, setOpen] = useState(false);
  const [search, setSearch] = useState('');
  const wrapRef = useRef(null);

  useEffect(() => {
    if (!open) {
      setSearch('');
      return;
    }
    const handleOutside = e => {
      if (wrapRef.current && !wrapRef.current.contains(e.target)) {
        setOpen(false);
      }
    };
    const handleEscape = e => {
      if (e.key === 'Escape') {
        setOpen(false);
      }
    };
    document.addEventListener('mousedown', handleOutside);
    document.addEventListener('keydown', handleEscape);
    return () => {
      document.removeEventListener('mousedown', handleOutside);
      document.removeEventListener('keydown', handleEscape);
    };
  }, [open]);

  if (names.length === 0) return null;

  const selectedNames = names.filter(n => selectedSet.has(n));
  const summaryText =
    selectedNames.length === 0
      ? emptyPlaceholder
      : selectedNames.length === names.length
        ? `All (${names.length})`
        : selectedNames.length <= 2
          ? selectedNames.join(', ')
          : `${selectedNames.length} of ${names.length} ${itemNoun} selected`;
  const q = searchable ? search.trim().toLowerCase() : '';
  const visibleNames = q ? names.filter(n => n.toLowerCase().includes(q)) : names;

  return (
    <div
      className="field"
      ref={wrapRef}
      style={inGrid ? undefined : { maxWidth: 420, marginBottom: 16 }}
    >
      <label>{label}</label>
      <div className="autocomplete-wrap">
        <button
          type="button"
          aria-haspopup="listbox"
          aria-expanded={open}
          onClick={() => setOpen(v => !v)}
          style={{
            width: '100%',
            minHeight: 38,
            padding: '8px 11px',
            borderRadius: 7,
            border: `1px solid ${open ? '#0d9488' : '#dce5ed'}`,
            boxShadow: open ? '0 0 0 3px #0d948817' : 'none',
            background: '#fff',
            color: selectedNames.length === 0 ? '#8090a5' : '#243b53',
            font: "500 12px 'DM Sans', sans-serif",
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
            gap: 8,
            cursor: 'pointer',
            textAlign: 'left'
          }}
        >
          <span style={{ overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
            {summaryText}
          </span>
          <ChevronDown
            size={15}
            style={{
              color: '#64748b',
              flexShrink: 0,
              transform: open ? 'rotate(180deg)' : 'none',
              transition: 'transform 0.15s ease'
            }}
          />
        </button>

        {open && (
          <div
            className="suggestions-list"
            role="listbox"
            aria-multiselectable="true"
            style={{ maxHeight: 'min(360px, 55vh)', overflowY: 'auto', minWidth: 280 }}
          >
            <div
              style={{
                position: 'sticky',
                top: 0,
                zIndex: 1,
                background: '#f8fafc',
                borderBottom: '1px solid #e1e8f0',
                padding: '8px 10px',
                display: 'grid',
                gap: 6
              }}
            >
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8 }}>
                <span style={{ fontSize: 11, fontWeight: 600, color: '#486581' }}>
                  {selectedNames.length} / {names.length} selected
                </span>
                <div style={{ display: 'flex', gap: 6 }}>
                  <button type="button" className="btn light btn-sm" onClick={onSelectAll}>
                    All
                  </button>
                  <button type="button" className="btn light btn-sm" onClick={onClearAll}>
                    Clear
                  </button>
                  <button type="button" className="btn primary btn-sm" onClick={() => setOpen(false)}>
                    Done
                  </button>
                </div>
              </div>
              {searchable && (
                <input
                  type="text"
                  value={search}
                  onChange={e => setSearch(e.target.value)}
                  placeholder={`Filter ${itemNoun}...`}
                  style={{ width: '100%', padding: '5px 8px', fontSize: 12 }}
                />
              )}
            </div>

            {visibleNames.map(name => {
              const active = selectedSet.has(name);
              return (
                <button
                  key={name}
                  type="button"
                  role="option"
                  aria-selected={active}
                  className={`suggestion-item ${active ? 'active' : ''}`}
                  onClick={() => onToggle(name)}
                  style={{
                    flexDirection: 'row',
                    alignItems: 'center',
                    gap: 10,
                    padding: '8px 12px'
                  }}
                >
                  <input
                    type="checkbox"
                    checked={active}
                    readOnly
                    tabIndex={-1}
                    style={{ pointerEvents: 'none' }}
                  />
                  <span>{name}</span>
                </button>
              );
            })}
          </div>
        )}
      </div>
    </div>
  );
}
