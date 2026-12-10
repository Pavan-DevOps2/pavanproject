import React, { useEffect, useState } from 'react';
import { Activity, PlusCircle } from 'lucide-react';
import { useAuth } from './AuthContext';
import { getNursingFluidBalance24h, getNursingVitals, recordNursingVitals, searchIpAdmissions } from './api';
import IpPatientPicker from './IpPatientPicker';
import PaginationBar, { usePagination } from './PaginationBar';
import PatientSafetyBanner from './PatientSafetyBanner';
import { extractErrorMessage } from './opUtils';

const SHIFTS = ['MORNING', 'EVENING', 'NIGHT'];

export default function NursingVitalsScreen({ wardName, preselectedIpid = '', embedded = false }) {
  const { hasPermission } = useAuth();
  const canCare = hasPermission('NURSING_CARE');

  const [admitted, setAdmitted] = useState([]);
  const [filterIpid, setFilterIpid] = useState(preselectedIpid || '');
  const [alertFilter, setAlertFilter] = useState('ALL');
  const [vitals, setVitals] = useState([]);
  const [fluid24h, setFluid24h] = useState(null);
  const vitalsPag = usePagination(vitals, 10);
  const [notice, setNotice] = useState('');
  const [isError, setIsError] = useState(false);
  const [busy, setBusy] = useState(false);

  const [form, setForm] = useState({
    ipid: preselectedIpid || '',
    shift: 'MORNING',
    tempF: '',
    pulseBpm: '',
    bpSystolic: '',
    bpDiastolic: '',
    respRate: '',
    spo2Pct: '',
    bloodSugarMgDl: '',
    painScore: '',
    gcsScore: '',
    intakeMl: '',
    outputMl: '',
    notes: ''
  });

  useEffect(() => {
    if (preselectedIpid) {
      setFilterIpid(preselectedIpid);
      setForm(f => ({ ...f, ipid: preselectedIpid }));
    }
  }, [preselectedIpid]);

  const loadData = async () => {
    try {
      const [admRes, vitRes] = await Promise.all([
        searchIpAdmissions('', 'ADMITTED'),
        getNursingVitals({
          ipid: filterIpid || undefined,
          wardName: wardName || undefined,
          alertFlag: alertFilter
        })
      ]);
      const admList = (admRes.data || []).filter(a => !wardName || a.wardName === wardName);
      setAdmitted(admList);
      setVitals(vitRes.data || []);
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to load Nursing Vitals.'));
    }
  };

  useEffect(() => {
    loadData();
  }, [wardName, filterIpid, alertFilter]);

  const activeIpidForBanner = form.ipid || filterIpid;
  const activeAdmission = admitted.find(a => a.ipid === activeIpidForBanner) || null;

  useEffect(() => {
    if (!activeIpidForBanner) {
      setFluid24h(null);
      return;
    }
    getNursingFluidBalance24h(activeIpidForBanner)
      .then(res => setFluid24h(res.data || null))
      .catch(() => setFluid24h(null));
  }, [activeIpidForBanner, vitals.length]);

  const handleSubmit = async e => {
    e.preventDefault();
    setBusy(true);
    setNotice('');
    setIsError(false);
    try {
      const intOrNull = v => (v === '' || v === null ? null : Number(v));
      const { data } = await recordNursingVitals({
        ipid: form.ipid,
        shift: form.shift,
        tempF: form.tempF !== '' ? Number(form.tempF) : null,
        pulseBpm: intOrNull(form.pulseBpm),
        bpSystolic: intOrNull(form.bpSystolic),
        bpDiastolic: intOrNull(form.bpDiastolic),
        respRate: intOrNull(form.respRate),
        spo2Pct: intOrNull(form.spo2Pct),
        bloodSugarMgDl: intOrNull(form.bloodSugarMgDl),
        painScore: intOrNull(form.painScore),
        gcsScore: intOrNull(form.gcsScore),
        intakeMl: intOrNull(form.intakeMl),
        outputMl: intOrNull(form.outputMl),
        notes: form.notes
      });
      setNotice(`Recorded vitals for ${data.ipid} (Alert Flag: ${data.alertFlag}).`);
      setForm(f => ({
        ...f,
        tempF: '',
        pulseBpm: '',
        bpSystolic: '',
        bpDiastolic: '',
        respRate: '',
        spo2Pct: '',
        bloodSugarMgDl: '',
        painScore: '',
        gcsScore: '',
        intakeMl: '',
        outputMl: '',
        notes: ''
      }));
      loadData();
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to record vitals.'));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="old-reg-stack">
      {notice && <div className={`notice ${isError ? 'error' : 'success'}`}>{notice}</div>}
      {!embedded && activeAdmission && <PatientSafetyBanner admission={activeAdmission} />}
      {fluid24h && (
        <div className="card" style={{ padding: '10px 14px', display: 'flex', gap: 10, flexWrap: 'wrap', alignItems: 'center' }}>
          <strong style={{ fontSize: 13 }}>24-Hour Cumulative Fluid Balance ({activeIpidForBanner}):</strong>
          <span className="pill">Intake: <b>{fluid24h.totalIntakeMl} mL</b></span>
          <span className="pill">Output: <b>{fluid24h.totalOutputMl} mL</b></span>
          <span className={`pill ${fluid24h.netBalanceMl >= 0 ? 'green' : 'amber'}`}>
            Net Balance: <b>{fluid24h.netBalanceMl >= 0 ? '+' : ''}{fluid24h.netBalanceMl} mL</b>
          </span>
        </div>
      )}

      {canCare && (
        <form className="card form-card" onSubmit={handleSubmit}>
          <div className="section-title" style={{ marginTop: 0 }}>
            <div className="section-icon">
              <Activity size={18} />
            </div>
            <div>
              <h2>Bedside Vitals &amp; Intake/Output Monitoring</h2>
              <p>
                Log patient vital signs, blood glucose, pain/GCS, and fluid balance. Abnormal
                readings automatically trigger WARNING or CRITICAL alerts.
              </p>
            </div>
          </div>

          {!embedded && (
            <div className="field" style={{ marginBottom: 14 }}>
              <label>Admitted Patient * (Department Filter + Search by Name / IPID / Bed)</label>
              <IpPatientPicker
                patients={admitted}
                selectedIpid={form.ipid}
                onSelect={p => setForm(f => ({ ...f, ipid: p ? p.ipid : '' }))}
              />
            </div>
          )}

          <div className="four-col-grid">
            <div className="field">
              <label>Shift</label>
              <select
                value={form.shift}
                onChange={e => setForm(f => ({ ...f, shift: e.target.value }))}
              >
                {SHIFTS.map(s => (
                  <option key={s} value={s}>
                    {s}
                  </option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Temp (°F) &amp; Pulse (/min)</label>
              <div style={{ display: 'flex', gap: 6 }}>
                <input
                  type="number"
                  step="0.1"
                  value={form.tempF}
                  onChange={e => setForm(f => ({ ...f, tempF: e.target.value }))}
                  placeholder="98.6"
                />
                <input
                  type="number"
                  value={form.pulseBpm}
                  onChange={e => setForm(f => ({ ...f, pulseBpm: e.target.value }))}
                  placeholder="76"
                />
              </div>
            </div>
            <div className="field">
              <label>BP (Sys / Dia mmHg)</label>
              <div style={{ display: 'flex', gap: 6 }}>
                <input
                  type="number"
                  value={form.bpSystolic}
                  onChange={e => setForm(f => ({ ...f, bpSystolic: e.target.value }))}
                  placeholder="120"
                />
                <input
                  type="number"
                  value={form.bpDiastolic}
                  onChange={e => setForm(f => ({ ...f, bpDiastolic: e.target.value }))}
                  placeholder="80"
                />
              </div>
            </div>
          </div>

          <div className="four-col-grid">
            <div className="field">
              <label>SpO2 (%) &amp; RR (/min)</label>
              <div style={{ display: 'flex', gap: 6 }}>
                <input
                  type="number"
                  value={form.spo2Pct}
                  onChange={e => setForm(f => ({ ...f, spo2Pct: e.target.value }))}
                  placeholder="98"
                />
                <input
                  type="number"
                  value={form.respRate}
                  onChange={e => setForm(f => ({ ...f, respRate: e.target.value }))}
                  placeholder="18"
                />
              </div>
            </div>
            <div className="field">
              <label>GRBS / Sugar (mg/dL)</label>
              <input
                type="number"
                value={form.bloodSugarMgDl}
                onChange={e => setForm(f => ({ ...f, bloodSugarMgDl: e.target.value }))}
                placeholder="110"
              />
            </div>
            <div className="field">
              <label>Pain (0-10) &amp; GCS (3-15)</label>
              <div style={{ display: 'flex', gap: 6 }}>
                <input
                  type="number"
                  min="0"
                  max="10"
                  value={form.painScore}
                  onChange={e => setForm(f => ({ ...f, painScore: e.target.value }))}
                  placeholder="Pain"
                />
                <input
                  type="number"
                  min="3"
                  max="15"
                  value={form.gcsScore}
                  onChange={e => setForm(f => ({ ...f, gcsScore: e.target.value }))}
                  placeholder="GCS 15"
                />
              </div>
            </div>
            <div className="field">
              <label>Intake / Output (mL)</label>
              <div style={{ display: 'flex', gap: 6 }}>
                <input
                  type="number"
                  value={form.intakeMl}
                  onChange={e => setForm(f => ({ ...f, intakeMl: e.target.value }))}
                  placeholder="In mL"
                />
                <input
                  type="number"
                  value={form.outputMl}
                  onChange={e => setForm(f => ({ ...f, outputMl: e.target.value }))}
                  placeholder="Out mL"
                />
              </div>
            </div>
          </div>

          <div className="field" style={{ marginBottom: 14 }}>
            <label>Nursing Observation Notes</label>
            <input
              value={form.notes}
              onChange={e => setForm(f => ({ ...f, notes: e.target.value }))}
              placeholder="Patient comfortable on room air / IV fluids running cleanly..."
            />
          </div>

          <div className="actions">
            <button type="submit" className="btn primary" disabled={busy || !form.ipid}>
              <PlusCircle size={15} /> Log Vitals Reading
            </button>
          </div>
        </form>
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
          <h2 style={{ margin: 0 }}>Vitals &amp; I/O Flowsheet ({vitals.length})</h2>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'center', flex: '0 1 560px' }}>
            <div className="field" style={{ minWidth: 165 }}>
              <select
                value={alertFilter}
                onChange={e => setAlertFilter(e.target.value)}
              >
                <option value="ALL">All Readings</option>
                <option value="CRITICAL">Critical Only</option>
                <option value="WARNING">Warning Only</option>
                <option value="NORMAL">Normal Only</option>
              </select>
            </div>
            {!embedded && (
              <div style={{ flex: 1, minWidth: 280 }}>
                <IpPatientPicker
                  patients={admitted}
                  selectedIpid={filterIpid}
                  onSelect={p => setFilterIpid(p ? p.ipid : '')}
                  placeholder="Click to browse or filter flowsheet by Name, IPID, or Bed..."
                />
              </div>
            )}
          </div>
        </div>

        <div className="table-wrap">
          <table className="data-table fit-page-table">
            <thead>
              <tr>
                <th style={{ width: '15%' }}>Time / Shift</th>
                <th style={{ width: '17%' }}>Bed / Patient</th>
                <th style={{ width: '19%' }}>Temp / Pulse / BP</th>
                <th style={{ width: '19%' }}>SpO2 / RR / GRBS</th>
                <th style={{ width: '12%' }}>I/O (mL)</th>
                <th style={{ width: '9%' }}>Alert</th>
                <th style={{ width: '9%' }}>Nurse</th>
              </tr>
            </thead>
            <tbody>
              {vitals.length === 0 ? (
                <tr>
                  <td colSpan={7} className="empty">
                    No vitals recorded matching the filter.
                  </td>
                </tr>
              ) : (
                vitalsPag.pagedItems.map(v => (
                  <tr key={v.id}>
                    <td>
                      <b>{new Date(v.recordedAt).toLocaleString('en-IN')}</b>
                      <small style={{ display: 'block', color: '#64748b' }}>{v.shift}</small>
                    </td>
                    <td>
                      <b>{v.bedNumber}</b> · {v.patientName}
                      <small style={{ display: 'block' }}>{v.ipid}</small>
                    </td>
                    <td>
                      T: {v.tempF ?? '-'}°F · P: {v.pulseBpm ?? '-'} · BP:{' '}
                      {v.bpSystolic ?? '-'}/{v.bpDiastolic ?? '-'}
                    </td>
                    <td>
                      SpO2: {v.spo2Pct ?? '-'}% · RR: {v.respRate ?? '-'} · Sugar:{' '}
                      {v.bloodSugarMgDl ?? '-'}
                    </td>
                    <td>
                      In: {v.intakeMl ?? '-'} / Out: {v.outputMl ?? '-'}
                    </td>
                    <td>
                      <span
                        className={`pill ${
                          v.alertFlag === 'CRITICAL'
                            ? 'red'
                            : v.alertFlag === 'WARNING'
                              ? 'amber'
                              : 'green'
                        }`}
                      >
                        {v.alertFlag}
                      </span>
                      {v.mewsScore != null && (
                        <span className={`pill ${v.mewsScore >= 5 ? 'red' : v.mewsScore >= 3 ? 'amber' : ''}`} style={{ marginLeft: 4 }}>
                          MEWS {v.mewsScore}
                        </span>
                      )}
                    </td>
                    <td>{v.recordedByNurse || '-'}</td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
        <PaginationBar {...vitalsPag.paginationProps} />
      </div>
    </div>
  );
}
