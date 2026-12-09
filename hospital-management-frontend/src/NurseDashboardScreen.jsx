import React, { useEffect, useMemo, useRef, useState } from 'react';
import { Activity, AlertTriangle, ClipboardList, Pill, RefreshCw, UserCheck, Users, X } from 'lucide-react';
import { getMarSchedule, getNursingDashboard, searchIpAdmissions } from './api';
import PaginationBar, { usePagination } from './PaginationBar';
import { extractErrorMessage, getTodayIso, scrollElementIntoView } from './opUtils';

export default function NurseDashboardScreen({
  wardName,
  wards = [],
  onWardChange,
  onJumpToPatientTab
}) {
  const [data, setData] = useState({
    admittedCount: 0,
    todayDischargedCount: 0,
    pendingTasksCount: 0,
    overdueTasksCount: 0,
    dueMedsCount: 0,
    criticalVitalsCount: 0,
    activeNpoCount: 0,
    patients: []
  });
  const [loading, setLoading] = useState(false);
  const [notice, setNotice] = useState('');
  const [deptFilter, setDeptFilter] = useState('');
  const [patientQuery, setPatientQuery] = useState('');

  const [activeKpi, setActiveKpi] = useState(null);
  const [detailBusy, setDetailBusy] = useState(false);
  const [detailError, setDetailError] = useState('');
  const [dischargedToday, setDischargedToday] = useState([]);
  const [dueMedsList, setDueMedsList] = useState([]);
  const [alertFilter, setAlertFilter] = useState('all');
  const detailRef = useRef(null);

  const loadKpiDetail = async kpiKey => {
    if (!kpiKey || kpiKey === 'admitted' || kpiKey === 'criticalVitalsNpo') {
      setDetailError('');
      return;
    }
    setDetailBusy(true);
    setDetailError('');
    try {
      const today = getTodayIso();
      if (kpiKey === 'dischargedToday') {
        const res = await searchIpAdmissions('', 'DISCHARGED');
        const list = (res.data || []).filter(a => {
          if (wardName && a.wardName !== wardName) return false;
          const dStr = String(a.dischargeDateTime || a.actualDischargeAt || a.updatedAt || '');
          return dStr.startsWith(today);
        });
        setDischargedToday(list);
      } else if (kpiKey === 'dueMeds') {
        const res = await getMarSchedule({
          scheduleDate: today,
          wardName: wardName || undefined
        });
        setDueMedsList((res.data || []).filter(m => m.actionStatus === 'DUE'));
      }
    } catch (err) {
      setDetailError(extractErrorMessage(err, 'Unable to load list for this metric.'));
    } finally {
      setDetailBusy(false);
    }
  };

  const loadDashboard = async () => {
    setLoading(true);
    setNotice('');
    try {
      const res = await getNursingDashboard(wardName);
      setData(res.data || {});
      if (activeKpi) {
        await loadKpiDetail(activeKpi);
      }
    } catch (err) {
      setNotice(extractErrorMessage(err, 'Failed to load Nurse Dashboard.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadDashboard();
  }, [wardName]);

  const handleSelectKpi = kpiKey => {
    if (activeKpi === kpiKey) {
      setActiveKpi(null);
      setDetailError('');
      return;
    }
    if (kpiKey === 'criticalVitalsNpo') {
      if ((data.criticalVitalsCount || 0) > 0) setAlertFilter('critical');
      else if ((data.activeNpoCount || 0) > 0) setAlertFilter('npo');
      else setAlertFilter('all');
    }
    setActiveKpi(kpiKey);
    loadKpiDetail(kpiKey);
    requestAnimationFrame(() => {
      if (detailRef.current) scrollElementIntoView(detailRef.current, 'start');
    });
  };

  const allPatients = data.patients || [];
  const criticalAndNpoPatients = useMemo(() => {
    return allPatients.filter(p => {
      if (alertFilter === 'critical') return p.latestAlertFlag === 'CRITICAL';
      if (alertFilter === 'npo') return Boolean(p.npo);
      return p.latestAlertFlag === 'CRITICAL' || Boolean(p.npo);
    });
  }, [allPatients, alertFilter]);

  const kpiMeta = {
    admitted: {
      title: `Admitted Ward Census (${allPatients.length})`,
      subtitle: 'All currently admitted inpatients in the selected ward scope.'
    },
    dischargedToday: {
      title: `Discharged Today (${dischargedToday.length})`,
      subtitle: 'Inpatients discharged today in the selected ward scope.'
    },
    dueMeds: {
      title: `Due MAR Medications Today (${dueMedsList.length})`,
      subtitle: 'Scheduled medication doses currently in DUE status for today.'
    },
    criticalVitalsNpo: {
      title: `Critical Vitals & Active NPO Patients`,
      subtitle: 'Patients flagged with critical vitals alerts or active NPO diet status.'
    }
  };
  const departments = [...new Set(allPatients.map(p => p.specialization).filter(Boolean))].sort();
  const filteredPatients = allPatients.filter(p => {
    if (deptFilter && p.specialization !== deptFilter) return false;
    const q = patientQuery.trim().toLowerCase();
    if (!q) return true;
    return `${p.patientName || ''} ${p.ipid || ''} ${p.pmrn || ''} ${p.bedNumber || ''} ${p.doctor || ''} ${p.specialization || ''}`
      .toLowerCase()
      .includes(q);
  });

  const boardPag = usePagination(filteredPatients, 10);
  const kpiAdmittedPag = usePagination(allPatients, 10);
  const kpiDischargedPag = usePagination(dischargedToday, 10);
  const kpiDueMedsPag = usePagination(dueMedsList, 10);
  const kpiAlertsPag = usePagination(criticalAndNpoPatients, 10);

  return (
    <div className="old-reg-stack">
      <div className="card form-card" style={{ paddingBottom: 18 }}>
        <div
          style={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            gap: 12,
            flexWrap: 'wrap',
            marginBottom: 16
          }}
        >
          <div className="section-title" style={{ margin: 0 }}>
            <div className="section-icon">
              <Users size={18} />
            </div>
            <div>
              <h2>Ward Nursing Station Board</h2>
              <p>Live ward census, due MAR medications, overdue care tasks, and vitals alerts.</p>
            </div>
          </div>

          <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
            <select
              value={wardName}
              onChange={e => onWardChange(e.target.value)}
              style={{ minWidth: 200 }}
            >
              <option value="">All Wards</option>
              {wards.map(w => (
                <option key={w.wardName} value={w.wardName}>
                  {w.wardName} ({w.occupied} occ)
                </option>
              ))}
            </select>
            <button
              type="button"
              className="btn outline btn-sm"
              onClick={loadDashboard}
              disabled={loading}
            >
              <RefreshCw size={14} /> Refresh
            </button>
          </div>
        </div>

        <div className="four-col-grid" style={{ marginBottom: 0 }}>
          <button
            type="button"
            className={`stat stat-clickable ${activeKpi === 'admitted' ? 'active' : ''}`}
            onClick={() => handleSelectKpi('admitted')}
          >
            <div className="stat-icon blue">
              <Users />
            </div>
            <div>
              <small>Admitted Census</small>
              <strong>{data.admittedCount || 0}</strong>
            </div>
          </button>

          <button
            type="button"
            className={`stat stat-clickable ${activeKpi === 'dischargedToday' ? 'active' : ''}`}
            onClick={() => handleSelectKpi('dischargedToday')}
          >
            <div className="stat-icon" style={{ background: '#e6f6f3', color: '#0f766e' }}>
              <UserCheck />
            </div>
            <div>
              <small>Today Discharge Census</small>
              <strong>{data.todayDischargedCount || 0}</strong>
            </div>
          </button>

          <button
            type="button"
            className={`stat stat-clickable ${activeKpi === 'dueMeds' ? 'active' : ''}`}
            onClick={() => handleSelectKpi('dueMeds')}
          >
            <div className="stat-icon purple">
              <Pill />
            </div>
            <div>
              <small>Due Meds Today</small>
              <strong>{data.dueMedsCount || 0}</strong>
            </div>
          </button>

          <button
            type="button"
            className={`stat stat-clickable ${activeKpi === 'criticalVitalsNpo' ? 'active' : ''}`}
            onClick={() => handleSelectKpi('criticalVitalsNpo')}
          >
            <div className="stat-icon" style={{ background: '#fee2e2', color: '#b91c1c' }}>
              <AlertTriangle />
            </div>
            <div>
              <small>Critical Vitals / NPO</small>
              <strong>
                {data.criticalVitalsCount || 0} Alerts · {data.activeNpoCount || 0} NPO
              </strong>
            </div>
          </button>
        </div>
      </div>

      {notice && (
        <div className="notice error">
          <span>{notice}</span>
          <button type="button" className="notice-close" onClick={() => setNotice('')} aria-label="Dismiss message">
            ×
          </button>
        </div>
      )}

      {activeKpi && (
        <div ref={detailRef} className="card search-card">
          <div className="section-title" style={{ marginTop: 0 }}>
            <div className="section-icon">
              <Users size={18} />
            </div>
            <div className="section-heading-row">
              <div>
                <h2>{kpiMeta[activeKpi]?.title}</h2>
                <p>{kpiMeta[activeKpi]?.subtitle}</p>
              </div>
              <button type="button" className="btn light btn-sm" onClick={() => setActiveKpi(null)}>
                <X size={14} /> Close
              </button>
            </div>
          </div>

          {detailError && (
            <div className="notice error">
              <span>{detailError}</span>
              <button type="button" className="notice-close" onClick={() => setDetailError('')} aria-label="Dismiss message">
                ×
              </button>
            </div>
          )}

          {detailBusy ? (
            <div className="empty">Loading list...</div>
          ) : (
            <>
              {activeKpi === 'admitted' &&
                (allPatients.length === 0 ? (
                  <div className="empty">No active admitted patients in this ward.</div>
                ) : (
                  <>
                  <div className="table-wrap">
                    <table>
                      <thead>
                        <tr>
                          <th>Ward / Bed</th>
                          <th>Patient / IPID</th>
                          <th>Consultant</th>
                          <th>Latest Vitals</th>
                          <th>Tasks / Meds</th>
                          <th>Actions</th>
                        </tr>
                      </thead>
                      <tbody>
                        {kpiAdmittedPag.pagedItems.map(p => (
                          <tr key={p.admissionId}>
                            <td>
                              <b>{p.bedNumber}</b>
                              <small>{p.wardName} · {p.bedType}</small>
                            </td>
                            <td>
                              <b>{p.patientName}</b>
                              <small>{p.ipid} · {p.age || '-'}y / {p.gender || '-'}</small>
                            </td>
                            <td>
                              {p.doctor}
                              <small>{p.specialization}</small>
                            </td>
                            <td><small>{p.latestVitalsSummary || '—'}</small></td>
                            <td><b>{p.openTasksCount}</b> tasks · <b>{p.dueMedsTodayCount}</b> meds</td>
                            <td>
                              <div className="row-actions" style={{ gap: 5 }}>
                                <button
                                  type="button"
                                  className="btn outline btn-sm"
                                  onClick={() => onJumpToPatientTab('vitals', p.ipid)}
                                >
                                  Vitals
                                </button>
                                <button
                                  type="button"
                                  className="btn outline btn-sm"
                                  onClick={() => onJumpToPatientTab('mar', p.ipid)}
                                >
                                  MAR
                                </button>
                              </div>
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                  <PaginationBar {...kpiAdmittedPag.paginationProps} />
                  </>
                ))}

              {activeKpi === 'dischargedToday' &&
                (dischargedToday.length === 0 ? (
                  <div className="empty">No patients discharged today in this ward scope.</div>
                ) : (
                  <>
                  <div className="table-wrap">
                    <table>
                      <thead>
                        <tr>
                          <th>IPID / UHID</th>
                          <th>Patient</th>
                          <th>Ward / Bed</th>
                          <th>Doctor</th>
                          <th>Discharged At</th>
                        </tr>
                      </thead>
                      <tbody>
                        {kpiDischargedPag.pagedItems.map(a => (
                          <tr key={a.id || a.ipid}>
                            <td>
                              <b>{a.ipid}</b>
                              <small>{a.pmrn}</small>
                            </td>
                            <td>
                              <b>{a.patientName}</b>
                              <small>{a.age || '-'} / {a.gender || '-'}</small>
                            </td>
                            <td>{a.wardName} / {a.bedNumber}</td>
                            <td>
                              {a.doctor}
                              <small>{a.specialization}</small>
                            </td>
                            <td>{String(a.dischargeDateTime || a.actualDischargeAt || a.updatedAt || '').replace('T', ' ').slice(0, 16) || '—'}</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                  <PaginationBar {...kpiDischargedPag.paginationProps} />
                  </>
                ))}

              {activeKpi === 'dueMeds' &&
                (dueMedsList.length === 0 ? (
                  <div className="empty">No due medication doses remaining for today.</div>
                ) : (
                  <>
                  <div className="table-wrap">
                    <table>
                      <thead>
                        <tr>
                          <th>Time</th>
                          <th>Bed / Patient</th>
                          <th>Medication</th>
                          <th>Route / Frequency</th>
                          <th>Status</th>
                          <th>Action</th>
                        </tr>
                      </thead>
                      <tbody>
                        {kpiDueMedsPag.pagedItems.map(s => (
                          <tr key={s.id}>
                            <td>
                              <b>{s.scheduledTimeLabel}</b>
                              {s.prn && <span className="pill" style={{ marginLeft: 4 }}>PRN</span>}
                            </td>
                            <td>
                              <b>{s.bedNumber}</b> · {s.patientName}
                              <small>{s.ipid}</small>
                            </td>
                            <td><b>{s.drugName} ({s.dose})</b></td>
                            <td>{s.route} · {s.frequency}</td>
                            <td><span className="pill amber">{s.actionStatus}</span></td>
                            <td>
                              <button
                                type="button"
                                className="btn outline btn-sm"
                                onClick={() => onJumpToPatientTab('mar', s.ipid)}
                              >
                                <Pill size={13} /> Open MAR
                              </button>
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                  <PaginationBar {...kpiDueMedsPag.paginationProps} />
                  </>
                ))}

              {activeKpi === 'criticalVitalsNpo' && (
                <>
                  <div className="actions" style={{ marginBottom: 14 }}>
                    <button
                      type="button"
                      className={`btn btn-sm ${alertFilter === 'critical' ? 'primary' : 'outline'}`}
                      onClick={() => setAlertFilter('critical')}
                    >
                      Critical Vitals ({data.criticalVitalsCount || 0})
                    </button>
                    <button
                      type="button"
                      className={`btn btn-sm ${alertFilter === 'npo' ? 'primary' : 'outline'}`}
                      onClick={() => setAlertFilter('npo')}
                    >
                      Active NPO ({data.activeNpoCount || 0})
                    </button>
                    <button
                      type="button"
                      className={`btn btn-sm ${alertFilter === 'all' ? 'primary' : 'outline'}`}
                      onClick={() => setAlertFilter('all')}
                    >
                      All Alerts &amp; NPO
                    </button>
                  </div>

                  {criticalAndNpoPatients.length === 0 ? (
                    <div className="empty">No patients match this alert filter.</div>
                  ) : (
                    <>
                    <div className="table-wrap">
                      <table>
                        <thead>
                          <tr>
                            <th>Ward / Bed</th>
                            <th>Patient / IPID</th>
                            <th>Alert / NPO</th>
                            <th>Latest Vitals</th>
                            <th>Actions</th>
                          </tr>
                        </thead>
                        <tbody>
                          {kpiAlertsPag.pagedItems.map(p => (
                            <tr key={p.admissionId}>
                              <td>
                                <b>{p.bedNumber}</b>
                                <small>{p.wardName}</small>
                              </td>
                              <td>
                                <b>{p.patientName}</b>
                                <small>{p.ipid}</small>
                              </td>
                              <td>
                                {p.latestAlertFlag === 'CRITICAL' && (
                                  <span className="pill red" style={{ marginRight: 6 }}>CRITICAL</span>
                                )}
                                {p.npo && <span className="pill amber">NPO</span>}
                              </td>
                              <td><small>{p.latestVitalsSummary || '—'}</small></td>
                              <td>
                                <button
                                  type="button"
                                  className="btn outline btn-sm"
                                  onClick={() => onJumpToPatientTab('vitals', p.ipid)}
                                >
                                  <Activity size={13} /> Open Vitals
                                </button>
                              </td>
                            </tr>
                          ))}
                        </tbody>
                      </table>
                    </div>
                    <PaginationBar {...kpiAlertsPag.paginationProps} />
                    </>
                  )}
                </>
              )}
            </>
          )}
        </div>
      )}

      <div className="card search-card">
        <div
          style={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            gap: 10,
            flexWrap: 'wrap',
            marginBottom: 12
          }}
        >
          <h2 style={{ margin: 0 }}>
            Active Inpatient Monitoring Board ({filteredPatients.length} / {allPatients.length})
          </h2>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', flex: '0 1 460px' }}>
            <select
              value={deptFilter}
              onChange={e => setDeptFilter(e.target.value)}
              style={{ maxWidth: 185 }}
            >
              <option value="">All Depts ({allPatients.length})</option>
              {departments.map(d => (
                <option key={d} value={d}>
                  {d}
                </option>
              ))}
            </select>
            <input
              value={patientQuery}
              onChange={e => setPatientQuery(e.target.value)}
              placeholder="Search Name, IPID, or Bed..."
              style={{ flex: 1, minWidth: 180 }}
            />
          </div>
        </div>
        <div className="table-wrap">
          <table className="data-table nursing-board-table" style={{ width: '100%', tableLayout: 'fixed' }}>
            <thead>
              <tr>
                <th style={{ width: '12%' }}>Ward / Bed</th>
                <th style={{ width: '16%' }}>Patient / IPID</th>
                <th style={{ width: '14%' }}>Consultant</th>
                <th style={{ width: '10%' }}>Diet / NPO</th>
                <th style={{ width: '23%' }}>Latest Vitals</th>
                <th style={{ width: '10%' }}>Tasks / Meds</th>
                <th style={{ width: '15%' }}>Quick Actions</th>
              </tr>
            </thead>
            <tbody>
              {filteredPatients.length === 0 ? (
                <tr>
                  <td colSpan={7} className="empty">
                    No active admitted patients match the selected ward/department/search.
                  </td>
                </tr>
              ) : (
                boardPag.pagedItems.map(p => (
                  <tr key={p.admissionId}>
                    <td>
                      <b>{p.bedNumber}</b>
                      <small style={{ display: 'block', color: '#64748b' }}>
                        {p.wardName} · {p.bedType}
                      </small>
                    </td>
                    <td>
                      <b>{p.patientName}</b>
                      <small style={{ display: 'block' }}>
                        {p.ipid} · {p.age || '-'}y / {p.gender || '-'}
                      </small>
                    </td>
                    <td>
                      {p.doctor}
                      <small style={{ display: 'block', color: '#64748b' }}>{p.specialization}</small>
                    </td>
                    <td>
                      {p.npo ? (
                        <span className="pill red" style={{ fontWeight: 700 }}>
                          NPO
                        </span>
                      ) : p.activeDietType ? (
                        <span className="pill">{p.activeDietType}</span>
                      ) : (
                        <small style={{ color: '#94a3b8' }}>Not ordered</small>
                      )}
                    </td>
                    <td>
                      <div style={{ display: 'flex', alignItems: 'center', gap: 5, flexWrap: 'wrap' }}>
                        {p.latestAlertFlag === 'CRITICAL' && (
                          <span className="pill red">CRITICAL</span>
                        )}
                        {p.latestAlertFlag === 'WARNING' && (
                          <span className="pill amber">WARNING</span>
                        )}
                        <small style={{ marginTop: 0 }}>{p.latestVitalsSummary}</small>
                      </div>
                    </td>
                    <td>
                      <span>
                        <b>{p.openTasksCount}</b> tasks · <b>{p.dueMedsTodayCount}</b> meds
                      </span>
                    </td>
                    <td>
                      <div className="row-actions" style={{ flexWrap: 'wrap', gap: 4 }}>
                        <button
                          type="button"
                          className="btn outline btn-sm"
                          style={{ padding: '4px 7px', fontSize: 11 }}
                          onClick={() => onJumpToPatientTab('vitals', p.ipid)}
                        >
                          <Activity size={12} /> Vitals
                        </button>
                        <button
                          type="button"
                          className="btn outline btn-sm"
                          style={{ padding: '4px 7px', fontSize: 11 }}
                          onClick={() => onJumpToPatientTab('mar', p.ipid)}
                        >
                          <Pill size={12} /> MAR
                        </button>
                        <button
                          type="button"
                          className="btn outline btn-sm"
                          style={{ padding: '4px 7px', fontSize: 11 }}
                          onClick={() => onJumpToPatientTab('tasks', p.ipid)}
                        >
                          <ClipboardList size={12} /> Care
                        </button>
                      </div>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
        <PaginationBar {...boardPag.paginationProps} />
      </div>
    </div>
  );
}
