import React, { useEffect, useMemo, useRef, useState } from 'react';

export default function SuggestionSelectInput({
  options = [],
  value = '',
  onChange,
  onSelect,
  getOptionKey = item => item.id,
  getSearchText = item => JSON.stringify(item),
  renderPrimary,
  renderSecondary,
  placeholder = 'Search to see suggestions...',
  emptyText = 'No matching items found.',
  maxItems = 12,
  clearOnSelect = true
}) {
  const [showSuggestions, setShowSuggestions] = useState(false);
  const [activeIndex, setActiveIndex] = useState(0);
  const listRef = useRef(null);

  const filtered = useMemo(() => {
    const q = (value || '').trim().toLowerCase();
    if (!q) return options;
    return options.filter(item => getSearchText(item).toLowerCase().includes(q));
  }, [options, value, getSearchText]);

  const visible = useMemo(() => filtered.slice(0, maxItems), [filtered, maxItems]);

  useEffect(() => {
    if (!showSuggestions || !listRef.current) return;
    const el = listRef.current.children?.[activeIndex];
    if (el && typeof el.scrollIntoView === 'function') {
      el.scrollIntoView({ block: 'nearest' });
    }
  }, [activeIndex, showSuggestions]);

  const choose = item => {
    if (onSelect) {
      onSelect(item);
    }
    if (clearOnSelect) {
      onChange('');
    }
    setActiveIndex(0);
    setShowSuggestions(false);
  };

  return (
    <div className="autocomplete-wrap" style={{ flex: 1 }}>
      <input
        type="text"
        role="combobox"
        aria-expanded={showSuggestions}
        aria-autocomplete="list"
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
            } else if (visible.length > 0) {
              setActiveIndex(i => (i + 1) % visible.length);
            }
          } else if (e.key === 'ArrowUp') {
            e.preventDefault();
            if (!showSuggestions) {
              setShowSuggestions(true);
              setActiveIndex(Math.max(0, visible.length - 1));
            } else if (visible.length > 0) {
              setActiveIndex(i => (i - 1 + visible.length) % visible.length);
            }
          } else if (e.key === 'Enter' && showSuggestions && visible.length > 0) {
            e.preventDefault();
            choose(visible[activeIndex] || visible[0]);
          } else if (e.key === 'Escape') {
            setShowSuggestions(false);
          }
        }}
        placeholder={placeholder}
      />
      {showSuggestions && (
        <div className="suggestions-list" ref={listRef}>
          {visible.length > 0 ? (
            visible.map((item, idx) => (
              <button
                key={getOptionKey(item)}
                type="button"
                className={`suggestion-item ${idx === activeIndex ? 'active' : ''}`}
                onMouseEnter={() => setActiveIndex(idx)}
                onMouseDown={e => {
                  e.preventDefault();
                  choose(item);
                }}
              >
                <span>{renderPrimary ? renderPrimary(item) : getSearchText(item)}</span>
                {renderSecondary && <small>{renderSecondary(item)}</small>}
              </button>
            ))
          ) : (
            <div className="suggestion-empty">{emptyText}</div>
          )}
          {filtered.length > visible.length && (
            <div className="suggestion-empty" style={{ borderTop: '1px solid #f1f5f9', fontSize: 11 }}>
              Showing {visible.length} of {filtered.length} patients — type to narrow results
            </div>
          )}
        </div>
      )}
    </div>
  );
}
