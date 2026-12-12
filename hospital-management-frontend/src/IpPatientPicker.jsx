import React, { useEffect, useMemo, useState } from 'react';
import { X } from 'lucide-react';
import SuggestionSelectInput from './SuggestionSelectInput';

export default function IpPatientPicker({
  patients = [],
  selectedIpid = '',
  onSelect,
  showDepartmentFilter = true,
  department: controlledDept,
  onDepartmentChange,
  placeholder = 'Click to browse or search Name / IPID / Bed...',
  emptyText = 'No matching admitted patients.',
  visibleCount = 6,
  allowClear = true,
  compact = false
}) {
  const [internalDept, setInternalDept] = useState('');
  const deptValue = controlledDept !== undefined ? controlledDept : internalDept;
  const setDeptValue = next => {
    if (onDepartmentChange) onDepartmentChange(next);
    else setInternalDept(next);
  };

  const selectedPatient = useMemo(
    () => patients.find(p => p.ipid === selectedIpid) || null,
    [patients, selectedIpid]
  );

  const [queryText, setQueryText] = useState('');

  useEffect(() => {
    if (selectedPatient) {
      setQueryText(`${selectedPatient.patientName} (${selectedPatient.ipid})`);
    } else if (!selectedIpid) {
      setQueryText('');
    } else {
      setQueryText(selectedIpid);
    }
  }, [selectedIpid, selectedPatient]);

  const departmentCounts = useMemo(() => {
    const map = new Map();
    for (const p of patients) {
      const dept = (p.specialization || 'General').trim();
      map.set(dept, (map.get(dept) || 0) + 1);
    }
    return [...map.entries()].sort((a, b) => a[0].localeCompare(b[0]));
  }, [patients]);

  const scopedPatients = useMemo(() => {
    if (!showDepartmentFilter || !deptValue) return patients;
    return patients.filter(p => (p.specialization || 'General').trim() === deptValue);
  }, [patients, showDepartmentFilter, deptValue]);

  // If the box currently shows the already-selected patient label, treat query as empty
  // on focus/browse unless the user actually edits the text to search for someone else.
  const selectedLabel = selectedPatient
    ? `${selectedPatient.patientName} (${selectedPatient.ipid})`
    : '';
  const effectiveSearchValue = queryText === selectedLabel ? '' : queryText;

  return (
    <div
      className={compact ? 'phm-ip-picker-compact' : undefined}
      style={{ display: 'flex', gap: compact ? 8 : 6, alignItems: 'center', width: compact ? 'auto' : '100%' }}
    >
      {showDepartmentFilter && (
        <select
          className={compact ? 'phm-ip-dept-select' : undefined}
          value={deptValue}
          onChange={e => {
            const nextDept = e.target.value;
            setDeptValue(nextDept);
            if (selectedPatient && nextDept && (selectedPatient.specialization || 'General').trim() !== nextDept) {
              setQueryText('');
              if (onSelect) onSelect(null);
            }
          }}
          style={compact ? undefined : { maxWidth: 185, flexShrink: 0 }}
          title="Filter patients by Department"
        >
          <option value="">All Depts ({patients.length})</option>
          {departmentCounts.map(([dept, count]) => (
            <option key={dept} value={dept}>
              {dept} ({count})
            </option>
          ))}
        </select>
      )}

      <div
        className={compact ? 'phm-ip-patient-input-wrap' : undefined}
        style={{ position: 'relative', flex: compact ? '0 1 auto' : 1, minWidth: 0, display: 'flex', alignItems: 'center' }}
      >
        <SuggestionSelectInput
          options={scopedPatients}
          value={queryText}
          filterQuery={effectiveSearchValue}
          minChars={0}
          onChange={val => {
            setQueryText(val);
            if (!val && selectedIpid && onSelect) {
              onSelect(null);
            }
          }}
          onSelect={item => {
            setQueryText(`${item.patientName} (${item.ipid})`);
            if (onSelect) onSelect(item);
          }}
          clearOnSelect={false}
          visibleCount={visibleCount}
          getOptionKey={p => p.id || p.ipid}
          getSearchText={p =>
            `${p.patientName || ''} ${p.ipid || ''} ${p.pmrn || ''} ${p.bedNumber || ''} ${p.wardName || ''} ${p.specialization || ''} ${p.doctor || ''} ${p.mobileNumber || ''}`
          }
          renderPrimary={p => `${p.patientName} (${p.ipid})`}
          renderSecondary={p =>
            `${p.wardName || '-'} / Bed ${p.bedNumber || '-'} · ${p.specialization || '-'} · ${p.doctor || '-'}`
          }
          placeholder={placeholder}
          emptyText={emptyText}
          inputStyle={
            allowClear && (queryText || selectedIpid)
              ? { paddingRight: 30, ...(compact ? { height: 34, fontSize: 12.5, borderRadius: 9 } : {}) }
              : compact
                ? { height: 34, fontSize: 12.5, borderRadius: 9 }
                : undefined
          }
        />

        {allowClear && (queryText || selectedIpid) && (
          <button
            type="button"
            title="Clear selected patient"
            onMouseDown={e => {
              e.preventDefault();
              setQueryText('');
              if (onSelect) onSelect(null);
            }}
            style={{
              position: 'absolute',
              right: 8,
              top: '50%',
              transform: 'translateY(-50%)',
              border: 0,
              background: '#f1f5f9',
              color: '#475569',
              borderRadius: '50%',
              width: 20,
              height: 20,
              display: 'grid',
              placeItems: 'center',
              cursor: 'pointer',
              padding: 0
            }}
          >
            <X size={12} />
          </button>
        )}
      </div>
    </div>
  );
}
