import React, { useEffect, useMemo, useState } from 'react';
import {
  BedDouble,
  Clock,
  PauseCircle,
  PlayCircle,
  RefreshCw,
  RotateCcw,
  Save,
  Trash2,
  Zap
} from 'lucide-react';
import {
  createIpAutoSchedule,
  deleteIpAutoSchedule,
  getBulkIpSummary,
  getIpAutoOccupancySummary,
  getIpAutoScheduleLogs,
  getIpAutoSchedules,
  getOpDepartments,
  runIpAutoScheduleNow,
  toggleIpAutoSchedule,
  updateIpAutoSchedule
} from './api';
import { extractErrorMessage, formatAgeRange } from './opUtils';
import PaginationBar from './PaginationBar';
import SpecializationSelector, { usePersistedSpecializations } from './SpecializationSelector';

const OCCUPANCY_OPTIONS = [75, 80, 85, 90];
const WEEKDAYS = [
  { key: 'MONDAY', short: 'Mon' },
  { key: 'TUESDAY', short: 'Tue' },
  { key: 'WEDNESDAY', short: 'Wed' },
  { key: 'THURSDAY', short: 'Thu' },
  { key: 'FRIDAY', short: 'Fri' },
  { key: 'SATURDAY', short: 'Sat' },
  { key: 'SUNDAY', short: 'Sun' }
];
const ALL_DAYS = WEEKDAYS.map(d => d.key);

export default function IpAutoScheduleScreen({ opDepartments: propDepts = [] }) {
  const [departments, setDepartments] = useState(propDepts);
  const [bulkSummary, setBulkSummary] = useState({
    totalEligibleMale: 0,
    totalEligibleFemale: 0,
    totalAvailableBeds: 0,
    departments: []
  });
  const [occupancy, setOccupancy] = useState(null);
  const [schedules, setSchedules] = useState([]);
  const [logs, setLogs] = useState([]);
  const [logPage, setLogPage] = useState(1);
  const [logPageSize, setLogPageSize] = useState(10);
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [runningId, setRunningId] = useState(null);
  const [notice, setNotice] = useState({ type: '', text: '' });

  const [editingId, setEditingId] = useState(null);
  const [name, setName] = useState('IP 80% Occupancy & Case-Sheet Agent');
  const [startTime, setStartTime] = useState('08:00');
  const [endTime, setEndTime] = useState('20:00');
  const [intervalMinutes, setIntervalMinutes] = useState(30);
  const [minOccupancyPercent, setMinOccupancyPercent] = useState(80);
  const [autoDischargeEnabled, setAutoDischargeEnabled] = useState(true);
  const [minStayHours, setMinStayHours] = useState(24);
  const [maxAdmissionsPerRun, setMaxAdmissionsPerRun] = useState(15);
  const [maxDischargesPerRun, setMaxDischargesPerRun] = useState(10);
  const [createDischargeSummary, setCreateDischargeSummary] = useState(true);
  const [spreadAcrossDepartments, setSpreadAcrossDepartments] = useState(true);
  const [activeDays, setActiveDays] = useState(ALL_DAYS);
  const [enabled, setEnabled] = useState(true);
  const [targets, setTargets] = useState({});

  const deptRows = useMemo(() => {
    if (bulkSummary.departments && bulkSummary.departments.length > 0) {
      return bulkSummary.departments;
    }
    return (departments || []).map(d => ({
      department: d.name,
      availableTotalBeds: 0,
      availableMaleBeds: 0,
      availableFemaleBeds: 0,
      eligibleOpMale: 0,
      eligibleOpFemale: 0
    }));
  }, [bulkSummary.departments, departments]);

  const deptMetaByName = useMemo(() => {
    const map = {};
    for (const d of departments || []) {
      if (d?.name) map[d.name] = d;
    }
    return map;
  }, [departments]);

  const allDeptNames = useMemo(() => deptRows.map(d => d.department), [deptRows]);
  const {
    hasSavedSelection,
    selectedSet,
    toggleSpec,
    selectAll,
    clearAll,
    ensureSpecsIncluded
  } = usePersistedSpecializations(allDeptNames, 'hms_auto_ip_selected_specializations');

  const visibleDeptRows = useMemo(
    () => deptRows.filter(d => selectedSet.has(d.department)),
    [deptRows, selectedSet]
  );

  const totalMale = visibleDeptRows.reduce((s, d) => s + (targets[d.department]?.maleTarget || 0), 0);
  const totalFemale = visibleDeptRows.reduce((s, d) => s + (targets[d.department]?.femaleTarget || 0), 0);
  const grandTotal = totalMale + totalFemale;

  const loadAll = async () => {
    setLoading(true);
    try {
      const [occRes, schedRes, logRes, summaryRes] = await Promise.all([
        getIpAutoOccupancySummary(),
        getIpAutoSchedules(),
        getIpAutoScheduleLogs({ limit: 100 }),
        getBulkIpSummary()
      ]);
      setOccupancy(occRes.data || null);
      setSchedules(schedRes.data || []);
      setLogs(logRes.data || []);
      if (summaryRes?.data) {
        setBulkSummary(summaryRes.data);
        setTargets(prev => {
          const next = { ...prev };
          for (const d of summaryRes.data.departments || []) {
            if (!next[d.department]) {
              next[d.department] = { maleTarget: 0, femaleTarget: 0 };
            }
          }
          return next;
        });
      }
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load IP auto schedules.') });
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    if (propDepts.length > 0) {
      setDepartments(propDepts);
    } else {
      getOpDepartments()
        .then(({ data }) => setDepartments(data || []))
        .catch(() => {});
    }
    loadAll();
  }, [propDepts]);

  const toggleDay = key => {
    setActiveDays(prev => (prev.includes(key) ? prev.filter(d => d !== key) : [...prev, key]));
  };

  const updateDeptTarget = (dept, field, raw) => {
    const val = Math.max(0, Math.min(500, Number.parseInt(raw || '0', 10) || 0));
    setTargets(prev => ({
      ...prev,
      [dept]: { ...(prev[dept] || { maleTarget: 0, femaleTarget: 0 }), [field]: val }
    }));
  };

  const resetTargets = () => {
    const reset = {};
    for (const d of deptRows) {
      reset[d.department] = { maleTarget: 0, femaleTarget: 0 };
    }
    setTargets(reset);
  };

  const resetForm = () => {
    setEditingId(null);
    setName('IP 80% Occupancy & Case-Sheet Agent');
    setStartTime('08:00');
    setEndTime('20:00');
    setIntervalMinutes(30);
    setMinOccupancyPercent(80);
    setAutoDischargeEnabled(true);
    setMinStayHours(24);
    setMaxAdmissionsPerRun(15);
    setMaxDischargesPerRun(10);
    setCreateDischargeSummary(true);
    setSpreadAcrossDepartments(true);
    setActiveDays(ALL_DAYS);
    setEnabled(true);
    resetTargets();
  };

  const editSchedule = s => {
    setEditingId(s.id);
    setName(s.name || 'IP Occupancy Agent');
    setStartTime(String(s.startTime || '08:00').slice(0, 5));
    setEndTime(String(s.endTime || '20:00').slice(0, 5));
    setIntervalMinutes(s.intervalMinutes || 30);
    setMinOccupancyPercent(s.minOccupancyPercent || 80);
    setAutoDischargeEnabled(Boolean(s.autoDischargeEnabled));
    setMinStayHours(s.minStayHours || 24);
    setMaxAdmissionsPerRun(s.maxAdmissionsPerRun || 15);
    setMaxDischargesPerRun(s.maxDischargesPerRun ?? 10);
    setCreateDischargeSummary(Boolean(s.createDischargeSummary));
    setSpreadAcrossDepartments(Boolean(s.spreadAcrossDepartments));
    setActiveDays(s.activeDays?.length ? s.activeDays : ALL_DAYS);
    setEnabled(Boolean(s.enabled));

    const nextTargets = {};
    for (const d of deptRows) {
      nextTargets[d.department] = { maleTarget: 0, femaleTarget: 0 };
    }
    const activeSpecs = new Set(s.preferredDepartments || []);
    for (const item of s.items || []) {
      nextTargets[item.department] = {
        maleTarget: item.maleTarget || 0,
        femaleTarget: item.femaleTarget || 0
      };
      if ((item.maleTarget || 0) + (item.femaleTarget || 0) > 0) {
        activeSpecs.add(item.department);
      }
    }
    if (activeSpecs.size > 0) {
      ensureSpecsIncluded(Array.from(activeSpecs));
    }
    setTargets(nextTargets);
    setNotice({ type: '', text: '' });
  };

  const handleSave = async e => {
    e.preventDefault();
    if (activeDays.length === 0) {
      setNotice({ type: 'error', text: 'Select at least one active weekday.' });
      return;
    }
    if (visibleDeptRows.length === 0) {
      setNotice({ type: 'error', text: 'Select at least one department / specialization.' });
      return;
    }
    setSaving(true);
    setNotice({ type: '', text: '' });
    try {
      const selectedDeptNames = visibleDeptRows.map(d => d.department);
      const preferredDepartments =
        selectedDeptNames.length === allDeptNames.length ? [] : selectedDeptNames;
      const items = visibleDeptRows
        .map(d => ({
          department: d.department,
          maleTarget: targets[d.department]?.maleTarget || 0,
          femaleTarget: targets[d.department]?.femaleTarget || 0
        }))
        .filter(it => it.maleTarget + it.femaleTarget > 0);

      const payload = {
        name: name.trim(),
        startTime: startTime.length === 5 ? `${startTime}:00` : startTime,
        endTime: endTime.length === 5 ? `${endTime}:00` : endTime,
        intervalMinutes: Number(intervalMinutes),
        activeDays,
        minOccupancyPercent: Number(minOccupancyPercent),
        autoDischargeEnabled: Boolean(autoDischargeEnabled),
        minStayHours: Number(minStayHours),
        maxAdmissionsPerRun: Number(maxAdmissionsPerRun),
        maxDischargesPerRun: Number(maxDischargesPerRun),
        createDischargeSummary: Boolean(createDischargeSummary),
        spreadAcrossDepartments: Boolean(spreadAcrossDepartments),
        preferredDepartments,
        enabled: Boolean(enabled),
        items
      };
      if (editingId) {
        await updateIpAutoSchedule(editingId, payload);
        setNotice({ type: 'success', text: 'IP Auto-Schedule updated.' });
      } else {
        await createIpAutoSchedule(payload);
        setNotice({ type: 'success', text: 'IP Auto-Schedule created.' });
      }
      resetForm();
      await loadAll();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to save IP auto schedule.') });
    } finally {
      setSaving(false);
    }
  };

  const handleRunNow = async s => {
    setRunningId(s.id);
    setNotice({ type: '', text: '' });
    try {
      const { data } = await runIpAutoScheduleNow(s.id);
      setNotice({
        type: data.status === 'FAILED' ? 'error' : 'success',
        text: data.summaryText || data.errorMessage || `Run finished (${data.status}).`
      });
      await loadAll();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to run IP auto schedule.') });
    } finally {
      setRunningId(null);
    }
  };

  const handleToggle = async s => {
    try {
      await toggleIpAutoSchedule(s.id);
      await loadAll();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to toggle IP schedule.') });
    }
  };

  const handleDelete = async s => {
    if (!window.confirm(`Delete IP Auto-Schedule "${s.name}"?`)) return;
    try {
      await deleteIpAutoSchedule(s.id);
      if (editingId === s.id) resetForm();
      await loadAll();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to delete IP schedule.') });
    }
  };

  const pagedLogs = useMemo(() => {
    const start = (logPage - 1) * logPageSize;
    return logs.slice(start, start + logPageSize);
  }, [logs, logPage, logPageSize]);

  return (
    <div className="old-reg-stack">
      {/* Live Occupancy Summary */}
      <div className="card form-card">
        <div className="card-header" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 10 }}>
          <div>
            <h2 style={{ margin: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
              <BedDouble size={20} color="#0d9488" />
              IP Bed Occupancy &amp; Auto-Discharge Agent
            </h2>
            <p className="muted" style={{ margin: '4px 0 0' }}>
              Maintains minimum bed occupancy at <b>75% / 80% / 85% / 90%</b> by progressing Model Case Sheet hospital days,
              auto-discharging eligible <code>SYSTEM</code> stays, and topping up admissions across selected departments.
            </p>
          </div>
          <button type="button" className="btn outline btn-sm" onClick={loadAll} disabled={loading}>
            <RefreshCw size={14} /> Refresh
          </button>
        </div>

        {occupancy && (
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(150px, 1fr))', gap: 10, marginBottom: 14 }}>
            <div className="stat-card" style={{ padding: 12, borderRadius: 8, background: '#f8fafc', border: '1px solid #e2e8f0' }}>
              <small className="muted">Operational Beds</small>
              <div style={{ fontSize: 20, fontWeight: 700 }}>{occupancy.totalActiveBeds}</div>
            </div>
            <div className="stat-card" style={{ padding: 12, borderRadius: 8, background: '#f0fdfa', border: '1px solid #99f6e4' }}>
              <small className="muted">Occupied / Occupancy</small>
              <div style={{ fontSize: 20, fontWeight: 700, color: '#0f766e' }}>
                {occupancy.occupiedBeds} ({occupancy.currentOccupancyPct}%)
              </div>
            </div>
            <div className="stat-card" style={{ padding: 12, borderRadius: 8, background: '#f8fafc', border: '1px solid #e2e8f0' }}>
              <small className="muted">Available Beds</small>
              <div style={{ fontSize: 20, fontWeight: 700 }}>{occupancy.availableBeds}</div>
            </div>
            <div className="stat-card" style={{ padding: 12, borderRadius: 8, background: '#f8fafc', border: '1px solid #e2e8f0' }}>
              <small className="muted">Admitted (SYSTEM / ACTUAL)</small>
              <div style={{ fontSize: 18, fontWeight: 700 }}>
                {occupancy.systemAdmittedCount} / {occupancy.actualAdmittedCount}
              </div>
            </div>
            <div className="stat-card" style={{ padding: 12, borderRadius: 8, background: '#fff7ed', border: '1px solid #fed7aa' }}>
              <small className="muted">SYSTEM Due for Discharge</small>
              <div style={{ fontSize: 20, fontWeight: 700, color: '#c2410c' }}>
                {occupancy.eligibleForDischargeCount}
              </div>
            </div>
          </div>
        )}

        {notice.text && (
          <div className={`notice ${notice.type === 'success' ? 'success' : 'error'}`} style={{ marginBottom: 14 }}>
            {notice.text}
          </div>
        )}

        <form onSubmit={handleSave} style={{ border: '1px solid #cbd5e1', borderRadius: 10, padding: 14, background: '#f8fafc', display: 'grid', gap: 14 }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 8 }}>
            <h3 style={{ margin: 0 }}>{editingId ? 'Edit IP Occupancy Schedule' : 'Create IP Occupancy Schedule'}</h3>
          </div>

          <div className="four-col-grid">
            <div className="field">
              <label>Schedule Name *</label>
              <input type="text" value={name} onChange={e => setName(e.target.value)} required />
            </div>
            <div className="field">
              <label>Start Time *</label>
              <input type="time" value={startTime} onChange={e => setStartTime(e.target.value)} required />
            </div>
            <div className="field">
              <label>End Time *</label>
              <input type="time" value={endTime} onChange={e => setEndTime(e.target.value)} required />
            </div>
            <div className="field">
              <label>Interval (Minutes) *</label>
              <input type="number" min={1} max={720} value={intervalMinutes} onChange={e => setIntervalMinutes(e.target.value)} required />
            </div>
            <div className="field">
              <label>Max Admissions / Run</label>
              <input type="number" min={1} max={200} value={maxAdmissionsPerRun} onChange={e => setMaxAdmissionsPerRun(e.target.value)} required />
            </div>
            <div className="field">
              <label>Max Discharges / Run</label>
              <input type="number" min={0} max={200} value={maxDischargesPerRun} onChange={e => setMaxDischargesPerRun(e.target.value)} required />
            </div>
            <div className="field">
              <label>Fallback Min Stay (Hours)</label>
              <input type="number" min={1} max={720} value={minStayHours} onChange={e => setMinStayHours(e.target.value)} title="Used when patient has no Model Case Sheet LOS" />
            </div>
            <SpecializationSelector
              label="Required Specializations (Departments)"
              names={allDeptNames}
              selectedSet={selectedSet}
              hasSavedSelection={hasSavedSelection}
              onToggle={toggleSpec}
              onSelectAll={selectAll}
              onClearAll={clearAll}
              inGrid
            />
          </div>

          {/* Minimum Occupancy Selector 75% / 80% / 85% / 90% */}
          <div style={{ display: 'flex', alignItems: 'center', gap: 12, flexWrap: 'wrap', padding: 10, background: '#fff', borderRadius: 8, border: '1px solid #cbd5e1' }}>
            <strong style={{ fontSize: 13 }}>Minimum Bed Occupancy Target:</strong>
            <div style={{ display: 'flex', gap: 8 }}>
              {OCCUPANCY_OPTIONS.map(pct => (
                <button
                  key={pct}
                  type="button"
                  className={`btn btn-sm ${Number(minOccupancyPercent) === pct ? 'primary' : 'outline'}`}
                  onClick={() => setMinOccupancyPercent(pct)}
                >
                  {pct}%
                </button>
              ))}
            </div>
            <span className="muted" style={{ fontSize: 12 }}>
              {occupancy?.totalActiveBeds
                ? `(${Math.ceil(occupancy.totalActiveBeds * (Number(minOccupancyPercent) / 100))} of ${occupancy.totalActiveBeds} beds occupied)`
                : ''}
            </span>
          </div>

          <div className="four-col-grid" style={{ alignItems: 'center' }}>
            <div className="field span-2">
              <label>Active Weekdays *</label>
              <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', alignItems: 'center' }}>
                {WEEKDAYS.map(d => {
                  const selected = activeDays.includes(d.key);
                  return (
                    <button
                      key={d.key}
                      type="button"
                      className={selected ? 'btn primary btn-sm' : 'btn outline btn-sm'}
                      onClick={() => toggleDay(d.key)}
                    >
                      {d.short}
                    </button>
                  );
                })}
              </div>
            </div>
            <div className="field span-2" style={{ display: 'grid', gap: 6 }}>
              <label style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                <input
                  type="checkbox"
                  checked={autoDischargeEnabled}
                  onChange={e => setAutoDischargeEnabled(e.target.checked)}
                  style={{ width: 'auto' }}
                />
                Auto-Discharge eligible SYSTEM stays
              </label>
              <label style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                <input
                  type="checkbox"
                  checked={createDischargeSummary}
                  onChange={e => setCreateDischargeSummary(e.target.checked)}
                  style={{ width: 'auto' }}
                />
                Auto-Finalize Discharge Summary
              </label>
              <label style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                <input
                  type="checkbox"
                  checked={spreadAcrossDepartments}
                  onChange={e => setSpreadAcrossDepartments(e.target.checked)}
                  style={{ width: 'auto' }}
                />
                Spread evenly across selected departments
              </label>
              <label style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                <input
                  type="checkbox"
                  checked={enabled}
                  onChange={e => setEnabled(e.target.checked)}
                  style={{ width: 'auto' }}
                />
                Agent Enabled (Auto-Run)
              </label>
            </div>
          </div>

          {/* Department Matrix (same format as Bulk IP Registration / OP Auto-Schedule) */}
          <div className="table-wrap" style={{ background: '#fff', borderRadius: 8, border: '1px solid #cbd5e1', padding: 8 }}>
            <table className="bulk-matrix">
              <thead>
                <tr>
                  <th>Department</th>
                  <th>Available Beds</th>
                  <th>Male Patients</th>
                  <th>Female Patients</th>
                  <th>Total</th>
                </tr>
              </thead>
              <tbody>
                {visibleDeptRows.length === 0 ? (
                  <tr>
                    <td colSpan={5} className="empty">
                      No specialization selected. Click required departments above to enable departments or enter counts.
                    </td>
                  </tr>
                ) : (
                  visibleDeptRows.map(d => {
                    const row = targets[d.department] || { maleTarget: 0, femaleTarget: 0 };
                    const rowTotal = (row.maleTarget || 0) + (row.femaleTarget || 0);
                    const deptMeta = deptMetaByName[d.department];
                    const ageHint = formatAgeRange(deptMeta);
                    return (
                      <tr key={d.department}>
                        <td>
                          <b>{d.department}</b>
                          {ageHint ? (
                            <small className="doc-list">Age limit: {ageHint}</small>
                          ) : (
                            d.department === 'Pediatrics' && (
                              <small className="doc-list">Age limit: up to 14 years</small>
                            )
                          )}
                        </td>
                        <td>
                          <b>{d.availableTotalBeds}</b>{' '}
                          <small>
                            ({d.availableMaleBeds} M · {d.availableFemaleBeds} F)
                          </small>
                        </td>
                        <td>
                          <input
                            type="number"
                            min="0"
                            max="500"
                            className="count-input"
                            value={row.maleTarget || 0}
                            onChange={e => updateDeptTarget(d.department, 'maleTarget', e.target.value)}
                          />
                        </td>
                        <td>
                          <input
                            type="number"
                            min="0"
                            max="500"
                            className="count-input"
                            value={row.femaleTarget || 0}
                            onChange={e => updateDeptTarget(d.department, 'femaleTarget', e.target.value)}
                          />
                        </td>
                        <td>
                          <span className="badge">{rowTotal}</span>
                        </td>
                      </tr>
                    );
                  })
                )}
              </tbody>
              <tfoot>
                <tr className="matrix-total-row">
                  <td colSpan="2">
                    <b>Daily Target Totals</b>
                  </td>
                  <td>
                    <span className="badge reg-new">{totalMale} Male</span>
                  </td>
                  <td>
                    <span className="badge reg-old">{totalFemale} Female</span>
                  </td>
                  <td>
                    <b>{grandTotal}</b>
                  </td>
                </tr>
              </tfoot>
            </table>
          </div>

          <div className="form-actions">
            <button type="button" className="btn light" onClick={resetTargets}>
              <RotateCcw size={16} /> Clear counts
            </button>
            <button type="submit" className="btn primary" disabled={saving}>
              <Save size={16} /> {saving ? 'Saving...' : editingId ? 'Update Schedule' : 'Save Auto Schedule'}
            </button>
            {editingId && (
              <button type="button" className="btn outline" onClick={resetForm}>
                Cancel Edit
              </button>
            )}
          </div>
        </form>
      </div>

      {/* Saved Schedules */}
      <div className="card search-card">
        <h3 style={{ marginTop: 0 }}>Configured IP Occupancy Schedules ({schedules.length})</h3>
        {schedules.length === 0 ? (
          <div className="empty">No IP Auto-Schedules configured yet.</div>
        ) : (
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>Name</th>
                  <th>Target Occupancy &amp; Dept Targets</th>
                  <th>Window &amp; Interval</th>
                  <th>Days</th>
                  <th>Discharge / Admit Caps</th>
                  <th>Status</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {schedules.map(s => (
                  <tr key={s.id}>
                    <td>
                      <strong>{s.name}</strong>
                      <div className="muted" style={{ fontSize: 11 }}>
                        {s.preferredDepartments?.length ? s.preferredDepartments.join(', ') : 'All Active Departments'}
                      </div>
                    </td>
                    <td>
                      <span className="badge">{s.minOccupancyPercent}% Min</span>
                      {s.totalDailyTarget > 0 && (
                        <div style={{ fontSize: 11, color: '#0f766e', marginTop: 4 }}>
                          Daily Dept Target: {s.totalDailyTarget} ({(s.items || []).map(it => `${it.department}: ${it.maleTarget}M/${it.femaleTarget}F`).join(', ')})
                        </div>
                      )}
                    </td>
                    <td>
                      <Clock size={12} /> {String(s.startTime).slice(0, 5)} – {String(s.endTime).slice(0, 5)} · q{s.intervalMinutes}m
                    </td>
                    <td style={{ fontSize: 12 }}>
                      {(s.activeDays || []).map(d => d.slice(0, 3)).join(', ')}
                    </td>
                    <td>
                      Max Discharge: {s.maxDischargesPerRun} ({s.autoDischargeEnabled ? 'On' : 'Off'}) · Max Admit: {s.maxAdmissionsPerRun}
                    </td>
                    <td>
                      <span
                        className="badge"
                        style={
                          s.enabled
                            ? { background: '#dcfce7', color: '#166534' }
                            : { background: '#e2e8f0', color: '#334155' }
                        }
                      >
                        {s.enabled ? 'ACTIVE' : 'PAUSED'}
                      </span>
                    </td>
                    <td style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                      <button type="button" className="btn primary btn-sm" onClick={() => handleRunNow(s)} disabled={runningId === s.id}>
                        <Zap size={12} /> {runningId === s.id ? 'Running...' : 'Run Now'}
                      </button>
                      <button type="button" className="btn outline btn-sm" onClick={() => handleToggle(s)}>
                        {s.enabled ? <PauseCircle size={12} /> : <PlayCircle size={12} />} {s.enabled ? 'Pause' : 'Enable'}
                      </button>
                      <button type="button" className="btn outline btn-sm" onClick={() => editSchedule(s)}>Edit</button>
                      <button type="button" className="btn outline btn-sm" onClick={() => handleDelete(s)} title="Delete schedule">
                        <Trash2 size={12} />
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* Run Logs */}
      <div className="card search-card">
        <h3 style={{ marginTop: 0 }}>IP Auto-Schedule Run Logs</h3>
        {logs.length === 0 ? (
          <div className="empty">No IP auto-schedule runs recorded yet.</div>
        ) : (
          <>
            <div className="table-wrap">
              <table className="table">
                <thead>
                  <tr>
                    <th>Run Time</th>
                    <th>Schedule</th>
                    <th>Trigger</th>
                    <th>Occupancy</th>
                    <th>Case Days</th>
                    <th>Discharged</th>
                    <th>Admitted</th>
                    <th>Status</th>
                    <th>Summary</th>
                  </tr>
                </thead>
                <tbody>
                  {pagedLogs.map(l => (
                    <tr key={l.id}>
                      <td>{String(l.runAt || '').replace('T', ' ').slice(0, 16)}</td>
                      <td>{l.scheduleName}</td>
                      <td><span className="badge locked-badge">{l.triggerType}</span></td>
                      <td>{l.occupancyBeforePct}% → <b>{l.occupancyAfterPct}%</b> ({l.targetOccupancyPct}%)</td>
                      <td>{l.daysProgressedCount}</td>
                      <td>{l.dischargedCount}</td>
                      <td>{l.admittedCount}</td>
                      <td>
                        <span
                          className="badge"
                          style={
                            l.status === 'SUCCESS'
                              ? { background: '#dcfce7', color: '#166534' }
                              : l.status === 'FAILED'
                                ? { background: '#fee2e2', color: '#991b1b' }
                                : { background: '#f1f5f9', color: '#475569' }
                          }
                        >
                          {l.status}
                        </span>
                      </td>
                      <td style={{ fontSize: 12 }}>{l.errorMessage || l.summaryText}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <PaginationBar
              page={logPage}
              pageSize={logPageSize}
              totalItems={logs.length}
              onPageChange={setLogPage}
              onPageSizeChange={sz => { setLogPageSize(sz); setLogPage(1); }}
            />
          </>
        )}
      </div>
    </div>
  );
}
