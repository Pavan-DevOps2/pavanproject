import React, { useCallback, useEffect, useRef, useState } from 'react';
import { jsPDF } from 'jspdf';
import {
  CheckCircle2,
  ClipboardCheck,
  FileCheck2,
  Lock,
  Printer,
  RotateCcw,
  Save,
  Search
} from 'lucide-react';
import {
  finalizeIpDischargeSummary,
  getIpDischargeSummary,
  getIpDischargeWorklist,
  saveIpDischargeSummary
} from './api';
import DateInput from './DateInput';
import PaginationBar from './PaginationBar';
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

function toLocalIsoDate(date) {
  const y = date.getFullYear();
  const m = String(date.getMonth() + 1).padStart(2, '0');
  const d = String(date.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
}

function getLast30DaysRange() {
  const today = new Date();
  const start = new Date(today);
  start.setDate(today.getDate() - 30);
  return {
    fromDate: toLocalIsoDate(start),
    toDate: toLocalIsoDate(today)
  };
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
  doc.text('HEALTH MANAGEMENT INFORMATION SYSTEM (HMIS)', marginX, y);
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
  const [searchInput, setSearchInput] = useState('');
  const [debouncedQuery, setDebouncedQuery] = useState('');
  const [admissionStatus, setAdmissionStatus] = useState('ADMITTED');
  const [summaryStatus, setSummaryStatus] = useState('ALL');
  const [fromDate, setFromDate] = useState('');
  const [toDate, setToDate] = useState('');
  const [autoDateHint, setAutoDateHint] = useState(false);
  const [page, setPage] = useState(1);
  const [size, setSize] = useState(20);
  const [worklist, setWorklist] = useState([]);
  const [totalElements, setTotalElements] = useState(0);
  const [listLoading, setListLoading] = useState(false);
  const [listError, setListError] = useState('');
  const [listErrorSeq, setListErrorSeq] = useState(0);

  const [selectedRecord, setSelectedRecord] = useState(null);
  const [openSeq, setOpenSeq] = useState(0);
  const [form, setForm] = useState(() => blankSummary(preselectedIpid));
  const [dischargeNow, setDischargeNow] = useState(true);
  const [bedNextStatus, setBedNextStatus] = useState('CLEANING');
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState('');
  const [isError, setIsError] = useState(false);
  const [errorSeq, setErrorSeq] = useState(0);

  const formRef = useRef(null);
  const noticeRef = useRef(null);
  const listErrorRef = useRef(null);

  const showErrorNotice = msg => {
    setIsError(true);
    setNotice(msg);
    setErrorSeq(s => s + 1);
  };

  const showListError = msg => {
    setListError(msg);
    setListErrorSeq(s => s + 1);
  };

  useEffect(() => {
    if (openSeq > 0 && formRef.current) {
      formRef.current.scrollIntoView({ behavior: 'smooth', block: 'start' });
    }
  }, [openSeq]);

  useEffect(() => {
    if (isError && notice && noticeRef.current) {
      noticeRef.current.scrollIntoView({ behavior: 'smooth', block: 'center' });
    }
  }, [isError, notice, errorSeq]);

  useEffect(() => {
    if (listError && listErrorRef.current) {
      listErrorRef.current.scrollIntoView({ behavior: 'smooth', block: 'center' });
    }
  }, [listError, listErrorSeq]);

  useEffect(() => {
    const timer = setTimeout(() => {
      setDebouncedQuery(prev => {
        if (prev !== searchInput) {
          setPage(1);
        }
        return searchInput;
      });
    }, 300);
    return () => clearTimeout(timer);
  }, [searchInput]);

  const loadWorklist = useCallback(async () => {
    if (fromDate && toDate && fromDate > toDate) {
      showListError('Date From cannot be after Date To.');
      setWorklist([]);
      setTotalElements(0);
      return;
    }

    setListLoading(true);
    setListError('');
    try {
      const params = {
        query: debouncedQuery.trim(),
        admissionStatus,
        summaryStatus,
        page: page - 1,
        size
      };
      if (fromDate) params.fromDate = fromDate;
      if (toDate) params.toDate = toDate;

      const { data } = await getIpDischargeWorklist(params);
      setWorklist(data?.items || []);
      setTotalElements(data?.totalElements ?? 0);
    } catch (err) {
      showListError(extractErrorMessage(err, 'Failed to load discharge summary worklist.'));
      setWorklist([]);
      setTotalElements(0);
    } finally {
      setListLoading(false);
    }
  }, [debouncedQuery, admissionStatus, summaryStatus, fromDate, toDate, page, size]);

  useEffect(() => {
    loadWorklist();
  }, [loadWorklist]);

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
      setOpenSeq(s => s + 1);
    } catch (err) {
      showErrorNotice(extractErrorMessage(err, 'Failed to load discharge summary.'));
    }
  };

  useEffect(() => {
    if (preselectedIpid) {
      loadByIpid(preselectedIpid);
    }
  }, [preselectedIpid]);

  const handleAdmissionStatusChange = nextStatus => {
    setAdmissionStatus(nextStatus);
    setPage(1);
    if ((nextStatus === 'DISCHARGED' || nextStatus === 'ALL') && !fromDate && !toDate) {
      const range = getLast30DaysRange();
      setFromDate(range.fromDate);
      setToDate(range.toDate);
      setAutoDateHint(true);
    } else if (nextStatus === 'ADMITTED' && autoDateHint) {
      setFromDate('');
      setToDate('');
      setAutoDateHint(false);
    }
  };

  const handleResetFilters = () => {
    setSearchInput('');
    setDebouncedQuery('');
    setAdmissionStatus('ADMITTED');
    setSummaryStatus('ALL');
    setFromDate('');
    setToDate('');
    setAutoDateHint(false);
    setPage(1);
    setSize(20);
  };

  const handleSearchSubmit = e => {
    e.preventDefault();
    if (debouncedQuery !== searchInput) {
      setDebouncedQuery(searchInput);
      setPage(1);
    } else {
      loadWorklist();
    }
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
      loadWorklist();
    } catch (err) {
      showErrorNotice(extractErrorMessage(err, 'Failed to save discharge summary.'));
    } finally {
      setBusy(false);
    }
  };

  const handleFinalize = async () => {
    if (!form.ipid) return;
    const missingClearances = [];
    if (!form.nursingCleared) missingClearances.push('Nursing Cleared');
    if (!form.billingCleared) missingClearances.push('Billing Cleared');
    if (!form.pharmacyCleared) missingClearances.push('Pharmacy Cleared');
    if (missingClearances.length > 0) {
      showErrorNotice(
        `${missingClearances.join(', ')} ${missingClearances.length === 1 ? 'is' : 'are'} mandatory before finalizing discharge summary.`
      );
      return;
    }
    if (!(form.finalDiagnosis || '').trim()) {
      showErrorNotice('Final diagnosis is required before finalizing discharge summary.');
      return;
    }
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
      loadWorklist();
      if (shouldDischarge && onDischarged) {
        onDischarged(data);
      }
    } catch (err) {
      showErrorNotice(extractErrorMessage(err, 'Unable to finalize discharge summary.'));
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

        <form onSubmit={handleSearchSubmit}>
          <div className="searchbar">
            <input
              value={searchInput}
              onChange={e => setSearchInput(e.target.value)}
              placeholder="Search by IPID, PMRN, Patient Name, Doctor, Mobile, or Summary Code..."
            />
            <select
              aria-label="Admission Status"
              value={admissionStatus}
              onChange={e => handleAdmissionStatusChange(e.target.value)}
              style={{ maxWidth: 190 }}
            >
              <option value="ADMITTED">Currently Admitted</option>
              <option value="DISCHARGED">Discharged</option>
              <option value="ALL">All Admissions</option>
            </select>
            <select
              aria-label="Summary Status"
              value={summaryStatus}
              onChange={e => {
                setSummaryStatus(e.target.value);
                setPage(1);
              }}
              style={{ maxWidth: 200 }}
            >
              <option value="ALL">All Summary Statuses</option>
              <option value="NOT_STARTED">Not Started</option>
              <option value="DRAFT">Draft</option>
              <option value="READY_FOR_DISCHARGE">Ready For Discharge</option>
              <option value="FINALIZED">Finalized</option>
            </select>
            <button type="submit" className="btn primary">
              <Search size={15} /> Search
            </button>
            <button type="button" className="btn outline" onClick={handleResetFilters}>
              <RotateCcw size={15} /> Reset
            </button>
          </div>

          <div
            style={{
              display: 'grid',
              gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 220px))',
              gap: 12,
              marginTop: 10,
              alignItems: 'end'
            }}
          >
            <div className="field">
              <label>Date From</label>
              <DateInput
                value={fromDate}
                onChange={next => {
                  setFromDate(next);
                  setAutoDateHint(false);
                  setPage(1);
                }}
              />
            </div>
            <div className="field">
              <label>Date To</label>
              <DateInput
                value={toDate}
                onChange={next => {
                  setToDate(next);
                  setAutoDateHint(false);
                  setPage(1);
                }}
              />
            </div>
          </div>
        </form>

        {autoDateHint && (
          <div style={{ marginTop: 8, fontSize: 12, color: '#0f766e' }}>
            Showing the last 30 days by default for Discharged / All admissions. Adjust Date From /
            Date To to view older records.
          </div>
        )}

        {listError && (
          <div ref={listErrorRef} className="notice error" style={{ marginTop: 10 }}>
            {listError}
          </div>
        )}

        <div className="table-wrap" style={{ marginTop: 12 }}>
          <table className="data-table">
            <thead>
              <tr>
                <th>IPID</th>
                <th>Patient</th>
                <th>Ward / Bed</th>
                <th>Doctor</th>
                <th>Admit / Discharge</th>
                <th>Admission</th>
                <th>Summary Status</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {listLoading ? (
                <tr>
                  <td colSpan={8} className="empty">
                    Loading discharge summary worklist...
                  </td>
                </tr>
              ) : worklist.length === 0 ? (
                <tr>
                  <td colSpan={8} className="empty">
                    No matching admissions found.
                  </td>
                </tr>
              ) : (
                worklist.map(row => (
                  <tr
                    key={row.admissionId}
                    className={selectedRecord?.ipid === row.ipid ? 'row-selected' : ''}
                  >
                    <td>
                      <b>{row.ipid}</b>
                      {row.summaryCode && (
                        <div>
                          <small>{row.summaryCode}</small>
                        </div>
                      )}
                    </td>
                    <td>
                      {row.patientName} <small>({row.pmrn})</small>
                    </td>
                    <td>
                      {row.wardName} / {row.bedNumber}
                    </td>
                    <td>{row.doctor}</td>
                    <td>
                      <div>{formatDt(row.admitDateTime)}</div>
                      {row.dischargeDateTime && (
                        <small>Discharged: {formatDt(row.dischargeDateTime)}</small>
                      )}
                    </td>
                    <td>
                      <span
                        className={`pill ${row.admissionStatus === 'ADMITTED' ? 'green' : ''}`}
                      >
                        {row.admissionStatus}
                      </span>
                    </td>
                    <td>{row.summaryStatus || 'NOT_STARTED'}</td>
                    <td>
                      <button
                        type="button"
                        className="btn outline btn-sm"
                        onClick={() => loadByIpid(row.ipid)}
                      >
                        Open
                      </button>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>

        <PaginationBar
          totalItems={totalElements}
          currentPage={page}
          pageSize={size}
          onPageChange={setPage}
          onPageSizeChange={nextSize => {
            setSize(nextSize);
            setPage(1);
          }}
          pageSizeOptions={[10, 20, 50]}
        />
      </div>

      {notice && (
        <div ref={noticeRef} className={`notice ${isError ? 'error' : 'success'}`}>
          {notice}
        </div>
      )}

      {selectedRecord && (
        <form ref={formRef} className="card form-card" onSubmit={handleSave}>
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
                  Nursing Cleared <span style={{ color: '#dc2626' }}>*</span>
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
                  Billing Cleared <span style={{ color: '#dc2626' }}>*</span>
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
                <span>
                  Pharmacy Cleared <span style={{ color: '#dc2626' }}>*</span>
                </span>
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
