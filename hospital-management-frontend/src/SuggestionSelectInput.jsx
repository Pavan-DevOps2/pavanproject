import React, { useEffect, useLayoutEffect, useMemo, useRef, useState } from 'react';

const DEFAULT_MAX_SUGGESTIONS_VISIBLE = 10;

export function getSuggestionListFallbackMaxHeight(visibleCount = DEFAULT_MAX_SUGGESTIONS_VISIBLE) {
  return `min(${visibleCount * 53}px, 75vh)`;
}

export function measureSuggestionListMaxHeight(listEl, itemCount, visibleCount = DEFAULT_MAX_SUGGESTIONS_VISIBLE) {
  const fallback = getSuggestionListFallbackMaxHeight(visibleCount);
  if (!listEl || itemCount <= visibleCount) {
    return fallback;
  }
  const targetItem = listEl.children?.[visibleCount - 1];
  if (!targetItem) {
    return fallback;
  }
  const height = targetItem.offsetTop + targetItem.offsetHeight;
  return height > 0 ? `min(${height}px, 75vh)` : fallback;
}

export default function SuggestionSelectInput({
  options = [],
  value = '',
  onChange,
  onSelect,
  getOptionKey = item => item.id,
  getSearchText = item => JSON.stringify(item),
  renderPrimary,
  renderSecondary,
  placeholder = 'Enter min 3 characters to search...',
  emptyText = 'No matching items found.',
  minChars = 3,
  visibleCount = DEFAULT_MAX_SUGGESTIONS_VISIBLE,
  filterLocally = true,
  loading = false,
  loadingText = 'Searching...',
  clearOnSelect = true,
  filterQuery,
  onUserChange,
  disabled = false,
  leadingIcon = null,
  inputStyle = undefined,
  wrapClassName = ''
}) {
  const fallbackMaxHeight = getSuggestionListFallbackMaxHeight(visibleCount);
  const [showSuggestions, setShowSuggestions] = useState(false);
  const [activeIndex, setActiveIndex] = useState(0);
  const [listMaxHeight, setListMaxHeight] = useState(fallbackMaxHeight);
  const listRef = useRef(null);

  const rawFilterQuery = filterQuery !== undefined ? filterQuery : value;
  const trimmedQuery = (rawFilterQuery || '').trim().toLowerCase();
  const hasMinQuery = trimmedQuery.length >= minChars;

  const filtered = useMemo(() => {
    if (!hasMinQuery) return [];
    if (!filterLocally) return options;
    if (!trimmedQuery) return options;
    return options.filter(item => getSearchText(item).toLowerCase().includes(trimmedQuery));
  }, [options, trimmedQuery, hasMinQuery, filterLocally, getSearchText]);

  const visible = filtered;

  useLayoutEffect(() => {
    if (!showSuggestions || !hasMinQuery || !listRef.current) {
      setListMaxHeight(fallbackMaxHeight);
      return;
    }
    listRef.current.scrollTop = 0;
    setListMaxHeight(measureSuggestionListMaxHeight(listRef.current, visible.length, visibleCount));
  }, [showSuggestions, hasMinQuery, visible.length, trimmedQuery, options, visibleCount, fallbackMaxHeight]);

  useEffect(() => {
    if (!showSuggestions || !hasMinQuery || !listRef.current) return;
    const el = listRef.current.children?.[activeIndex];
    if (el && typeof el.scrollIntoView === 'function') {
      el.scrollIntoView({ block: 'nearest' });
    }
  }, [activeIndex, showSuggestions, hasMinQuery]);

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
    <div className={`autocomplete-wrap ${wrapClassName}`.trim()} style={{ flex: 1 }}>
      {leadingIcon && (
        <span
          aria-hidden="true"
          style={{
            position: 'absolute',
            left: 11,
            top: '50%',
            transform: 'translateY(-50%)',
            color: '#64748b',
            display: 'inline-flex',
            pointerEvents: 'none',
            zIndex: 1
          }}
        >
          {leadingIcon}
        </span>
      )}
      <input
        type="text"
        role="combobox"
        aria-expanded={!disabled && showSuggestions && hasMinQuery}
        aria-autocomplete="list"
        disabled={disabled}
        value={value}
        style={leadingIcon ? { paddingLeft: 34, ...inputStyle } : inputStyle}
        onFocus={() => {
          if (disabled) return;
          setActiveIndex(0);
          setShowSuggestions(true);
        }}
        onClick={() => {
          if (disabled) return;
          if (!showSuggestions) {
            setActiveIndex(0);
            setShowSuggestions(true);
          }
        }}
        onBlur={() => setTimeout(() => setShowSuggestions(false), 150)}
        onChange={e => {
          if (onUserChange) onUserChange(e.target.value);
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
            } else if (hasMinQuery && visible.length > 0) {
              setActiveIndex(i => (i + 1) % visible.length);
            }
          } else if (e.key === 'ArrowUp') {
            e.preventDefault();
            if (!showSuggestions) {
              setShowSuggestions(true);
              setActiveIndex(Math.max(0, visible.length - 1));
            } else if (hasMinQuery && visible.length > 0) {
              setActiveIndex(i => (i - 1 + visible.length) % visible.length);
            }
          } else if (e.key === 'Enter' && showSuggestions && hasMinQuery && visible.length > 0) {
            e.preventDefault();
            choose(visible[activeIndex] || visible[0]);
          } else if (e.key === 'Escape') {
            setShowSuggestions(false);
          }
        }}
        placeholder={placeholder}
      />
      {!disabled && showSuggestions && hasMinQuery && (
        <div
          className="suggestions-list"
          ref={listRef}
          style={{ maxHeight: listMaxHeight, overflowY: 'auto' }}
        >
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
            <div className="suggestion-empty">{loading ? loadingText : emptyText}</div>
          )}
        </div>
      )}
    </div>
  );
}
