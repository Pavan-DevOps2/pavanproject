import React, { useEffect, useMemo, useState } from 'react';
import {
  Activity,
  Clock,
  PauseCircle,
  Play,
  PlayCircle,
  RefreshCw,
  RotateCcw,
  Save,
  Trash2,
  UserCheck,
  UserPlus,
  Zap
} from 'lucide-react';
import {
  createBulkAutoSchedule,
  deleteBulkAutoSchedule,
  getBulkAutoScheduleLogs,
  getBulkAutoScheduleProgress,
  getBulkAutoSchedules,
  getOpDepartments,
  runBulkAutoScheduleNow,
  toggleBulkAutoSchedule,
  updateBulkAutoSchedule
} from './api';
import { extractErrorMessage, formatAgeRange } from './opUtils';
import PaginationBar from './PaginationBar';
import SpecializationSelector, { usePersistedSpecializations } from './SpecializationSelector';

const WEEKDAYS = [
  { key: 'MONDAY', short: 'Mon' },
  { key: 'TUESDAY', short: 'Tue' },
  { key: 'WEDNESDAY', short: 'Wed' },
  { key: 'THURSDAY', short: 'Thu' },
  { key: 'FRIDAY', short: 'Fri' },
  { key: 'SATURDAY', short: 'Sat' },
  { key: 'SUNDAY', short: 'Sun' }
];

const DEFAULT_MON_SAT = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY'];

function buildEmptyDeptTargets(depts = []) {
  return depts.reduce((acc, dept) => {
    acc[dept.name] = { newMaleTarget: 0, newFemaleTarget: 0, oldMaleTarget: 0, oldFemaleTarget: 0 };
    return acc;
  }, {});
}

export default function BulkAutoScheduleScreen({ opDepartments: propDepts = [], onGenerated }) {
  const [departments, setDepartments] = useState(propDepts);
  const [schedules, setSchedules] = useState([]);
  const [logs, setLogs] = useState([]);
  const [logPage, setLogPage] = useState(1);
  const [logPageSize, setLogPageSize] = useState(10);
  const [selectedProgress, setSelectedProgress] = useState(null);
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [runningId, setRunningId] = useState(null);
  const [notice, setNotice] = useState({ type: '', text: '' });

  const [editingId, setEditingId] = useState(null);
  const [name, setName] = useState('Daily OP Target Top-Up');
  const [startTime, setStartTime] = useState('09:00');
  const [endTime, setEndTime] = useState('16:00');
  const [intervalMinutes, setIntervalMinutes] = useState(15);
  const [minUnitsPerRun, setMinUnitsPerRun] = useState(10);
  const [maxUnitsPerRun, setMaxUnitsPerRun] = useState(20);
  const [spreadAcrossDepartments, setSpreadAcrossDepartments] = useState(true);
  const [minOldPercent, setMinOldPercent] = useState(25);
  const [enabled, setEnabled] = useState(true);
  const [activeDays, setActiveDays] = useState(DEFAULT_MON_SAT);
  const [targets, setTargets] = useState(() => buildEmptyDeptTargets(propDepts));

  const allSpecNames = useMemo(() => departments.map(d => d.name), [departments]);
  const {
    hasSavedSelection,
    selectedSet,
    toggleSpec,
    selectAll,
    clearAll,
    ensureSpecsIncluded
  } = usePersistedSpecializations(allSpecNames, 'hms_auto_op_selected_specializations');
  const visibleDepartments = useMemo(
    () => departments.filter(d => selectedSet.has(d.name)),
    [departments, selectedSet]
  );

  const loadProgress = async scheduleId => {
    if (!scheduleId) {
      setSelectedProgress(null);
      return;
    }
    try {
      const { data } = await getBulkAutoScheduleProgress(scheduleId);
      setSelectedProgress(data);
    } catch {
      setSelectedProgress(null);
    }
  };

  const loadAll = async () => {
    setLoading(true);
    try {
      const [schedRes, logRes] = await Promise.all([
        getBulkAutoSchedules(),
        getBulkAutoScheduleLogs({ limit: 100 })
      ]);
      const list = schedRes.data || [];
      setSchedules(list);
      setLogs(logRes.data || []);
      if (list.length > 0) {
        const targetId =
          selectedProgress?.scheduleId && list.some(s => s.id === selectedProgress.scheduleId)
            ? selectedProgress.scheduleId
            : list[0].id;
        await loadProgress(targetId);
      } else {
        setSelectedProgress(null);
      }
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load auto schedules.') });
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    if (propDepts.length > 0) {
      setDepartments(propDepts);
      setTargets(prev => {
        const next = buildEmptyDeptTargets(propDepts);
        for (const dept of propDepts) {
          if (prev[dept.name]) next[dept.name] = prev[dept.name];
        }
        return next;
      });
    } else {
      getOpDepartments()
        .then(({ data }) => {
          const list = data || [];
          setDepartments(list);
          setTargets(buildEmptyDeptTargets(list));
        })
        .catch(() => {});
    }
    loadAll();
  }, [propDepts]);

  const updateDeptTarget = (spec, field, rawVal) => {
    const val = Math.max(0, Math.min(500, Number.parseInt(rawVal || '0', 10) || 0));
    setTargets(prev => ({
      ...prev,
      [spec]: { ...(prev[spec] || {}), [field]: val }
    }));
  };

  const toggleDay = dayKey => {
    setActiveDays(prev =>
      prev.includes(dayKey) ? prev.filter(d => d !== dayKey) : [...prev, dayKey]
    );
  };

  const resetForm = () => {
    setEditingId(null);
    setName('Daily OP Target Top-Up');
    setStartTime('09:00');
    setEndTime('16:00');
    setIntervalMinutes(15);
    setMinUnitsPerRun(10);
    setMaxUnitsPerRun(20);
    setSpreadAcrossDepartments(true);
    setMinOldPercent(25);
    setEnabled(true);
    setActiveDays(DEFAULT_MON_SAT);
    setTargets(buildEmptyDeptTargets(departments));
  };

  const startEditSchedule = s => {
    setEditingId(s.id);
    setName(s.name || '');
    setStartTime(String(s.startTime || '09:00').slice(0, 5));
    setEndTime(String(s.endTime || '16:00').slice(0, 5));
    setIntervalMinutes(s.intervalMinutes || 15);
    const maxU = s.maxUnitsPerRun || 20;
    setMinUnitsPerRun(s.minUnitsPerRun ?? Math.max(1, Math.round(maxU * 0.6)));
    setMaxUnitsPerRun(maxU);
    setSpreadAcrossDepartments(s.spreadAcrossDepartments !== false);
    setMinOldPercent(s.minOldPercent ?? 25);
    setEnabled(Boolean(s.enabled));
    setActiveDays(s.activeDays?.length ? s.activeDays : DEFAULT_MON_SAT);
    const nextTargets = buildEmptyDeptTargets(departments);
    const activeSpecs = [];
    for (const item of s.items || []) {
      nextTargets[item.specialization] = {
        newMaleTarget: item.newMaleTarget || 0,
        newFemaleTarget: item.newFemaleTarget || 0,
        oldMaleTarget: item.oldMaleTarget || 0,
        oldFemaleTarget: item.oldFemaleTarget || 0
      };
      if (
        (item.newMaleTarget || 0) +
          (item.newFemaleTarget || 0) +
          (item.oldMaleTarget || 0) +
          (item.oldFemaleTarget || 0) >
        0
      ) {
        activeSpecs.push(item.specialization);
      }
    }
    ensureSpecsIncluded(activeSpecs);
    setTargets(nextTargets);
    loadProgress(s.id);
  };

  const handleSaveSchedule = async e => {
    e.preventDefault();
    if (activeDays.length === 0) {
      setNotice({ type: 'error', text: 'Select at least one active weekday.' });
      return;
    }
    const items = visibleDepartments
      .map(d => ({
        specialization: d.name,
        newMaleTarget: targets[d.name]?.newMaleTarget || 0,
        newFemaleTarget: targets[d.name]?.newFemaleTarget || 0,
        oldMaleTarget: targets[d.name]?.oldMaleTarget || 0,
        oldFemaleTarget: targets[d.name]?.oldFemaleTarget || 0
      }))
      .filter(
        it => it.newMaleTarget + it.newFemaleTarget + it.oldMaleTarget + it.oldFemaleTarget > 0
      );

    if (items.length === 0) {
      setNotice({ type: 'error', text: 'Enter at least one department target greater than 0.' });
      return;
    }
    const minUnits = Number(minUnitsPerRun);
    const maxUnits = Number(maxUnitsPerRun);
    if (!Number.isFinite(minUnits) || !Number.isFinite(maxUnits) || minUnits < 1 || maxUnits < 1 || minUnits > maxUnits) {
      setNotice({ type: 'error', text: 'Units Per Run Min must be at least 1 and not greater than Max.' });
      return;
    }

    setSaving(true);
    setNotice({ type: '', text: '' });
    try {
      const payload = {
        name: name.trim(),
        startTime: `${startTime}:00`,
        endTime: `${endTime}:00`,
        intervalMinutes: Number(intervalMinutes),
        activeDays,
        minUnitsPerRun: minUnits,
        maxUnitsPerRun: maxUnits,
        spreadAcrossDepartments,
        minOldPercent: Number(minOldPercent),
        enabled,
        items
      };
      const res = editingId
        ? await updateBulkAutoSchedule(editingId, payload)
        : await createBulkAutoSchedule(payload);
      setNotice({
        type: 'success',
        text: editingId
          ? `Schedule "${res.data.name}" updated.`
          : `Auto-registration schedule "${res.data.name}" created and active.`
      });
      resetForm();
      await loadAll();
      await loadProgress(res.data.id);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to save schedule.') });
    } finally {
      setSaving(false);
    }
  };

  const handleRunNow = async s => {
    setRunningId(s.id);
    setNotice({ type: '', text: '' });
    try {
      const { data } = await runBulkAutoScheduleNow(s.id);
      setNotice({
        type: data.status === 'FAILED' ? 'error' : 'success',
        text: `Manual run (${data.status}): ${data.generatedTotal} generated — ${data.summaryText || ''}`
      });
      await loadAll();
      await loadProgress(s.id);
      if (data.generatedTotal > 0 && onGenerated) {
        onGenerated();
      }
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Manual trigger failed.') });
    } finally {
      setRunningId(null);
    }
  };

  const handleToggle = async s => {
    try {
      const { data } = await toggleBulkAutoSchedule(s.id);
      setNotice({
        type: 'success',
        text: `Schedule "${data.name}" is now ${data.enabled ? 'ACTIVE' : 'PAUSED'}.`
      });
      await loadAll();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to toggle schedule.') });
    }
  };

  const handleDelete = async s => {
    try {
      await deleteBulkAutoSchedule(s.id);
      setNotice({ type: 'success', text: `Deleted schedule "${s.name}".` });
      if (editingId === s.id) resetForm();
      await loadAll();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to delete schedule.') });
    }
  };

  const totalNewMale = visibleDepartments.reduce((sum, d) => sum + (targets[d.name]?.newMaleTarget || 0), 0);
  const totalNewFemale = visibleDepartments.reduce((sum, d) => sum + (targets[d.name]?.newFemaleTarget || 0), 0);
  const totalOldMale = visibleDepartments.reduce((sum, d) => sum + (targets[d.name]?.oldMaleTarget || 0), 0);
  const totalOldFemale = visibleDepartments.reduce((sum, d) => sum + (targets[d.name]?.oldFemaleTarget || 0), 0);
  const grandTarget = totalNewMale + totalNewFemale + totalOldMale + totalOldFemale;
  const totalLogPages = Math.max(1, Math.ceil(logs.length / logPageSize));
  const safeLogPage = Math.min(Math.max(1, logPage), totalLogPages);
  const pagedLogs = logs.slice((safeLogPage - 1) * logPageSize, safeLogPage * logPageSize);

  return (
    <div className="old-reg-stack">
      {notice.text && (
        <div className={`notice ${notice.type === 'error' ? 'error' : 'success'}`}>{notice.text}</div>
      )}

      <div className="card form-card">
        <div className="section-title">
          <div className="section-icon" style={{ background: '#e0f2fe', color: '#0369a1' }}>
            <Clock size={18} />
          </div>
          <div>
            <h2>Auto OP Registration Scheduler Agent</h2>
            <p>
              Automatically paces registration throughout your configured daily window to fill the
              gap between real walk-in OP visits and each department&apos;s daily target count.
            </p>
          </div>
        </div>

        <form onSubmit={handleSaveSchedule}>
          <div className="four-col-grid" style={{ marginBottom: 14 }}>
            <div className="field">
              <label>Schedule Name *</label>
              <input
                required
                value={name}
                onChange={e => setName(e.target.value)}
                placeholder="e.g. Morning OP Target Top-Up"
              />
            </div>
            <div className="field">
              <label>Start Time *</label>
              <input
                type="time"
                required
                value={startTime}
                onChange={e => setStartTime(e.target.value)}
              />
            </div>
            <div className="field">
              <label>End Time *</label>
              <input
                type="time"
                required
                value={endTime}
                onChange={e => setEndTime(e.target.value)}
              />
            </div>
            <div className="field">
              <label>Run Interval (Minutes)</label>
              <select
                value={intervalMinutes}
                onChange={e => setIntervalMinutes(Number(e.target.value))}
              >
                <option value={5}>Every 5 min</option>
                <option value={10}>Every 10 min</option>
                <option value={15}>Every 15 min</option>
                <option value={20}>Every 20 min</option>
                <option value={30}>Every 30 min</option>
                <option value={60}>Every 60 min</option>
              </select>
            </div>
            <div className="field">
              <label>Units Per Run Range (Min – Max)</label>
              <div style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                <input
                  type="number"
                  min={1}
                  max={200}
                  required
                  value={minUnitsPerRun}
                  onChange={e => setMinUnitsPerRun(e.target.value)}
                  title="Minimum units per run when enough paced gap is pending"
                />
                <span>–</span>
                <input
                  type="number"
                  min={1}
                  max={200}
                  required
                  value={maxUnitsPerRun}
                  onChange={e => setMaxUnitsPerRun(e.target.value)}
                  title="Maximum units per run cap"
                />
              </div>
            </div>
            <SpecializationSelector
              names={allSpecNames}
              selectedSet={selectedSet}
              hasSavedSelection={hasSavedSelection}
              onToggle={toggleSpec}
              onSelectAll={selectAll}
              onClearAll={clearAll}
              inGrid
            />
            <div className="field">
              <label>Min Old % (If Old Target &gt; 0)</label>
              <input
                type="number"
                min={0}
                max={100}
                required
                value={minOldPercent}
                onChange={e => setMinOldPercent(e.target.value)}
                title="Keep cumulative and per-batch Old registrations at least this % when Old target is available"
              />
            </div>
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
            <div className="field span-2">
              <label style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                <input
                  type="checkbox"
                  checked={spreadAcrossDepartments}
                  onChange={e => setSpreadAcrossDepartments(e.target.checked)}
                  style={{ width: 'auto' }}
                />
                Spread units proportionally across pending departments (varied order)
              </label>
              <label style={{ display: 'flex', alignItems: 'center', gap: 6, marginTop: 6 }}>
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

          <div className="table-wrap">
            <table className="bulk-matrix">
              <thead>
                <tr>
                  <th>Specialization</th>
                  <th>New Male</th>
                  <th>New Female</th>
                  <th>Old Male</th>
                  <th>Old Female</th>
                  <th>Daily Target</th>
                </tr>
              </thead>
              <tbody>
                {visibleDepartments.length === 0 ? (
                  <tr>
                    <td colSpan={6} className="empty">
                      No specialization selected. Click required departments above to configure daily targets.
                    </td>
                  </tr>
                ) : (
                visibleDepartments.map(dept => {
                  const spec = dept.name;
                  const row = targets[spec] || {
                    newMaleTarget: 0,
                    newFemaleTarget: 0,
                    oldMaleTarget: 0,
                    oldFemaleTarget: 0
                  };
                  const total =
                    (row.newMaleTarget || 0) +
                    (row.newFemaleTarget || 0) +
                    (row.oldMaleTarget || 0) +
                    (row.oldFemaleTarget || 0);
                  return (
                    <tr key={dept.id || spec}>
                      <td>
                        <b>{spec}</b>
                        {formatAgeRange(dept) && (
                          <small className="doc-list">Age limit: {formatAgeRange(dept)}</small>
                        )}
                      </td>
                      <td>
                        <input
                          type="number"
                          min="0"
                          max="500"
                          className="count-input"
                          value={row.newMaleTarget || 0}
                          onChange={e => updateDeptTarget(spec, 'newMaleTarget', e.target.value)}
                        />
                      </td>
                      <td>
                        <input
                          type="number"
                          min="0"
                          max="500"
                          className="count-input"
                          value={row.newFemaleTarget || 0}
                          onChange={e => updateDeptTarget(spec, 'newFemaleTarget', e.target.value)}
                        />
                      </td>
                      <td>
                        <input
                          type="number"
                          min="0"
                          max="500"
                          className="count-input"
                          value={row.oldMaleTarget || 0}
                          onChange={e => updateDeptTarget(spec, 'oldMaleTarget', e.target.value)}
                        />
                      </td>
                      <td>
                        <input
                          type="number"
                          min="0"
                          max="500"
                          className="count-input"
                          value={row.oldFemaleTarget || 0}
                          onChange={e => updateDeptTarget(spec, 'oldFemaleTarget', e.target.value)}
                        />
                      </td>
                      <td>
                        <span className="badge">{total}</span>
                      </td>
                    </tr>
                  );
                }))}
              </tbody>
              <tfoot>
                <tr className="matrix-total-row">
                  <td>
                    <b>Daily Target Totals</b>
                  </td>
                  <td>
                    <span className="badge reg-new">
                      <UserPlus size={12} /> {totalNewMale} M
                    </span>
                  </td>
                  <td>
                    <span className="badge reg-new">
                      <UserPlus size={12} /> {totalNewFemale} F
                    </span>
                  </td>
                  <td>
                    <span className="badge reg-old">
                      <UserCheck size={12} /> {totalOldMale} M
                    </span>
                  </td>
                  <td>
                    <span className="badge reg-old">
                      <UserCheck size={12} /> {totalOldFemale} F
                    </span>
                  </td>
                  <td>
                    <b>{grandTarget}</b>
                  </td>
                </tr>
              </tfoot>
            </table>
          </div>

          <div className="form-actions" style={{ marginTop: 18 }}>
            <button
              type="button"
              className="btn light"
              onClick={() => setTargets(buildEmptyDeptTargets(departments))}
            >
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

      {selectedProgress && (
        <div className="card search-card">
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
            <div>
              <h2 style={{ margin: 0 }}>
                Live Today Target Progress — {selectedProgress.scheduleName}
              </h2>
              <small style={{ color: '#64748b' }}>Date: {selectedProgress.date}</small>
            </div>
            <button
              type="button"
              className="btn outline btn-sm"
              onClick={() => loadProgress(selectedProgress.scheduleId)}
            >
              <RefreshCw size={14} /> Refresh Progress
            </button>
          </div>

          <div className="four-col-grid" style={{ marginBottom: 14 }}>
            <div className="stat">
              <div className="stat-icon blue"><Activity /></div>
              <div>
                <small>DAILY TARGET</small>
                <strong>{selectedProgress.totalDailyTarget}</strong>
              </div>
            </div>
            <div className="stat">
              <div className="stat-icon" style={{ background: '#dcfce7', color: '#166534' }}><Play /></div>
              <div>
                <small>ACTUAL WALK-INS</small>
                <strong>{selectedProgress.totalActualToday}</strong>
              </div>
            </div>
            <div className="stat">
              <div className="stat-icon purple"><Zap /></div>
              <div>
                <small>AUTO / SYSTEM ADDED</small>
                <strong>{selectedProgress.totalSystemToday}</strong>
              </div>
            </div>
            <div className="stat">
              <div className="stat-icon" style={{ background: '#fef3c7', color: '#92400e' }}><Clock /></div>
              <div>
                <small>REMAINING GAP</small>
                <strong>{selectedProgress.totalRemainingGap}</strong>
              </div>
            </div>
          </div>

          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Department</th>
                  <th>Daily Target</th>
                  <th>Actual Walk-ins</th>
                  <th>Auto Added</th>
                  <th>Total Today</th>
                  <th>Remaining Gap</th>
                </tr>
              </thead>
              <tbody>
                {(selectedProgress.departments || []).map(row => (
                  <tr key={row.specialization}>
                    <td><strong>{row.specialization}</strong></td>
                    <td>{row.dailyTarget}</td>
                    <td>{row.actualToday}</td>
                    <td>{row.systemToday}</td>
                    <td><strong>{row.totalToday} / {row.dailyTarget}</strong></td>
                    <td>
                      <span
                        className="pill"
                        style={
                          row.remainingGap === 0
                            ? { background: '#dcfce7', color: '#166534' }
                            : { background: '#fef3c7', color: '#92400e' }
                        }
                      >
                        {row.remainingGap} left
                      </span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      <div className="card search-card">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
          <h2 style={{ margin: 0 }}>Configured Schedules ({schedules.length})</h2>
          <button type="button" className="btn outline btn-sm" onClick={loadAll} disabled={loading}>
            <RefreshCw size={14} /> Refresh
          </button>
        </div>

        <div className="table-wrap" style={{ marginBottom: 18 }}>
          <table>
            <thead>
              <tr>
                <th>Rule Name</th>
                <th>Window &amp; Interval</th>
                <th>Days</th>
                <th>Daily Target / Cap</th>
                <th>Status</th>
                <th>Last Run</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {schedules.length === 0 ? (
                <tr>
                  <td colSpan={7} style={{ textAlign: 'center', color: '#64748b' }}>
                    No auto-registration schedules configured yet.
                  </td>
                </tr>
              ) : (
                schedules.map(s => (
                  <tr key={s.id}>
                    <td><strong>{s.name}</strong></td>
                    <td>
                      {String(s.startTime).slice(0, 5)} – {String(s.endTime).slice(0, 5)} · Every{' '}
                      {s.intervalMinutes}m
                    </td>
                    <td style={{ fontSize: 12 }}>
                      {(s.activeDays || []).map(d => d.slice(0, 3)).join(', ')}
                    </td>
                    <td>
                      <strong>{s.totalDailyTarget}</strong> / range{' '}
                      {s.minUnitsPerRun && s.minUnitsPerRun !== s.maxUnitsPerRun
                        ? `${s.minUnitsPerRun}–${s.maxUnitsPerRun}`
                        : s.maxUnitsPerRun}
                      <div style={{ fontSize: 11, color: '#64748b' }}>
                        {s.spreadAcrossDepartments !== false ? 'Spread by count' : 'Sequential'} · Min Old{' '}
                        {s.minOldPercent ?? 25}%
                      </div>
                    </td>
                    <td>
                      <span
                        className="pill"
                        style={
                          s.enabled
                            ? { background: '#dcfce7', color: '#166534' }
                            : { background: '#e2e8f0', color: '#334155' }
                        }
                      >
                        {s.enabled ? 'ACTIVE' : 'PAUSED'}
                      </span>
                    </td>
                    <td style={{ fontSize: 12 }}>
                      {s.lastRunAt ? String(s.lastRunAt).replace('T', ' ').slice(0, 16) : 'Never'}
                    </td>
                    <td>
                      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                        <button
                          type="button"
                          className="btn primary btn-sm"
                          disabled={runningId === s.id}
                          onClick={() => handleRunNow(s)}
                        >
                          <Zap size={13} /> {runningId === s.id ? 'Running...' : 'Run Now'}
                        </button>
                        <button
                          type="button"
                          className="btn outline btn-sm"
                          onClick={() => handleToggle(s)}
                        >
                          {s.enabled ? <PauseCircle size={13} /> : <PlayCircle size={13} />}{' '}
                          {s.enabled ? 'Pause' : 'Resume'}
                        </button>
                        <button
                          type="button"
                          className="btn outline btn-sm"
                          onClick={() => startEditSchedule(s)}
                        >
                          Edit
                        </button>
                        <button
                          type="button"
                          className="btn outline btn-sm"
                          onClick={() => loadProgress(s.id)}
                        >
                          Progress
                        </button>
                        <button
                          type="button"
                          className="btn outline btn-sm"
                          onClick={() => handleDelete(s)}
                        >
                          <Trash2 size={13} />
                        </button>
                      </div>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>

        <h3 style={{ marginBottom: 8 }}>Recent Agent Execution Logs ({logs.length})</h3>
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Time</th>
                <th>Schedule</th>
                <th>Trigger</th>
                <th>Generated (New / Old)</th>
                <th>Status</th>
                <th>Details</th>
              </tr>
            </thead>
            <tbody>
              {logs.length === 0 ? (
                <tr>
                  <td colSpan={6} style={{ textAlign: 'center', color: '#64748b' }}>
                    No scheduler executions recorded yet.
                  </td>
                </tr>
              ) : (
                pagedLogs.map(l => (
                  <tr key={l.id}>
                    <td style={{ fontSize: 12 }}>{String(l.runAt).replace('T', ' ').slice(0, 16)}</td>
                    <td><strong>{l.scheduleName}</strong></td>
                    <td>{l.triggerType}</td>
                    <td>
                      <strong>{l.generatedTotal}</strong> ({l.newCount} New / {l.oldCount} Old)
                    </td>
                    <td>
                      <span
                        className="pill"
                        style={
                          l.status === 'SUCCESS'
                            ? { background: '#dcfce7', color: '#166534' }
                            : l.status === 'FAILED'
                              ? { background: '#fee2e2', color: '#991b1b' }
                              : { background: '#fef3c7', color: '#92400e' }
                        }
                      >
                        {l.status}
                      </span>
                    </td>
                    <td style={{ fontSize: 12 }}>
                      {l.summaryText || '—'}
                      {l.errorMessage && <div style={{ color: '#b91c1c' }}>{l.errorMessage}</div>}
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
        <PaginationBar
          totalItems={logs.length}
          currentPage={safeLogPage}
          pageSize={logPageSize}
          onPageChange={setLogPage}
          onPageSizeChange={size => {
            setLogPageSize(size);
            setLogPage(1);
          }}
        />
      </div>
    </div>
  );
}
