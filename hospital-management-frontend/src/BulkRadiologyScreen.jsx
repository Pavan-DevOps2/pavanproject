import React, { useEffect, useMemo, useState } from 'react';
import { Printer, RotateCcw, Scan, Sparkles } from 'lucide-react';
import {
  generateBulkRadiology,
  getBulkRadiologySummary,
  getRecentBulkRadiology
} from './api';
import DateInput from './DateInput';
import PaginationBar from './PaginationBar';
import { exportRadiologyReportPdf } from './pdfReportUtils';
import {
  extractErrorMessage,
  formatAgeDisplay,
  formatDateTimePayload,
  getCurrentDateTimeLocal,
  getTodayIso
} from './opUtils';

export default function BulkRadiologyScreen({ scope = 'OP', opDepartments = [] }) {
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
    studies: []
  });

  const [studySearch, setStudySearch] = useState('');
  const [selectedStudyIds, setSelectedStudyIds] = useState([]);
  const [selectedEncounterIds, setSelectedEncounterIds] = useState([]);
  const [batchCount, setBatchCount] = useState('10');
  const [entryDateTime, setEntryDateTime] = useState(getCurrentDateTimeLocal);
  const [skipExisting, setSkipExisting] = useState(true);
  const [clinicalIndication, setClinicalIndication] = useState('Routine diagnostic evaluation');
  const [verifiedBy, setVerifiedBy] = useState('Consultant Radiologist');

  const [encPage, setEncPage] = useState(1);
  const [encPageSize, setEncPageSize] = useState(10);
  const [recentOrders, setRecentOrders] = useState([]);
  const [loading, setLoading] = useState(false);
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState('');
  const [isSuccess, setIsSuccess] = useState(false);

  const loadSummary = async () => {
    setLoading(true);
    try {
      const params = { encounterType: scope, source: sourceFilter };
      if (fromDate) params.fromDate = fromDate;
      if (toDate) params.toDate = toDate;
      if (specialization) params.specialization = specialization;
      if (search.trim()) params.search = search.trim();
      const { data } = await getBulkRadiologySummary(params);
      setSummary(data);
      setEncPage(1);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to load bulk radiology candidates.'));
    } finally {
      setLoading(false);
    }
  };

  const loadRecent = async () => {
    try {
      const { data } = await getRecentBulkRadiology({ encounterType: scope, page: 0, size: 25 });
      setRecentOrders(data?.content || []);
    } catch {
      // ignore
    }
  };

  useEffect(() => {
    loadSummary();
    loadRecent();
  }, [scope]);

  const filteredStudies = useMemo(() => {
    const q = studySearch.trim().toLowerCase();
    if (!q) return summary.studies || [];
    return (summary.studies || []).filter(st =>
      String(st.studyName || '').toLowerCase().includes(q) ||
      String(st.studyCode || '').toLowerCase().includes(q) ||
      String(st.modalityType || '').toLowerCase().includes(q)
    );
  }, [summary.studies, studySearch]);

  const pagedEncounters = useMemo(() => {
    const start = (encPage - 1) * encPageSize;
    return (summary.encounters || []).slice(start, start + encPageSize);
  }, [summary.encounters, encPage, encPageSize]);

  const toggleStudy = id => {
    setSelectedStudyIds(prev => (prev.includes(id) ? prev.filter(x => x !== id) : [...prev, id]));
  };

  const toggleEncounter = id => {
    setSelectedEncounterIds(prev => (prev.includes(id) ? prev.filter(x => x !== id) : [...prev, id]));
  };

  const handleGenerate = async () => {
    if (selectedStudyIds.length === 0) {
      setIsSuccess(false);
      setNotice('Select at least one radiology study first.');
      return;
    }
    setBusy(true);
    setNotice('');
    try {
      const { data } = await generateBulkRadiology({
        encounterType: scope,
        source: sourceFilter,
        fromDate: fromDate || null,
        toDate: toDate || null,
        specialization: specialization || null,
        search: search.trim() || null,
        encounterIds: selectedEncounterIds.length > 0 ? selectedEncounterIds : null,
        studyIds: selectedStudyIds,
        count: Number(batchCount || 10),
        skipExisting,
        clinicalIndication: clinicalIndication.trim() || 'Diagnostic evaluation',
        performedBy: 'Radiology Technician',
        reportedBy: verifiedBy.trim() || 'Consultant Radiologist',
        verifiedBy: verifiedBy.trim() || 'Consultant Radiologist',
        entryDateTime: formatDateTimePayload(entryDateTime)
      });
      setIsSuccess(true);
      setNotice(
        `Generated ${data.ordersCreated} FREE ${scope} radiology order(s) with ${data.studiesReported} verified report(s).`
      );
      setSelectedEncounterIds([]);
      await Promise.all([loadSummary(), loadRecent()]);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Bulk radiology generation failed.'));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div style={{ display: 'grid', gap: 16 }}>
      <div className="card">
        <div className="card-header" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 10 }}>
          <div>
            <h2 style={{ margin: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
              <Scan size={20} color="#0d9488" /> Bulk {isIp ? 'IP' : 'OP'} Radiology (Free Auto-Verified)
            </h2>
            <p className="muted" style={{ margin: '4px 0 0' }}>
              Creates zero-rupee FREE {isIp ? 'IP Charge' : 'OP Bill'} + verified Radiology reports in one step.
            </p>
          </div>
          <button type="button" className="btn outline btn-sm" onClick={loadSummary} disabled={loading}>
            <RotateCcw size={14} /> Refresh
          </button>
        </div>

        {notice && <div className={`notice ${isSuccess ? 'success' : ''}`} style={{ marginBottom: 12 }}>{notice}</div>}

        <div className="grid-4" style={{ marginBottom: 12 }}>
          <div className="field">
            <label>Source</label>
            <select value={sourceFilter} onChange={e => setSourceFilter(e.target.value)}>
              <option value="ALL">All ({summary.totalEligible})</option>
              <option value="ACTUAL">Actual ({summary.actualCount})</option>
              <option value="SYSTEM">System ({summary.systemCount})</option>
            </select>
          </div>
          <div className="field">
            <label>From Date</label>
            <DateInput value={fromDate} onChange={setFromDate} />
          </div>
          <div className="field">
            <label>To Date</label>
            <DateInput value={toDate} onChange={setToDate} />
          </div>
          <div className="field">
            <label>Department</label>
            <select value={specialization} onChange={e => setSpecialization(e.target.value)}>
              <option value="">All Departments</option>
              {opDepartments.map(d => <option key={d.name} value={d.name}>{d.name}</option>)}
            </select>
          </div>
        </div>

        <div className="grid-4" style={{ marginBottom: 14 }}>
          <div className="field">
            <label>Search Patient / ID</label>
            <input type="text" value={search} onChange={e => setSearch(e.target.value)} placeholder="UHID / OPID / IPID / Name" />
          </div>
          <div className="field">
            <label>Batch Count</label>
            <input type="number" min={1} max={500} value={batchCount} onChange={e => setBatchCount(e.target.value)} />
          </div>
          <div className="field">
            <label>Entry Date &amp; Time</label>
            <input type="datetime-local" value={entryDateTime} onChange={e => setEntryDateTime(e.target.value)} />
          </div>
          <div className="field" style={{ display: 'flex', alignItems: 'end', gap: 8 }}>
            <button type="button" className="btn outline btn-sm" onClick={loadSummary}>Apply Filter</button>
            <button type="button" className="btn primary btn-sm" onClick={handleGenerate} disabled={busy}>
              <Sparkles size={14} /> {busy ? 'Generating...' : 'Generate Free Reports'}
            </button>
          </div>
        </div>

        <div style={{ border: '1px solid #cbd5e1', borderRadius: 8, padding: 10, background: '#f8fafc', marginBottom: 14 }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 8, flexWrap: 'wrap', gap: 8 }}>
            <strong style={{ fontSize: 13 }}>Radiology Studies ({selectedStudyIds.length} selected)</strong>
            <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
              <input type="text" placeholder="Filter studies..." value={studySearch} onChange={e => setStudySearch(e.target.value)} />
              <label style={{ display: 'flex', alignItems: 'center', gap: 6, fontSize: 12 }}>
                <input type="checkbox" checked={skipExisting} onChange={e => setSkipExisting(e.target.checked)} />
                Skip existing
              </label>
            </div>
          </div>
          <div style={{ display: 'flex', flexWrap: 'wrap', gap: 6, maxHeight: 140, overflowY: 'auto' }}>
            {filteredStudies.map(st => (
              <button
                key={st.id}
                type="button"
                className={`badge-btn ${selectedStudyIds.includes(st.id) ? 'ok' : ''}`}
                onClick={() => toggleStudy(st.id)}
              >
                {st.studyName} ({st.modalityType})
              </button>
            ))}
          </div>
        </div>

        <table className="table">
          <thead>
            <tr>
              <th style={{ width: 40 }}>Pick</th>
              <th>{isIp ? 'IPID' : 'OPID'} / UHID</th>
              <th>Patient</th>
              <th>Department / Doctor</th>
              <th>Source</th>
              <th>Status</th>
            </tr>
          </thead>
          <tbody>
            {pagedEncounters.map(c => (
              <tr key={c.encounterId}>
                <td>
                  <input
                    type="checkbox"
                    checked={selectedEncounterIds.includes(c.encounterId)}
                    onChange={() => toggleEncounter(c.encounterId)}
                  />
                </td>
                <td><strong>{c.encounterNo}</strong><div className="muted" style={{ fontSize: 11 }}>{c.pmrn}</div></td>
                <td>{c.patientName} ({formatAgeDisplay(c.age, c.ageUnit)} / {c.gender})</td>
                <td>{c.specialization} · {c.doctor}</td>
                <td><span className="pill">{c.dataSource}</span></td>
                <td>{c.hasExistingLabOrder ? <span className="pill ok">Has Order</span> : <span className="muted">Pending</span>}</td>
              </tr>
            ))}
          </tbody>
        </table>
        <PaginationBar
          page={encPage}
          pageSize={encPageSize}
          totalItems={(summary.encounters || []).length}
          onPageChange={setEncPage}
          onPageSizeChange={sz => { setEncPageSize(sz); setEncPage(1); }}
        />
      </div>

      <div className="card">
        <h3 style={{ marginTop: 0 }}>Recent Bulk FREE {scope} Radiology Orders</h3>
        {recentOrders.length === 0 ? (
          <div className="empty">No bulk free radiology orders yet.</div>
        ) : (
          <table className="table">
            <thead>
              <tr>
                <th>Order No</th>
                <th>Patient</th>
                <th>{isIp ? 'IPID' : 'OPID'}</th>
                <th>Studies</th>
                <th>Status</th>
                <th>Print</th>
              </tr>
            </thead>
            <tbody>
              {recentOrders.map(o => (
                <tr key={o.id}>
                  <td><strong>{o.radOrderNo}</strong></td>
                  <td>{o.patientName} ({o.pmrn})</td>
                  <td>{isIp ? o.ipid : o.opid}</td>
                  <td>{(o.items || []).map(i => i.studyName).join(', ')}</td>
                  <td><span className="pill ok">{o.status}</span></td>
                  <td>
                    <button type="button" className="badge-btn" onClick={() => exportRadiologyReportPdf({ order: o, action: 'print' })}>
                      <Printer size={12} /> Print
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </div>
  );
}
