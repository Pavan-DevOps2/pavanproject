import React, { useEffect, useMemo, useState } from 'react';
import { jsPDF } from 'jspdf';
import { Activity, PackageCheck, Printer, RefreshCw, RotateCcw } from 'lucide-react';
import {
  createBloodBankIssue,
  createBloodBankReturn,
  getBillingServices,
  getBloodBankCrossmatches,
  getBloodBankIssues,
  getBloodBankReturns,
  getBloodBankTransfusions,
  saveBloodBankTransfusion
} from './api';
import { extractErrorMessage, formatDateTimePayload, getCurrentDateTimeLocal } from './opUtils';

function printIssueTagPdf(issue) {
  const doc = new jsPDF({ orientation: 'portrait', unit: 'mm', format: 'a5' });
  doc.setFont('helvetica', 'bold');
  doc.setFontSize(12);
  doc.setTextColor(185, 28, 28);
  doc.text('BLOOD BANK COMPATIBILITY & ISSUE TAG', 10, 14);

  doc.setDrawColor(185, 28, 28);
  doc.line(10, 17, 138, 17);

  doc.setFont('helvetica', 'normal');
  doc.setFontSize(9.5);
  doc.setTextColor(15, 23, 42);

  const lines = [
    ['Issue ID:', issue.issueCode],
    ['Crossmatch ID:', issue.crossmatchCode || '—'],
    ['Blood Request ID:', issue.requestCode],
    ['Component Bag No:', issue.componentBagNumber],
    ['Component Type:', issue.componentType],
    ['Blood Group:', issue.bloodGroup],
    ['Patient Name:', `${issue.patientName} (${issue.patientScope})`],
    ['UHID / IPID:', `${issue.pmrn || '—'} / ${issue.ipid || '—'}`],
    ['Ward / Bed:', `${issue.wardOrDepartment || '—'} / ${issue.bedNumber || '—'}`],
    ['Consultant Doctor:', issue.consultantDoctor || '—'],
    ['Issue Date & Time:', String(issue.issueDateTime || '').replace('T', ' ').slice(0, 16)],
    ['Issued By:', issue.issuedBy || '—'],
    ['Received By:', issue.receivedBy || '—'],
    ['IP Billing:', issue.billedChargeId ? `Posted IpCharge #${issue.billedChargeId}` : 'OP / Manual Counter']
  ];

  let y = 25;
  for (const [label, val] of lines) {
    doc.setFont('helvetica', 'bold');
    doc.text(label, 12, y);
    doc.setFont('helvetica', 'normal');
    doc.text(String(val || '—'), 58, y);
    y += 7;
  }

  doc.setFontSize(8);
  doc.setTextColor(100, 116, 139);
  doc.text('Verify patient ID wristband, bag barcode, and crossmatch tag prior to transfusion.', 12, y + 6);
  doc.save(`${(issue.issueCode || 'blood-issue-tag').toLowerCase()}.pdf`);
}

export default function BloodBankIssueTransfusionScreen({
  canIssueReturn = false,
  canMonitor = false,
  user
}) {
  const [crossmatches, setCrossmatches] = useState([]);
  const [issues, setIssues] = useState([]);
  const [transfusions, setTransfusions] = useState([]);
  const [returnsList, setReturnsList] = useState([]);
  const [services, setServices] = useState([]);
  const [loading, setLoading] = useState(false);
  const [notice, setNotice] = useState({ type: '', text: '' });

  const [issueForm, setIssueForm] = useState({
    crossmatchId: '',
    receivedBy: '',
    postToBilling: true,
    billingServiceId: ''
  });
  const [savingIssue, setSavingIssue] = useState(false);

  const [tfForm, setTfForm] = useState({
    issueId: '',
    transfusionStartTime: getCurrentDateTimeLocal(),
    transfusionEndTime: '',
    nurseName: user?.fullName || '',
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
    reactionSeverity: 'NONE',
    reactionNotes: '',
    status: 'IN_PROGRESS'
  });
  const [savingTf, setSavingTf] = useState(false);

  const [retForm, setRetForm] = useState({
    issueId: '',
    returnedBy: '',
    reasonForReturn: 'Surgery postponed / Patient stabilized',
    bagSealCondition: 'INTACT',
    storageTempEvidence: 'Maintained 2-6°C within 30 mins',
    transportConditions: 'Insulated blood transport box',
    returnRemarks: '',
    assessmentDecision: 'RE_ENTRY_AVAILABLE',
    cancelPostedIpCharge: true
  });
  const [savingRet, setSavingRet] = useState(false);

  const loadAll = async () => {
    setLoading(true);
    try {
      const [xmRes, issRes, tfRes, retRes, svcRes] = await Promise.all([
        getBloodBankCrossmatches({ status: 'RESERVED' }),
        getBloodBankIssues({}),
        getBloodBankTransfusions({}),
        getBloodBankReturns({}),
        getBillingServices({ active: true, size: 200 }).catch(() => ({ data: { content: [] } }))
      ]);
      setCrossmatches(xmRes.data || []);
      setIssues(issRes.data || []);
      setTransfusions(tfRes.data || []);
      setReturnsList(retRes.data || []);
      const svcRows = Array.isArray(svcRes.data) ? svcRes.data : svcRes.data?.content || [];
      setServices(svcRows);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load issue & transfusion data.') });
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadAll();
  }, []);

  const selectedCrossmatch = useMemo(
    () => crossmatches.find(x => String(x.id) === String(issueForm.crossmatchId)) || null,
    [crossmatches, issueForm.crossmatchId]
  );

  const selectedReturnIssue = useMemo(
    () => issues.find(i => String(i.id) === String(retForm.issueId)) || null,
    [issues, retForm.issueId]
  );

  const handleIssueBlood = async e => {
    e.preventDefault();
    setSavingIssue(true);
    setNotice({ type: '', text: '' });
    try {
      const isIp = Boolean(selectedCrossmatch?.ipid);
      const res = await createBloodBankIssue({
        crossmatchId: Number(issueForm.crossmatchId),
        receivedBy: issueForm.receivedBy.trim() || null,
        postToBilling: isIp ? Boolean(issueForm.postToBilling) : false,
        billingServiceId: isIp && issueForm.postToBilling && issueForm.billingServiceId
          ? Number(issueForm.billingServiceId)
          : null
      });
      setNotice({
        type: 'success',
        text: `Blood Unit issued (${res.data.issueCode}) — Bag ${res.data.componentBagNumber}.${
          res.data.billedChargeId ? ` Posted IpCharge #${res.data.billedChargeId}.` : ''
        }`
      });
      setIssueForm({ crossmatchId: '', receivedBy: '', postToBilling: true, billingServiceId: '' });
      await loadAll();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to issue blood unit.') });
    } finally {
      setSavingIssue(false);
    }
  };

  const toNumOrNull = v => (v !== '' && v != null ? Number(v) : null);

  const handleSaveTransfusion = async e => {
    e.preventDefault();
    setSavingTf(true);
    setNotice({ type: '', text: '' });
    try {
      const res = await saveBloodBankTransfusion({
        issueId: Number(tfForm.issueId),
        transfusionStartTime: formatDateTimePayload(tfForm.transfusionStartTime),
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
        reactionSeverity: tfForm.reactionOccurred ? tfForm.reactionSeverity : 'NONE',
        reactionNotes: tfForm.reactionNotes.trim() || null,
        status: tfForm.status
      });
      setNotice({
        type: 'success',
        text: `Transfusion Monitoring ${res.data.transfusionCode} saved (${res.data.status}).`
      });
      await loadAll();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to save transfusion monitoring.') });
    } finally {
      setSavingTf(false);
    }
  };

  const handleRecordReturn = async e => {
    e.preventDefault();
    setSavingRet(true);
    setNotice({ type: '', text: '' });
    try {
      const canCancelIp = Boolean(
        selectedReturnIssue?.billedChargeId && !selectedReturnIssue?.chargeCancelled
      );
      const res = await createBloodBankReturn({
        issueId: Number(retForm.issueId),
        returnedBy: retForm.returnedBy.trim() || null,
        reasonForReturn: retForm.reasonForReturn.trim() || null,
        bagSealCondition: retForm.bagSealCondition,
        storageTempEvidence: retForm.storageTempEvidence.trim() || null,
        transportConditions: retForm.transportConditions.trim() || null,
        returnRemarks: retForm.returnRemarks.trim() || null,
        assessmentDecision: retForm.assessmentDecision,
        cancelPostedIpCharge: canCancelIp ? Boolean(retForm.cancelPostedIpCharge) : false
      });
      setNotice({
        type: 'success',
        text: `Blood Return ${res.data.returnCode} recorded (${res.data.assessmentDecision}).${
          res.data.chargeCancelled ? ' Linked IP Billing Charge was cancelled.' : ''
        }`
      });
      setRetForm(prev => ({ ...prev, issueId: '', returnRemarks: '' }));
      await loadAll();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to process blood return.') });
    } finally {
      setSavingRet(false);
    }
  };

  const activeIssuedUnits = issues.filter(i => i.issueStatus === 'ISSUED');

  return (
    <div className="old-reg-stack">
      {notice.text && (
        <div className={`notice ${notice.type === 'error' ? 'error' : 'success'}`}>{notice.text}</div>
      )}

      {canIssueReturn && (
        <div className="card form-card">
          <div className="section-title">
            <div className="section-icon" style={{ background: '#f3e8ff', color: '#6b21a8' }}>
              <PackageCheck size={18} />
            </div>
            <div>
              <h2>7. Blood Issue &amp; IP Billing Integration</h2>
              <p>Issue reserved compatible units to IP/OP patients with optional ServiceMaster fee posting to IpCharge.</p>
            </div>
          </div>

          <form onSubmit={handleIssueBlood} className="form-grid">
            <div className="field" style={{ gridColumn: 'span 2' }}>
              <label>Compatible Reserved Crossmatch *</label>
              <select
                required
                value={issueForm.crossmatchId}
                onChange={e => setIssueForm({ ...issueForm, crossmatchId: e.target.value })}
              >
                <option value="">-- Select Compatible Crossmatch --</option>
                {crossmatches.map(x => (
                  <option key={x.id} value={x.id}>
                    {x.crossmatchCode} · {x.requestCode} · {x.patientName} ({x.ipid ? `IP: ${x.ipid}` : 'OP/Ext'}) · Bag{' '}
                    {x.componentBagNumber} ({x.donorBloodGroup} {x.componentRequired})
                  </option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Received By (Ward Staff / Nurse)</label>
              <input
                value={issueForm.receivedBy}
                onChange={e => setIssueForm({ ...issueForm, receivedBy: e.target.value })}
                placeholder="Authorized staff name"
              />
            </div>

            {selectedCrossmatch?.ipid ? (
              <>
                <div className="field">
                  <label style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                    <input
                      type="checkbox"
                      checked={issueForm.postToBilling}
                      onChange={e => setIssueForm({ ...issueForm, postToBilling: e.target.checked })}
                      style={{ width: 'auto' }}
                    />
                    Post Fee to IP Billing Ledger (IpCharge)
                  </label>
                  <select
                    disabled={!issueForm.postToBilling}
                    required={issueForm.postToBilling}
                    value={issueForm.billingServiceId}
                    onChange={e => setIssueForm({ ...issueForm, billingServiceId: e.target.value })}
                  >
                    <option value="">-- Select ServiceMaster Tariff --</option>
                    {services.map(s => (
                      <option key={s.id} value={s.id}>
                        {s.code} · {s.name} (IP Rs. {s.ipGeneralRate ?? s.opRate ?? 0})
                      </option>
                    ))}
                  </select>
                </div>
              </>
            ) : (
              selectedCrossmatch && (
                <div className="field">
                  <label>OP / External Billing</label>
                  <div style={{ fontSize: 12, color: '#475569', paddingTop: 6 }}>
                    OP/External fees are collected manually at the OP Billing Counter.
                  </div>
                </div>
              )
            )}

            <div className="field" style={{ display: 'flex', alignItems: 'flex-end' }}>
              <button type="submit" className="btn primary" disabled={savingIssue}>
                {savingIssue ? 'Issuing...' : 'Issue Blood Unit'}
              </button>
            </div>
          </form>
        </div>
      )}

      {canMonitor && (
        <div className="card form-card">
          <div className="section-title">
            <div className="section-icon" style={{ background: '#e0f2fe', color: '#0369a1' }}>
              <Activity size={18} />
            </div>
            <div>
              <h2>Bedside Transfusion Monitoring</h2>
              <p>Record Baseline, During, and End vital signs and immediately detect adverse transfusion reactions.</p>
            </div>
          </div>

          <form onSubmit={handleSaveTransfusion} className="form-grid" style={{ marginBottom: 14 }}>
            <div className="field" style={{ gridColumn: 'span 2' }}>
              <label>Issued Blood Unit *</label>
              <select
                required
                value={tfForm.issueId}
                onChange={e => setTfForm({ ...tfForm, issueId: e.target.value })}
              >
                <option value="">-- Select Issued Blood Bag --</option>
                {activeIssuedUnits.map(i => (
                  <option key={i.id} value={i.id}>
                    {i.issueCode} · Bag {i.componentBagNumber} ({i.bloodGroup} {i.componentType}) · {i.patientName} (
                    {i.ipid || i.pmrn || i.patientScope})
                  </option>
                ))}
              </select>
            </div>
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
              />
            </div>
            <div className="field">
              <label>Supervising Doctor</label>
              <input
                value={tfForm.doctorName}
                onChange={e => setTfForm({ ...tfForm, doctorName: e.target.value })}
              />
            </div>
            <div className="field">
              <label>Monitoring Status</label>
              <select
                value={tfForm.status}
                onChange={e => setTfForm({ ...tfForm, status: e.target.value })}
              >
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
                  onChange={e => setTfForm({ ...tfForm, reactionOccurred: e.target.checked })}
                  style={{ width: 'auto' }}
                />
                Adverse Transfusion Reaction Occurred
              </label>
              {tfForm.reactionOccurred && (
                <select
                  value={tfForm.reactionSeverity}
                  onChange={e => setTfForm({ ...tfForm, reactionSeverity: e.target.value })}
                  style={{ marginTop: 6 }}
                >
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
                        placeholder="36.8"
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
                        placeholder="78"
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
                        placeholder="120/80"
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
                        placeholder="16"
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
                        placeholder="99"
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
              <button type="submit" className="btn primary" disabled={savingTf}>
                {savingTf ? 'Saving...' : 'Save Transfusion Monitoring'}
              </button>
            </div>
          </form>
        </div>
      )}

      {canIssueReturn && (
        <div className="card form-card">
          <div className="section-title">
            <div className="section-icon" style={{ background: '#fef3c7', color: '#92400e' }}>
              <RotateCcw size={18} />
            </div>
            <div>
              <h2>Unused Blood Return &amp; Re-Entry Assessment</h2>
              <p>Inspect cold-chain integrity and decide RE_ENTRY_AVAILABLE, QUARANTINE, or DISCARD with optional IP charge voiding.</p>
            </div>
          </div>

          <form onSubmit={handleRecordReturn} className="form-grid">
            <div className="field" style={{ gridColumn: 'span 2' }}>
              <label>Issued Unit Being Returned *</label>
              <select
                required
                value={retForm.issueId}
                onChange={e => setRetForm({ ...retForm, issueId: e.target.value })}
              >
                <option value="">-- Select Active Issued Blood Unit --</option>
                {activeIssuedUnits.map(i => (
                  <option key={i.id} value={i.id}>
                    {i.issueCode} · Bag {i.componentBagNumber} · {i.patientName}
                    {i.billedChargeId ? ` (IpCharge #${i.billedChargeId})` : ''}
                  </option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Returned By</label>
              <input
                value={retForm.returnedBy}
                onChange={e => setRetForm({ ...retForm, returnedBy: e.target.value })}
                placeholder="Ward nurse / attendant"
              />
            </div>
            <div className="field">
              <label>Bag Seal Condition</label>
              <select
                value={retForm.bagSealCondition}
                onChange={e => setRetForm({ ...retForm, bagSealCondition: e.target.value })}
              >
                <option value="INTACT">Intact &amp; Sealed</option>
                <option value="OPENED">Opened / Spiked</option>
                <option value="DAMAGED">Damaged</option>
              </select>
            </div>
            <div className="field">
              <label>Storage Temperature Evidence</label>
              <input
                value={retForm.storageTempEvidence}
                onChange={e => setRetForm({ ...retForm, storageTempEvidence: e.target.value })}
              />
            </div>
            <div className="field">
              <label>Transport Conditions</label>
              <input
                value={retForm.transportConditions}
                onChange={e => setRetForm({ ...retForm, transportConditions: e.target.value })}
              />
            </div>
            <div className="field">
              <label>Reason for Return</label>
              <input
                value={retForm.reasonForReturn}
                onChange={e => setRetForm({ ...retForm, reasonForReturn: e.target.value })}
              />
            </div>
            <div className="field">
              <label>Assessment Decision *</label>
              <select
                value={retForm.assessmentDecision}
                onChange={e => setRetForm({ ...retForm, assessmentDecision: e.target.value })}
              >
                <option value="RE_ENTRY_AVAILABLE">Eligible for Authorized Re-Entry (AVAILABLE)</option>
                <option value="QUARANTINE">Move to Quarantine</option>
                <option value="DISCARD">Discard Unit</option>
              </select>
            </div>
            <div className="field" style={{ gridColumn: 'span 2' }}>
              <label>Inspection Remarks</label>
              <input
                value={retForm.returnRemarks}
                onChange={e => setRetForm({ ...retForm, returnRemarks: e.target.value })}
                placeholder="Visual inspection clear, no hemolysis..."
              />
            </div>

            {selectedReturnIssue?.billedChargeId && !selectedReturnIssue?.chargeCancelled && (
              <div className="field" style={{ gridColumn: 'span 2' }}>
                <label style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                  <input
                    type="checkbox"
                    checked={retForm.cancelPostedIpCharge}
                    onChange={e => setRetForm({ ...retForm, cancelPostedIpCharge: e.target.checked })}
                    style={{ width: 'auto' }}
                  />
                  Auto-cancel posted IP Billing Charge (#{selectedReturnIssue.billedChargeId}) if not yet finalized in IP Final Bill (uncheck to leave billing manual)
                </label>
              </div>
            )}

            <div className="field" style={{ display: 'flex', alignItems: 'flex-end' }}>
              <button type="submit" className="btn primary" disabled={savingRet}>
                {savingRet ? 'Processing...' : 'Record Blood Return'}
              </button>
            </div>
          </form>
        </div>
      )}

      <div className="card search-card">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
          <h2 style={{ margin: 0 }}>Issued Blood Units &amp; Print Tags ({issues.length})</h2>
          <button type="button" className="btn outline btn-sm" onClick={loadAll} disabled={loading}>
            <RefreshCw size={14} /> Refresh
          </button>
        </div>
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Issue ID</th>
                <th>Patient / Ward</th>
                <th>Bag &amp; Component</th>
                <th>Issued By / Received By</th>
                <th>IP Charge Status</th>
                <th>Status</th>
                <th>Tag</th>
              </tr>
            </thead>
            <tbody>
              {issues.length === 0 ? (
                <tr>
                  <td colSpan={7} style={{ textAlign: 'center', color: '#64748b' }}>
                    No blood units issued yet.
                  </td>
                </tr>
              ) : (
                issues.map(i => (
                  <tr key={i.id}>
                    <td>
                      <strong>{i.issueCode}</strong>
                      <div style={{ fontSize: 12, color: '#64748b' }}>
                        {String(i.issueDateTime || '').replace('T', ' ').slice(0, 16)}
                      </div>
                    </td>
                    <td>
                      <div><strong>{i.patientName}</strong> ({i.patientScope})</div>
                      <div style={{ fontSize: 12, color: '#64748b' }}>
                        {i.ipid || i.pmrn || '—'} · {i.wardOrDepartment || '—'}
                      </div>
                    </td>
                    <td>
                      <strong>{i.componentBagNumber}</strong> ({i.bloodGroup} {i.componentType})
                    </td>
                    <td style={{ fontSize: 12 }}>
                      Issued: {i.issuedBy || '—'} <br /> Recv: {i.receivedBy || '—'}
                    </td>
                    <td style={{ fontSize: 12 }}>
                      {i.billedChargeId
                        ? i.chargeCancelled
                          ? `Charge #${i.billedChargeId} Cancelled`
                          : `IpCharge #${i.billedChargeId}`
                        : i.patientScope === 'IP'
                          ? 'Not Posted'
                          : 'OP Billing Counter'}
                    </td>
                    <td>{i.issueStatus}</td>
                    <td>
                      <button
                        type="button"
                        className="btn outline btn-sm"
                        onClick={() => printIssueTagPdf(i)}
                      >
                        <Printer size={13} /> Tag PDF
                      </button>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      <div className="card search-card">
        <h2 style={{ marginBottom: 12 }}>Bedside Transfusion &amp; Return Log</h2>
        <div className="table-wrap" style={{ marginBottom: 16 }}>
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
              {transfusions.length === 0 ? (
                <tr>
                  <td colSpan={6} style={{ textAlign: 'center', color: '#64748b' }}>
                    No transfusion monitoring entries recorded yet.
                  </td>
                </tr>
              ) : (
                transfusions.map(t => (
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

        <h3 style={{ marginBottom: 8 }}>Unused Blood Returns ({returnsList.length})</h3>
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Return ID</th>
                <th>Issue / Bag</th>
                <th>Patient</th>
                <th>Seal / Temp Evidence</th>
                <th>Assessment Decision</th>
                <th>IP Charge Cancelled?</th>
              </tr>
            </thead>
            <tbody>
              {returnsList.length === 0 ? (
                <tr>
                  <td colSpan={6} style={{ textAlign: 'center', color: '#64748b' }}>
                    No unused blood returns logged.
                  </td>
                </tr>
              ) : (
                returnsList.map(rt => (
                  <tr key={rt.id}>
                    <td><strong>{rt.returnCode}</strong></td>
                    <td>{rt.issueCode} · {rt.componentBagNumber}</td>
                    <td>{rt.patientName}</td>
                    <td style={{ fontSize: 12 }}>
                      {rt.bagSealCondition} · {rt.storageTempEvidence || '—'}
                    </td>
                    <td>{rt.assessmentDecision}</td>
                    <td>{rt.chargeCancelled ? 'Yes' : 'No'}</td>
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
