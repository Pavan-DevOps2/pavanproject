import React, { useEffect, useMemo, useState } from 'react';
import {
  BedDouble,
  Layers,
  Printer,
  RotateCcw,
  Sparkles,
  UserCheck,
  Users
} from 'lucide-react';
import { generateBulkIpAdmissions, getBulkIpSummary, getModelCaseSheets } from './api';
import SpecializationSelector, { usePersistedSpecializations } from './SpecializationSelector';
import PaginationBar, { usePagination } from './PaginationBar';
import {
  extractErrorMessage,
  formatDateTimePayload,
  getCurrentDateTimeLocal
} from './opUtils';
import { exportIpAdmissionSlipPdf } from './pdfReportUtils';

export default function BulkIpRegistrationScreen() {
  const [summary, setSummary] = useState({
    totalEligibleMale: 0,
    totalEligibleFemale: 0,
    totalAvailableBeds: 0,
    departments: []
  });
  const [counts, setCounts] = useState({});
  const [caseSheets, setCaseSheets] = useState([]);
  const [selectedCaseSheets, setSelectedCaseSheets] = useState({});
  const [admitDateTime, setAdmitDateTime] = useState(getCurrentDateTimeLocal);
  const [maxDateTimeLocal, setMaxDateTimeLocal] = useState(getCurrentDateTimeLocal);
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState('');
  const [result, setResult] = useState(null);
  const admittedPag = usePagination(result?.admittedPatients || [], 10);

  const selectedAdmitDate = admitDateTime ? admitDateTime.slice(0, 10) : '';

  const loadSummary = (targetDate = selectedAdmitDate) => {
    getBulkIpSummary(targetDate ? { date: targetDate } : {})
      .then(({ data }) => {
        setSummary(data);
        setCounts(prev => {
          const next = { ...prev };
          for (const d of data.departments || []) {
            if (!next[d.department]) {
              next[d.department] = { maleCount: 0, femaleCount: 0 };
            }
          }
          return next;
        });
      })
      .catch(err => setNotice(extractErrorMessage(err, 'Failed to load Bulk IP summary.')));
  };

  useEffect(() => {
    loadSummary(selectedAdmitDate);
  }, [selectedAdmitDate]);

  useEffect(() => {
    getModelCaseSheets({ activeOnly: true })
      .then(({ data }) => setCaseSheets(data || []))
      .catch(() => {});
  }, []);

  useEffect(() => {
    const timer = setInterval(() => setMaxDateTimeLocal(getCurrentDateTimeLocal()), 30000);
    return () => clearInterval(timer);
  }, []);

  const handleAdmitDateTimeChange = rawValue => {
    const currentMax = getCurrentDateTimeLocal();
    setMaxDateTimeLocal(currentMax);
    if (rawValue && rawValue > currentMax) {
      setAdmitDateTime(currentMax);
      setResult(null);
      setNotice('Admission Date & Time cannot be in the future.');
      return;
    }
    setAdmitDateTime(rawValue);
  };

  const updateCount = (dept, field, raw) => {
    const val = Math.max(0, Math.min(500, Number.parseInt(raw || '0', 10) || 0));
    setCounts(prev => ({
      ...prev,
      [dept]: { ...(prev[dept] || { maleCount: 0, femaleCount: 0 }), [field]: val }
    }));
  };

  const deptRows = summary.departments || [];
  const allDeptNames = useMemo(() => deptRows.map(d => d.department), [deptRows]);
  const {
    hasSavedSelection,
    selectedSet,
    toggleSpec,
    selectAll,
    clearAll
  } = usePersistedSpecializations(allDeptNames, 'hms_bulk_ip_selected_specializations');
  const visibleDeptRows = useMemo(
    () => deptRows.filter(d => selectedSet.has(d.department)),
    [deptRows, selectedSet]
  );
  const totalMale = visibleDeptRows.reduce((s, d) => s + (counts[d.department]?.maleCount || 0), 0);
  const totalFemale = visibleDeptRows.reduce((s, d) => s + (counts[d.department]?.femaleCount || 0), 0);
  const grandTotal = totalMale + totalFemale;

  const resetCounts = () => {
    const reset = {};
    for (const d of deptRows) {
      reset[d.department] = { maleCount: 0, femaleCount: 0 };
    }
    setCounts(reset);
  };

  const handleClear = () => {
    resetCounts();
    setAdmitDateTime(getCurrentDateTimeLocal());
    setNotice('');
  };

  const handleSubmit = async e => {
    e.preventDefault();
    if (grandTotal <= 0) {
      setResult(null);
      setNotice('Enter at least 1 Male or Female count for any department.');
      return;
    }
    const currentMax = getCurrentDateTimeLocal();
    setMaxDateTimeLocal(currentMax);
    if (admitDateTime && admitDateTime > currentMax) {
      setResult(null);
      setAdmitDateTime(currentMax);
      setNotice('Admission Date & Time cannot be in the future.');
      return;
    }
    setBusy(true);
    setNotice('');
    try {
      const payload = {
        admitDateTime: formatDateTimePayload(admitDateTime),
        items: visibleDeptRows.map(d => ({
          department: d.department,
          maleCount: counts[d.department]?.maleCount || 0,
          femaleCount: counts[d.department]?.femaleCount || 0,
          modelCaseSheetId: selectedCaseSheets[d.department] ? Number(selectedCaseSheets[d.department]) : null
        }))
      };
      const { data } = await generateBulkIpAdmissions(payload);
      setResult(data);
      setNotice(
        `Admitted ${data.totalAdmitted} Bulk OP patients as Inpatients (${data.totalMaleAdmitted} Male, ${data.totalFemaleAdmitted} Female).`
      );
      resetCounts();
      loadSummary(selectedAdmitDate);
    } catch (err) {
      setNotice(extractErrorMessage(err, 'Failed to generate Bulk IP admissions.'));
    } finally {
      setBusy(false);
    }
  };

  const printSlip = target => {
    if (!target) return;
    exportIpAdmissionSlipPdf({
      admission: target,
      action: 'print',
      onPopupBlocked: msg => setNotice(msg)
    });
  };

  return (
    <div className="old-reg-stack">
      <div className="report-stats">
        <div className="stat">
          <div className="stat-icon blue">
            <Users />
          </div>
          <div>
            <small>Eligible Bulk OP Male</small>
            <strong>{summary.totalEligibleMale}</strong>
          </div>
        </div>
        <div className="stat">
          <div className="stat-icon green">
            <UserCheck />
          </div>
          <div>
            <small>Eligible Bulk OP Female</small>
            <strong>{summary.totalEligibleFemale}</strong>
          </div>
        </div>
        <div className="stat">
          <div className="stat-icon teal">
            <BedDouble />
          </div>
          <div>
            <small>Available IP Beds</small>
            <strong>{summary.totalAvailableBeds}</strong>
          </div>
        </div>
        <div className="stat">
          <div className="stat-icon purple">
            <Layers />
          </div>
          <div>
            <small>Pending Bulk IP Batch</small>
            <strong>{grandTotal}</strong>
          </div>
        </div>
      </div>

      <div className="card form-card">
        <div className="section-title">
          <div className="section-icon">
            <Sparkles size={18} />
          </div>
          <div>
            <h2>Bulk IP Registration (Bulk OP Patients Only)</h2>
            <p>
              Select Male and Female patient counts per Department. Only Bulk OP added patients
              (not already admitted) are admitted into available department beds.
            </p>
          </div>
        </div>

        {notice && <div className={`notice ${result && !notice.toLowerCase().includes('not enough') && !notice.toLowerCase().includes('failed') ? 'success' : ''}`}>{notice}</div>}

        <form onSubmit={handleSubmit}>
          <div className="form-grid" style={{ marginBottom: 16 }}>
            <div className="field">
              <label>Admission Date &amp; Time</label>
              <input
                type="datetime-local"
                max={maxDateTimeLocal}
                value={admitDateTime}
                onFocus={() => setMaxDateTimeLocal(getCurrentDateTimeLocal())}
                onChange={e => handleAdmitDateTimeChange(e.target.value)}
              />
            </div>
            <SpecializationSelector
              names={allDeptNames}
              selectedSet={selectedSet}
              hasSavedSelection={hasSavedSelection}
              onToggle={toggleSpec}
              onSelectAll={selectAll}
              onClearAll={clearAll}
              inGrid
            />
          </div>
          <div className="table-wrap">
            <table className="bulk-matrix">
              <thead>
                <tr>
                  <th>Department</th>
                  <th>Model Case Sheet (Treatment)</th>
                  <th>Available Beds</th>
                  <th>Male Patients</th>
                  <th>Female Patients</th>
                  <th>Total</th>
                </tr>
              </thead>
              <tbody>
                {visibleDeptRows.length === 0 ? (
                  <tr>
                    <td colSpan={6} className="empty">
                      No specialization selected. Click required departments above to enter counts.
                    </td>
                  </tr>
                ) : (
                visibleDeptRows.map(d => {
                  const row = counts[d.department] || { maleCount: 0, femaleCount: 0 };
                  const rowTotal = row.maleCount + row.femaleCount;
                  const deptSheets = caseSheets.filter(
                    cs => String(cs.specialization || '').toLowerCase() === String(d.department || '').toLowerCase()
                  );
                  return (
                    <tr key={d.department}>
                      <td>
                        <b>{d.department}</b>
                        {d.department === 'Pediatrics' && (
                          <small className="doc-list">Age limit: up to 14 years</small>
                        )}
                      </td>
                      <td>
                        <select
                          value={selectedCaseSheets[d.department] || ''}
                          onChange={e =>
                            setSelectedCaseSheets(prev => ({ ...prev, [d.department]: e.target.value }))
                          }
                          style={{ minWidth: 190 }}
                        >
                          <option value="">Auto-match by Dept / Age / Gender</option>
                          {deptSheets.map(cs => (
                            <option key={cs.id} value={cs.id}>
                              {cs.caseSheetCode} · {cs.diagnosisName} ({cs.minStayDays}-{cs.maxStayDays}d)
                            </option>
                          ))}
                        </select>
                      </td>
                      <td>
                        <b>{d.availableTotalBeds}</b>{' '}
                        <small>
                          ({d.availableMaleBeds} M · {d.availableFemaleBeds} F)
                        </small>
                      </td>
                      <td>
                        <input
                          type="number"
                          min="0"
                          max="500"
                          className="count-input"
                          value={row.maleCount}
                          onChange={e => updateCount(d.department, 'maleCount', e.target.value)}
                        />
                      </td>
                      <td>
                        <input
                          type="number"
                          min="0"
                          max="500"
                          className="count-input"
                          value={row.femaleCount}
                          onChange={e => updateCount(d.department, 'femaleCount', e.target.value)}
                        />
                      </td>
                      <td>
                        <span className="badge">{rowTotal}</span>
                      </td>
                    </tr>
                  );
                }))}
              </tbody>
              <tfoot>
                <tr className="matrix-total-row">
                  <td colSpan="3">
                    <b>Batch Totals</b>
                  </td>
                  <td>
                    <span className="badge reg-new">{totalMale} Male</span>
                  </td>
                  <td>
                    <span className="badge reg-old">{totalFemale} Female</span>
                  </td>
                  <td>
                    <b>{grandTotal}</b>
                  </td>
                </tr>
              </tfoot>
            </table>
          </div>

          <div className="form-actions" style={{ marginTop: 18 }}>
            <button type="button" className="btn light" onClick={handleClear}>
              <RotateCcw size={16} /> Clear counts
            </button>
            <button type="submit" className="btn primary" disabled={busy}>
              <Sparkles size={16} /> {busy ? 'Admitting...' : 'Generate Bulk IP Admissions'}
            </button>
          </div>
        </form>
      </div>

      {result && (
        <div className="card search-card">
          <div className="section-title">
            <div className="section-icon">
              <Users size={18} />
            </div>
            <div>
              <h2>Generated Bulk IP Admissions ({result.admittedPatients?.length || 0})</h2>
              <p>
                {result.totalMaleAdmitted} Male · {result.totalFemaleAdmitted} Female · Source:{' '}
                {result.dataSource}
              </p>
            </div>
          </div>

          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>IPID / OPID</th>
                  <th>UHID</th>
                  <th>Patient Name</th>
                  <th>Gender / Age</th>
                  <th>Department / Doctor</th>
                  <th>Ward / Bed</th>
                  <th>Status</th>
                  <th></th>
                </tr>
              </thead>
              <tbody>
                {admittedPag.pagedItems.map(a => (
                  <tr key={a.id || a.ipid}>
                    <td>
                      <b>{a.ipid}</b>
                      <small>{a.opid}</small>
                    </td>
                    <td>{a.pmrn}</td>
                    <td>
                      <b>{a.patientName}</b>
                      <small>{a.mobileNumber || '—'}</small>
                    </td>
                    <td>
                      {a.gender} / {a.age}
                    </td>
                    <td>
                      {a.specialization}
                      <small>{a.doctor}</small>
                    </td>
                    <td>
                      {a.wardName}
                      <small>
                        {a.bedNumber} ({a.bedType})
                      </small>
                    </td>
                    <td>
                      <span className="badge reg-new">{a.status}</span>
                    </td>
                    <td>
                      <button
                        type="button"
                        className="icon-btn"
                        onClick={() => printSlip(a)}
                        title="Print IP Admission Slip"
                      >
                        <Printer size={16} />
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <PaginationBar {...admittedPag.paginationProps} />
        </div>
      )}
    </div>
  );
}
