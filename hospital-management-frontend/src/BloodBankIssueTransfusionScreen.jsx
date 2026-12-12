import React, { useEffect, useMemo, useState } from 'react';
import { jsPDF } from 'jspdf';
import { PackageCheck, Printer, RefreshCw, RotateCcw } from 'lucide-react';
import {
  createBloodBankIssue,
  createBloodBankReturn,
  getBillingServices,
  getBloodBankCrossmatches,
  getBloodBankIssues,
  getBloodBankReturns
} from './api';
import { extractErrorMessage } from './opUtils';
import PaginationBar, { usePagination } from './PaginationBar';
import { applyPageFooters, getPrintConfig } from './pdfReportUtils';

function printIssueTagPdf(issue) {
  const doc = new jsPDF({ orientation: 'portrait', unit: 'mm', format: 'a4' });
  doc.setFont('helvetica', 'bold');
  doc.setFontSize(12);
  doc.setTextColor(185, 28, 28);
  doc.text('BLOOD CENTRE COMPATIBILITY & ISSUE TAG', 10, 14);

  doc.setDrawColor(185, 28, 28);
  doc.line(10, 17, doc.internal.pageSize.getWidth() - 10, 17);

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
  applyPageFooters(doc, getPrintConfig({ paperSize: 'A4' }), 'BLOOD CENTRE COMPATIBILITY & ISSUE TAG', { marginX: 10 });
  doc.save(`${(issue.issueCode || 'blood-issue-tag').toLowerCase()}.pdf`);
}

export default function BloodBankIssueTransfusionScreen({
  canIssueReturn = false
}) {
  const [crossmatches, setCrossmatches] = useState([]);
  const [issues, setIssues] = useState([]);
  const [returnsList, setReturnsList] = useState([]);
  const [services, setServices] = useState([]);
  const [loading, setLoading] = useState(false);
  const [notice, setNotice] = useState({ type: '', text: '' });
  const issuesPag = usePagination(issues, 10);
  const returnsPag = usePagination(returnsList, 10);

  const [issueForm, setIssueForm] = useState({
    crossmatchId: '',
    receivedBy: '',
    postToBilling: true,
    billingServiceId: ''
  });
  const [savingIssue, setSavingIssue] = useState(false);

  const [retForm, setRetForm] = useState({
    issueId: '',
    returnedBy: '',
    reasonForReturn: '',
    bagSealCondition: '',
    storageTempEvidence: '',
    transportConditions: '',
    returnRemarks: '',
    assessmentDecision: '',
    cancelPostedIpCharge: true
  });
  const [savingRet, setSavingRet] = useState(false);

  const loadAll = async () => {
    setLoading(true);
    try {
      const [xmRes, issRes, retRes, svcRes] = await Promise.all([
        getBloodBankCrossmatches({ status: 'RESERVED' }),
        getBloodBankIssues({}),
        getBloodBankReturns({}),
        getBillingServices({ active: true, size: 200 }).catch(() => ({ data: { content: [] } }))
      ]);
      setCrossmatches(xmRes.data || []);
      setIssues(issRes.data || []);
      setReturnsList(retRes.data || []);
      const svcRows = Array.isArray(svcRes.data) ? svcRes.data : svcRes.data?.content || [];
      setServices(svcRows);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load blood issue & return data.') });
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
                <option value="">-- Select Bag Seal Condition --</option>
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
                placeholder="e.g. Maintained 2-6°C within 30 mins"
              />
            </div>
            <div className="field">
              <label>Transport Conditions</label>
              <input
                value={retForm.transportConditions}
                onChange={e => setRetForm({ ...retForm, transportConditions: e.target.value })}
                placeholder="e.g. Insulated blood transport box"
              />
            </div>
            <div className="field">
              <label>Reason for Return</label>
              <input
                value={retForm.reasonForReturn}
                onChange={e => setRetForm({ ...retForm, reasonForReturn: e.target.value })}
                placeholder="Reason for return"
              />
            </div>
            <div className="field">
              <label>Assessment Decision *</label>
              <select
                required
                value={retForm.assessmentDecision}
                onChange={e => setRetForm({ ...retForm, assessmentDecision: e.target.value })}
              >
                <option value="">-- Select Assessment Decision --</option>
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
                issuesPag.pagedItems.map(i => (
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
        <PaginationBar {...issuesPag.paginationProps} />
      </div>

      <div className="card search-card">
        <h2 style={{ marginBottom: 12 }}>Unused Blood Returns ({returnsList.length})</h2>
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
                returnsPag.pagedItems.map(rt => (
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
        <PaginationBar {...returnsPag.paginationProps} />
      </div>
    </div>
  );
}
