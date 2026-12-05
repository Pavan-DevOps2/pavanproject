import React, { useEffect, useMemo, useState } from 'react';
import { BarChart3, Download, FileText, Printer, RotateCcw } from 'lucide-react';
import { fetchIpReport, getAddresses } from './api';
import AddressFilterInput from './AddressFilterInput';
import DateInput from './DateInput';
import PaginationBar from './PaginationBar';
import { exportTablePdf } from './pdfReportUtils';
import {
  extractErrorMessage,
  formatIsoToDdMmYyyy,
  formatRecordAddress,
  getTodayIso
} from './opUtils';

const CLASSIFICATIONS = [
  { value: 'DEPT_WISE', label: 'Dept Wise' },
  { value: 'SPECIALIZATION_WISE', label: 'Specialization Wise' },
  { value: 'DISCHARGE_PATIENTS', label: 'Discharge Patients' },
  { value: 'DISTRICT_WISE', label: 'District Wise' },
  { value: 'STATE_WISE', label: 'State Wise' },
  { value: 'COUNTRY_WISE', label: 'Country Wise' },
  { value: 'SUB_DEPT_ADMISSIONS', label: 'Sub Dept Wise Admissions' },
  { value: 'SUB_DEPT_DISCHARGES', label: 'Sub Dept Wise Discharges' },
  { value: 'ON_BED_STATUS', label: 'On Bed Status Report' },
  { value: 'BED_STATUS_DATES', label: 'Bed Status Selected Dates' },
  { value: 'WARD_WISE_ON_BED', label: 'Ward Wise On Bed Patients' },
  { value: 'NEW_BORN', label: 'New Born Report' }
];

const DEPARTMENTS = [
  'CASUALTY',
  'CHEST & TB',
  'DENTAL',
  'ENT',
  'GENERAL MEDICINE',
  'GENERAL SURGERY',
  'NRP',
  'OBST & GYNAEC',
  'OPHTHALMOLOGY',
  'ORTHOPEDICS',
  'PEDIATRICS'
];

export default function IpReportsScreen() {
  const [fromDate, setFromDate] = useState(getTodayIso);
  const [toDate, setToDate] = useState(getTodayIso);
  const [classification, setClassification] = useState('DEPT_WISE');
  const [viewMode, setViewMode] = useState('DETAIL');
  const [address, setAddress] = useState('');
  const [savedAddresses, setSavedAddresses] = useState([]);
  const [checkAll, setCheckAll] = useState(true);
  const [selectedDepts, setSelectedDepts] = useState([]);
  const [report, setReport] = useState(null);
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(25);
  const [loading, setLoading] = useState(false);
  const [notice, setNotice] = useState('');

  useEffect(() => {
    getAddresses(true, true)
      .then(({ data }) => setSavedAddresses(data || []))
      .catch(() => {});
  }, []);

  const runReport = async (overrides = {}) => {
    setLoading(true);
    setNotice('');
    try {
      const activeCheckAll = overrides.checkAll ?? checkAll;
      const activeDepts = overrides.selectedDepts ?? selectedDepts;
      const params = {
        classification: overrides.classification ?? classification,
        viewMode: overrides.viewMode ?? viewMode
      };
      const fDate = overrides.fromDate ?? fromDate;
      const tDate = overrides.toDate ?? toDate;
      const activeAddress = (overrides.address ?? address).trim();
      if (fDate) params.fromDate = fDate;
      if (tDate) params.toDate = tDate;
      if (activeAddress) params.address = activeAddress;
      if (!activeCheckAll && activeDepts.length > 0) {
        params.departments = activeDepts.join(',');
      }
      const { data } = await fetchIpReport(params);
      setReport(data);
      setPage(1);
    } catch (err) {
      setNotice(extractErrorMessage(err, 'Failed to fetch IP report.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    runReport();
  }, []);

  const toggleDept = dept => {
    setCheckAll(false);
    setSelectedDepts(prev =>
      prev.includes(dept) ? prev.filter(d => d !== dept) : [...prev, dept]
    );
  };

  const handleCheckAllChange = checked => {
    setCheckAll(checked);
    if (checked) {
      setSelectedDepts([]);
    } else {
      setSelectedDepts([...DEPARTMENTS]);
    }
  };

  const handleReset = () => {
    const todayIso = getTodayIso();
    setFromDate(todayIso);
    setToDate(todayIso);
    setClassification('DEPT_WISE');
    setViewMode('DETAIL');
    setAddress('');
    setCheckAll(true);
    setSelectedDepts([]);
    runReport({
      fromDate: todayIso,
      toDate: todayIso,
      classification: 'DEPT_WISE',
      viewMode: 'DETAIL',
      address: '',
      checkAll: true,
      selectedDepts: []
    });
  };

  const applyAllDates = () => {
    setFromDate('');
    setToDate('');
    runReport({ fromDate: '', toDate: '' });
  };

  const exportCsv = () => {
    if (!report) return;
    const isSummary = viewMode === 'SUMMARY';
    const headers = isSummary
      ? ['Group', 'Admitted', 'Discharged', 'Cancelled', 'Total']
      : [
          'IPID',
          'PMRN',
          'OPID',
          'Status',
          'Admit Date',
          'Patient Name',
          'Age/Sex',
          'Adm Type',
          'Specialization',
          'Doctor',
          'Ward',
          'Bed',
          'District',
          'State',
          'Country'
        ];
    const esc = v => `"${String(v ?? '').replace(/"/g, '""')}"`;
    const rows = isSummary
      ? (report.summaryRows || []).map(r =>
          [r.label, r.admittedCount, r.dischargedCount, r.cancelledCount, r.totalCount]
            .map(esc)
            .join(',')
        )
      : (report.detailRows || []).map(r =>
          [
            r.ipid,
            r.pmrn,
            r.opid,
            r.status,
            r.admitDateTime,
            r.patientName,
            `${r.age}/${r.gender}`,
            r.admissionType,
            r.specialization,
            r.doctor,
            r.wardName,
            r.bedNumber,
            r.city,
            r.state,
            r.country
          ]
            .map(esc)
            .join(',')
        );
    const csv = [headers.join(','), ...rows].join('\n');
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `ip-report-${classification.toLowerCase()}-${viewMode.toLowerCase()}.csv`;
    a.click();
    URL.revokeObjectURL(url);
  };

  const handleIpPdf = action => {
    if (!report) return;
    const label = CLASSIFICATIONS.find(c => c.value === classification)?.label || classification;
    const filterParts = [];
    if (fromDate || toDate) {
      filterParts.push(
        `Admit Date: ${formatIsoToDdMmYyyy(fromDate) || 'Start'} to ${formatIsoToDdMmYyyy(toDate) || 'Today'}`
      );
    }
    if (!checkAll && selectedDepts.length > 0) {
      filterParts.push(`Departments: ${selectedDepts.join(', ')}`);
    } else {
      filterParts.push('Departments: All');
    }
    if (address.trim()) {
      filterParts.push(`Address: ${address.trim()}`);
    }

    const summaryLine = `Total: ${report.totalCount}  |  Admitted: ${report.admittedCount}  |  Discharged: ${report.dischargedCount}  |  Cancelled: ${report.cancelledCount}`;

    if (viewMode === 'SUMMARY') {
      const rows = report.summaryRows || [];
      exportTablePdf({
        action,
        filename: `ip-report-${classification.toLowerCase()}-summary.pdf`,
        orientation: 'portrait',
        fontSize: 9,
        title: `INPATIENT REPORT - ${label.toUpperCase()} (SUMMARY)`,
        filterSummary: filterParts.join(' | '),
        summaryLine,
        head: [['Classification Group', 'Admitted', 'Discharged', 'Cancelled', 'Total']],
        body: rows.map(r => [
          r.label,
          r.admittedCount,
          r.dischargedCount,
          r.cancelledCount,
          r.totalCount
        ]),
        foot: [[
          'Grand Total',
          rows.reduce((s, r) => s + Number(r.admittedCount || 0), 0),
          rows.reduce((s, r) => s + Number(r.dischargedCount || 0), 0),
          rows.reduce((s, r) => s + Number(r.cancelledCount || 0), 0),
          rows.reduce((s, r) => s + Number(r.totalCount || 0), 0)
        ]],
        onPopupBlocked: msg => setNotice(msg)
      });
      return;
    }

    const rows = report.detailRows || [];
    exportTablePdf({
      action,
      filename: `ip-report-${classification.toLowerCase()}-detail.pdf`,
      orientation: 'landscape',
      fontSize: 7.5,
      title: `INPATIENT REPORT - ${label.toUpperCase()} (DETAIL)`,
      filterSummary: filterParts.join(' | '),
      summaryLine,
      head: [[
        'IPID / PMRN',
        'Status',
        'Admit Date',
        'Patient Name',
        'Age/Sex',
        'Adm Type',
        'Specialization / Doctor',
        'Ward / Bed',
        'Address / Location'
      ]],
      body: rows.map(r => [
        `${r.ipid}\n${r.pmrn}`,
        r.status,
        r.admitDateTime?.replace('T', ' ').slice(0, 16) || '-',
        r.patientName,
        `${r.age ?? '-'} / ${r.gender || '-'}`,
        r.admissionType || '-',
        `${r.specialization || '-'}\n${r.doctor || '-'}`,
        `${r.wardName || '-'}\n${r.bedNumber || '-'}`,
        [formatRecordAddress(r), r.country].filter(v => v && v !== '—').join(', ') || '-'
      ]),
      onPopupBlocked: msg => setNotice(msg)
    });
  };

  const activeRows =
    viewMode === 'SUMMARY' ? report?.summaryRows || [] : report?.detailRows || [];
  const totalPages = Math.max(1, Math.ceil(activeRows.length / pageSize));
  const safePage = Math.min(page, totalPages);
  const paginatedRows = useMemo(() => {
    const start = (safePage - 1) * pageSize;
    return activeRows.slice(start, start + pageSize);
  }, [activeRows, safePage, pageSize]);

  return (
    <div className="old-reg-stack">
      <div className="card form-card">
        <div className="section-title">
          <div className="section-icon">
            <BarChart3 size={18} />
          </div>
          <div>
            <h2>Inpatient Reports</h2>
            <p>
              Select Admission Date range, Department/Specialization, Report Classification, and Summary or Detail view.
            </p>
          </div>
        </div>

        {notice && <div className="notice">{notice}</div>}

        <form
          onSubmit={e => {
            e.preventDefault();
            runReport();
          }}
        >
          <div className="form-grid">
            <div className="field">
              <label>Admission Date From</label>
              <DateInput value={fromDate} onChange={setFromDate} />
            </div>
            <div className="field">
              <label>Admission Date To</label>
              <DateInput value={toDate} onChange={setToDate} />
            </div>
            <div className="field">
              <label>Report Classification</label>
              <select
                value={classification}
                onChange={e => {
                  setClassification(e.target.value);
                  runReport({ classification: e.target.value });
                }}
              >
                {CLASSIFICATIONS.map(c => (
                  <option key={c.value} value={c.value}>
                    {c.label}
                  </option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Address</label>
              <AddressFilterInput
                value={address}
                savedAddresses={savedAddresses}
                onChange={setAddress}
                onSelect={selected => runReport({ address: selected })}
                onEnter={() => runReport()}
              />
            </div>
          </div>

          <div className="dept-checklist-box">
            <div className="dept-checklist-head">
              <strong>Departments / Specializations</strong>
              <label className="check-pill">
                <input
                  type="checkbox"
                  checked={checkAll}
                  onChange={e => handleCheckAllChange(e.target.checked)}
                />
                Check All
              </label>
            </div>
            <div className="dept-checklist-grid">
              {DEPARTMENTS.map(dept => (
                <label key={dept} className="check-pill">
                  <input
                    type="checkbox"
                    checked={checkAll || selectedDepts.includes(dept)}
                    onChange={() => toggleDept(dept)}
                  />
                  {dept}
                </label>
              ))}
            </div>
          </div>

          <div className="view-mode-row">
            <label className="check-pill">
              <input
                type="radio"
                name="ipViewMode"
                checked={viewMode === 'SUMMARY'}
                onChange={() => {
                  setViewMode('SUMMARY');
                  runReport({ viewMode: 'SUMMARY' });
                }}
              />
              Summary
            </label>
            <label className="check-pill">
              <input
                type="radio"
                name="ipViewMode"
                checked={viewMode === 'DETAIL'}
                onChange={() => {
                  setViewMode('DETAIL');
                  runReport({ viewMode: 'DETAIL' });
                }}
              />
              Detail
            </label>
          </div>

          <div className="form-actions report-actions">
            <button type="button" className="btn light" onClick={applyAllDates}>
              All Dates
            </button>
            <button type="button" className="btn light" onClick={handleReset}>
              <RotateCcw size={16} /> Today / Reset
            </button>
            <button type="button" className="btn outline" disabled={!report} onClick={exportCsv}>
              <Download size={16} /> Export CSV
            </button>
            <button
              type="button"
              className="btn outline"
              disabled={!report}
              onClick={() => handleIpPdf('download')}
            >
              <FileText size={16} /> Download PDF
            </button>
            <button
              type="button"
              className="btn outline"
              disabled={!report}
              onClick={() => handleIpPdf('print')}
            >
              <Printer size={16} /> Print PDF
            </button>
            <button type="submit" className="btn primary" disabled={loading}>
              <BarChart3 size={16} /> {loading ? 'Generating...' : 'Report'}
            </button>
          </div>
        </form>
      </div>

      {report && (
        <div className="card search-card">
          <div className="section-title">
            <div className="section-icon">
              <BarChart3 size={18} />
            </div>
            <div>
              <h2>
                {CLASSIFICATIONS.find(c => c.value === report.classification)?.label} —{' '}
                {report.viewMode}
              </h2>
              <p>
                Total: {report.totalCount} · Admitted: {report.admittedCount} · Discharged:{' '}
                {report.dischargedCount} · Cancelled: {report.cancelledCount}
              </p>
            </div>
          </div>

          {viewMode === 'SUMMARY' ? (
            report.summaryRows?.length > 0 ? (
              <>
                <div className="table-wrap">
                  <table>
                    <thead>
                      <tr>
                        <th>Classification Group</th>
                        <th>Admitted</th>
                        <th>Discharged</th>
                        <th>Cancelled</th>
                        <th>Total</th>
                      </tr>
                    </thead>
                    <tbody>
                      {paginatedRows.map(r => (
                        <tr key={r.label}>
                          <td>
                            <b>{r.label}</b>
                          </td>
                          <td>{r.admittedCount}</td>
                          <td>{r.dischargedCount}</td>
                          <td>{r.cancelledCount}</td>
                          <td>
                            <b>{r.totalCount}</b>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
                <PaginationBar
                  totalItems={activeRows.length}
                  currentPage={safePage}
                  pageSize={pageSize}
                  onPageChange={setPage}
                  onPageSizeChange={setPageSize}
                />
              </>
            ) : (
              <div className="empty">No summary records match the selected filters.</div>
            )
          ) : report.detailRows?.length > 0 ? (
            <>
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>IPID / PMRN</th>
                      <th>Status</th>
                      <th>Admit Date</th>
                      <th>Patient Name</th>
                      <th>Adm. Type</th>
                      <th>Specialization / Doctor</th>
                      <th>Ward / Bed</th>
                      <th>District / State / Country</th>
                    </tr>
                  </thead>
                  <tbody>
                    {paginatedRows.map(r => (
                      <tr key={r.id}>
                        <td>
                          <b>{r.ipid}</b>
                          <small>{r.pmrn}</small>
                        </td>
                        <td>
                          <span
                            className={`badge ${
                              r.status === 'ADMITTED'
                                ? 'reg-new'
                                : r.status === 'DISCHARGED'
                                  ? 'reg-old'
                                  : 'locked-badge'
                            }`}
                          >
                            {r.status}
                          </span>
                        </td>
                        <td>{r.admitDateTime?.replace('T', ' ').slice(0, 16)}</td>
                        <td>
                          <b>{r.patientName}</b>
                          <small>
                            {r.age} / {r.gender}
                          </small>
                        </td>
                        <td>{r.admissionType}</td>
                        <td>
                          {r.specialization}
                          <small>{r.doctor}</small>
                        </td>
                        <td>
                          {r.wardName}
                          <small>{r.bedNumber}</small>
                        </td>
                        <td>
                          {[r.area, r.city || '—', r.state || '—'].filter(Boolean).join(', ')}
                          <small>{[r.address, r.country || '—'].filter(Boolean).join(' · ')}</small>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              <PaginationBar
                totalItems={activeRows.length}
                currentPage={safePage}
                pageSize={pageSize}
                onPageChange={setPage}
                onPageSizeChange={setPageSize}
              />
            </>
          ) : (
            <div className="empty">No inpatient records match the selected filters.</div>
          )}
        </div>
      )}
    </div>
  );
}
