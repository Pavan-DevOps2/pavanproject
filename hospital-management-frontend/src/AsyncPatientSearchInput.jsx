import React, { useEffect, useRef, useState } from 'react';
import SuggestionSelectInput from './SuggestionSelectInput';

/**
 * Shared debounced patient search dropdown used across OP, IP, Billing, Pharmacy, and Blood Bank.
 * Shows suggestions only after entering >= minChars (default 3), displays visibleCount (default 6)
 * rows by default, and renders any remaining matches inside the scrollable suggestion box.
 */
export default function AsyncPatientSearchInput({
  value = '',
  onChange,
  onSelect,
  fetchResults,
  getOptionKey = item => item.id,
  renderPrimary,
  renderSecondary,
  placeholder = 'Enter min 3 characters to search patient...',
  emptyText = 'No matching patients found.',
  minChars = 3,
  visibleCount = 6,
  debounceMs = 220,
  clearOnSelect = false,
  leadingIcon = null
}) {
  const [matches, setMatches] = useState([]);
  const [loading, setLoading] = useState(false);
  const justSelectedRef = useRef(false);
  const requestSeqRef = useRef(0);
  const fetchRef = useRef(fetchResults);
  fetchRef.current = fetchResults;

  useEffect(() => {
    const trimmed = (value || '').trim();
    if (trimmed.length < minChars) {
      justSelectedRef.current = false;
      requestSeqRef.current += 1;
      setMatches([]);
      setLoading(false);
      return;
    }
    if (justSelectedRef.current) {
      return;
    }

    const seq = ++requestSeqRef.current;
    setLoading(true);
    const timer = setTimeout(async () => {
      try {
        const list = await fetchRef.current(trimmed);
        if (seq === requestSeqRef.current) {
          setMatches(Array.isArray(list) ? list : []);
        }
      } catch {
        if (seq === requestSeqRef.current) {
          setMatches([]);
        }
      } finally {
        if (seq === requestSeqRef.current) {
          setLoading(false);
        }
      }
    }, debounceMs);

    return () => clearTimeout(timer);
  }, [value, minChars, debounceMs]);

  return (
    <SuggestionSelectInput
      options={matches}
      value={value}
      onUserChange={() => {
        justSelectedRef.current = false;
      }}
      onChange={val => {
        justSelectedRef.current = false;
        onChange(val);
      }}
      onSelect={item => {
        justSelectedRef.current = true;
        if (onSelect) {
          onSelect(item);
        }
      }}
      getOptionKey={getOptionKey}
      renderPrimary={renderPrimary}
      renderSecondary={renderSecondary}
      placeholder={placeholder}
      emptyText={emptyText}
      minChars={minChars}
      visibleCount={visibleCount}
      filterLocally={false}
      loading={loading}
      clearOnSelect={clearOnSelect}
      leadingIcon={leadingIcon}
    />
  );
}
