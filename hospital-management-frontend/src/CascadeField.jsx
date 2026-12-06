import React from 'react';

export function uniqueSorted(values) {
  const seen = new Map();
  for (const v of values) {
    const cleaned = (v || '').trim();
    if (!cleaned) continue;
    const key = cleaned.toLowerCase();
    if (!seen.has(key)) seen.set(key, cleaned);
  }
  return Array.from(seen.values()).sort((a, b) => a.localeCompare(b));
}

export default function CascadeField({
  label,
  value,
  options = [],
  isCustom,
  placeholder,
  optional = false,
  required = false,
  newActionLabel,
  onSelectExisting,
  onEnterCustomMode,
  onExitCustomMode,
  onCustomChange
}) {
  const showInput = isCustom || options.length === 0;
  const addLabel = newActionLabel || `+ New ${label}`;
  return (
    <div className="field">
      <div
        style={{
          display: 'flex',
          justifyContent: 'space-between',
          alignItems: 'center',
          marginBottom: 7
        }}
      >
        <label style={{ marginBottom: 0 }}>
          {label}
          {required && <b> *</b>}
        </label>
        {options.length > 0 && (
          <button
            type="button"
            onClick={() => (showInput ? onExitCustomMode() : onEnterCustomMode())}
            style={{
              border: 0,
              background: 'none',
              color: '#0d9488',
              fontSize: 11,
              fontWeight: 600,
              cursor: 'pointer',
              padding: 0
            }}
          >
            {showInput ? 'Select existing' : addLabel}
          </button>
        )}
      </div>
      {showInput ? (
        <input
          required={required}
          value={value}
          onChange={e => onCustomChange(e.target.value)}
          placeholder={placeholder}
        />
      ) : (
        <select
          required={required}
          value={options.includes(value) ? value : ''}
          onChange={e => {
            if (e.target.value === '__NEW__') {
              onEnterCustomMode();
            } else {
              onSelectExisting(e.target.value);
            }
          }}
        >
          <option value="">
            {optional ? `None / Select ${label.toLowerCase()}` : `Select ${label.toLowerCase()}`}
          </option>
          {options.map(opt => (
            <option key={opt} value={opt}>
              {opt}
            </option>
          ))}
          <option value="__NEW__">+ Add New {label}...</option>
        </select>
      )}
    </div>
  );
}
