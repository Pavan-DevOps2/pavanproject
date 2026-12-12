import React, { useEffect, useState } from 'react';
import { CalendarDays } from 'lucide-react';
import {
  formatDateInputMask,
  formatIsoToDdMmYyyy,
  parseDdMmYyyyToIso
} from './opUtils';

export default function DateInput({
  value = '',
  onChange,
  name,
  min,
  max,
  placeholder = 'dd/mm/yyyy',
  required = false,
  disabled = false,
  title = 'Pick date from calendar',
  inputStyle
}) {
  const [text, setText] = useState(() => formatIsoToDdMmYyyy(value));

  useEffect(() => {
    setText(formatIsoToDdMmYyyy(value));
  }, [value]);

  const emitChange = nextIso => {
    if (!onChange) return;
    if (name) {
      onChange({ target: { name, value: nextIso } });
    } else {
      onChange(nextIso);
    }
  };

  const handleTextChange = e => {
    const masked = formatDateInputMask(e.target.value, text, 4);
    setText(masked);
    if (!masked.trim()) {
      emitChange('');
      return;
    }
    if (masked.length === 10) {
      const iso = parseDdMmYyyyToIso(masked);
      if (iso) {
        if (min && iso < min) {
          return;
        }
        if (max && iso > max) {
          return;
        }
        emitChange(iso);
      }
    }
  };

  const handleBlur = () => {
    if (!text.trim()) {
      if (value) emitChange('');
      return;
    }
    const iso = parseDdMmYyyyToIso(text);
    if (!iso || (min && iso < min) || (max && iso > max)) {
      setText(formatIsoToDdMmYyyy(value));
    }
  };

  const handlePickerChange = e => {
    const iso = e.target.value;
    setText(formatIsoToDdMmYyyy(iso));
    emitChange(iso);
  };

  return (
    <div className="dob-input-wrap">
      <input
        type="text"
        name={name}
        className="dob-text-input"
        style={inputStyle}
        inputMode="numeric"
        maxLength={10}
        placeholder={placeholder}
        required={required}
        disabled={disabled}
        value={text}
        onChange={handleTextChange}
        onBlur={handleBlur}
      />
      <CalendarDays size={14} className="dob-cal-icon" aria-hidden="true" />
      <input
        type="date"
        tabIndex={-1}
        min={min}
        max={max}
        disabled={disabled}
        value={parseDdMmYyyyToIso(text) || value || ''}
        onChange={handlePickerChange}
        onClick={e => {
          if (typeof e.currentTarget.showPicker === 'function') {
            try {
              e.currentTarget.showPicker();
            } catch {}
          }
        }}
        aria-label={title}
        title={title}
        className="dob-native-overlay"
      />
    </div>
  );
}
