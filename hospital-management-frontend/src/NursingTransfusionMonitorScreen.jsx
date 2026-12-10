import React, { useEffect, useMemo, useState } from 'react';
import { Activity, RefreshCw } from 'lucide-react';
import {
  getBloodBankIssues,
  getBloodBankTransfusions,
  saveBloodBankTransfusion
} from './api';
import { extractErrorMessage, formatDateTimePayload, getCurrentDateTimeLocal } from './opUtils';
import PaginationBar, { usePagination } from './PaginationBar';

const EMPTY_TRANSFUSION = {
  issueId: '',
  transfusionStartTime: '',
  transfusionEndTime: '',
  nurseName: '',
  doctorName: '',
  baselineTempC: '',
  baselinePulse: '',
  baselineBp: '',
  baselineRespRate: '',
  baselineSpo2: '',
  duringTempC: '',
  duringPulse: '',
  duringBp: '',
  duringRespRate: '',
  duringSpo2: '',
  endTempC: '',
  endPulse: '',
  endBp: '',
  endRespRate: '',
  endSpo2: '',
  reactionOccurred: false,
  reactionSeverity: '',
  reactionNotes: '',
  status: ''
};

export default function NursingTransfusionMonitorScreen({
  canEdit = false,
  preselectedIpid = '',
  embedded = false
}) {
  const [issues, setIssues] = useState([]);
  const [transfusions, setTransfusions] = useState([]);
  const [loading, setLoading] = useState(false);
  const [notice, setNotice] = useState({ type: '', text: '' });
  const [tfForm, setTfForm] = useState(EMPTY_TRANSFUSION);
  const [savingTf, setSavingTf] = useState(false);
  const visibleTransfusions = useMemo(
    () =>
      embedded && preselectedIpid
        ? transfusions.filter(t => t.ipid === preselectedIpid)
        : transfusions,
    [transfusions, embedded, preselectedIpid]
  );
  const transfusionsPag = usePagination(visibleTransfusions, 10);

  const loadAll = async () => {
    setLoading(true);
    try {
      const [issRes, tfRes] = await Promise.all([
        getBloodBankIssues({}),
        getBloodBankTransfusions({})
      ]);
      setIssues(issRes.data || []);
      setTransfusions(tfRes.data || []);
    } catch (err) {
      setNotice({
        type: 'error',
        text: extractErrorMessage(err, 'Failed to load blood-issued patients and transfusion monitoring.')
      });
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadAll();
  }, []);

  const activeIssuedUnits = useMemo(
    () =>
      issues.filter(
        i => i.issueStatus === 'ISSUED' && (!embedded || !preselectedIpid || i.ipid === preselectedIpid)
      ),
    [issues, embedded, preselectedIpid]
  );

  const selectedIssuedPatient = useMemo(
    () => activeIssuedUnits.find(i => String(i.id) === String(tfForm.issueId)) || null,
    [activeIssuedUnits, tfForm.issueId]
  );

  const isIssuedPatientSelected = Boolean(selectedIssuedPatient);

  const toNumOrNull = v => (v !== '' && v != null ? Number(v) : null);

  const handleSaveTransfusion = async e => {
    e.preventDefault();
    if (!isIssuedPatientSelected) return;
    setSavingTf(true);
    setNotice({ type: '', text: '' });
    try {
      const res = await saveBloodBankTransfusion({
        issueId: Number(tfForm.issueId),
        transfusionStartTime: formatDateTimePayload(tfForm.transfusionStartTime || getCurrentDateTimeLocal()),
        transfusionEndTime: formatDateTimePayload(tfForm.transfusionEndTime),
        nurseName: tfForm.nurseName.trim() || null,
        doctorName: tfForm.doctorName.trim() || null,
        baselineTempC: toNumOrNull(tfForm.baselineTempC),
        baselinePulse: toNumOrNull(tfForm.baselinePulse),
        baselineBp: tfForm.baselineBp.trim() || null,
        baselineRespRate: toNumOrNull(tfForm.baselineRespRate),
        baselineSpo2: toNumOrNull(tfForm.baselineSpo2),
        duringTempC: toNumOrNull(tfForm.duringTempC),
        duringPulse: toNumOrNull(tfForm.duringPulse),
        duringBp: tfForm.duringBp.trim() || null,
        duringRespRate: toNumOrNull(tfForm.duringRespRate),
        duringSpo2: toNumOrNull(tfForm.duringSpo2),
        endTempC: toNumOrNull(tfForm.endTempC),
        endPulse: toNumOrNull(tfForm.endPulse),
        endBp: tfForm.endBp.trim() || null,
        endRespRate: toNumOrNull(tfForm.endRespRate),
        endSpo2: toNumOrNull(tfForm.endSpo2),
        reactionOccurred: Boolean(tfForm.reactionOccurred),
        reactionSeverity: tfForm.reactionOccurred ? tfForm.reactionSeverity || 'MILD' : 'NONE',
        reactionNotes: tfForm.reactionNotes.trim() || null,
        status: tfForm.status
      });
      setNotice({
        type: 'success',
        text: `Transfusion Monitoring ${res.data.transfusionCode} saved (${res.data.status}).`
      });
      setTfForm(EMPTY_TRANSFUSION);
      await loadAll();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to save transfusion monitoring.') });
    } finally {
      setSavingTf(false);
    }
  };

  return (
    <div className="old-reg-stack">
      {notice.text && (
        <div className={`notice ${notice.type === 'error' ? 'error' : 'success'}`}>{notice.text}</div>
      )}

      {canEdit && (
        <div className="card form-card">
          <div className="section-title">
            <div className="section-icon" style={{ background: '#e0f2fe', color: '#0369a1' }}>
              <Activity size={18} />
            </div>
            <div>
              <h2>Bedside Transfusion Monitoring</h2>
              <p>Select a blood-issued patient first to enable baseline, during, and end transfusion vital signs monitoring.</p>
            </div>
          </div>

          <form onSubmit={handleSaveTransfusion} className="form-grid" style={{ marginBottom: 14 }}>
            <div className="field" style={{ gridColumn: '1 / -1' }}>
              <label>Blood Issued Patient / Unit *</label>
              <select
                required
                value={tfForm.issueId}
                onChange={e =>
                  setTfForm({
                    ...EMPTY_TRANSFUSION,
                    issueId: e.target.value,
                    transfusionStartTime: e.target.value ? getCurrentDateTimeLocal() : ''
                  })
                }
              >
                <option value="">-- Select Blood Issued Patient --</option>
                {activeIssuedUnits.map(i => (
                  <option key={i.id} value={i.id}>
                    {i.patientName} ({i.ipid || i.pmrn || i.patientScope}) · {i.issueCode} · Bag {i.componentBagNumber} ({i.bloodGroup} {i.componentType})
                  </option>
                ))}
              </select>
            </div>

            {!isIssuedPatientSelected ? (
              <div
                style={{
                  gridColumn: '1 / -1',
                  padding: '10px 14px',
                  borderRadius: 8,
                  background: '#f8fafc',
                  border: '1px dashed #cbd5e1',
                  color: '#475569',
                  fontSize: 13
                }}
              >
                {activeIssuedUnits.length === 0
                  ? 'No active blood-issued patients available. Bedside Transfusion Monitoring is disabled until a blood unit is issued from the Blood Centre.'
                  : 'Select a blood-issued patient above to enable Bedside Transfusion Monitoring.'}
              </div>
            ) : (
              <div
                style={{
                  gridColumn: '1 / -1',
                  padding: '10px 14px',
                  borderRadius: 8,
                  background: '#eff6ff',
                  border: '1px solid #bfdbfe',
                  color: '#1e3a8a',
                  fontSize: 13
                }}
              >
                <strong>Selected Issued Patient:</strong> {selectedIssuedPatient.patientName} (
                {selectedIssuedPatient.ipid || selectedIssuedPatient.pmrn || selectedIssuedPatient.patientScope}) ·{' '}
                <strong>Bag:</strong> {selectedIssuedPatient.componentBagNumber} ({selectedIssuedPatient.bloodGroup}{' '}
                {selectedIssuedPatient.componentType}) · <strong>Ward/Bed:</strong>{' '}
                {selectedIssuedPatient.wardOrDepartment || '—'} {selectedIssuedPatient.bedNumber || ''}
              </div>
            )}

            <fieldset
              disabled={!isIssuedPatientSelected}
              style={{
                gridColumn: '1 / -1',
                border: 0,
                margin: 0,
                padding: 0,
                display: 'contents',
                opacity: isIssuedPatientSelected ? 1 : 0.55
              }}
            >
              <div className="field">
                <label>Start Time</label>
                <input
                  type="datetime-local"
                  value={tfForm.transfusionStartTime}
                  onChange={e => setTfForm({ ...tfForm, transfusionStartTime: e.target.value })}
                />
              </div>
              <div className="field">
                <label>End Time</label>
                <input
                  type="datetime-local"
                  value={tfForm.transfusionEndTime}
                  onChange={e => setTfForm({ ...tfForm, transfusionEndTime: e.target.value })}
                />
              </div>
              <div className="field">
                <label>Nurse Name</label>
                <input
                  value={tfForm.nurseName}
                  onChange={e => setTfForm({ ...tfForm, nurseName: e.target.value })}
                  placeholder="Monitoring nurse name"
                />
              </div>
              <div className="field">
                <label>Supervising Doctor</label>
                <input
                  value={tfForm.doctorName}
                  onChange={e => setTfForm({ ...tfForm, doctorName: e.target.value })}
                  placeholder="Supervising doctor name"
                />
              </div>
              <div className="field">
                <label>Monitoring Status *</label>
                <select
                  required={isIssuedPatientSelected}
                  value={tfForm.status}
                  onChange={e => setTfForm({ ...tfForm, status: e.target.value })}
                >
                  <option value="">-- Select Monitoring Status --</option>
                  <option value="IN_PROGRESS">IN PROGRESS</option>
                  <option value="COMPLETED">COMPLETED</option>
                  <option value="ABORTED_REACTION">ABORTED (REACTION)</option>
                </select>
              </div>
              <div className="field">
                <label style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                  <input
                    type="checkbox"
                    checked={tfForm.reactionOccurred}
                    onChange={e =>
                      setTfForm({
                        ...tfForm,
                        reactionOccurred: e.target.checked,
                        reactionSeverity: e.target.checked ? tfForm.reactionSeverity : ''
                      })
                    }
                    style={{ width: 'auto' }}
                  />
                  Adverse Transfusion Reaction Occurred
                </label>
                {tfForm.reactionOccurred && (
                  <select
                    required={isIssuedPatientSelected && tfForm.reactionOccurred}
                    value={tfForm.reactionSeverity}
                    onChange={e => setTfForm({ ...tfForm, reactionSeverity: e.target.value })}
                    style={{ marginTop: 6 }}
                  >
                    <option value="">-- Select Reaction Severity --</option>
                    <option value="MILD">Mild</option>
                    <option value="MODERATE">Moderate</option>
                    <option value="SEVERE">Severe</option>
                    <option value="CRITICAL">Critical / Anaphylactic</option>
                  </select>
                )}
              </div>
              {tfForm.reactionOccurred && (
                <div className="field" style={{ gridColumn: 'span 2' }}>
                  <label>Reaction Symptoms &amp; Clinical Notes</label>
                  <input
                    value={tfForm.reactionNotes}
                    onChange={e => setTfForm({ ...tfForm, reactionNotes: e.target.value })}
                    placeholder="Fever spike, chills, urticaria, stopped transfusion immediately..."
                  />
                </div>
              )}

              <div style={{ gridColumn: '1 / -1' }} className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Vital Parameter</th>
                      <th>Baseline</th>
                      <th>During</th>
                      <th>End</th>
                    </tr>
                  </thead>
                  <tbody>
                    <tr>
                      <td><strong>Temperature (&deg;C)</strong></td>
                      <td>
                        <input
                          type="number"
                          step="0.1"
                          value={tfForm.baselineTempC}
                          onChange={e => setTfForm({ ...tfForm, baselineTempC: e.target.value })}
                          placeholder="°C"
                        />
                      </td>
                      <td>
                        <input
                          type="number"
                          step="0.1"
                          value={tfForm.duringTempC}
                          onChange={e => setTfForm({ ...tfForm, duringTempC: e.target.value })}
                        />
                      </td>
                      <td>
                        <input
                          type="number"
                          step="0.1"
                          value={tfForm.endTempC}
                          onChange={e => setTfForm({ ...tfForm, endTempC: e.target.value })}
                        />
                      </td>
                    </tr>
                    <tr>
                      <td><strong>Pulse (/min)</strong></td>
                      <td>
                        <input
                          type="number"
                          value={tfForm.baselinePulse}
                          onChange={e => setTfForm({ ...tfForm, baselinePulse: e.target.value })}
                          placeholder="/min"
                        />
                      </td>
                      <td>
                        <input
                          type="number"
                          value={tfForm.duringPulse}
                          onChange={e => setTfForm({ ...tfForm, duringPulse: e.target.value })}
                        />
                      </td>
                      <td>
                        <input
                          type="number"
                          value={tfForm.endPulse}
                          onChange={e => setTfForm({ ...tfForm, endPulse: e.target.value })}
                        />
                      </td>
                    </tr>
                    <tr>
                      <td><strong>BP (mmHg)</strong></td>
                      <td>
                        <input
                          value={tfForm.baselineBp}
                          onChange={e => setTfForm({ ...tfForm, baselineBp: e.target.value })}
                          placeholder="Sys/Dia"
                        />
                      </td>
                      <td>
                        <input
                          value={tfForm.duringBp}
                          onChange={e => setTfForm({ ...tfForm, duringBp: e.target.value })}
                        />
                      </td>
                      <td>
                        <input
                          value={tfForm.endBp}
                          onChange={e => setTfForm({ ...tfForm, endBp: e.target.value })}
                        />
                      </td>
                    </tr>
                    <tr>
                      <td><strong>Respiratory Rate</strong></td>
                      <td>
                        <input
                          type="number"
                          value={tfForm.baselineRespRate}
                          onChange={e => setTfForm({ ...tfForm, baselineRespRate: e.target.value })}
                          placeholder="/min"
                        />
                      </td>
                      <td>
                        <input
                          type="number"
                          value={tfForm.duringRespRate}
                          onChange={e => setTfForm({ ...tfForm, duringRespRate: e.target.value })}
                        />
                      </td>
                      <td>
                        <input
                          type="number"
                          value={tfForm.endRespRate}
                          onChange={e => setTfForm({ ...tfForm, endRespRate: e.target.value })}
                        />
                      </td>
                    </tr>
                    <tr>
                      <td><strong>SpO2 (%)</strong></td>
                      <td>
                        <input
                          type="number"
                          value={tfForm.baselineSpo2}
                          onChange={e => setTfForm({ ...tfForm, baselineSpo2: e.target.value })}
                          placeholder="%"
                        />
                      </td>
                      <td>
                        <input
                          type="number"
                          value={tfForm.duringSpo2}
                          onChange={e => setTfForm({ ...tfForm, duringSpo2: e.target.value })}
                        />
                      </td>
                      <td>
                        <input
                          type="number"
                          value={tfForm.endSpo2}
                          onChange={e => setTfForm({ ...tfForm, endSpo2: e.target.value })}
                        />
                      </td>
                    </tr>
                  </tbody>
                </table>
              </div>

              <div className="field" style={{ display: 'flex', alignItems: 'flex-end' }}>
                <button
                  type="submit"
                  className="btn primary"
                  disabled={!isIssuedPatientSelected || savingTf}
                >
                  {savingTf ? 'Saving...' : 'Save Transfusion Monitoring'}
                </button>
              </div>
            </fieldset>
          </form>
        </div>
      )}

      <div className="card search-card">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
          <h2 style={{ margin: 0 }}>Bedside Transfusion Monitoring Log ({visibleTransfusions.length})</h2>
          <button type="button" className="btn outline btn-sm" onClick={loadAll} disabled={loading}>
            <RefreshCw size={14} /> Refresh
          </button>
        </div>
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Transfusion ID</th>
                <th>Issue / Bag</th>
                <th>Patient</th>
                <th>Baseline / During / End Temp &amp; BP</th>
                <th>Reaction</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              {visibleTransfusions.length === 0 ? (
                <tr>
                  <td colSpan={6} style={{ textAlign: 'center', color: '#64748b' }}>
                    No transfusion monitoring entries recorded yet.
                  </td>
                </tr>
              ) : (
                transfusionsPag.pagedItems.map(t => (
                  <tr key={t.id}>
                    <td><strong>{t.transfusionCode}</strong></td>
                    <td>{t.issueCode} · {t.componentBagNumber}</td>
                    <td>{t.patientName} ({t.ipid || t.pmrn || '—'})</td>
                    <td style={{ fontSize: 12 }}>
                      Base: {t.baselineTempC ?? '—'}°C {t.baselineBp || ''} | Dur: {t.duringTempC ?? '—'}°C{' '}
                      {t.duringBp || ''} | End: {t.endTempC ?? '—'}°C {t.endBp || ''}
                    </td>
                    <td>
                      {t.reactionOccurred ? (
                        <span className="pill" style={{ background: '#fee2e2', color: '#991b1b' }}>
                          {t.reactionSeverity} {t.reactionNotes ? `— ${t.reactionNotes}` : ''}
                        </span>
                      ) : (
                        'None'
                      )}
                    </td>
                    <td>{t.status}</td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
        <PaginationBar {...transfusionsPag.paginationProps} />
      </div>
    </div>
  );
}
