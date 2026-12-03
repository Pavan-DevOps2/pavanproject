import React, { useMemo, useState } from 'react';

export default function AddressFilterInput({
  value,
  onChange,
  onSelect,
  onEnter,
  savedAddresses = [],
  placeholder = 'Search by locality, village, mandal, district, or pin...'
}) {
  const [showSuggestions, setShowSuggestions] = useState(false);

  const filteredSuggestions = useMemo(() => {
    const q = (value || '').trim().toLowerCase();
    return savedAddresses.filter(a => {
      if (!q) return true;
      const haystack = [a.locality, a.village, a.mandal, a.district, a.state, a.country, a.pin]
        .filter(Boolean)
        .join(' ')
        .toLowerCase();
      return haystack.includes(q);
    });
  }, [savedAddresses, value]);

  const handleSelect = chosen => {
    const selectedText =
      [chosen.locality, chosen.village, chosen.mandal, chosen.district, chosen.pin]
        .filter(Boolean)
        .join(', ') ||
      [chosen.state, chosen.country].filter(Boolean).join(', ');
    onChange(selectedText);
    setShowSuggestions(false);
    if (onSelect) {
      onSelect(selectedText);
    }
  };

  return (
    <div className="autocomplete-wrap">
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
          if (e.key === 'Enter' && onEnter) {
            e.preventDefault();
            setShowSuggestions(false);
            onEnter();
          }
        }}
        placeholder={placeholder}
      />
      {showSuggestions && savedAddresses.length > 0 && (
        <div className="suggestions-list">
          {filteredSuggestions.length > 0 ? (
            filteredSuggestions.slice(0, 12).map(a => (
              <button
                key={a.id}
                type="button"
                className="suggestion-item"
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
