import React, { useEffect, useState } from 'react';
import { Activity, AlertTriangle, ClipboardList, Pill, RefreshCw, Users } from 'lucide-react';
import { getNursingDashboard } from './api';
import { extractErrorMessage } from './opUtils';

export default function NurseDashboardScreen({
  wardName,
  wards = [],
  onWardChange,
  onJumpToPatientTab
}) {
  const [data, setData] = useState({
    admittedCount: 0,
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

  const loadDashboard = async () => {
    setLoading(true);
    setNotice('');
    try {
      const res = await getNursingDashboard(wardName);
      setData(res.data || {});
    } catch (err) {
      setNotice(extractErrorMessage(err, 'Failed to load Nurse Dashboard.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadDashboard();
  }, [wardName]);

  const allPatients = data.patients || [];
  const departments = [...new Set(allPatients.map(p => p.specialization).filter(Boolean))].sort();
  const filteredPatients = allPatients.filter(p => {
    if (deptFilter && p.specialization !== deptFilter) return false;
    const q = patientQuery.trim().toLowerCase();
    if (!q) return true;
    return `${p.patientName || ''} ${p.ipid || ''} ${p.pmrn || ''} ${p.bedNumber || ''} ${p.doctor || ''} ${p.specialization || ''}`
      .toLowerCase()
      .includes(q);
  });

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
          <div className="stat">
            <div className="stat-icon blue">
              <Users />
            </div>
            <div>
              <small>ADMITTED CENSUS</small>
              <strong>{data.admittedCount || 0}</strong>
            </div>
          </div>

          <div className="stat">
            <div className="stat-icon purple">
              <Pill />
            </div>
            <div>
              <small>DUE MEDS TODAY</small>
              <strong>{data.dueMedsCount || 0}</strong>
            </div>
          </div>

          <div className="stat">
            <div className="stat-icon green">
              <ClipboardList />
            </div>
            <div>
              <small>OPEN / OVERDUE TASKS</small>
              <strong>
                {data.pendingTasksCount || 0}
                {(data.overdueTasksCount || 0) > 0 && (
                  <span style={{ color: '#dc2626', fontSize: 12, marginLeft: 6 }}>
                    ({data.overdueTasksCount} overdue)
                  </span>
                )}
              </strong>
            </div>
          </div>

          <div className="stat">
            <div className="stat-icon" style={{ background: '#fee2e2', color: '#b91c1c' }}>
              <AlertTriangle />
            </div>
            <div>
              <small>CRITICAL VITALS / NPO</small>
              <strong>
                {data.criticalVitalsCount || 0} Alerts · {data.activeNpoCount || 0} NPO
              </strong>
            </div>
          </div>
        </div>
      </div>

      {notice && <div className="notice error">{notice}</div>}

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
          <table className="data-table">
            <thead>
              <tr>
                <th>Ward / Bed</th>
                <th>Patient / IPID</th>
                <th>Consultant</th>
                <th>Diet / NPO</th>
                <th>Latest Vitals</th>
                <th>Tasks / Meds</th>
                <th>Quick Actions</th>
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
                filteredPatients.map(p => (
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
                    <td style={{ maxWidth: 230 }}>
                      <div style={{ display: 'flex', alignItems: 'center', gap: 6, flexWrap: 'wrap' }}>
                        {p.latestAlertFlag === 'CRITICAL' && (
                          <span className="pill red">CRITICAL</span>
                        )}
                        {p.latestAlertFlag === 'WARNING' && (
                          <span className="pill amber">WARNING</span>
                        )}
                        <small>{p.latestVitalsSummary}</small>
                      </div>
                    </td>
                    <td>
                      <span>
                        <b>{p.openTasksCount}</b> tasks · <b>{p.dueMedsTodayCount}</b> meds
                      </span>
                    </td>
                    <td>
                      <div className="row-actions" style={{ flexWrap: 'wrap', gap: 5 }}>
                        <button
                          type="button"
                          className="btn outline btn-sm"
                          onClick={() => onJumpToPatientTab('vitals', p.ipid)}
                        >
                          <Activity size={13} /> Vitals
                        </button>
                        <button
                          type="button"
                          className="btn outline btn-sm"
                          onClick={() => onJumpToPatientTab('mar', p.ipid)}
                        >
                          <Pill size={13} /> MAR
                        </button>
                        <button
                          type="button"
                          className="btn outline btn-sm"
                          onClick={() => onJumpToPatientTab('tasks', p.ipid)}
                        >
                          <ClipboardList size={13} /> Care
                        </button>
                      </div>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
