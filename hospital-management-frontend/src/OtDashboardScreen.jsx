import React, { useEffect, useState } from 'react';
import {
  Activity,
  AlertTriangle,
  CalendarClock,
  CheckCircle2,
  Clock,
  RefreshCw,
  Scissors,
  Siren,
  Sparkles,
  Wrench
} from 'lucide-react';
import { getOtDashboard, updateOtRoomStatus } from './api';
import { useAuth } from './AuthContext';
import DateInput from './DateInput';
import { extractErrorMessage, getTodayIso } from './opUtils';

const ROOM_STATUS_OPTIONS = ['AVAILABLE', 'IN_USE', 'CLEANING', 'FUMIGATION', 'MAINTENANCE'];

function statusPillClass(status) {
  const s = String(status || '').toUpperCase();
  if (s === 'IN_OT' || s === 'SURGERY_STARTED' || s === 'IN_USE') return 'pill red';
  if (s === 'PRE_OP_HOLDING' || s === 'RECOVERY_PACU' || s === 'CLEANING' || s === 'FUMIGATION') return 'pill amber';
  if (s === 'SURGERY_COMPLETED' || s === 'TRANSFERRED_TO_WARD' || s === 'AVAILABLE') return 'pill green';
  if (s === 'SCHEDULED') return 'pill blue';
  return 'pill';
}

export default function OtDashboardScreen({ onOpenCase, onGoBooking }) {
  const { hasPermission, hasAnyPermission } = useAuth();
  const canFilterSource = hasPermission('REPORT_PATIENT_SOURCE');
  const canChangeRoomStatus = hasAnyPermission('OT_MASTERS', 'OT_INTRAOP_NURSE', 'OT_SCHEDULE');

  const [date, setDate] = useState(getTodayIso());
  const [patientSource, setPatientSource] = useState('ALL');
  const [dashboard, setDashboard] = useState(null);
  const [loading, setLoading] = useState(false);
  const [notice, setNotice] = useState('');
  const [isError, setIsError] = useState(false);

  const loadDashboard = async (d = date, src = patientSource) => {
    setLoading(true);
    setNotice('');
    setIsError(false);
    try {
      const res = await getOtDashboard({
        date: d || undefined,
        patientSource: canFilterSource ? src : 'ALL'
      });
      setDashboard(res.data);
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to load OT live dashboard.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadDashboard();
  }, []);

  const handleRoomStatus = async (roomId, nextStatus) => {
    try {
      await updateOtRoomStatus(roomId, nextStatus);
      await loadDashboard();
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to update OT room status.'));
    }
  };

  return (
    <div className="old-reg-stack">
      <div className="card form-card">
        <div className="section-title" style={{ marginTop: 0 }}>
          <div className="section-icon"><Scissors size={18} /></div>
          <div className="section-heading-row" style={{ flex: 1 }}>
            <div>
              <h2>Operation Theater Live Board &amp; Daily Schedule</h2>
              <p>Real-time OT suite occupancy, pre-op/PACU queue, WHO checklist readiness, and emergency status.</p>
            </div>
            <div style={{ display: 'flex', gap: 8 }}>
              {onGoBooking && (
                <button type="button" className="btn primary btn-sm" onClick={onGoBooking}>
                  + Book Surgery
                </button>
              )}
              <button type="button" className="btn outline btn-sm" onClick={() => loadDashboard()} disabled={loading}>
                <RefreshCw size={14} /> {loading ? 'Refreshing...' : 'Refresh'}
              </button>
            </div>
          </div>
        </div>

        <div className="four-col-grid" style={{ marginBottom: 16 }}>
          <div className="field">
            <label>Schedule Date</label>
            <DateInput value={date} onChange={val => { setDate(val); loadDashboard(val, patientSource); }} />
          </div>
          {canFilterSource && (
            <div className="field">
              <label>Patient Source</label>
              <select
                value={patientSource}
                onChange={e => { setPatientSource(e.target.value); loadDashboard(date, e.target.value); }}
              >
                <option value="ALL">All Patients</option>
                <option value="ACTUAL">Actual Patients</option>
                <option value="SYSTEM">System Generated</option>
              </select>
            </div>
          )}
          <div className="field" style={{ display: 'flex', alignItems: 'flex-end' }}>
            <button type="button" className="btn primary btn-sm" onClick={() => loadDashboard()}>
              Apply Date
            </button>
          </div>
        </div>

        {notice && (
          <div className={`notice ${isError ? 'error' : 'success'}`} style={{ marginBottom: 14 }}>
            <span>{notice}</span>
          </div>
        )}

        {dashboard && (
          <div className="stats" style={{ gridTemplateColumns: 'repeat(4, 1fr)', marginBottom: 0 }}>
            <div className="stat">
              <div className="stat-icon blue"><CalendarClock /></div>
              <div>
                <small>Scheduled Active Cases</small>
                <strong>{dashboard.totalScheduled}</strong>
              </div>
            </div>
            <div className="stat">
              <div className="stat-icon" style={{ background: '#fef3c7', color: '#b45309' }}><Clock /></div>
              <div>
                <small>Requested / Pre-Op Holding</small>
                <strong>{dashboard.requestedPendingSchedule} / {dashboard.inPreOpHolding}</strong>
              </div>
            </div>
            <div className="stat">
              <div className="stat-icon" style={{ background: '#fee2e2', color: '#b91c1c' }}><Activity /></div>
              <div>
                <small>In OT Running / PACU</small>
                <strong>{dashboard.inOtRunning} / {dashboard.inPacuRecovery}</strong>
              </div>
            </div>
            <div className="stat">
              <div className="stat-icon green"><CheckCircle2 /></div>
              <div>
                <small>Completed / Emergency</small>
                <strong>{dashboard.completedToday} / {dashboard.emergencyCases}</strong>
              </div>
            </div>
          </div>
        )}
      </div>

      {dashboard && (
        <div className="card search-card">
          <h2 style={{ marginTop: 0, marginBottom: 12 }}>OT Suites Status Matrix</h2>
          <div className="four-col-grid" style={{ marginBottom: 0 }}>
            {(dashboard.rooms || []).map(rm => (
              <div
                key={rm.id}
                style={{
                  border: '1px solid #cbd5e1',
                  borderRadius: 10,
                  padding: 12,
                  background: rm.status === 'IN_USE' ? '#fef2f2' : rm.status === 'CLEANING' ? '#fffbeb' : '#f8fafc'
                }}
              >
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 6 }}>
                  <strong style={{ fontSize: 13 }}>{rm.roomCode}</strong>
                  <span className={statusPillClass(rm.status)}>{rm.status}</span>
                </div>
                <div style={{ fontSize: 12, fontWeight: 600, color: '#0f172a', marginBottom: 4 }}>{rm.roomName}</div>
                <div style={{ fontSize: 11, color: '#475569', marginBottom: 8 }}>
                  {rm.roomType} · {rm.floor || 'OT Floor'} · {rm.specialty || 'Multi-specialty'}
                </div>
                {canChangeRoomStatus && (
                  <select
                    value={rm.status}
                    onChange={e => handleRoomStatus(rm.id, e.target.value)}
                    style={{ width: '100%', fontSize: 11, padding: '4px 6px', borderRadius: 6, border: '1px solid #cbd5e1' }}
                  >
                    {ROOM_STATUS_OPTIONS.map(st => (
                      <option key={st} value={st}>{st}</option>
                    ))}
                  </select>
                )}
              </div>
            ))}
          </div>
        </div>
      )}

      {dashboard && (
        <div className="card search-card">
          <h2 style={{ marginTop: 0, marginBottom: 12 }}>
            OT Schedule Board ({(dashboard.todayCases || []).length} cases)
          </h2>
          <div className="table-wrap">
            <table className="data-table fit-page-table">
              <thead>
                <tr>
                  <th style={{ width: '12%' }}>Case / Time</th>
                  <th style={{ width: '17%' }}>Patient</th>
                  <th style={{ width: '19%' }}>Procedure &amp; Suite</th>
                  <th style={{ width: '15%' }}>Surgical Team</th>
                  <th style={{ width: '15%' }}>Safety Gates</th>
                  <th style={{ width: '10%' }}>Remarks</th>
                  <th style={{ width: '12%' }}>Status / Action</th>
                </tr>
              </thead>
              <tbody>
                {(dashboard.todayCases || []).length === 0 ? (
                  <tr>
                    <td colSpan={7} className="empty">No surgeries scheduled for {date}.</td>
                  </tr>
                ) : (
                  dashboard.todayCases.map(c => (
                    <tr key={c.id}>
                      <td>
                        <b>{c.otCaseNo}</b>
                        <small>
                          {c.scheduledStart
                            ? String(c.scheduledStart).replace('T', ' ').slice(11, 16)
                            : 'Unscheduled'} ({c.estimatedDurationMinutes}m)
                        </small>
                        {c.priority === 'EMERGENCY' && (
                          <span className="pill red" style={{ marginTop: 3 }}>
                            <Siren size={10} /> EMERGENCY
                          </span>
                        )}
                      </td>
                      <td>
                        <b>{c.patientName}</b>
                        <small>{c.pmrn} {c.ipid ? `· ${c.ipid}` : `· ${c.opid || 'OP'}`}</small>
                        <small>{c.wardName ? `${c.wardName} / ${c.bedNumber || '-'}` : 'OP Day-Care'}</small>
                      </td>
                      <td>
                        <b>{c.procedureName}</b>
                        <small>{c.specialty} · Side: {c.laterality}</small>
                        <small>{c.otRoomCode ? `${c.otRoomCode} — ${c.otRoomName}` : 'Room Pending'}</small>
                      </td>
                      <td>
                        <b>{c.primarySurgeon}</b>
                        <small>Anesth: {c.anesthetist || '-'}</small>
                        <small>Scrub: {c.scrubNurse || '-'}</small>
                      </td>
                      <td>
                        <div style={{ display: 'flex', gap: 4, flexWrap: 'wrap' }}>
                          <span className={`pill ${
                            c.pacFitnessStatus === 'FIT' || c.pacFitnessStatus === 'NORMAL'
                              ? 'green'
                              : c.pacFitnessStatus === 'UNFIT'
                                ? 'red'
                                : 'amber'
                          }`}>
                            PAC: {c.pacFitnessStatus}
                          </span>
                          <span className={`pill ${c.preOpConsentsSigned ? 'green' : 'amber'}`}>
                            {c.preOpConsentsSigned ? 'Consents OK' : 'Consents Pending'}
                          </span>
                          <span className={`pill ${c.whoSignInDone && c.whoTimeOutDone && c.whoSignOutDone ? 'green' : 'blue'}`}>
                            WHO: {c.whoSignInDone ? 'IN' : '-'}/{c.whoTimeOutDone ? 'TO' : '-'}/{c.whoSignOutDone ? 'OUT' : '-'}
                          </span>
                        </div>
                      </td>
                      <td><small>{c.remarks || '-'}</small></td>
                      <td>
                        <span className={statusPillClass(c.status)} style={{ marginBottom: 6, display: 'inline-block' }}>
                          {c.status}
                        </span>
                        {onOpenCase && (
                          <div>
                            <button type="button" className="btn outline btn-sm" onClick={() => onOpenCase(c.id)}>
                              Open Workbench
                            </button>
                          </div>
                        )}
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </div>
  );
}
