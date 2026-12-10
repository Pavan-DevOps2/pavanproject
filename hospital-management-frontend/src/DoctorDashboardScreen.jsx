import React, { useEffect, useMemo, useState } from 'react';
import {
  AlertTriangle,
  BedDouble,
  ClipboardCheck,
  FileHeart,
  RefreshCw,
  Stethoscope,
  Users
} from 'lucide-react';
import { useAuth } from './AuthContext';
import { getDoctorDashboard, getOpDepartments } from './api';
import PaginationBar, { usePagination } from './PaginationBar';
import { extractErrorMessage, getTodayIso } from './opUtils';

export default function DoctorDashboardScreen({
  onOpenIpChart,
  onOpenOpConsult,
  onOpenDischarge
}) {
  const { user } = useAuth();
  const [data, setData] = useState({
    todayOpCount: 0,
    admittedCount: 0,
    criticalAlertsCount: 0,
    pendingDischargesCount: 0,
    todayOpQueue: [],
    admittedPatients: [],
    criticalAlerts: [],
    pendingDischarges: []
  });
  const [departments, setDepartments] = useState([]);
  const [doctorFilter, setDoctorFilter] = useState('');
  const [specFilter, setSpecFilter] = useState('');
  const [opDate, setOpDate] = useState(getTodayIso());
  const [searchQuery, setSearchQuery] = useState('');
  const [activeSection, setActiveSection] = useState('ip');
  const [loading, setLoading] = useState(false);
  const [notice, setNotice] = useState('');

  const loadDashboard = async () => {
    setLoading(true);
    setNotice('');
    try {
      const [dashRes, deptRes] = await Promise.all([
        getDoctorDashboard({
          specialization: specFilter || undefined,
          opDate: opDate || undefined
        }),
        getOpDepartments(false).catch(() => ({ data: [] }))
      ]);
      setData(dashRes.data || {});
      setDepartments(Array.isArray(deptRes.data) ? deptRes.data : []);
    } catch (err) {
      setNotice(extractErrorMessage(err, 'Failed to load Doctor Dashboard.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadDashboard();
  }, [opDate, specFilter]);

  const docQuery = doctorFilter.trim().toLowerCase();
  const q = searchQuery.trim().toLowerCase();

  const filteredOpQueue = useMemo(() => {
    return (data.todayOpQueue || []).filter(item => {
      if (docQuery && !(item.doctor || '').toLowerCase().includes(docQuery)) return false;
      if (!q) return true;
      return `${item.patientName || ''} ${item.opid || ''} ${item.pmrn || ''} ${item.doctor || ''} ${item.specialization || ''}`
        .toLowerCase()
        .includes(q);
    });
  }, [data.todayOpQueue, docQuery, q]);

  const filteredIpPatients = useMemo(() => {
    return (data.admittedPatients || []).filter(p => {
      if (docQuery && !(p.doctor || '').toLowerCase().includes(docQuery)) return false;
      if (!q) return true;
      return `${p.patientName || ''} ${p.ipid || ''} ${p.pmrn || ''} ${p.bedNumber || ''} ${p.wardName || ''} ${p.doctor || ''}`
        .toLowerCase()
        .includes(q);
    });
  }, [data.admittedPatients, docQuery, q]);

  const filteredAlerts = useMemo(() => {
    return (data.criticalAlerts || []).filter(a => {
      if (!q) return true;
      return `${a.patientName || ''} ${a.ipid || ''} ${a.bedNumber || ''} ${a.summary || ''}`
        .toLowerCase()
        .includes(q);
    });
  }, [data.criticalAlerts, q]);

  const filteredDischarges = useMemo(() => {
    return (data.pendingDischarges || []).filter(d => {
      if (docQuery && !(d.doctor || '').toLowerCase().includes(docQuery)) return false;
      if (!q) return true;
      return `${d.patientName || ''} ${d.ipid || ''} ${d.bedNumber || ''} ${d.doctor || ''}`
        .toLowerCase()
        .includes(q);
    });
  }, [data.pendingDischarges, docQuery, q]);

  const opPag = usePagination(filteredOpQueue, 10);
  const ipPag = usePagination(filteredIpPatients, 10);
  const alertsPag = usePagination(filteredAlerts, 10);
  const dischargePag = usePagination(filteredDischarges, 10);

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
            marginBottom: 14
          }}
        >
          <div className="section-title" style={{ margin: 0 }}>
            <div className="section-icon">
              <Stethoscope size={18} />
            </div>
            <div>
              <h2>Doctor Clinical Dashboard</h2>
              <p>
                Signed in as <b>{user?.fullName || user?.username}</b> — monitor OP queue, admitted
                IP census, critical alerts, and discharge readiness.
              </p>
            </div>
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

        <div className="four-col-grid" style={{ marginBottom: 14 }}>
          <div className="field">
            <label>OP Queue Date</label>
            <input type="date" value={opDate} onChange={e => setOpDate(e.target.value)} />
          </div>
          <div className="field">
            <label>Department</label>
            <select value={specFilter} onChange={e => setSpecFilter(e.target.value)}>
              <option value="">All Departments</option>
              {departments.map(d => (
                <option key={d.id || d.name} value={d.name}>
                  {d.name}
                </option>
              ))}
            </select>
          </div>
          <div className="field">
            <label>Filter by Doctor</label>
            <input
              value={doctorFilter}
              onChange={e => setDoctorFilter(e.target.value)}
              placeholder="Doctor name..."
            />
          </div>
          <div className="field">
            <label>Quick Search</label>
            <input
              value={searchQuery}
              onChange={e => setSearchQuery(e.target.value)}
              placeholder="Patient, IPID, OPID, Bed..."
            />
          </div>
        </div>

        <div className="four-col-grid" style={{ marginBottom: 0 }}>
          <button
            type="button"
            className={`stat stat-clickable ${activeSection === 'op' ? 'active' : ''}`}
            onClick={() => setActiveSection('op')}
          >
            <div className="stat-icon blue"><Users /></div>
            <div>
              <small>OP Consultation Queue</small>
              <strong>{filteredOpQueue.length}</strong>
            </div>
          </button>

          <button
            type="button"
            className={`stat stat-clickable ${activeSection === 'ip' ? 'active' : ''}`}
            onClick={() => setActiveSection('ip')}
          >
            <div className="stat-icon" style={{ background: '#e6f6f3', color: '#0f766e' }}><BedDouble /></div>
            <div>
              <small>Admitted IP Patients</small>
              <strong>{filteredIpPatients.length}</strong>
            </div>
          </button>

          <button
            type="button"
            className={`stat stat-clickable ${activeSection === 'alerts' ? 'active' : ''}`}
            onClick={() => setActiveSection('alerts')}
          >
            <div className="stat-icon" style={{ background: '#fee2e2', color: '#b91c1c' }}><AlertTriangle /></div>
            <div>
              <small>Critical Vitals &amp; Rounds</small>
              <strong>{filteredAlerts.length}</strong>
            </div>
          </button>

          <button
            type="button"
            className={`stat stat-clickable ${activeSection === 'discharge' ? 'active' : ''}`}
            onClick={() => setActiveSection('discharge')}
          >
            <div className="stat-icon purple"><ClipboardCheck /></div>
            <div>
              <small>Pending Discharges</small>
              <strong>{filteredDischarges.length}</strong>
            </div>
          </button>
        </div>
      </div>

      {notice && <div className="notice error">{notice}</div>}

      {activeSection === 'ip' && (
        <div className="card search-card">
          <h2 style={{ marginTop: 0 }}>Active Inpatient Census ({filteredIpPatients.length})</h2>
          <div className="table-wrap">
            <table className="data-table fit-page-table">
              <thead>
                <tr>
                  <th style={{ width: '13%' }}>Ward / Bed</th>
                  <th style={{ width: '19%' }}>Patient / IPID</th>
                  <th style={{ width: '18%' }}>Consultant &amp; Diagnosis</th>
                  <th style={{ width: '23%' }}>Diet / Latest Vitals</th>
                  <th style={{ width: '14%' }}>Latest Round</th>
                  <th style={{ width: '13%' }}>Action</th>
                </tr>
              </thead>
              <tbody>
                {filteredIpPatients.length === 0 ? (
                  <tr>
                    <td colSpan={6} className="empty">No active admitted patients match the filter.</td>
                  </tr>
                ) : (
                  ipPag.pagedItems.map(p => (
                    <tr key={p.admissionId}>
                      <td>
                        <b>{p.bedNumber}</b>
                        <small>{p.wardName} · {p.bedType}</small>
                      </td>
                      <td>
                        <b>{p.patientName}</b>
                        <small>{p.ipid} · {p.age || '-'}y / {p.gender || '-'}</small>
                        {p.drugAllergies && <span className="pill red" style={{ marginTop: 3 }}>Allergy: {p.drugAllergies}</span>}
                      </td>
                      <td>
                        <div>{p.doctor}</div>
                        <small>{p.specialization}</small>
                        {p.provisionalDiagnosis && <small>Dx: {p.provisionalDiagnosis}</small>}
                      </td>
                      <td>
                        <div style={{ display: 'flex', gap: 4, flexWrap: 'wrap' }}>
                          {p.npo ? <span className="pill red">NPO</span> : <span className="pill">{p.activeDietType || 'No Diet'}</span>}
                          {p.latestAlertFlag === 'CRITICAL' && <span className="pill red">CRITICAL</span>}
                        </div>
                        <small>{p.latestVitalsSummary}</small>
                      </td>
                      <td>
                        {p.latestRoundCode ? (
                          <div>
                            <b>{p.latestRoundCode}</b>
                            <div style={{ marginTop: 3 }}>
                              <span className={`pill ${p.latestRoundAck ? 'green' : 'amber'}`}>
                                {p.latestRoundAck ? 'Nurse Ack' : 'Pending Ack'}
                              </span>
                            </div>
                          </div>
                        ) : (
                          <span className="muted">No rounds yet</span>
                        )}
                      </td>
                      <td>
                        <button
                          type="button"
                          className="btn primary btn-sm"
                          onClick={() => onOpenIpChart && onOpenIpChart(p.ipid)}
                        >
                          <FileHeart size={13} /> Open Chart
                        </button>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
          <PaginationBar {...ipPag.paginationProps} />
        </div>
      )}

      {activeSection === 'op' && (
        <div className="card search-card">
          <h2 style={{ marginTop: 0 }}>OP Consultation Queue ({filteredOpQueue.length})</h2>
          <div className="table-wrap">
            <table className="data-table fit-page-table">
              <thead>
                <tr>
                  <th style={{ width: '16%' }}>OPID / Time</th>
                  <th style={{ width: '24%' }}>Patient / UHID</th>
                  <th style={{ width: '12%' }}>Age / Gender</th>
                  <th style={{ width: '22%' }}>Doctor &amp; Dept</th>
                  <th style={{ width: '14%' }}>Status</th>
                  <th style={{ width: '12%' }}>Action</th>
                </tr>
              </thead>
              <tbody>
                {filteredOpQueue.length === 0 ? (
                  <tr>
                    <td colSpan={6} className="empty">No OP visits registered for {opDate}.</td>
                  </tr>
                ) : (
                  opPag.pagedItems.map(c => (
                    <tr key={c.consultationId}>
                      <td>
                        <b>{c.opid}</b>
                        <small>
                          {c.createdAt ? new Date(c.createdAt).toLocaleTimeString('en-IN', { hour: '2-digit', minute: '2-digit' }) : ''}
                        </small>
                      </td>
                      <td>
                        <b>{c.patientName}</b>
                        <small>{c.pmrn} · {c.mobileNumber || '-'}</small>
                      </td>
                      <td>{c.age || '-'}{c.ageUnit || 'Y'} / {c.gender || '-'}</td>
                      <td>
                        <div>{c.doctor}</div>
                        <small>{c.specialization}</small>
                      </td>
                      <td>
                        <span className={`pill ${c.consultationStatus === 'COMPLETED' ? 'green' : c.consultationStatus === 'IN_CONSULT' ? 'amber' : ''}`}>
                          {c.consultationStatus || 'WAITING'}
                        </span>
                        {c.admissionAdvised && (
                          <div><span className="pill red" style={{ marginTop: 3 }}>IP Advised</span></div>
                        )}
                      </td>
                      <td>
                        {onOpenOpConsult && (
                          <button
                            type="button"
                            className="btn primary btn-sm"
                            onClick={() => onOpenOpConsult(c.opid)}
                          >
                            <Stethoscope size={13} /> Consult
                          </button>
                        )}
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
          <PaginationBar {...opPag.paginationProps} />
        </div>
      )}

      {activeSection === 'alerts' && (
        <div className="card search-card">
          <h2 style={{ marginTop: 0 }}>Critical Clinical Alerts ({filteredAlerts.length})</h2>
          <div className="table-wrap">
            <table className="data-table fit-page-table">
              <thead>
                <tr>
                  <th style={{ width: '12%' }}>Source</th>
                  <th style={{ width: '15%' }}>Ward / Bed</th>
                  <th style={{ width: '20%' }}>Patient / IPID</th>
                  <th style={{ width: '39%' }}>Summary</th>
                  <th style={{ width: '14%' }}>Action</th>
                </tr>
              </thead>
              <tbody>
                {filteredAlerts.length === 0 ? (
                  <tr>
                    <td colSpan={5} className="empty">No critical vitals or round alerts right now.</td>
                  </tr>
                ) : (
                  alertsPag.pagedItems.map((a, idx) => (
                    <tr key={`${a.ipid}-${idx}`}>
                      <td><span className="pill red">{a.alertType}</span></td>
                      <td><b>{a.bedNumber}</b><small>{a.wardName}</small></td>
                      <td><b>{a.patientName}</b><small>{a.ipid}</small></td>
                      <td>{a.summary}</td>
                      <td>
                        <button
                          type="button"
                          className="btn primary btn-sm"
                          onClick={() => onOpenIpChart && onOpenIpChart(a.ipid)}
                        >
                          Open Chart
                        </button>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
          <PaginationBar {...alertsPag.paginationProps} />
        </div>
      )}

      {activeSection === 'discharge' && (
        <div className="card search-card">
          <h2 style={{ marginTop: 0 }}>Pending Discharge Summaries ({filteredDischarges.length})</h2>
          <div className="table-wrap">
            <table className="data-table fit-page-table">
              <thead>
                <tr>
                  <th style={{ width: '14%' }}>Ward / Bed</th>
                  <th style={{ width: '20%' }}>Patient / IPID</th>
                  <th style={{ width: '16%' }}>Doctor</th>
                  <th style={{ width: '15%' }}>Summary Status</th>
                  <th style={{ width: '17%' }}>Clearances</th>
                  <th style={{ width: '18%' }}>Action</th>
                </tr>
              </thead>
              <tbody>
                {filteredDischarges.length === 0 ? (
                  <tr>
                    <td colSpan={6} className="empty">All active inpatients have finalized discharge summaries.</td>
                  </tr>
                ) : (
                  dischargePag.pagedItems.map(d => (
                    <tr key={d.ipid}>
                      <td><b>{d.bedNumber}</b><small>{d.wardName}</small></td>
                      <td><b>{d.patientName}</b><small>{d.ipid}</small></td>
                      <td>{d.doctor}</td>
                      <td><span className="pill amber">{d.summaryStatus}</span></td>
                      <td>
                        <small>
                          N: {d.nursingCleared ? '✓' : '—'} · B: {d.billingCleared ? '✓' : '—'} · P: {d.pharmacyCleared ? '✓' : '—'}
                        </small>
                      </td>
                      <td>
                        <div className="row-actions" style={{ gap: 6 }}>
                          {onOpenDischarge && (
                            <button
                              type="button"
                              className="btn primary btn-sm"
                              onClick={() => onOpenDischarge(d.ipid)}
                            >
                              Summary
                            </button>
                          )}
                          <button
                            type="button"
                            className="btn outline btn-sm"
                            onClick={() => onOpenIpChart && onOpenIpChart(d.ipid)}
                          >
                            Chart
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
          <PaginationBar {...dischargePag.paginationProps} />
        </div>
      )}
    </div>
  );
}
