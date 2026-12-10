import React, { useEffect, useMemo, useRef, useState } from 'react';
import { Activity, AlertTriangle, BellRing, ClipboardList, FileHeart, Pill, RefreshCw, Stethoscope, UserCheck, Users, Utensils, X } from 'lucide-react';
import { getMarSchedule, getNursingDashboard, searchIpAdmissions } from './api';
import NursingPatientKardexDrawer from './NursingPatientKardexDrawer';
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
    unacknowledgedRoundsCount: 0,
    unacknowledgedDietsCount: 0,
    pendingWardServicesCount: 0,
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
  const [kardexIpid, setKardexIpid] = useState('');
  const detailRef = useRef(null);

  const loadKpiDetail = async kpiKey => {
    if (!kpiKey || kpiKey === 'admitted' || kpiKey === 'criticalVitalsNpo' || kpiKey === 'doctorOrders') {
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

  const doctorOrdersPatients = useMemo(() => {
    return allPatients.filter(
      p => !p.latestRoundAck || !p.dietAck || (p.pendingWardServicesCount || 0) > 0
    );
  }, [allPatients]);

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
    },
    doctorOrders: {
      title: `New Doctor Orders, Rounds & Diet Updates (${doctorOrdersPatients.length})`,
      subtitle: 'Patients with unacknowledged doctor round notes, unacknowledged diet changes, or pending ward services.'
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
            <div className="field" style={{ minWidth: 200 }}>
              <select
                value={wardName}
                onChange={e => onWardChange(e.target.value)}
              >
                <option value="">All Wards</option>
                {wards.map(w => (
                  <option key={w.wardName} value={w.wardName}>
                    {w.wardName} ({w.occupied} occ)
                  </option>
                ))}
              </select>
            </div>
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
            className={`stat stat-clickable ${activeKpi === 'doctorOrders' ? 'active' : ''}`}
            onClick={() => handleSelectKpi('doctorOrders')}
          >
            <div className="stat-icon" style={{ background: '#fef3c7', color: '#b45309' }}>
              <BellRing />
            </div>
            <div>
              <small>New Doctor Orders</small>
              <strong>
                {data.unacknowledgedRoundsCount || 0} Rounds · {data.unacknowledgedDietsCount || 0} Diet · {data.pendingWardServicesCount || 0} Srv
              </strong>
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

        {(data.overdueLinesCount || 0) > 0 && (
          <div
            style={{
              marginTop: 12,
              padding: '8px 12px',
              borderRadius: 8,
              background: '#fef2f2',
              border: '1px solid #fecaca',
              display: 'flex',
              justifyContent: 'space-between',
              alignItems: 'center',
              gap: 10,
              flexWrap: 'wrap'
            }}
          >
            <span style={{ color: '#991b1b', fontSize: 13 }}>
              <AlertTriangle size={14} style={{ verticalAlign: 'middle', marginRight: 6 }} />
              <b>{data.overdueLinesCount}</b> invasive line(s)/cannula(e) overdue for replacement!
            </span>
            <button
              type="button"
              className="btn outline btn-sm"
              onClick={() => onJumpToPatientTab('notes-lines', '')}
            >
              Review Lines &amp; Tubes
            </button>
          </div>
        )}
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
                    <table className="data-table fit-page-table">
                      <thead>
                        <tr>
                          <th style={{ width: '13%' }}>Ward / Bed</th>
                          <th style={{ width: '19%' }}>Patient / IPID</th>
                          <th style={{ width: '16%' }}>Consultant</th>
                          <th style={{ width: '21%' }}>Latest Vitals</th>
                          <th style={{ width: '15%' }}>Tasks / Meds</th>
                          <th style={{ width: '16%' }}>Actions</th>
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
                    <table className="data-table fit-page-table">
                      <thead>
                        <tr>
                          <th style={{ width: '19%' }}>IPID / UHID</th>
                          <th style={{ width: '23%' }}>Patient</th>
                          <th style={{ width: '20%' }}>Ward / Bed</th>
                          <th style={{ width: '20%' }}>Doctor</th>
                          <th style={{ width: '18%' }}>Discharged At</th>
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
                    <table className="data-table fit-page-table">
                      <thead>
                        <tr>
                          <th style={{ width: '11%' }}>Time</th>
                          <th style={{ width: '22%' }}>Bed / Patient</th>
                          <th style={{ width: '24%' }}>Medication</th>
                          <th style={{ width: '17%' }}>Route / Frequency</th>
                          <th style={{ width: '12%' }}>Status</th>
                          <th style={{ width: '14%' }}>Action</th>
                        </tr>
                      </thead>
                      <tbody>
                        {kpiDueMedsPag.pagedItems.map(s => (
                          <tr key={s.id}>
                            <td>
                              <b>{s.scheduledTimeLabel}</b>
                              {s.prn && <span className="pill" style={{ marginLeft: 4 }}>SOS</span>}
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

              {activeKpi === 'doctorOrders' &&
                (doctorOrdersPatients.length === 0 ? (
                  <div className="empty">All doctor round notes, diet orders, and ward services are acknowledged/completed.</div>
                ) : (
                  <div className="table-wrap">
                    <table className="data-table fit-page-table">
                      <thead>
                        <tr>
                          <th style={{ width: '12%' }}>Ward / Bed</th>
                          <th style={{ width: '17%' }}>Patient / IPID</th>
                          <th style={{ width: '23%' }}>Latest Doctor Round</th>
                          <th style={{ width: '18%' }}>Diet / Allergies</th>
                          <th style={{ width: '14%' }}>Pending Services</th>
                          <th style={{ width: '16%' }}>Actions</th>
                        </tr>
                      </thead>
                      <tbody>
                        {doctorOrdersPatients.map(p => (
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
                              {p.latestRoundCode ? (
                                <>
                                  <b>{p.latestRoundCode}</b>{' '}
                                  {!p.latestRoundAck && <span className="pill amber">Ack Pending</span>}
                                  <small style={{ display: 'block' }}>{p.latestRoundPlan}</small>
                                </>
                              ) : (
                                <small>No round notes</small>
                              )}
                            </td>
                            <td>
                              {p.npo ? <span className="pill red">NPO</span> : <b>{p.activeDietType || 'None'}</b>}
                              {!p.dietAck && <span className="pill amber" style={{ marginLeft: 4 }}>Ack Pending</span>}
                              {p.dietAllergies && <small style={{ display: 'block', color: '#b91c1c' }}>Allergies: {p.dietAllergies}</small>}
                              {p.dietInstructions && <small style={{ display: 'block' }}>{p.dietInstructions}</small>}
                            </td>
                            <td><b>{p.pendingWardServicesCount || 0}</b></td>
                            <td>
                              <div className="row-actions" style={{ gap: 5 }}>
                                <button
                                  type="button"
                                  className="btn primary btn-sm"
                                  onClick={() => onJumpToPatientTab('rounds', p.ipid)}
                                >
                                  <Stethoscope size={13} /> Rounds
                                </button>
                                <button
                                  type="button"
                                  className="btn outline btn-sm"
                                  onClick={() => onJumpToPatientTab('diet-services', p.ipid)}
                                >
                                  <Utensils size={13} /> Diet
                                </button>
                              </div>
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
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
                      <table className="data-table fit-page-table">
                        <thead>
                          <tr>
                            <th style={{ width: '14%' }}>Ward / Bed</th>
                            <th style={{ width: '20%' }}>Patient / IPID</th>
                            <th style={{ width: '25%' }}>Alert / NPO</th>
                            <th style={{ width: '23%' }}>Latest Vitals</th>
                            <th style={{ width: '18%' }}>Actions</th>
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
            <div className="field" style={{ maxWidth: 185, minWidth: 150 }}>
              <select
                value={deptFilter}
                onChange={e => setDeptFilter(e.target.value)}
              >
                <option value="">All Depts ({allPatients.length})</option>
                {departments.map(d => (
                  <option key={d} value={d}>
                    {d}
                  </option>
                ))}
              </select>
            </div>
            <div className="field" style={{ flex: 1, minWidth: 180 }}>
              <input
                value={patientQuery}
                onChange={e => setPatientQuery(e.target.value)}
                placeholder="Search Name, IPID, or Bed..."
              />
            </div>
          </div>
        </div>
        <div className="table-wrap">
          <table className="data-table nursing-board-table" style={{ width: '100%', tableLayout: 'fixed' }}>
            <thead>
              <tr>
                <th style={{ width: '11%' }}>Ward / Bed</th>
                <th style={{ width: '14%' }}>Patient / IPID</th>
                <th style={{ width: '17%' }}>Latest Doctor Round</th>
                <th style={{ width: '14%' }}>Diet / Allergies</th>
                <th style={{ width: '18%' }}>Latest Vitals</th>
                <th style={{ width: '9%' }}>Tasks / Meds</th>
                <th style={{ width: '17%' }}>Quick Actions</th>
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
                      <small style={{ display: 'block', color: '#64748b' }}>{p.doctor}</small>
                    </td>
                    <td>
                      {p.latestRoundCode ? (
                        <div>
                          <div style={{ display: 'flex', gap: 4, alignItems: 'center', flexWrap: 'wrap' }}>
                            <b>{p.latestRoundCode}</b>
                            {!p.latestRoundAck && <span className="pill amber">New Round</span>}
                          </div>
                          <small style={{ display: 'block', color: '#334155' }}>
                            {(p.latestRoundPlan || '').slice(0, 70)}
                            {(p.latestRoundPlan || '').length > 70 ? '...' : ''}
                          </small>
                        </div>
                      ) : (
                        <small style={{ color: '#94a3b8' }}>No rounds yet</small>
                      )}
                    </td>
                    <td>
                      <div style={{ display: 'flex', gap: 4, flexWrap: 'wrap', alignItems: 'center' }}>
                        {p.npo ? (
                          <span className="pill red" style={{ fontWeight: 700 }}>
                            NPO
                          </span>
                        ) : p.activeDietType ? (
                          <span className="pill">{p.activeDietType}</span>
                        ) : (
                          <small style={{ color: '#94a3b8' }}>Not ordered</small>
                        )}
                        {!p.dietAck && <span className="pill amber">Ack</span>}
                      </div>
                      {p.dietAllergies && (
                        <small style={{ display: 'block', color: '#b91c1c', fontWeight: 600 }}>
                          Allergy: {p.dietAllergies}
                        </small>
                      )}
                      {p.dietInstructions && (
                        <small style={{ display: 'block', color: '#475569' }}>{p.dietInstructions}</small>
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
                      {(p.pendingWardServicesCount || 0) > 0 && (
                        <small style={{ display: 'block', color: '#0f766e' }}>
                          <b>{p.pendingWardServicesCount}</b> ward srv
                        </small>
                      )}
                    </td>
                    <td>
                      <div className="row-actions" style={{ flexWrap: 'wrap', gap: 4 }}>
                        <button
                          type="button"
                          className="btn primary btn-sm"
                          style={{ padding: '4px 7px', fontSize: 11 }}
                          onClick={() => setKardexIpid(p.ipid)}
                        >
                          <FileHeart size={12} /> Kardex
                        </button>
                        <button
                          type="button"
                          className="btn outline btn-sm"
                          style={{ padding: '4px 7px', fontSize: 11 }}
                          onClick={() => onJumpToPatientTab('rounds', p.ipid)}
                        >
                          <Stethoscope size={12} /> Rounds
                        </button>
                        <button
                          type="button"
                          className="btn outline btn-sm"
                          style={{ padding: '4px 7px', fontSize: 11 }}
                          onClick={() => onJumpToPatientTab('diet-services', p.ipid)}
                        >
                          <Utensils size={12} /> Diet
                        </button>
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

      {kardexIpid && (
        <NursingPatientKardexDrawer
          ipid={kardexIpid}
          onClose={() => setKardexIpid('')}
          onJumpToPatientTab={onJumpToPatientTab}
          onChanged={loadDashboard}
        />
      )}
    </div>
  );
}
