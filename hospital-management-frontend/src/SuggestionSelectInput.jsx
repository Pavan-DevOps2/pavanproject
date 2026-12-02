import React, { useMemo, useState } from 'react';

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

  const filtered = useMemo(() => {
    const q = (value || '').trim().toLowerCase();
    if (!q) return options;
    return options.filter(item => getSearchText(item).toLowerCase().includes(q));
  }, [options, value, getSearchText]);

  const choose = item => {
    if (onSelect) {
      onSelect(item);
    }
    if (clearOnSelect) {
      onChange('');
    }
    setShowSuggestions(false);
  };

  return (
    <div className="autocomplete-wrap" style={{ flex: 1 }}>
      <input
        type="text"
        value={value}
        onFocus={() => setShowSuggestions(true)}
        onBlur={() => setTimeout(() => setShowSuggestions(false), 150)}
        onChange={e => {
          onChange(e.target.value);
          setShowSuggestions(true);
        }}
        onKeyDown={e => {
          if (e.key === 'Enter' && showSuggestions && filtered.length > 0) {
            e.preventDefault();
            choose(filtered[0]);
          } else if (e.key === 'Escape') {
            setShowSuggestions(false);
          }
        }}
        placeholder={placeholder}
      />
      {showSuggestions && (
        <div className="suggestions-list">
          {filtered.length > 0 ? (
            filtered.slice(0, maxItems).map(item => (
              <button
                key={getOptionKey(item)}
                type="button"
                className="suggestion-item"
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
        </div>
      )}
    </div>
  );
}
