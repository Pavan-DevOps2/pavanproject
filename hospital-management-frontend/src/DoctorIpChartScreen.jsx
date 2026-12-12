import React, { useEffect, useState } from 'react';
import {
  Activity,
  ClipboardList,
  Droplets,
  FileHeart,
  PlusCircle,
  RefreshCw,
  Scissors,
  Stethoscope
} from 'lucide-react';
import { useAuth } from './AuthContext';
import {
  createIpSpecialistReferral,
  createOtCase,
  getDoctorIpChart,
  getIpSpecialistReferrals,
  getOpDepartments,
  getOtCasesByIpid,
  getOtProcedures,
  replyIpSpecialistReferral,
  searchIpAdmissions,
  updateDoctorSafetyProfile
} from './api';
import IpDailyRoundsScreen from './IpDailyRoundsScreen';
import IpDietServicesScreen from './IpDietServicesScreen';
import IpPatientPicker from './IpPatientPicker';
import PatientSafetyBanner from './PatientSafetyBanner';
import { extractErrorMessage } from './opUtils';

function unwrapArray(data) {
  if (Array.isArray(data)) return data;
  if (Array.isArray(data?.content)) return data.content;
  if (Array.isArray(data?.items)) return data.items;
  return [];
}

export default function DoctorIpChartScreen({ preselectedIpid = '' }) {
  const { hasAnyPermission } = useAuth();
  const canOrder = hasAnyPermission('DOCTOR_ORDERS', 'DOCTOR_WORKBENCH');

  const [admitted, setAdmitted] = useState([]);
  const [selectedIpid, setSelectedIpid] = useState(preselectedIpid || '');
  const [chart, setChart] = useState(null);
  const [chartTab, setChartTab] = useState('vitals');
  const [loading, setLoading] = useState(false);
  const [notice, setNotice] = useState('');
  const [isError, setIsError] = useState(false);

  const [departments, setDepartments] = useState([]);
  const [referrals, setReferrals] = useState([]);
  const [otCases, setOtCases] = useState([]);
  const [otProcedures, setOtProcedures] = useState([]);
  const [otForm, setOtForm] = useState({
    procedureId: '',
    procedureName: '',
    specialty: '',
    laterality: 'NA',
    lateralityOther: '',
    priority: 'ELECTIVE',
    preOpDiagnosis: '',
    remarks: ''
  });

  const [refForm, setRefForm] = useState({ targetSpecialty: '', targetDoctor: '', urgency: 'ROUTINE', reason: '' });
  const [replyingRef, setReplyingRef] = useState(null);
  const [replyText, setReplyText] = useState('');
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    searchIpAdmissions('', 'ADMITTED')
      .then(res => setAdmitted(unwrapArray(res.data)))
      .catch(() => setAdmitted([]));
    if (canOrder) {
      getOpDepartments(false).then(r => setDepartments(unwrapArray(r.data))).catch(() => {});
      getOtProcedures({ activeOnly: true }).then(r => setOtProcedures(unwrapArray(r.data))).catch(() => {});
    }
  }, [canOrder]);

  useEffect(() => {
    if (preselectedIpid) {
      setSelectedIpid(preselectedIpid);
    }
  }, [preselectedIpid]);

  const loadChart = async (ipid = selectedIpid) => {
    if (!ipid) {
      setChart(null);
      setReferrals([]);
      setOtCases([]);
      return;
    }
    setLoading(true);
    setNotice('');
    setIsError(false);
    try {
      const [chartRes, refRes, otRes] = await Promise.all([
        getDoctorIpChart(ipid),
        getIpSpecialistReferrals(ipid).catch(() => ({ data: [] })),
        getOtCasesByIpid(ipid).catch(() => ({ data: [] }))
      ]);
      setChart(chartRes.data);
      setReferrals(unwrapArray(refRes.data));
      setOtCases(unwrapArray(otRes.data));
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to load IP Patient Chart.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadChart(selectedIpid);
  }, [selectedIpid]);

  const handleSaveSafetyProfile = async payload => {
    try {
      await updateDoctorSafetyProfile(selectedIpid, payload);
      setNotice('Updated clinical safety flags.');
      await loadChart(selectedIpid);
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to update safety flags.'));
    }
  };

  const handleCreateReferral = async e => {
    e.preventDefault();
    if (!selectedIpid) return;
    setBusy(true);
    setNotice('');
    setIsError(false);
    try {
      await createIpSpecialistReferral(selectedIpid, {
        ...refForm,
        requestingDoctor: chart?.admission?.doctor
      });
      setNotice(`Created cross-specialty referral to ${refForm.targetSpecialty}.`);
      setRefForm({ targetSpecialty: '', targetDoctor: '', urgency: 'ROUTINE', reason: '' });
      await loadChart(selectedIpid);
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to create specialist referral.'));
    } finally {
      setBusy(false);
    }
  };

  const handleSubmitReferralReply = async e => {
    e.preventDefault();
    if (!replyingRef) return;
    setBusy(true);
    setNotice('');
    setIsError(false);
    try {
      await replyIpSpecialistReferral(replyingRef.id, { status: 'COMPLETED', consultantReply: replyText });
      setNotice(`Recorded opinion for referral ${replyingRef.referralCode}.`);
      setReplyingRef(null);
      setReplyText('');
      await loadChart(selectedIpid);
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to record referral reply.'));
    } finally {
      setBusy(false);
    }
  };

  const handleRequestOtSurgery = async e => {
    e.preventDefault();
    if (!selectedIpid || !chart?.admission) return;
    const resolvedLaterality =
      otForm.laterality === 'OTHERS' ? String(otForm.lateralityOther || '').trim() : otForm.laterality;
    if (otForm.laterality === 'OTHERS' && !resolvedLaterality) {
      setIsError(true);
      setNotice('Please specify the Laterality / Side.');
      return;
    }
    setBusy(true);
    setNotice('');
    setIsError(false);
    try {
      const admData = chart.admission;
      const { data } = await createOtCase({
        encounterType: 'IP',
        ipid: selectedIpid,
        procedureId: otForm.procedureId ? Number(otForm.procedureId) : null,
        procedureName: otForm.procedureName,
        specialty: otForm.specialty || admData.specialization || 'General Surgery',
        laterality: resolvedLaterality || 'NA',
        priority: otForm.priority,
        primarySurgeon: admData.doctor,
        preOpDiagnosis: otForm.preOpDiagnosis || admData.provisionalDiagnosis || '',
        remarks: otForm.remarks
      });
      setNotice(`OT Surgery Requisition created: ${data?.summary?.otCaseNo}`);
      setOtForm({ procedureId: '', procedureName: '', specialty: '', laterality: 'NA', lateralityOther: '', priority: 'ELECTIVE', preOpDiagnosis: '', remarks: '' });
      await loadChart(selectedIpid);
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to request OT surgery.'));
    } finally {
      setBusy(false);
    }
  };

  const adm = chart?.admission;

  return (
    <div className="old-reg-stack">
      <div className="card form-card" style={{ paddingBottom: 16 }}>
        <div
          style={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            gap: 12,
            flexWrap: 'wrap',
            marginBottom: 12
          }}
        >
          <div className="section-title" style={{ margin: 0 }}>
            <div className="section-icon">
              <FileHeart size={18} />
            </div>
            <div>
              <h2>Unified 360° IP Patient Chart</h2>
              <p>Review vitals &amp; 24h I/O, daily rounds, ward services &amp; procedures, blood bank, and specialist referrals.</p>
            </div>
          </div>

          {selectedIpid && (
            <button
              type="button"
              className="btn outline btn-sm"
              onClick={() => loadChart(selectedIpid)}
              disabled={loading}
            >
              <RefreshCw size={14} /> Refresh Chart
            </button>
          )}
        </div>

        <div className="field">
          <label>Select Admitted Inpatient (Department Filter + Search by Name / IPID / Bed)</label>
          <IpPatientPicker
            patients={admitted}
            selectedIpid={selectedIpid}
            onSelect={p => setSelectedIpid(p ? p.ipid : '')}
          />
        </div>
      </div>

      {notice && (
        <div className={`notice ${isError ? 'error' : 'success'}`}>
          <span>{notice}</span>
          <button type="button" className="notice-close" onClick={() => setNotice('')}>×</button>
        </div>
      )}

      {loading && (
        <div className="card form-card">
          <div className="empty">Loading IP Patient Chart...</div>
        </div>
      )}

      {!loading && adm && (
        <>
          <div className="card" style={{ padding: 14, background: '#f8fafc', borderLeft: '4px solid #0d9488' }}>
            <strong style={{ fontSize: 16 }}>{adm.patientName}</strong>{' '}
            <span className="pill">{adm.ipid}</span>{' '}
            <span className="pill">{adm.pmrn}</span>
            <small style={{ display: 'block', color: '#475569', marginTop: 4 }}>
              {adm.age || '-'}y / {adm.gender || '-'} · {adm.wardName} / <b>{adm.bedNumber}</b> ({adm.bedType}) · Consultant: <b>{adm.doctor}</b> ({adm.specialization})
            </small>
            {adm.provisionalDiagnosis && (
              <small style={{ display: 'block', marginTop: 2 }}>
                <b>Provisional Dx:</b> {adm.provisionalDiagnosis}
              </small>
            )}
          </div>

          <PatientSafetyBanner
            admission={adm}
            activeDiet={chart.activeDiet}
            editable={canOrder}
            onSaveProfile={handleSaveSafetyProfile}
          />

          <div className="tabs">
            <button type="button" className={chartTab === 'vitals' ? 'selected' : ''} onClick={() => setChartTab('vitals')}>
              <Activity size={15} /> Vitals &amp; 24h I/O ({(chart.vitals || []).length})
            </button>
            <button type="button" className={chartTab === 'rounds' ? 'selected' : ''} onClick={() => setChartTab('rounds')}>
              <Stethoscope size={15} /> Daily Rounds ({(chart.rounds || []).length})
            </button>
            <button type="button" className={chartTab === 'services' ? 'selected' : ''} onClick={() => setChartTab('services')}>
              <ClipboardList size={15} /> Ward Services &amp; Procedures ({(chart.serviceOrders || []).length})
            </button>
            <button type="button" className={chartTab === 'blood' ? 'selected' : ''} onClick={() => setChartTab('blood')}>
              <Droplets size={15} /> Blood Bank ({(chart.bloodRequests || []).length})
            </button>
            <button type="button" className={chartTab === 'referrals' ? 'selected' : ''} onClick={() => setChartTab('referrals')}>
              <Stethoscope size={15} /> Specialist Referrals ({referrals.length})
            </button>
            <button type="button" className={chartTab === 'ot' ? 'selected' : ''} onClick={() => setChartTab('ot')}>
              <Scissors size={15} /> OT Surgeries ({otCases.length})
            </button>
          </div>

          {chartTab === 'rounds' && (
            <IpDailyRoundsScreen
              preselectedIpid={selectedIpid}
              chart={chart}
              onRoundSaved={() => loadChart(selectedIpid)}
            />
          )}

          {chartTab === 'vitals' && (
            <div className="card search-card">
              <div style={{ display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: 10, marginBottom: 12 }}>
                <h2 style={{ margin: 0 }}>Vitals &amp; 24-Hour Fluid Balance</h2>
                {chart.fluidBalance24h && (
                  <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                    <span className="pill">24h Intake: <b>{chart.fluidBalance24h.totalIntakeMl} mL</b></span>
                    <span className="pill">24h Output: <b>{chart.fluidBalance24h.totalOutputMl} mL</b></span>
                    <span className={`pill ${chart.fluidBalance24h.netBalanceMl >= 0 ? 'green' : 'amber'}`}>
                      Net Balance: <b>{chart.fluidBalance24h.netBalanceMl >= 0 ? '+' : ''}{chart.fluidBalance24h.netBalanceMl} mL</b>
                    </span>
                  </div>
                )}
              </div>
              <div className="table-wrap">
                <table className="data-table fit-page-table">
                  <thead>
                    <tr>
                      <th style={{ width: '16%' }}>Time / Shift</th>
                      <th style={{ width: '14%' }}>Temp / Pulse</th>
                      <th style={{ width: '21%' }}>BP / RR / SpO2</th>
                      <th style={{ width: '18%' }}>Sugar / Pain / GCS</th>
                      <th style={{ width: '11%' }}>I / O (mL)</th>
                      <th style={{ width: '10%' }}>Alert</th>
                      <th style={{ width: '10%' }}>Nurse</th>
                    </tr>
                  </thead>
                  <tbody>
                    {(chart.vitals || []).length === 0 ? (
                      <tr><td colSpan={7} className="empty">No vitals recorded yet.</td></tr>
                    ) : (
                      chart.vitals.map(v => (
                        <tr key={v.id}>
                          <td><b>{v.recordedAt ? new Date(v.recordedAt).toLocaleString('en-IN') : '-'}</b><small>{v.shift}</small></td>
                          <td>T: {v.tempF ?? '-'}°F · P: {v.pulseBpm ?? '-'}</td>
                          <td>BP: {v.bpSystolic ?? '-'}/{v.bpDiastolic ?? '-'} · RR: {v.respRate ?? '-'} · SpO2: {v.spo2Pct ?? '-'}%</td>
                          <td>GRBS: {v.bloodSugarMgDl ?? '-'} · Pain: {v.painScore ?? '-'} · GCS: {v.gcsScore ?? '-'}</td>
                          <td>In: {v.intakeMl ?? 0} / Out: {v.outputMl ?? 0}</td>
                          <td>
                            <span className={`pill ${v.alertFlag === 'CRITICAL' ? 'red' : v.alertFlag === 'WARNING' ? 'amber' : 'green'}`}>{v.alertFlag}</span>
                            {v.mewsScore != null && <small>MEWS: {v.mewsScore}</small>}
                          </td>
                          <td>{v.recordedByNurse || '-'}</td>
                        </tr>
                      ))
                    )}
                  </tbody>
                </table>
              </div>
            </div>
          )}

          {chartTab === 'services' && (
            <IpDietServicesScreen
              embedded
              servicesOnly
              preselectedIpid={selectedIpid}
            />
          )}

          {chartTab === 'blood' && (
            <div className="card search-card">
              <h2 style={{ marginTop: 0 }}>Blood Bank Requests</h2>
              <div className="table-wrap">
                <table className="data-table fit-page-table">
                  <thead>
                    <tr>
                      <th style={{ width: '20%' }}>Code</th>
                      <th style={{ width: '32%' }}>Component &amp; Group</th>
                      <th style={{ width: '18%' }}>Units Req / Issued</th>
                      <th style={{ width: '15%' }}>Priority</th>
                      <th style={{ width: '15%' }}>Status</th>
                    </tr>
                  </thead>
                  <tbody>
                    {(chart.bloodRequests || []).length === 0 ? (
                      <tr><td colSpan={5} className="empty">No blood requests for this admission.</td></tr>
                    ) : (
                      chart.bloodRequests.map(b => (
                        <tr key={b.id}>
                          <td><b>{b.requestCode}</b></td>
                          <td>{b.componentRequired} ({b.patientBloodGroup})</td>
                          <td>{b.unitsRequested} / {b.unitsIssued || 0}</td>
                          <td>{b.priority}</td>
                          <td><span className="pill">{b.status}</span></td>
                        </tr>
                      ))
                    )}
                  </tbody>
                </table>
              </div>
            </div>
          )}

          {chartTab === 'referrals' && (
            <div className="old-reg-stack">
              {canOrder && (
                <form className="card form-card" onSubmit={handleCreateReferral}>
                  <h2 style={{ marginTop: 0, marginBottom: 12 }}>Request Cross-Specialty Consultation</h2>
                  <div className="four-col-grid" style={{ marginBottom: 12 }}>
                    <div className="field">
                      <label>Target Specialty *</label>
                      <input
                        list="ref-spec-list"
                        required
                        value={refForm.targetSpecialty}
                        onChange={e => setRefForm(f => ({ ...f, targetSpecialty: e.target.value }))}
                        placeholder="Cardiology, Nephrology..."
                      />
                      <datalist id="ref-spec-list">
                        {departments.map(d => <option key={d.id || d.name} value={d.name} />)}
                      </datalist>
                    </div>
                    <div className="field">
                      <label>Consultant Doctor (optional)</label>
                      <input
                        value={refForm.targetDoctor}
                        onChange={e => setRefForm(f => ({ ...f, targetDoctor: e.target.value }))}
                        placeholder="Dr. ..."
                      />
                    </div>
                    <div className="field">
                      <label>Urgency</label>
                      <select value={refForm.urgency} onChange={e => setRefForm(f => ({ ...f, urgency: e.target.value }))}>
                        <option value="ROUTINE">ROUTINE</option>
                        <option value="URGENT">URGENT</option>
                        <option value="STAT">STAT</option>
                      </select>
                    </div>
                    <div className="field">
                      <label>Reason / Clinical Question *</label>
                      <input
                        required
                        value={refForm.reason}
                        onChange={e => setRefForm(f => ({ ...f, reason: e.target.value }))}
                        placeholder="Evaluate ECG changes / AKI..."
                      />
                    </div>
                  </div>
                  <button type="submit" className="btn primary btn-sm" disabled={busy}>
                    <PlusCircle size={14} /> Send Referral Request
                  </button>
                </form>
              )}

              {replyingRef && (
                <form className="card form-card" onSubmit={handleSubmitReferralReply} style={{ border: '2px solid #0d9488' }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
                    <h3 style={{ margin: 0 }}>Record Consultant Opinion — {replyingRef.referralCode} ({replyingRef.targetSpecialty})</h3>
                    <button type="button" className="btn light btn-sm" onClick={() => setReplyingRef(null)}>Cancel</button>
                  </div>
                  <div className="field" style={{ marginBottom: 12 }}>
                    <label>Consultant Reply / Opinion *</label>
                    <textarea
                      rows={3}
                      required
                      value={replyText}
                      onChange={e => setReplyText(e.target.value)}
                      placeholder="Enter specialist assessment and recommendations..."
                    />
                  </div>
                  <button type="submit" className="btn primary btn-sm" disabled={busy}>
                    Save Consultant Reply
                  </button>
                </form>
              )}

              <div className="card search-card">
                <h2 style={{ marginTop: 0 }}>Specialist Referrals ({referrals.length})</h2>
                <div className="table-wrap">
                  <table className="data-table fit-page-table">
                    <thead>
                      <tr>
                        <th style={{ width: '16%' }}>Code / Urgency</th>
                        <th style={{ width: '21%' }}>Target Specialty &amp; Doctor</th>
                        <th style={{ width: '23%' }}>Reason</th>
                        <th style={{ width: '24%' }}>Consultant Opinion</th>
                        <th style={{ width: '16%' }}>Status / Action</th>
                      </tr>
                    </thead>
                    <tbody>
                      {referrals.length === 0 ? (
                        <tr><td colSpan={5} className="empty">No specialist referrals for this admission.</td></tr>
                      ) : (
                        referrals.map(r => (
                          <tr key={r.id}>
                            <td><b>{r.referralCode}</b><small>{r.urgency}</small></td>
                            <td><b>{r.targetSpecialty}</b><small>{r.targetDoctor || 'Any on-call'} · From: {r.requestingDoctor}</small></td>
                            <td>{r.reason}</td>
                            <td>{r.consultantReply || <span className="muted">Awaiting opinion</span>}</td>
                            <td>
                              <span className={`pill ${r.status === 'COMPLETED' ? 'green' : 'amber'}`}>{r.status}</span>
                              {canOrder && r.status !== 'COMPLETED' && (
                                <button
                                  type="button"
                                  className="btn outline btn-sm"
                                  style={{ marginLeft: 6 }}
                                  onClick={() => {
                                    setReplyingRef(r);
                                    setReplyText(r.consultantReply || '');
                                  }}
                                >
                                  Reply
                                </button>
                              )}
                            </td>
                          </tr>
                        ))
                      )}
                    </tbody>
                  </table>
                </div>
              </div>
            </div>
          )}

          {chartTab === 'ot' && (
            <div className="old-reg-stack">
              {canOrder && (
                <form className="card form-card" onSubmit={handleRequestOtSurgery}>
                  <h2 style={{ marginTop: 0, marginBottom: 12 }}>Request Operation Theater (OT) Surgery</h2>
                  <div className="four-col-grid" style={{ marginBottom: 12 }}>
                    <div className="field">
                      <label>Catalog Procedure</label>
                      <select
                        value={otForm.procedureId}
                        onChange={e => {
                          const p = otProcedures.find(x => String(x.id) === String(e.target.value));
                          setOtForm(f => ({
                            ...f,
                            procedureId: e.target.value,
                            procedureName: p ? p.name : f.procedureName,
                            specialty: p ? p.specialty : f.specialty
                          }));
                        }}
                      >
                        <option value="">-- Select or enter custom --</option>
                        {otProcedures.map(p => (
                          <option key={p.id} value={p.id}>{p.procedureCode} — {p.name}</option>
                        ))}
                      </select>
                    </div>
                    <div className="field">
                      <label>Procedure Name *</label>
                      <input required value={otForm.procedureName} onChange={e => setOtForm(f => ({ ...f, procedureName: e.target.value }))} placeholder="Surgery name" />
                    </div>
                    <div className="field">
                      <label>Laterality / Priority</label>
                      <div style={{ display: 'flex', gap: 6 }}>
                        <select
                          value={otForm.laterality}
                          onChange={e =>
                            setOtForm(f => ({
                              ...f,
                              laterality: e.target.value,
                              lateralityOther: e.target.value === 'OTHERS' ? f.lateralityOther : ''
                            }))
                          }
                        >
                          <option value="NA">Not Applicable</option>
                          <option value="LEFT">Left</option>
                          <option value="RIGHT">Right</option>
                          <option value="BILATERAL">Bilateral</option>
                          <option value="OTHERS">Others (Specify)</option>
                        </select>
                        <select value={otForm.priority} onChange={e => setOtForm(f => ({ ...f, priority: e.target.value }))}>
                          <option value="ELECTIVE">ELECTIVE</option>
                          <option value="URGENT">URGENT</option>
                          <option value="EMERGENCY">EMERGENCY</option>
                        </select>
                      </div>
                      {otForm.laterality === 'OTHERS' && (
                        <input
                          style={{ marginTop: 6 }}
                          required
                          value={otForm.lateralityOther}
                          onChange={e => setOtForm(f => ({ ...f, lateralityOther: e.target.value }))}
                          placeholder="Specify side / anatomical site..."
                        />
                      )}
                    </div>
                    <div className="field">
                      <label>Pre-Op Diagnosis</label>
                      <input value={otForm.preOpDiagnosis} onChange={e => setOtForm(f => ({ ...f, preOpDiagnosis: e.target.value }))} placeholder={adm?.provisionalDiagnosis || 'Diagnosis'} />
                    </div>
                  </div>
                  <button type="submit" className="btn primary btn-sm" disabled={busy}>
                    <Scissors size={14} /> Send OT Surgery Requisition
                  </button>
                </form>
              )}

              <div className="card search-card">
                <h2 style={{ marginTop: 0 }}>IP OT Surgery History ({otCases.length})</h2>
                <div className="table-wrap">
                  <table className="data-table fit-page-table">
                    <thead>
                      <tr>
                        <th>OT Case #</th>
                        <th>Procedure &amp; Suite</th>
                        <th>Scheduled</th>
                        <th>Surgeon / PAC</th>
                        <th>WHO / Note</th>
                        <th>Status</th>
                      </tr>
                    </thead>
                    <tbody>
                      {otCases.length === 0 ? (
                        <tr><td colSpan={6} className="empty">No OT surgeries requested for this admission.</td></tr>
                      ) : (
                        otCases.map(c => (
                          <tr key={c.id}>
                            <td><b>{c.otCaseNo}</b><small>{c.priority}</small></td>
                            <td><b>{c.procedureName}</b><small>{c.otRoomCode || 'Slot Pending'} · Side: {c.laterality}</small></td>
                            <td>{c.scheduledStart ? String(c.scheduledStart).replace('T', ' ').slice(0, 16) : (c.scheduledDate || '-')}</td>
                            <td><b>{c.primarySurgeon}</b><small>PAC: {c.pacFitnessStatus}</small></td>
                            <td><small>WHO: {c.whoSignInDone ? 'Y' : 'N'}/{c.whoTimeOutDone ? 'Y' : 'N'}/{c.whoSignOutDone ? 'Y' : 'N'} · Note: {c.operativeNoteSigned ? 'Signed' : 'Pending'}</small></td>
                            <td><span className="pill">{c.status}</span></td>
                          </tr>
                        ))
                      )}
                    </tbody>
                  </table>
                </div>
              </div>
            </div>
          )}
        </>
      )}
    </div>
  );
}
