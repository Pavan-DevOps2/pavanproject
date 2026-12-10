import React, { useEffect, useMemo, useState } from 'react';
import {
  Activity,
  Clock,
  FlaskConical,
  PauseCircle,
  Play,
  PlayCircle,
  RefreshCw,
  RotateCcw,
  Save,
  Scan,
  Trash2,
  UserCheck,
  UserPlus,
  Zap
} from 'lucide-react';
import {
  createDiagnosticAutoSchedule,
  deleteDiagnosticAutoSchedule,
  getDiagnosticAutoScheduleLogs,
  getDiagnosticAutoScheduleProgress,
  getDiagnosticAutoSchedules,
  getModelCaseSheetOptions,
  runDiagnosticAutoScheduleNow,
  toggleDiagnosticAutoSchedule,
  updateDiagnosticAutoSchedule
} from './api';
import { extractErrorMessage } from './opUtils';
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
const MON_SAT = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY'];

function buildUniqueInvestigations(rawList = []) {
  const byName = new Map();
  for (const it of rawList || []) {
    if (!it || !it.id || !it.name) continue;
    const key = String(it.name).trim().toLowerCase();
    if (!key || byName.has(key)) continue;
    byName.set(key, {
      id: it.id,
      name: String(it.name).trim(),
      code: it.code || '',
      groupName: it.groupName || ''
    });
  }
  return Array.from(byName.values());
}

export default function DiagnosticAutoScheduleScreen() {
  const [options, setOptions] = useState({ labTests: [], radiologyStudies: [] });
  const [schedules, setSchedules] = useState([]);
  const [logs, setLogs] = useState([]);
  const [selectedProgress, setSelectedProgress] = useState(null);
  const [logPage, setLogPage] = useState(1);
  const [logPageSize, setLogPageSize] = useState(10);
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [runningId, setRunningId] = useState(null);
  const [notice, setNotice] = useState({ type: '', text: '' });

  const [editingId, setEditingId] = useState(null);
  const [name, setName] = useState('OP Lab Auto-Schedule');
  const [diagnosticType, setDiagnosticType] = useState('LAB');
  const [encounterType, setEncounterType] = useState('OP');
  const [sourceFilter, setSourceFilter] = useState('SYSTEM');
  const [startTime, setStartTime] = useState('09:00');
  const [endTime, setEndTime] = useState('17:00');
  const [intervalMinutes, setIntervalMinutes] = useState(15);
  const [minOrdersPerRun, setMinOrdersPerRun] = useState(8);
  const [maxOrdersPerRun, setMaxOrdersPerRun] = useState(15);
  const [spreadAcrossItems, setSpreadAcrossItems] = useState(true);
  const [skipExisting, setSkipExisting] = useState(true);
  const [activeDays, setActiveDays] = useState(MON_SAT);
  const [enabled, setEnabled] = useState(true);
  const [targets, setTargets] = useState({});

  const catalogItems = useMemo(() => {
    const raw = diagnosticType === 'RADIOLOGY' ? options.radiologyStudies : options.labTests;
    return buildUniqueInvestigations(raw);
  }, [diagnosticType, options]);

  const allItemNames = useMemo(() => catalogItems.map(it => it.name), [catalogItems]);
  const storageKey =
    diagnosticType === 'RADIOLOGY'
      ? 'hms_auto_diag_selected_radiology'
      : 'hms_auto_diag_selected_lab';

  const {
    hasSavedSelection,
    selectedSet,
    toggleSpec,
    selectAll,
    clearAll,
    ensureSpecsIncluded
  } = usePersistedSpecializations(allItemNames, storageKey);

  const visibleItems = useMemo(
    () => catalogItems.filter(it => selectedSet.has(it.name)),
    [catalogItems, selectedSet]
  );

  const loadProgress = async scheduleId => {
    if (!scheduleId) {
      setSelectedProgress(null);
      return;
    }
    try {
      const { data } = await getDiagnosticAutoScheduleProgress(scheduleId);
      setSelectedProgress(data);
    } catch {
      setSelectedProgress(null);
    }
  };

  const loadAll = async () => {
    setLoading(true);
    try {
      const [optRes, schedRes, logRes] = await Promise.all([
        getModelCaseSheetOptions(),
        getDiagnosticAutoSchedules(),
        getDiagnosticAutoScheduleLogs({ limit: 100 })
      ]);
      setOptions({
        labTests: optRes.data?.labTests || [],
        radiologyStudies: optRes.data?.radiologyStudies || []
      });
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
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load diagnostic auto schedules.') });
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadAll();
  }, []);

  const updateItemTarget = (itemId, field, rawVal) => {
    const val = Math.max(0, Math.min(500, Number.parseInt(rawVal || '0', 10) || 0));
    setTargets(prev => ({
      ...prev,
      [itemId]: { ...(prev[itemId] || { maleTarget: 0, femaleTarget: 0 }), [field]: val }
    }));
  };

  const resetForm = () => {
    setEditingId(null);
    setName(`${encounterType} ${diagnosticType === 'RADIOLOGY' ? 'Radiology' : 'Lab'} Auto-Schedule`);
    setSourceFilter('SYSTEM');
    setStartTime('09:00');
    setEndTime('17:00');
    setIntervalMinutes(15);
    setMinOrdersPerRun(8);
    setMaxOrdersPerRun(15);
    setSpreadAcrossItems(true);
    setSkipExisting(true);
    setActiveDays(MON_SAT);
    setEnabled(true);
    setTargets({});
  };

  const editSchedule = s => {
    setEditingId(s.id);
    setName(s.name || '');
    setDiagnosticType(s.diagnosticType || 'LAB');
    setEncounterType(s.encounterType || 'OP');
    setSourceFilter(s.sourceFilter || 'SYSTEM');
    setStartTime(String(s.startTime || '09:00').slice(0, 5));
    setEndTime(String(s.endTime || '17:00').slice(0, 5));
    setIntervalMinutes(s.intervalMinutes || 15);
    const maxO = s.maxOrdersPerRun || 15;
    setMinOrdersPerRun(s.minOrdersPerRun ?? Math.max(1, Math.round(maxO * 0.6)));
    setMaxOrdersPerRun(maxO);
    setSpreadAcrossItems(s.spreadAcrossItems !== false);
    setSkipExisting(Boolean(s.skipExisting));
    setActiveDays(s.activeDays?.length ? s.activeDays : MON_SAT);
    setEnabled(Boolean(s.enabled));

    const nextTargets = {};
    const activeNames = [];
    for (const item of s.items || []) {
      nextTargets[item.itemId] = {
        maleTarget: item.maleTarget || 0,
        femaleTarget: item.femaleTarget || 0
      };
      if ((item.maleTarget || 0) + (item.femaleTarget || 0) > 0 && item.itemName) {
        activeNames.push(item.itemName);
      }
    }
    if (activeNames.length > 0) {
      ensureSpecsIncluded(activeNames);
    }
    setTargets(nextTargets);
    loadProgress(s.id);
    setNotice({ type: '', text: '' });
  };

  const toggleDay = key => {
    setActiveDays(prev => (prev.includes(key) ? prev.filter(d => d !== key) : [...prev, key]));
  };

  const handleSave = async e => {
    e.preventDefault();
    if (activeDays.length === 0) {
      setNotice({ type: 'error', text: 'Select at least one active weekday.' });
      return;
    }
    const items = visibleItems
      .map(it => ({
        itemId: it.id,
        itemName: it.name,
        maleTarget: targets[it.id]?.maleTarget || 0,
        femaleTarget: targets[it.id]?.femaleTarget || 0
      }))
      .filter(it => it.maleTarget + it.femaleTarget > 0);

    if (items.length === 0) {
      setNotice({
        type: 'error',
        text: `Enter at least one Male or Female target count for a ${diagnosticType === 'RADIOLOGY' ? 'Radiology Study' : 'Lab Investigation'}.`
      });
      return;
    }

    const minOrders = Number(minOrdersPerRun);
    const maxOrders = Number(maxOrdersPerRun);
    if (!Number.isFinite(minOrders) || !Number.isFinite(maxOrders) || minOrders < 1 || maxOrders < 1 || minOrders > maxOrders) {
      setNotice({ type: 'error', text: 'Orders Per Run Min must be at least 1 and not greater than Max.' });
      return;
    }

    setSaving(true);
    setNotice({ type: '', text: '' });
    try {
      const payload = {
        name: name.trim(),
        diagnosticType,
        encounterType,
        sourceFilter,
        startTime: startTime.length === 5 ? `${startTime}:00` : startTime,
        endTime: endTime.length === 5 ? `${endTime}:00` : endTime,
        intervalMinutes: Number(intervalMinutes),
        activeDays,
        minOrdersPerRun: minOrders,
        maxOrdersPerRun: maxOrders,
        spreadAcrossItems: Boolean(spreadAcrossItems),
        skipExisting: Boolean(skipExisting),
        enabled: Boolean(enabled),
        items
      };
      const res = editingId
        ? await updateDiagnosticAutoSchedule(editingId, payload)
        : await createDiagnosticAutoSchedule(payload);
      setNotice({
        type: 'success',
        text: editingId
          ? `Schedule "${res.data.name}" updated.`
          : `Diagnostic Auto-Schedule "${res.data.name}" created and active.`
      });
      resetForm();
      await loadAll();
      await loadProgress(res.data.id);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to save diagnostic auto schedule.') });
    } finally {
      setSaving(false);
    }
  };

  const handleRunNow = async s => {
    setRunningId(s.id);
    setNotice({ type: '', text: '' });
    try {
      const { data } = await runDiagnosticAutoScheduleNow(s.id);
      setNotice({
        type: data.status === 'FAILED' ? 'error' : 'success',
        text: `Manual run (${data.status}): ${data.ordersCreated} order(s) — ${data.summaryText || data.errorMessage || ''}`
      });
      await loadAll();
      await loadProgress(s.id);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to run diagnostic auto schedule.') });
    } finally {
      setRunningId(null);
    }
  };

  const handleToggle = async s => {
    try {
      const { data } = await toggleDiagnosticAutoSchedule(s.id);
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
    if (!window.confirm(`Delete schedule "${s.name}"?`)) return;
    try {
      await deleteDiagnosticAutoSchedule(s.id);
      if (editingId === s.id) resetForm();
      await loadAll();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to delete schedule.') });
    }
  };

  const totalMale = visibleItems.reduce((sum, it) => sum + (targets[it.id]?.maleTarget || 0), 0);
  const totalFemale = visibleItems.reduce((sum, it) => sum + (targets[it.id]?.femaleTarget || 0), 0);
  const grandTarget = totalMale + totalFemale;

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
            <FlaskConical size={18} />
          </div>
          <div>
            <h2>Lab &amp; Radiology Auto-Schedule Agent (OP &amp; IP)</h2>
            <p>
              Automatically paces FREE (0.00) Lab Investigations and Radiology Studies across your configured
              daily window to fulfill each investigation&apos;s Male and Female daily target count.
            </p>
          </div>
        </div>

        <form onSubmit={handleSave}>
          <div style={{ display: 'flex', gap: 16, flexWrap: 'wrap', alignItems: 'center', marginBottom: 14 }}>
            <div style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
              <strong style={{ fontSize: 12.5 }}>Diagnostic:</strong>
              <button
                type="button"
                className={`btn btn-sm ${diagnosticType === 'LAB' ? 'primary' : 'outline'}`}
                onClick={() => {
                  if (diagnosticType !== 'LAB') {
                    setDiagnosticType('LAB');
                    setTargets({});
                    if (!editingId) setName(`${encounterType} Lab Auto-Schedule`);
                  }
                }}
              >
                <FlaskConical size={13} /> Lab Investigations
              </button>
              <button
                type="button"
                className={`btn btn-sm ${diagnosticType === 'RADIOLOGY' ? 'primary' : 'outline'}`}
                onClick={() => {
                  if (diagnosticType !== 'RADIOLOGY') {
                    setDiagnosticType('RADIOLOGY');
                    setTargets({});
                    if (!editingId) setName(`${encounterType} Radiology Auto-Schedule`);
                  }
                }}
              >
                <Scan size={13} /> Radiology Studies
              </button>
            </div>

            <div style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
              <strong style={{ fontSize: 12.5 }}>Patient Scope:</strong>
              <button
                type="button"
                className={`btn btn-sm ${encounterType === 'OP' ? 'primary' : 'outline'}`}
                onClick={() => {
                  setEncounterType('OP');
                  if (!editingId) setName(`OP ${diagnosticType === 'RADIOLOGY' ? 'Radiology' : 'Lab'} Auto-Schedule`);
                }}
              >
                OP Patients
              </button>
              <button
                type="button"
                className={`btn btn-sm ${encounterType === 'IP' ? 'primary' : 'outline'}`}
                onClick={() => {
                  setEncounterType('IP');
                  if (!editingId) setName(`IP ${diagnosticType === 'RADIOLOGY' ? 'Radiology' : 'Lab'} Auto-Schedule`);
                }}
              >
                IP Patients
              </button>
            </div>
          </div>

          <div className="four-col-grid" style={{ marginBottom: 14 }}>
            <div className="field">
              <label>Schedule Name *</label>
              <input
                required
                value={name}
                onChange={e => setName(e.target.value)}
                placeholder="e.g. OP Lab Auto-Schedule"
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
              <label>Orders Per Run Range (Min – Max)</label>
              <div style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                <input
                  type="number"
                  min={1}
                  max={200}
                  required
                  value={minOrdersPerRun}
                  onChange={e => setMinOrdersPerRun(e.target.value)}
                  title="Minimum orders per run when enough paced gap is pending"
                />
                <span>–</span>
                <input
                  type="number"
                  min={1}
                  max={200}
                  required
                  value={maxOrdersPerRun}
                  onChange={e => setMaxOrdersPerRun(e.target.value)}
                  title="Maximum orders per run cap"
                />
              </div>
            </div>
            <div className="field">
              <label>Patient Source</label>
              <select value={sourceFilter} onChange={e => setSourceFilter(e.target.value)}>
                <option value="SYSTEM">SYSTEM Patients Only</option>
                <option value="ACTUAL">ACTUAL Patients Only</option>
                <option value="ALL">ALL Patients</option>
              </select>
            </div>
            <SpecializationSelector
              label={diagnosticType === 'RADIOLOGY' ? 'Required Radiology Studies' : 'Required Investigations'}
              names={allItemNames}
              selectedSet={selectedSet}
              hasSavedSelection={hasSavedSelection}
              onToggle={toggleSpec}
              onSelectAll={selectAll}
              onClearAll={clearAll}
              inGrid
              searchable
              itemNoun={diagnosticType === 'RADIOLOGY' ? 'studies' : 'investigations'}
              emptyPlaceholder={diagnosticType === 'RADIOLOGY' ? 'Select radiology studies...' : 'Select investigations...'}
            />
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
                  checked={spreadAcrossItems}
                  onChange={e => setSpreadAcrossItems(e.target.checked)}
                  style={{ width: 'auto' }}
                />
                Spread orders proportionally across pending investigations (varied order)
              </label>
              <label style={{ display: 'flex', alignItems: 'center', gap: 6, marginTop: 6 }}>
                <input
                  type="checkbox"
                  checked={skipExisting}
                  onChange={e => setSkipExisting(e.target.checked)}
                  style={{ width: 'auto' }}
                />
                Skip patients who already have orders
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
                  <th>{diagnosticType === 'RADIOLOGY' ? 'Radiology Study' : 'Investigation Name'}</th>
                  <th>Male</th>
                  <th>Female</th>
                  <th>Total</th>
                </tr>
              </thead>
              <tbody>
                {visibleItems.length === 0 ? (
                  <tr>
                    <td colSpan={4} className="empty">
                      No investigation selected. Open the filter above to choose investigations and set daily counts.
                    </td>
                  </tr>
                ) : (
                  visibleItems.map(it => {
                    const row = targets[it.id] || { maleTarget: 0, femaleTarget: 0 };
                    const total = (row.maleTarget || 0) + (row.femaleTarget || 0);
                    return (
                      <tr key={it.id}>
                        <td>
                          <b>{it.name}</b>
                          <small className="doc-list">
                            {it.code ? `${it.code}` : ''}{it.groupName ? ` · ${it.groupName}` : ''}
                          </small>
                        </td>
                        <td>
                          <input
                            type="number"
                            min="0"
                            max="500"
                            className="count-input"
                            value={row.maleTarget || 0}
                            onChange={e => updateItemTarget(it.id, 'maleTarget', e.target.value)}
                          />
                        </td>
                        <td>
                          <input
                            type="number"
                            min="0"
                            max="500"
                            className="count-input"
                            value={row.femaleTarget || 0}
                            onChange={e => updateItemTarget(it.id, 'femaleTarget', e.target.value)}
                          />
                        </td>
                        <td>
                          <span className="badge">{total}</span>
                        </td>
                      </tr>
                    );
                  })
                )}
              </tbody>
              <tfoot>
                <tr className="matrix-total-row">
                  <td>
                    <b>Daily Target Totals</b>
                  </td>
                  <td>
                    <span className="badge reg-new">
                      <UserPlus size={12} /> {totalMale} M
                    </span>
                  </td>
                  <td>
                    <span className="badge reg-old">
                      <UserCheck size={12} /> {totalFemale} F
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
            <button type="button" className="btn light" onClick={() => setTargets({})}>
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
              <small style={{ color: '#64748b' }}>
                Date: {selectedProgress.date} · {selectedProgress.diagnosticType} / {selectedProgress.encounterType}
              </small>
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
                <small>ACTUAL ORDERS</small>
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
                  <th>Investigation</th>
                  <th>Daily Target</th>
                  <th>Actual Today</th>
                  <th>Auto Added</th>
                  <th>Total Today</th>
                  <th>Remaining Gap</th>
                </tr>
              </thead>
              <tbody>
                {(selectedProgress.investigations || []).length === 0 ? (
                  <tr>
                    <td colSpan={6} style={{ textAlign: 'center', color: '#64748b' }}>
                      No per-investigation targets configured on this schedule.
                    </td>
                  </tr>
                ) : (
                  (selectedProgress.investigations || []).map(row => (
                    <tr key={row.itemId}>
                      <td>
                        <strong>{row.itemName}</strong>
                        <div style={{ fontSize: 11, color: '#64748b' }}>
                          {row.maleTarget} M · {row.femaleTarget} F
                        </div>
                      </td>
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
                  ))
                )}
              </tbody>
            </table>
          </div>
        </div>
      )}

      <div className="card search-card">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 10, marginBottom: 12 }}>
          <h2 style={{ margin: 0 }}>Configured Lab &amp; Radiology Auto-Schedules ({schedules.length})</h2>
          <button type="button" className="btn outline btn-sm" onClick={loadAll} disabled={loading}>
            <RefreshCw size={14} /> Refresh
          </button>
        </div>

        <div className="table-wrap" style={{ marginBottom: 18 }}>
          <table className="fit-page-table">
            <colgroup>
              <col style={{ width: '14%' }} />
              <col style={{ width: '11%' }} />
              <col style={{ width: '13%' }} />
              <col style={{ width: '11%' }} />
              <col style={{ width: '15%' }} />
              <col style={{ width: '8%' }} />
              <col style={{ width: '10%' }} />
              <col style={{ width: '18%' }} />
            </colgroup>
            <thead>
              <tr>
                <th>Rule Name</th>
                <th>Type &amp; Scope</th>
                <th>Window &amp; Interval</th>
                <th>Days</th>
                <th>Daily Target / Range</th>
                <th>Status</th>
                <th>Last Run</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {schedules.length === 0 ? (
                <tr>
                  <td colSpan={8} style={{ textAlign: 'center', color: '#64748b' }}>
                    No diagnostic auto-schedules configured yet.
                  </td>
                </tr>
              ) : (
                schedules.map(s => (
                  <tr key={s.id}>
                    <td><strong>{s.name}</strong></td>
                    <td>
                      <span className="badge locked-badge">{s.diagnosticType}</span>{' '}
                      <span className="badge">{s.encounterType}</span>{' '}
                      <small className="muted">({s.sourceFilter})</small>
                    </td>
                    <td>
                      {String(s.startTime).slice(0, 5)} – {String(s.endTime).slice(0, 5)} · Every{' '}
                      {s.intervalMinutes}m
                    </td>
                    <td style={{ fontSize: 12 }}>
                      {(s.activeDays || []).map(d => d.slice(0, 3)).join(', ')}
                    </td>
                    <td>
                      {s.totalDailyTarget > 0 ? (
                        <>
                          <strong>{s.totalDailyTarget}</strong> / range{' '}
                          {s.minOrdersPerRun && s.minOrdersPerRun !== s.maxOrdersPerRun
                            ? `${s.minOrdersPerRun}–${s.maxOrdersPerRun}`
                            : s.maxOrdersPerRun}
                          <div style={{ fontSize: 11, color: '#64748b' }}>
                            {s.spreadAcrossItems !== false ? 'Spread by count' : 'Sequential'} ·{' '}
                            {(s.items || []).length} investigation(s)
                          </div>
                        </>
                      ) : (
                        <>
                          {s.targetCoveragePercent}% · {s.pickMode} ({s.itemIds?.length || 0} selected)
                        </>
                      )}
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
                          onClick={() => editSchedule(s)}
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
          <table className="fit-page-table">
            <colgroup>
              <col style={{ width: '12%' }} />
              <col style={{ width: '14%' }} />
              <col style={{ width: '10%' }} />
              <col style={{ width: '9%' }} />
              <col style={{ width: '7%' }} />
              <col style={{ width: '7%' }} />
              <col style={{ width: '10%' }} />
              <col style={{ width: '31%' }} />
            </colgroup>
            <thead>
              <tr>
                <th>Time</th>
                <th>Schedule</th>
                <th>Type / Scope</th>
                <th>Trigger</th>
                <th>Orders</th>
                <th>Items</th>
                <th>Status</th>
                <th>Details</th>
              </tr>
            </thead>
            <tbody>
              {logs.length === 0 ? (
                <tr>
                  <td colSpan={8} style={{ textAlign: 'center', color: '#64748b' }}>
                    No diagnostic auto-schedule runs recorded yet.
                  </td>
                </tr>
              ) : (
                pagedLogs.map(l => (
                  <tr key={l.id}>
                    <td style={{ fontSize: 12 }}>{String(l.runAt || '').replace('T', ' ').slice(0, 16)}</td>
                    <td><strong>{l.scheduleName}</strong></td>
                    <td>{l.diagnosticType} / {l.encounterType}</td>
                    <td>{l.triggerType}</td>
                    <td><strong>{l.ordersCreated}</strong></td>
                    <td>{l.itemsReported}</td>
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
