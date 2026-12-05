import React, { useEffect, useState } from 'react';
import { jsPDF } from 'jspdf';
import {
  CheckCircle2,
  ClipboardCheck,
  FileCheck2,
  Lock,
  Printer,
  Save,
  Search
} from 'lucide-react';
import {
  finalizeIpDischargeSummary,
  getIpDischargeSummary,
  saveIpDischargeSummary,
  searchIpAdmissions,
  searchIpDischargeSummaries
} from './api';
import { extractErrorMessage } from './opUtils';

const CONDITIONS = ['IMPROVED', 'STABLE', 'RECOVERED', 'REFERRED', 'DAMA', 'LAMA', 'EXPIRED'];
const DISCHARGE_TYPES = ['NORMAL', 'DAMA', 'LAMA', 'TRANSFER_OUT', 'EXPIRED'];
const BED_RELEASE_MODES = [
  { value: 'CLEANING', label: 'Send Bed to Cleaning (Recommended)' },
  { value: 'TO_BE_AVAILABLE', label: 'Mark Bed To Be Available' },
  { value: 'AVAILABLE', label: 'Mark Bed Available Immediately' }
];

const blankSummary = ipid => ({
  ipid: ipid || '',
  admissionDiagnosis: '',
  finalDiagnosis: '',
  hospitalCourse: '',
  proceduresPerformed: '',
  conditionOnDischarge: 'STABLE',
  dischargeType: 'NORMAL',
  dischargeMedications: '',
  dietAndActivityAdvice: '',
  followUpDate: '',
  followUpInstructions: '',
  nursingCleared: false,
  billingCleared: false,
  pharmacyCleared: false,
  remarks: ''
});

function formatDt(dt) {
  if (!dt) return '-';
  return new Date(dt).toLocaleString('en-IN');
}

function printSummaryPdf(summary) {
  const doc = new jsPDF({ orientation: 'portrait', unit: 'mm', format: 'a4' });
  const pageWidth = doc.internal.pageSize.getWidth();
  const marginX = 14;
  const maxWidth = pageWidth - marginX * 2;
  let y = 16;

  doc.setFont('helvetica', 'bold');
  doc.setFontSize(10);
  doc.setTextColor(13, 148, 136);
  doc.text('HOSPITAL MANAGEMENT SYSTEM', marginX, y);
  doc.setFont('helvetica', 'normal');
  doc.setFontSize(8.5);
  doc.setTextColor(100, 116, 139);
  doc.text(`Printed: ${new Date().toLocaleString('en-IN')}`, pageWidth - marginX, y, {
    align: 'right'
  });

  y += 7;
  doc.setFont('helvetica', 'bold');
  doc.setFontSize(15);
  doc.setTextColor(16, 42, 67);
  doc.text('INPATIENT DISCHARGE SUMMARY', marginX, y);

  y += 5;
  doc.setFont('helvetica', 'normal');
  doc.setFontSize(9.5);
  doc.text(
    `Summary No: ${summary.summaryCode || 'DRAFT'}   |   Status: ${summary.status || 'DRAFT'}`,
    marginX,
    y
  );

  y += 4;
  doc.setDrawColor(203, 213, 225);
  doc.line(marginX, y, pageWidth - marginX, y);

  const infoLines = [
    `Patient: ${summary.patientName || '-'} (${summary.age || '-'} / ${summary.gender || '-'})   |   PMRN: ${summary.pmrn || '-'}`,
    `IPID: ${summary.ipid}   |   Ward / Bed: ${summary.wardName || '-'} / ${summary.bedNumber || '-'} (${summary.bedType || '-'})`,
    `Consultant: ${summary.doctor || '-'} (${summary.specialization || '-'})`,
    `Admitted: ${formatDt(summary.admitDateTime)}   |   Discharged: ${formatDt(summary.dischargeDateTime)}`,
    `Condition: ${summary.conditionOnDischarge || '-'}   |   Discharge Type: ${summary.dischargeType || '-'}`
  ];

  y += 6;
  doc.setFontSize(9.5);
  doc.setTextColor(30, 41, 59);
  for (const line of infoLines) {
    const wrapped = doc.splitTextToSize(line, maxWidth);
    doc.text(wrapped, marginX, y);
    y += wrapped.length * 4.8;
  }

  const addSection = (title, body) => {
    if (y > 260) {
      doc.addPage();
      y = 16;
    }
    y += 3;
    doc.setFont('helvetica', 'bold');
    doc.setFontSize(10);
    doc.setTextColor(13, 148, 136);
    doc.text(title, marginX, y);
    y += 4.5;
    doc.setFont('helvetica', 'normal');
    doc.setFontSize(9.5);
    doc.setTextColor(30, 41, 59);
    const wrapped = doc.splitTextToSize(body || '-', maxWidth);
    doc.text(wrapped, marginX, y);
    y += wrapped.length * 4.6 + 2;
  };

  addSection('Admission Diagnosis', summary.admissionDiagnosis);
  addSection('Final Diagnosis', summary.finalDiagnosis);
  addSection('Hospital Course & Clinical Findings', summary.hospitalCourse);
  addSection('Procedures Performed', summary.proceduresPerformed);
  addSection('Discharge Medications', summary.dischargeMedications);
  addSection('Diet & Activity Advice', summary.dietAndActivityAdvice);
  addSection(
    'Follow-Up Instructions',
    `${summary.followUpDate ? `Next Visit: ${summary.followUpDate}\n` : ''}${summary.followUpInstructions || ''}`
  );
  addSection(
    'Clearances',
    `Nursing: ${summary.nursingCleared ? 'Cleared' : 'Pending'}   |   Billing: ${summary.billingCleared ? 'Cleared' : 'Pending'}   |   Pharmacy: ${summary.pharmacyCleared ? 'Cleared' : 'Pending'}`
  );

  doc.save(`${summary.ipid}_Discharge_Summary.pdf`);
}

export default function IpDischargeSummaryScreen({ preselectedIpid = '', onDischarged }) {
  const [searchQuery, setSearchQuery] = useState('');
  const [admissions, setAdmissions] = useState([]);
  const [recentSummaries, setRecentSummaries] = useState([]);
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [selectedRecord, setSelectedRecord] = useState(null);
  const [form, setForm] = useState(() => blankSummary(preselectedIpid));
  const [dischargeNow, setDischargeNow] = useState(true);
  const [bedNextStatus, setBedNextStatus] = useState('CLEANING');
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState('');
  const [isError, setIsError] = useState(false);

  const loadAdmissions = async (q = searchQuery) => {
    try {
      const { data } = await searchIpAdmissions(q, 'ALL');
      setAdmissions(
        (data || []).filter(a => a.status === 'ADMITTED' || a.status === 'DISCHARGED').slice(0, 25)
      );
    } catch {
      setAdmissions([]);
    }
  };

  const loadRecentSummaries = async (q = searchQuery, st = statusFilter) => {
    try {
      const { data } = await searchIpDischargeSummaries(q, st);
      setRecentSummaries(data || []);
    } catch {
      setRecentSummaries([]);
    }
  };

  const loadByIpid = async ipid => {
    if (!ipid) return;
    setNotice('');
    setIsError(false);
    try {
      const { data } = await getIpDischargeSummary(ipid.trim());
      setSelectedRecord(data);
      setForm({
        ipid: data.ipid,
        admissionDiagnosis: data.admissionDiagnosis || '',
        finalDiagnosis: data.finalDiagnosis || '',
        hospitalCourse: data.hospitalCourse || '',
        proceduresPerformed: data.proceduresPerformed || '',
        conditionOnDischarge: data.conditionOnDischarge || 'STABLE',
        dischargeType: data.dischargeType || 'NORMAL',
        dischargeMedications: data.dischargeMedications || '',
        dietAndActivityAdvice: data.dietAndActivityAdvice || '',
        followUpDate: data.followUpDate || '',
        followUpInstructions: data.followUpInstructions || '',
        nursingCleared: Boolean(data.nursingCleared),
        billingCleared: Boolean(data.billingCleared),
        pharmacyCleared: Boolean(data.pharmacyCleared),
        remarks: data.remarks || ''
      });
      setDischargeNow(data.admissionStatus === 'ADMITTED');
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to load discharge summary.'));
    }
  };

  useEffect(() => {
    loadAdmissions('');
    loadRecentSummaries('', 'ALL');
  }, []);

  useEffect(() => {
    if (preselectedIpid) {
      loadByIpid(preselectedIpid);
    }
  }, [preselectedIpid]);

  const handleSearchSubmit = e => {
    e.preventDefault();
    loadAdmissions(searchQuery);
    loadRecentSummaries(searchQuery, statusFilter);
  };

  const handleSave = async e => {
    e.preventDefault();
    if (!form.ipid) return;
    setBusy(true);
    setNotice('');
    setIsError(false);
    try {
      const payload = {
        ...form,
        followUpDate: form.followUpDate || null
      };
      const { data } = await saveIpDischargeSummary(payload);
      setSelectedRecord(data);
      setNotice(`Saved draft ${data.summaryCode} (${data.status}).`);
      loadRecentSummaries(searchQuery, statusFilter);
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to save discharge summary.'));
    } finally {
      setBusy(false);
    }
  };

  const handleFinalize = async () => {
    if (!form.ipid) return;
    setBusy(true);
    setNotice('');
    setIsError(false);
    try {
      const shouldDischarge =
        dischargeNow && selectedRecord?.admissionStatus === 'ADMITTED';
      const { data: saved } = await saveIpDischargeSummary({
        ...form,
        followUpDate: form.followUpDate || null
      });
      const { data } = await finalizeIpDischargeSummary(
        saved.ipid,
        shouldDischarge,
        bedNextStatus
      );
      setSelectedRecord(data);
      setNotice(
        shouldDischarge
          ? `Finalized ${data.summaryCode} and discharged ${data.ipid} (bed set to ${bedNextStatus}).`
          : `Finalized discharge summary ${data.summaryCode}.`
      );
      loadAdmissions(searchQuery);
      loadRecentSummaries(searchQuery, statusFilter);
      if (shouldDischarge && onDischarged) {
        onDischarged(data);
      }
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Unable to finalize discharge summary.'));
    } finally {
      setBusy(false);
    }
  };

  const locked = selectedRecord?.status === 'FINALIZED';

  return (
    <div className="old-reg-stack">
      <div className="card search-card">
        <div className="section-title" style={{ marginTop: 0 }}>
          <div className="section-icon">
            <ClipboardCheck size={18} />
          </div>
          <div>
            <h2>Discharge Summary &amp; Clearance</h2>
            <p>
              Select an admitted or discharged inpatient to complete clearance checks, clinical
              summary, and discharge.
            </p>
          </div>
        </div>

        <form className="searchbar" onSubmit={handleSearchSubmit}>
          <input
            value={searchQuery}
            onChange={e => setSearchQuery(e.target.value)}
            placeholder="Search by IPID, PMRN, Patient Name, or Doctor..."
          />
          <select
            value={statusFilter}
            onChange={e => {
              setStatusFilter(e.target.value);
              loadRecentSummaries(searchQuery, e.target.value);
            }}
            style={{ maxWidth: 190 }}
          >
            <option value="ALL">All Summary Statuses</option>
            <option value="DRAFT">Draft</option>
            <option value="READY_FOR_DISCHARGE">Ready For Discharge</option>
            <option value="FINALIZED">Finalized</option>
          </select>
          <button type="submit" className="btn primary">
            <Search size={15} /> Search
          </button>
        </form>

        <div className="table-wrap" style={{ marginTop: 12, maxHeight: 220, overflowY: 'auto' }}>
          <table className="data-table">
            <thead>
              <tr>
                <th>IPID</th>
                <th>Patient</th>
                <th>Ward / Bed</th>
                <th>Doctor</th>
                <th>Admission</th>
                <th>Summary Status</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {admissions.length === 0 ? (
                <tr>
                  <td colSpan={7} className="empty">
                    No matching admissions found.
                  </td>
                </tr>
              ) : (
                admissions.map(adm => {
                  const matchSummary = recentSummaries.find(s => s.ipid === adm.ipid);
                  return (
                    <tr
                      key={adm.id}
                      className={selectedRecord?.ipid === adm.ipid ? 'row-selected' : ''}
                    >
                      <td>
                        <b>{adm.ipid}</b>
                      </td>
                      <td>
                        {adm.patientName} <small>({adm.pmrn})</small>
                      </td>
                      <td>
                        {adm.wardName} / {adm.bedNumber}
                      </td>
                      <td>{adm.doctor}</td>
                      <td>
                        <span className={`pill ${adm.status === 'ADMITTED' ? 'green' : ''}`}>
                          {adm.status}
                        </span>
                      </td>
                      <td>{matchSummary ? matchSummary.status : 'NOT_STARTED'}</td>
                      <td>
                        <button
                          type="button"
                          className="btn outline btn-sm"
                          onClick={() => loadByIpid(adm.ipid)}
                        >
                          Open
                        </button>
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>
      </div>

      {notice && <div className={`notice ${isError ? 'error' : 'success'}`}>{notice}</div>}

      {selectedRecord && (
        <form className="card form-card" onSubmit={handleSave}>
          <div className="saved-ticket" style={{ marginBottom: 16 }}>
            <div>
              <strong>
                {selectedRecord.patientName} · {selectedRecord.ipid}
              </strong>
              <small style={{ display: 'block', marginTop: 4 }}>
                PMRN: {selectedRecord.pmrn} · {selectedRecord.wardName} /{' '}
                {selectedRecord.bedNumber} · Dr. {selectedRecord.doctor} · Admission:{' '}
                <b>{selectedRecord.admissionStatus}</b>
                {selectedRecord.summaryCode ? ` · Summary: ${selectedRecord.summaryCode}` : ''}
              </small>
            </div>
            <div className="row-actions">
              <span
                className={`pill ${selectedRecord.status === 'FINALIZED' ? 'green' : ''}`}
                style={{ fontWeight: 700 }}
              >
                {selectedRecord.status}
              </span>
              <button
                type="button"
                className="btn outline btn-sm"
                onClick={() => printSummaryPdf(selectedRecord)}
              >
                <Printer size={14} /> Print PDF
              </button>
            </div>
          </div>

          <div
            style={{
              background: '#f8fafc',
              border: '1px solid #e2e8f0',
              borderRadius: 10,
              padding: 14,
              marginBottom: 18
            }}
          >
            <div
              style={{
                display: 'flex',
                justifyContent: 'space-between',
                alignItems: 'center',
                flexWrap: 'wrap',
                gap: 10,
                marginBottom: 10
              }}
            >
              <strong>Discharge Clearance Checklist</strong>
              <span style={{ fontSize: 12, color: '#475569' }}>
                IP Billing Check:{' '}
                {selectedRecord.finalBillSettled ? (
                  <b style={{ color: '#0f766e' }}>
                    Final Bill Settled ({selectedRecord.latestFinalBillNo})
                  </b>
                ) : (
                  <b style={{ color: '#b45309' }}>
                    {selectedRecord.unbilledChargesCount} Unbilled Charges
                    {selectedRecord.latestFinalBillNo
                      ? ` · Bill ${selectedRecord.latestFinalBillNo} Due: ₹${selectedRecord.latestFinalBillDue}`
                      : ' · No Final Bill yet'}
                  </b>
                )}
              </span>
            </div>

            <div style={{ display: 'flex', gap: 20, flexWrap: 'wrap' }}>
              <label className="check-pill">
                <input
                  type="checkbox"
                  disabled={locked}
                  checked={form.nursingCleared}
                  onChange={e => setForm(f => ({ ...f, nursingCleared: e.target.checked }))}
                />
                <span>
                  Nursing Cleared
                  {selectedRecord.nursingClearedBy ? ` (${selectedRecord.nursingClearedBy})` : ''}
                </span>
              </label>

              <label className="check-pill">
                <input
                  type="checkbox"
                  disabled={locked}
                  checked={form.billingCleared}
                  onChange={e => setForm(f => ({ ...f, billingCleared: e.target.checked }))}
                />
                <span>
                  Billing Cleared
                  {selectedRecord.billingClearedBy ? ` (${selectedRecord.billingClearedBy})` : ''}
                </span>
              </label>

              <label className="check-pill">
                <input
                  type="checkbox"
                  disabled={locked}
                  checked={form.pharmacyCleared}
                  onChange={e => setForm(f => ({ ...f, pharmacyCleared: e.target.checked }))}
                />
                <span>Pharmacy Cleared</span>
              </label>
            </div>
          </div>

          <div className="four-col-grid">
            <div className="field">
              <label>Condition on Discharge</label>
              <select
                disabled={locked}
                value={form.conditionOnDischarge}
                onChange={e => setForm(f => ({ ...f, conditionOnDischarge: e.target.value }))}
              >
                {CONDITIONS.map(c => (
                  <option key={c} value={c}>
                    {c}
                  </option>
                ))}
              </select>
            </div>

            <div className="field">
              <label>Discharge Type</label>
              <select
                disabled={locked}
                value={form.dischargeType}
                onChange={e => setForm(f => ({ ...f, dischargeType: e.target.value }))}
              >
                {DISCHARGE_TYPES.map(t => (
                  <option key={t} value={t}>
                    {t}
                  </option>
                ))}
              </select>
            </div>

            <div className="field">
              <label>Follow-Up Date</label>
              <input
                type="date"
                disabled={locked}
                value={form.followUpDate}
                onChange={e => setForm(f => ({ ...f, followUpDate: e.target.value }))}
              />
            </div>

            <div className="field">
              <label>Remarks</label>
              <input
                disabled={locked}
                value={form.remarks}
                onChange={e => setForm(f => ({ ...f, remarks: e.target.value }))}
                placeholder="Administrative / ward remarks"
              />
            </div>
          </div>

          <div className="form-grid" style={{ marginBottom: 16 }}>
            <div className="field">
              <label>Admission Diagnosis</label>
              <textarea
                rows={2}
                disabled={locked}
                value={form.admissionDiagnosis}
                onChange={e => setForm(f => ({ ...f, admissionDiagnosis: e.target.value }))}
                placeholder="Provisional diagnosis on admission"
              />
            </div>
            <div className="field">
              <label>
                Final Diagnosis <span style={{ color: '#dc2626' }}>*</span>
              </label>
              <textarea
                rows={2}
                disabled={locked}
                value={form.finalDiagnosis}
                onChange={e => setForm(f => ({ ...f, finalDiagnosis: e.target.value }))}
                placeholder="Confirmed final diagnosis (required to finalize)"
              />
            </div>
            <div className="field">
              <label>Hospital Course &amp; Findings</label>
              <textarea
                rows={3}
                disabled={locked}
                value={form.hospitalCourse}
                onChange={e => setForm(f => ({ ...f, hospitalCourse: e.target.value }))}
                placeholder="Summary of clinical progression and response to treatment"
              />
            </div>
            <div className="field">
              <label>Procedures Performed</label>
              <textarea
                rows={3}
                disabled={locked}
                value={form.proceduresPerformed}
                onChange={e => setForm(f => ({ ...f, proceduresPerformed: e.target.value }))}
                placeholder="Surgeries, bedside procedures, key investigations"
              />
            </div>
            <div className="field">
              <label>Discharge Medications</label>
              <textarea
                rows={3}
                disabled={locked}
                value={form.dischargeMedications}
                onChange={e => setForm(f => ({ ...f, dischargeMedications: e.target.value }))}
                placeholder="Take-home medications with dosage and duration"
              />
            </div>
            <div className="field">
              <label>Diet, Activity &amp; Follow-Up Advice</label>
              <textarea
                rows={3}
                disabled={locked}
                value={form.dietAndActivityAdvice}
                onChange={e => setForm(f => ({ ...f, dietAndActivityAdvice: e.target.value }))}
                placeholder="Dietary precautions, mobilization advice, red-flag signs"
              />
            </div>
          </div>

          <div className="field" style={{ marginBottom: 16 }}>
            <label>Follow-Up Instructions</label>
            <input
              disabled={locked}
              value={form.followUpInstructions}
              onChange={e => setForm(f => ({ ...f, followUpInstructions: e.target.value }))}
              placeholder="e.g., Review after 7 days in Medicine OPD with CBC report"
            />
          </div>

          {!locked && selectedRecord.admissionStatus === 'ADMITTED' && (
            <div
              style={{
                display: 'flex',
                alignItems: 'center',
                gap: 16,
                flexWrap: 'wrap',
                padding: '10px 14px',
                background: '#f0fdfa',
                border: '1px solid #99f6e4',
                borderRadius: 8,
                marginBottom: 16
              }}
            >
              <label className="check-pill">
                <input
                  type="checkbox"
                  checked={dischargeNow}
                  onChange={e => setDischargeNow(e.target.checked)}
                />
                <span>Also Discharge Patient &amp; Release Bed on Finalize</span>
              </label>
              {dischargeNow && (
                <select
                  value={bedNextStatus}
                  onChange={e => setBedNextStatus(e.target.value)}
                  style={{ maxWidth: 280 }}
                >
                  {BED_RELEASE_MODES.map(m => (
                    <option key={m.value} value={m.value}>
                      {m.label}
                    </option>
                  ))}
                </select>
              )}
            </div>
          )}

          <div className="actions">
            {!locked ? (
              <>
                <button type="submit" className="btn outline" disabled={busy}>
                  <Save size={15} /> Save Draft &amp; Clearances
                </button>
                <button
                  type="button"
                  className="btn primary"
                  disabled={busy}
                  onClick={handleFinalize}
                >
                  <FileCheck2 size={15} />{' '}
                  {dischargeNow && selectedRecord.admissionStatus === 'ADMITTED'
                    ? 'Finalize & Discharge Patient'
                    : 'Finalize Summary'}
                </button>
              </>
            ) : (
              <div style={{ display: 'flex', alignItems: 'center', gap: 8, color: '#0f766e' }}>
                <Lock size={15} />
                <span>
                  Finalized by <b>{selectedRecord.finalizedBy}</b> on{' '}
                  {formatDt(selectedRecord.finalizedAt)}
                </span>
                <CheckCircle2 size={15} />
              </div>
            )}
          </div>
        </form>
      )}
    </div>
  );
}
