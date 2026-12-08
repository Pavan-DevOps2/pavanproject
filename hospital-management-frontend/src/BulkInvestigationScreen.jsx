import React, { useEffect, useMemo, useState } from 'react';
import {
  CheckCircle2,
  Database,
  Download,
  FileText,
  Filter,
  FlaskConical,
  Printer,
  RotateCcw,
  Sparkles,
  UserCheck,
  Users
} from 'lucide-react';
import {
  generateBulkInvestigations,
  getBulkInvestigationSummary,
  getRecentBulkInvestigations
} from './api';
import DateInput from './DateInput';
import PaginationBar from './PaginationBar';
import { exportLabOrderTestPdf } from './pdfReportUtils';
import {
  extractErrorMessage,
  formatAgeDisplay,
  formatDateTimePayload,
  getCurrentDateTimeLocal,
  getTodayIso
} from './opUtils';

const SOURCE_OPTIONS = [
  { id: 'ALL', title: 'All Patients', subtitle: 'Actual + System generated', icon: Users },
  { id: 'ACTUAL', title: 'Actual Patients', subtitle: 'Registered patients', icon: UserCheck },
  { id: 'SYSTEM', title: 'System Patients', subtitle: 'Bulk generated patients', icon: Sparkles }
];

export default function BulkInvestigationScreen({ scope = 'OP', opDepartments = [] }) {
  const isIp = scope === 'IP';

  const [sourceFilter, setSourceFilter] = useState('ALL');
  const [fromDate, setFromDate] = useState(getTodayIso);
  const [toDate, setToDate] = useState(getTodayIso);
  const [specialization, setSpecialization] = useState('');
  const [search, setSearch] = useState('');

  const [summary, setSummary] = useState({
    encounterType: scope,
    totalEligible: 0,
    actualCount: 0,
    systemCount: 0,
    encounters: [],
    investigations: []
  });

  const [labDeptFilter, setLabDeptFilter] = useState('');
  const [testSearch, setTestSearch] = useState('');
  const [selectedTestIds, setSelectedTestIds] = useState([]);
  const [selectedEncounterIds, setSelectedEncounterIds] = useState([]);
  const [batchCount, setBatchCount] = useState('10');
  const [entryDateTime, setEntryDateTime] = useState(getCurrentDateTimeLocal);
  const [skipExisting, setSkipExisting] = useState(true);
  const [verifiedBy, setVerifiedBy] = useState('Consultant Pathologist');

  const [encPage, setEncPage] = useState(1);
  const [encPageSize, setEncPageSize] = useState(10);

  const [recentOrders, setRecentOrders] = useState([]);
  const [expandedOrderId, setExpandedOrderId] = useState(null);
  const [loading, setLoading] = useState(false);
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState('');
  const [isSuccess, setIsSuccess] = useState(false);

  const loadSummary = async (overrides = {}) => {
    setLoading(true);
    try {
      const params = {
        encounterType: scope,
        source: overrides.source ?? sourceFilter
      };
      const fDate = overrides.fromDate !== undefined ? overrides.fromDate : fromDate;
      const tDate = overrides.toDate !== undefined ? overrides.toDate : toDate;
      const spec = overrides.specialization !== undefined ? overrides.specialization : specialization;
      const q = overrides.search !== undefined ? overrides.search : search;
      if (fDate) params.fromDate = fDate;
      if (tDate) params.toDate = tDate;
      if (spec) params.specialization = spec;
      if (q?.trim()) params.search = q.trim();

      const { data } = await getBulkInvestigationSummary(params);
      setSummary(data);
      setSelectedEncounterIds([]);
      setEncPage(1);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, `Failed to load ${scope} bulk investigation candidates.`));
    } finally {
      setLoading(false);
    }
  };

  const loadRecentOrders = async () => {
    try {
      const { data } = await getRecentBulkInvestigations({ encounterType: scope, page: 0, size: 50 });
      setRecentOrders(data?.content || []);
    } catch {
      // Keep UI interactive even if recent list is empty
    }
  };

  useEffect(() => {
    loadSummary();
    loadRecentOrders();
  }, [scope]);

  const labDepartments = useMemo(() => {
    const map = new Map();
    (summary.investigations || []).forEach(inv => {
      if (inv.departmentName) {
        map.set(inv.departmentName, inv.departmentCode || inv.departmentName);
      }
    });
    return Array.from(map.entries())
      .map(([name, code]) => ({ name, code }))
      .sort((a, b) => a.name.localeCompare(b.name));
  }, [summary.investigations]);

  const specializationOptions = useMemo(() => {
    const set = new Set();
    opDepartments.forEach(d => {
      if (d.name) set.add(d.name);
    });
    (summary.encounters || []).forEach(e => {
      if (e.specialization) set.add(e.specialization);
    });
    return Array.from(set).sort();
  }, [opDepartments, summary.encounters]);

  const filteredInvestigations = useMemo(() => {
    const q = testSearch.trim().toLowerCase();
    return (summary.investigations || []).filter(inv => {
      if (labDeptFilter && inv.departmentName !== labDeptFilter) return false;
      if (!q) return true;
      return (
        inv.testName?.toLowerCase().includes(q) ||
        inv.testCode?.toLowerCase().includes(q) ||
        inv.departmentName?.toLowerCase().includes(q)
      );
    });
  }, [summary.investigations, labDeptFilter, testSearch]);

  const visibleEncounters = useMemo(() => {
    const list = summary.encounters || [];
    return skipExisting ? list.filter(e => !e.hasExistingLabOrder) : list;
  }, [summary.encounters, skipExisting]);

  const pagedEncounters = useMemo(() => {
    const start = (encPage - 1) * encPageSize;
    return visibleEncounters.slice(start, start + encPageSize);
  }, [visibleEncounters, encPage, encPageSize]);

  const toggleTest = testId => {
    setSelectedTestIds(prev =>
      prev.includes(testId) ? prev.filter(id => id !== testId) : [...prev, testId]
    );
  };

  const toggleEncounter = encounterId => {
    setSelectedEncounterIds(prev =>
      prev.includes(encounterId) ? prev.filter(id => id !== encounterId) : [...prev, encounterId]
    );
  };

  const handleSelectAllFilteredTests = () => {
    const ids = new Set(selectedTestIds);
    filteredInvestigations.forEach(t => ids.add(t.testId));
    setSelectedTestIds(Array.from(ids));
  };

  const handleSelectPageEncounters = () => {
    const pageIds = pagedEncounters.map(e => e.encounterId);
    const allSelected = pageIds.length > 0 && pageIds.every(id => selectedEncounterIds.includes(id));
    if (allSelected) {
      setSelectedEncounterIds(prev => prev.filter(id => !pageIds.includes(id)));
    } else {
      const merged = new Set([...selectedEncounterIds, ...pageIds]);
      setSelectedEncounterIds(Array.from(merged));
    }
  };

  const handleGenerate = async () => {
    if (selectedTestIds.length === 0) {
      setIsSuccess(false);
      setNotice('Select at least one laboratory investigation first.');
      return;
    }
    if (selectedEncounterIds.length === 0 && (!Number(batchCount) || Number(batchCount) < 1)) {
      setIsSuccess(false);
      setNotice('Either select patients using checkboxes or enter a batch patient count.');
      return;
    }

    setBusy(true);
    setNotice('');
    try {
      const payload = {
        encounterType: scope,
        testIds: selectedTestIds,
        encounterIds: selectedEncounterIds.length > 0 ? selectedEncounterIds : null,
        count: selectedEncounterIds.length > 0 ? selectedEncounterIds.length : Number(batchCount),
        source: sourceFilter,
        fromDate: fromDate || null,
        toDate: toDate || null,
        specialization: specialization || null,
        search: search.trim() || null,
        skipExisting,
        enteredBy: 'Auto-Analyzer (Bulk Free)',
        verifiedBy: verifiedBy.trim() || 'Consultant Pathologist',
        entryDateTime: formatDateTimePayload(entryDateTime)
      };
      const { data } = await generateBulkInvestigations(payload);
      setIsSuccess(true);
      setNotice(
        `Processed ${data.patientsProcessed} ${scope} patient(s): generated ${data.ordersVerified} free bulk order(s) and ${data.testsReported} verified normal lab report(s) with no sample collection required.`
      );
      setSelectedEncounterIds([]);
      if (data.generatedOrders?.length) {
        setRecentOrders(prev => {
          const seen = new Set(data.generatedOrders.map(o => o.id));
          return [...data.generatedOrders, ...prev.filter(o => !seen.has(o.id))];
        });
        setExpandedOrderId(data.generatedOrders[0].id);
      }
      loadSummary();
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, `Failed to process free bulk ${scope} investigations.`));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="old-reg-stack">
      <div className="card form-card">
        <div className="section-title">
          <div className="section-icon">
            <FlaskConical size={18} />
          </div>
          <div className="section-heading-row">
            <div>
              <h2>
                {isIp ? 'Bulk IP Billing — Free Investigations' : 'Bulk OP Billing — Free Investigations'}
              </h2>
              <p>
                All entries are processed as Free (no charges/amounts displayed), bypass sample collection, and auto-verify reports with normal reference range values.
              </p>
            </div>
            <div className="row-actions">
              <span className="badge reg-new">FREE BULK · NO AMOUNT</span>
              <span className="badge source-system">AUTO NORMAL REPORT</span>
            </div>
          </div>
        </div>

        {notice && (
          <div className={`notice ${isSuccess ? 'success' : ''}`} style={{ marginBottom: 14 }}>
            {notice}
          </div>
        )}

        {/* Source Selector */}
        <div className="section-title">
          <div className="section-icon">
            <Database size={18} />
          </div>
          <div>
            <h2>Patient Source Filter</h2>
            <p>Pick patients from Bulk System list, Actual patients, or All eligible encounters.</p>
          </div>
        </div>

        <div className="source-modes">
          {SOURCE_OPTIONS.map(opt => {
            const Icon = opt.icon;
            return (
              <button
                key={opt.id}
                type="button"
                className={`report-mode-card ${sourceFilter === opt.id ? 'active' : ''}`}
                onClick={() => {
                  setSourceFilter(opt.id);
                  loadSummary({ source: opt.id });
                }}
              >
                <div className="report-mode-icon">
                  <Icon size={18} />
                </div>
                <div>
                  <strong>{opt.title}</strong>
                  <small>{opt.subtitle}</small>
                </div>
              </button>
            );
          })}
        </div>

        {/* Filter Bar */}
        <form
          onSubmit={e => {
            e.preventDefault();
            loadSummary();
          }}
        >
          <div className="form-grid report-filter-grid">
            <div className="field">
              <label>Date From</label>
              <DateInput value={fromDate} onChange={setFromDate} />
            </div>
            <div className="field">
              <label>Date To</label>
              <DateInput value={toDate} onChange={setToDate} />
            </div>
            <div className="field">
              <label>Specialization</label>
              <select value={specialization} onChange={e => setSpecialization(e.target.value)}>
                <option value="">All specializations</option>
                {specializationOptions.map(s => (
                  <option key={s} value={s}>{s}</option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Search Patient / {isIp ? 'IPID' : 'OPID'} / UHID</label>
              <input
                type="text"
                placeholder="Name, UHID, OPID/IPID..."
                value={search}
                onChange={e => setSearch(e.target.value)}
              />
            </div>
          </div>

          <div className="form-actions report-actions">
            <button
              type="button"
              className="btn light"
              onClick={() => {
                setFromDate('');
                setToDate('');
                setSpecialization('');
                setSearch('');
                loadSummary({ fromDate: '', toDate: '', specialization: '', search: '' });
              }}
            >
              All Dates
            </button>
            <button
              type="button"
              className="btn light"
              onClick={() => {
                const today = getTodayIso();
                setFromDate(today);
                setToDate(today);
                setSpecialization('');
                setSearch('');
                loadSummary({ fromDate: today, toDate: today, specialization: '', search: '' });
              }}
            >
              <RotateCcw size={15} /> Today
            </button>
            <button type="submit" className="btn outline" disabled={loading}>
              <Filter size={15} /> {loading ? 'Refreshing...' : 'Refresh Eligible Patients'}
            </button>
          </div>
        </form>
      </div>

      {/* KPI Strip (Strictly Counts Only — Zero Currency / Amount) */}
      <div className="report-stats">
        <div className="stat">
          <div className="stat-icon blue"><Users /></div>
          <div>
            <small>Eligible {scope} Patients (Without Tests Yet: {visibleEncounters.length})</small>
            <strong>{summary.totalEligible}</strong>
          </div>
        </div>
        <div className="stat">
          <div className="stat-icon green"><UserCheck /></div>
          <div>
            <small>Actual / System Eligible</small>
            <strong>{summary.actualCount} / {summary.systemCount}</strong>
          </div>
        </div>
        <div className="stat">
          <div className="stat-icon purple"><FlaskConical /></div>
          <div>
            <small>Selected Investigations</small>
            <strong>{selectedTestIds.length}</strong>
          </div>
        </div>
        <div className="stat">
          <div className="stat-icon teal"><CheckCircle2 /></div>
          <div>
            <small>Auto-Verified Normal Reports</small>
            <strong>{recentOrders.length}</strong>
          </div>
        </div>
      </div>

      {/* Step 1: Select Investigations (NO PRICES) */}
      <div className="card search-card">
        <div className="section-title">
          <div className="section-icon">
            <FlaskConical size={18} />
          </div>
          <div className="section-heading-row">
            <div>
              <h2>1. Select Free Lab Investigations ({selectedTestIds.length} selected)</h2>
              <p>Only test codes, names, and lab departments are shown (all free; amounts hidden).</p>
            </div>
            <div className="row-actions">
              <button type="button" className="btn outline btn-sm" onClick={handleSelectAllFilteredTests}>
                Select All Filtered ({filteredInvestigations.length})
              </button>
              <button type="button" className="btn light btn-sm" onClick={() => setSelectedTestIds([])}>
                Clear Tests
              </button>
            </div>
          </div>
        </div>

        <div className="form-grid report-filter-grid" style={{ marginBottom: 12 }}>
          <div className="field">
            <label>Filter by Lab Department</label>
            <select value={labDeptFilter} onChange={e => setLabDeptFilter(e.target.value)}>
              <option value="">All Lab Departments</option>
              {labDepartments.map(d => (
                <option key={d.name} value={d.name}>{d.name} ({d.code})</option>
              ))}
            </select>
          </div>
          <div className="field">
            <label>Search Investigation</label>
            <input
              type="text"
              placeholder="Search CBC, LFT, Urine, HBsAg..."
              value={testSearch}
              onChange={e => setTestSearch(e.target.value)}
            />
          </div>
          <div className="field">
            <label>Verified By (Signatory)</label>
            <input
              type="text"
              value={verifiedBy}
              onChange={e => setVerifiedBy(e.target.value)}
              placeholder="Consultant Pathologist"
            />
          </div>
        </div>

        <div className="table-wrap" style={{ maxHeight: 280, overflowY: 'auto' }}>
          <table>
            <thead>
              <tr>
                <th style={{ width: 42 }}>Pick</th>
                <th>Code</th>
                <th>Investigation Name</th>
                <th>Lab Department</th>
                <th>Type</th>
              </tr>
            </thead>
            <tbody>
              {filteredInvestigations.length === 0 ? (
                <tr><td colSpan={5} className="empty-state">No lab investigations match your filter.</td></tr>
              ) : (
                filteredInvestigations.map(inv => {
                  const checked = selectedTestIds.includes(inv.testId);
                  return (
                    <tr
                      key={inv.testId}
                      onClick={() => toggleTest(inv.testId)}
                      style={{ cursor: 'pointer', background: checked ? '#ecfeff' : undefined }}
                    >
                      <td onClick={e => e.stopPropagation()}>
                        <input
                          type="checkbox"
                          checked={checked}
                          onChange={() => toggleTest(inv.testId)}
                        />
                      </td>
                      <td><b>{inv.testCode}</b></td>
                      <td><b>{inv.testName}</b></td>
                      <td>{inv.departmentName || '-'}</td>
                      <td><span className="badge">{inv.testType}</span></td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* Step 2: Patient Selection + Process Action */}
      <div className="card search-card">
        <div className="section-title">
          <div className="section-icon">
            <Users size={18} />
          </div>
          <div className="section-heading-row">
            <div>
              <h2>
                2. Select {scope} Patients &amp; Auto-Generate Free Reports
              </h2>
              <p>
                {selectedEncounterIds.length > 0
                  ? `${selectedEncounterIds.length} patient(s) manually checked.`
                  : `Will automatically process up to ${batchCount || 0} eligible patient(s) below.`}
              </p>
            </div>
            <div className="row-actions" style={{ gap: 12, flexWrap: 'wrap', alignItems: 'center' }}>
              <label style={{ display: 'inline-flex', alignItems: 'center', gap: 6, fontSize: 13 }}>
                Date &amp; Time:
                <input
                  type="datetime-local"
                  value={entryDateTime}
                  onChange={e => setEntryDateTime(e.target.value)}
                />
              </label>
              <label style={{ display: 'inline-flex', alignItems: 'center', gap: 6, fontSize: 13 }}>
                <input
                  type="checkbox"
                  checked={skipExisting}
                  onChange={e => {
                    setSkipExisting(e.target.checked);
                    setEncPage(1);
                  }}
                />
                Skip patients already having lab orders
              </label>
              {selectedEncounterIds.length === 0 && (
                <label style={{ display: 'inline-flex', alignItems: 'center', gap: 6, fontSize: 13 }}>
                  Batch Count:
                  <input
                    type="number"
                    min="1"
                    max="500"
                    value={batchCount}
                    onChange={e => setBatchCount(e.target.value)}
                    style={{ width: 80 }}
                  />
                </label>
              )}
              <button
                type="button"
                className="btn primary"
                disabled={busy || selectedTestIds.length === 0 || visibleEncounters.length === 0}
                onClick={handleGenerate}
              >
                <Sparkles size={16} />{' '}
                {busy
                  ? 'Processing Free Bulk...'
                  : 'Process Free Billing & Auto-Generate Normal Reports'}
              </button>
            </div>
          </div>
        </div>

        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th style={{ width: 42 }}>
                  <input
                    type="checkbox"
                    checked={
                      pagedEncounters.length > 0 &&
                      pagedEncounters.every(e => selectedEncounterIds.includes(e.encounterId))
                    }
                    onChange={handleSelectPageEncounters}
                    title="Select/Deselect current page"
                  />
                </th>
                <th>UHID / {isIp ? 'IPID' : 'OPID'}</th>
                <th>Source</th>
                <th>Patient Name</th>
                <th>Age / Gender</th>
                <th>Specialization / Doctor</th>
                {isIp && <th>Ward / Bed</th>}
                <th>Date</th>
                <th>Lab History</th>
              </tr>
            </thead>
            <tbody>
              {pagedEncounters.length === 0 ? (
                <tr>
                  <td colSpan={isIp ? 9 : 8} className="empty-state">
                    No eligible {scope} patients found for the current filters.
                  </td>
                </tr>
              ) : (
                pagedEncounters.map(enc => {
                  const checked = selectedEncounterIds.includes(enc.encounterId);
                  return (
                    <tr key={enc.encounterId} style={{ background: checked ? '#ecfeff' : undefined }}>
                      <td>
                        <input
                          type="checkbox"
                          checked={checked}
                          onChange={() => toggleEncounter(enc.encounterId)}
                        />
                      </td>
                      <td>
                        <b>{enc.pmrn}</b>
                        <small>{enc.encounterNo}</small>
                      </td>
                      <td>
                        <span className={`badge ${enc.dataSource === 'SYSTEM' ? 'source-system' : 'source-actual'}`}>
                          {enc.dataSource}
                        </span>
                      </td>
                      <td><b>{enc.patientName}</b></td>
                      <td>{formatAgeDisplay(enc.age, enc.ageUnit)} / {enc.gender || '-'}</td>
                      <td>
                        {enc.specialization || '-'}
                        <small>{enc.doctor || '-'}</small>
                      </td>
                      {isIp && <td>{enc.wardName || '-'} / {enc.bedNumber || '-'}</td>}
                      <td>{enc.encounterDate || '-'}</td>
                      <td>
                        <span className={`badge ${enc.hasExistingLabOrder ? 'source-system' : 'reg-new'}`}>
                          {enc.hasExistingLabOrder ? 'Has Lab Order' : 'Ready'}
                        </span>
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>
        <PaginationBar
          totalItems={visibleEncounters.length}
          currentPage={encPage}
          pageSize={encPageSize}
          onPageChange={setEncPage}
          onPageSizeChange={size => {
            setEncPageSize(size);
            setEncPage(1);
          }}
        />
      </div>

      {/* Step 3: Auto-Processed & Verified Normal Reports */}
      <div className="card search-card">
        <div className="section-title">
          <div className="section-icon">
            <FileText size={18} />
          </div>
          <div className="section-heading-row">
            <div>
              <h2>3. Auto-Generated Normal Lab Reports ({recentOrders.length})</h2>
              <p>All reports below are auto-verified with normal reference values (sample collection skipped, Free bulk billing).</p>
            </div>
            <div className="row-actions">
              <button type="button" className="btn light btn-sm" onClick={loadRecentOrders}>
                <RotateCcw size={14} /> Refresh Reports
              </button>
            </div>
          </div>
        </div>

        {recentOrders.length === 0 ? (
          <div className="empty">No free bulk {scope} investigation reports generated yet.</div>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Order No / Ref</th>
                  <th>UHID / {isIp ? 'IPID' : 'OPID'}</th>
                  <th>Patient</th>
                  <th>Status</th>
                  <th>Auto-Verified Normal Reports &amp; Print</th>
                </tr>
              </thead>
              <tbody>
                {recentOrders.map(order => {
                  const expanded = expandedOrderId === order.id;
                  return (
                    <React.Fragment key={order.id}>
                      <tr>
                        <td>
                          <b>{order.labOrderNo}</b>
                          <small>{order.billRefNo || 'FREE BULK'}</small>
                        </td>
                        <td>
                          <b>{order.pmrn}</b>
                          <small>{isIp ? order.ipid : order.opid}</small>
                        </td>
                        <td>
                          <b>{order.patientName}</b>
                          <small>
                            {order.age ?? '-'}{order.ageUnit || 'Y'} / {order.gender || '-'}
                          </small>
                        </td>
                        <td>
                          <span className="badge reg-new">FREE · {order.status}</span>
                        </td>
                        <td>
                          <div style={{ display: 'flex', flexWrap: 'wrap', gap: 6, alignItems: 'center' }}>
                            <button
                              type="button"
                              className="btn light btn-sm"
                              onClick={() => setExpandedOrderId(expanded ? null : order.id)}
                            >
                              {expanded ? 'Hide Values' : 'View Normal Values'}
                            </button>
                            {(order.tests || []).map(ot => (
                              <div
                                key={ot.id}
                                style={{
                                  display: 'inline-flex',
                                  alignItems: 'center',
                                  gap: 4,
                                  padding: '3px 8px',
                                  background: '#f8fafc',
                                  border: '1px solid #e2e8f0',
                                  borderRadius: 6
                                }}
                              >
                                <span style={{ fontSize: 12, fontWeight: 600 }}>{ot.testCode}</span>
                                <button
                                  type="button"
                                  className="btn outline btn-sm"
                                  title={`Print ${ot.testName}`}
                                  onClick={() =>
                                    exportLabOrderTestPdf({
                                      order,
                                      ot,
                                      action: 'print',
                                      onPopupBlocked: msg => setNotice(msg)
                                    })
                                  }
                                >
                                  <Printer size={13} /> Print
                                </button>
                                <button
                                  type="button"
                                  className="btn light btn-sm"
                                  title={`Download ${ot.testName}`}
                                  onClick={() =>
                                    exportLabOrderTestPdf({
                                      order,
                                      ot,
                                      action: 'download',
                                      onPopupBlocked: msg => setNotice(msg)
                                    })
                                  }
                                >
                                  <Download size={13} />
                                </button>
                              </div>
                            ))}
                          </div>
                        </td>
                      </tr>
                      {expanded && (
                        <tr>
                          <td colSpan={5} style={{ background: '#f8fafc', padding: 14 }}>
                            {(order.tests || []).map(ot => (
                              <div key={ot.id} style={{ marginBottom: 12 }}>
                                <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 6 }}>
                                  <strong>
                                    {ot.testName} ({ot.testCode}) — {ot.departmentName}
                                  </strong>
                                  <span style={{ fontSize: 12, color: '#0f766e' }}>
                                    Verified By: {ot.verifiedBy} · Barcode: {ot.sampleBarcode}
                                  </span>
                                </div>
                                {(ot.values || []).length > 0 ? (
                                  <table style={{ width: '100%', background: '#fff' }}>
                                    <thead>
                                      <tr>
                                        <th>Parameter</th>
                                        <th>Result Value</th>
                                        <th>Unit</th>
                                        <th>Normal Reference Range</th>
                                        <th>Flag</th>
                                      </tr>
                                    </thead>
                                    <tbody>
                                      {ot.values.map(v => (
                                        <tr key={v.id}>
                                          <td>{v.parameterName}</td>
                                          <td><b>{v.resultValue}</b></td>
                                          <td>{v.unit || '-'}</td>
                                          <td>{v.referenceRange || '-'}</td>
                                          <td><span className="badge reg-new">{v.abnormalFlag || 'NORMAL'}</span></td>
                                        </tr>
                                      ))}
                                    </tbody>
                                  </table>
                                ) : (
                                  <div style={{ fontSize: 13, background: '#fff', padding: 10, borderRadius: 6 }}>
                                    {ot.cultureOrganism && <div><b>Culture:</b> {ot.cultureOrganism} — {ot.cultureColonyCount}</div>}
                                    {ot.descriptiveFindings && <div><b>Findings:</b> {ot.descriptiveFindings}</div>}
                                    {ot.descriptiveImpression && <div><b>Impression:</b> {ot.descriptiveImpression}</div>}
                                    {ot.pathologistNote && <div><b>Note:</b> {ot.pathologistNote}</div>}
                                  </div>
                                )}
                              </div>
                            ))}
                          </td>
                        </tr>
                      )}
                    </React.Fragment>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
