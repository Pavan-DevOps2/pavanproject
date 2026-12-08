import React, { useEffect, useLayoutEffect, useMemo, useRef, useState } from 'react';
import { measureSuggestionListMaxHeight } from './SuggestionSelectInput';

export default function AddressFilterInput({
  value,
  onChange,
  onSelect,
  onEnter,
  savedAddresses = [],
  placeholder = 'Enter min 3 characters to search by locality, village, mandal, district, or pin...'
}) {
  const [showSuggestions, setShowSuggestions] = useState(false);
  const [activeIndex, setActiveIndex] = useState(0);
  const [listMaxHeight, setListMaxHeight] = useState('min(530px, 75vh)');
  const listRef = useRef(null);

  const trimmedQuery = (value || '').trim().toLowerCase();
  const hasMinQuery = trimmedQuery.length >= 3;

  const filteredSuggestions = useMemo(() => {
    if (!hasMinQuery) return [];
    return savedAddresses.filter(a => {
      const haystack = [a.locality, a.village, a.mandal, a.district, a.state, a.country, a.pin]
        .filter(Boolean)
        .join(' ')
        .toLowerCase();
      return haystack.includes(trimmedQuery);
    });
  }, [savedAddresses, trimmedQuery, hasMinQuery]);

  const visibleSuggestions = filteredSuggestions;

  useLayoutEffect(() => {
    if (!showSuggestions || !hasMinQuery || !listRef.current) {
      setListMaxHeight('min(530px, 75vh)');
      return;
    }
    listRef.current.scrollTop = 0;
    setListMaxHeight(measureSuggestionListMaxHeight(listRef.current, visibleSuggestions.length));
  }, [showSuggestions, hasMinQuery, visibleSuggestions.length, trimmedQuery]);

  useEffect(() => {
    if (!showSuggestions || !hasMinQuery || !listRef.current) return;
    const el = listRef.current.children?.[activeIndex];
    if (el && typeof el.scrollIntoView === 'function') {
      el.scrollIntoView({ block: 'nearest' });
    }
  }, [activeIndex, showSuggestions, hasMinQuery]);

  const handleSelect = chosen => {
    const selectedText =
      [chosen.locality, chosen.village, chosen.mandal, chosen.district, chosen.pin]
        .filter(Boolean)
        .join(', ') ||
      [chosen.state, chosen.country].filter(Boolean).join(', ');
    onChange(selectedText);
    setShowSuggestions(false);
    setActiveIndex(0);
    if (onSelect) {
      onSelect(selectedText, chosen);
    }
  };

  return (
    <div className="autocomplete-wrap">
      <input
        type="text"
        value={value}
        onFocus={() => {
          setActiveIndex(0);
          setShowSuggestions(true);
        }}
        onBlur={() => setTimeout(() => setShowSuggestions(false), 150)}
        onChange={e => {
          onChange(e.target.value);
          setActiveIndex(0);
          setShowSuggestions(true);
        }}
        onKeyDown={e => {
          if (e.key === 'ArrowDown') {
            e.preventDefault();
            if (!showSuggestions) {
              setShowSuggestions(true);
              setActiveIndex(0);
            } else if (visibleSuggestions.length > 0) {
              setActiveIndex(i => (i + 1) % visibleSuggestions.length);
            }
          } else if (e.key === 'ArrowUp') {
            e.preventDefault();
            if (!showSuggestions) {
              setShowSuggestions(true);
              setActiveIndex(Math.max(0, visibleSuggestions.length - 1));
            } else if (visibleSuggestions.length > 0) {
              setActiveIndex(i => (i - 1 + visibleSuggestions.length) % visibleSuggestions.length);
            }
          } else if (e.key === 'Enter') {
            if (showSuggestions && visibleSuggestions.length > 0) {
              e.preventDefault();
              handleSelect(visibleSuggestions[activeIndex] || visibleSuggestions[0]);
            } else if (onEnter) {
              e.preventDefault();
              setShowSuggestions(false);
              onEnter();
            }
          } else if (e.key === 'Escape' && showSuggestions) {
            e.preventDefault();
            setShowSuggestions(false);
          }
        }}
        placeholder={placeholder}
      />
      {showSuggestions && hasMinQuery && savedAddresses.length > 0 && (
        <div
          className="suggestions-list"
          ref={listRef}
          style={{ maxHeight: listMaxHeight, overflowY: 'auto' }}
        >
          {visibleSuggestions.length > 0 ? (
            visibleSuggestions.map((a, idx) => (
              <button
                key={a.id}
                type="button"
                className={`suggestion-item ${idx === activeIndex ? 'active' : ''}`}
                onMouseEnter={() => setActiveIndex(idx)}
                onMouseDown={e => {
                  e.preventDefault();
                  handleSelect(a);
                }}
              >
                <span>
                  {[a.locality, a.village, a.mandal, a.district]
                    .filter(Boolean)
                    .join(', ') || 'Saved Address'}
                </span>
                <small>
                  {[a.state, a.country, a.pin ? `PIN: ${a.pin}` : '']
                    .filter(Boolean)
                    .join(' · ')}
                </small>
              </button>
            ))
          ) : (
            <div className="suggestion-empty">No matching saved addresses found.</div>
          )}
        </div>
      )}
    </div>
  );
}
