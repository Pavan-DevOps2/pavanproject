import React, { useEffect, useRef, useState } from 'react';
import {
  AlertTriangle,
  CalendarClock,
  CheckCircle2,
  ClipboardEdit,
  PlusCircle,
  Printer,
  Scan,
  Search,
  ShieldCheck
} from 'lucide-react';
import {
  completeRadiologyScan,
  createRadiologyOrder,
  getRadiologyOrderById,
  getRadiologyOrders,
  getRadiologyStudies,
  getRadiologyTemplates,
  saveRadiologyReport,
  scheduleRadiologyItem,
  searchIpAdmissions,
  searchPatients,
  verifyRadiologyReport
} from './api';
import { useAuth } from './AuthContext';
import AsyncPatientSearchInput from './AsyncPatientSearchInput';
import DateInput from './DateInput';
import IpPatientPicker from './IpPatientPicker';
import PaginationBar from './PaginationBar';
import { exportRadiologyReportPdf } from './pdfReportUtils';
import { extractErrorMessage, getTodayIso, scrollElementIntoView } from './opUtils';

export default function RadiologyWorkbenchScreen({ encounterType = 'OP', initialOrderId = null }) {
  const { user, hasPermission } = useAuth();
  const canWorkbench = hasPermission('RAD_WORKBENCH') || hasPermission('RAD_VERIFY');
  const canVerify = hasPermission('RAD_VERIFY');
  const isIp = encounterType === 'IP';
  const actorName = user?.fullName || user?.username || '';

  const [notice, setNotice] = useState(null);
  const [studies, setStudies] = useState([]);
  const [templates, setTemplates] = useState([]);
  const [admissions, setAdmissions] = useState([]);

  // New Order Form
  const [patientQuery, setPatientQuery] = useState('');
  const [selectedOpPatient, setSelectedOpPatient] = useState(null);
  const [selectedIpAdmission, setSelectedIpAdmission] = useState(null);
  const [selectedStudyIds, setSelectedStudyIds] = useState([]);
  const [priority, setPriority] = useState('ROUTINE');
  const [clinicalIndication, setClinicalIndication] = useState('');
  const [orderNotes, setOrderNotes] = useState('');
  const [createBusy, setCreateBusy] = useState(false);

  // Order list & filters
  const [ordersPage, setOrdersPage] = useState({ content: [], page: 0, size: 10, totalElements: 0, totalPages: 0 });
  const [q, setQ] = useState('');
  const [modalityFilter, setModalityFilter] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [priorityFilter, setPriorityFilter] = useState('');
  const [fromDate, setFromDate] = useState(getTodayIso());
  const [toDate, setToDate] = useState(getTodayIso());

  // Active Order & Item Panels
  const [activeOrder, setActiveOrder] = useState(null);
  const [activeItem, setActiveItem] = useState(null);
  const [itemActionMode, setItemActionMode] = useState(''); // 'schedule' | 'scan' | 'report'
  const workspaceRef = useRef(null);

  const [schedForm, setSchedForm] = useState({
    scheduledAt: '',
    modalityRoom: '',
    portableScan: false,
    contrastUsed: 'NONE',
    contrastDetails: '',
    allergyScreened: false,
    renalCreatinineEgfr: '',
    pregnancyScreened: 'N/A',
    consentObtained: false
  });

  const [scanForm, setScanForm] = useState({
    performedBy: actorName || 'Radiology Technician',
    contrastUsed: 'NONE',
    contrastDetails: '',
    allergyScreened: false,
    renalCreatinineEgfr: '',
    pregnancyScreened: 'N/A',
    consentObtained: false,
    exposureOrDoseNotes: '',
    filmsOrMediaCount: '1',
    pacsOrImageLink: '',
    technicianNotes: ''
  });

  const [reportForm, setReportForm] = useState({
    technique: '',
    findings: '',
    impression: '',
    recommendation: '',
    criticalFinding: false,
    criticalNotifiedTo: '',
    reportedBy: actorName || 'Radiologist',
    verifiedBy: actorName || 'Dr. Radiologist'
  });

  const loadLookups = async () => {
    try {
      const reqs = [
        getRadiologyStudies({ activeOnly: true }),
        getRadiologyTemplates({ activeOnly: true })
      ];
      if (isIp) reqs.push(searchIpAdmissions('', 'ADMITTED'));
      const [sRes, tRes, aRes] = await Promise.all(reqs);
      setStudies(sRes.data || []);
      setTemplates(tRes.data || []);
      if (isIp && aRes) setAdmissions(aRes.data || []);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load radiology lookups.') });
    }
  };

  const loadOrders = async (page = 0, size = ordersPage.size) => {
    try {
      const res = await getRadiologyOrders({
        encounterType,
        modalityType: modalityFilter || undefined,
        status: statusFilter || undefined,
        priority: priorityFilter || undefined,
        fromDate: fromDate || undefined,
        toDate: toDate || undefined,
        q: q || undefined,
        page,
        size
      });
      setOrdersPage(res.data || { content: [], page: 0, size, totalElements: 0, totalPages: 0 });
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load radiology orders.') });
    }
  };

  useEffect(() => {
    loadLookups();
    loadOrders(0, 10);
  }, [encounterType]);

  useEffect(() => {
    if (!initialOrderId) return;
    getRadiologyOrderById(initialOrderId)
      .then(res => {
        setActiveOrder(res.data);
        setActiveItem(null);
        setItemActionMode('');
        setTimeout(() => scrollElementIntoView(workspaceRef.current, 'start'), 50);
      })
      .catch(() => {});
  }, [initialOrderId]);

  const toggleStudySelection = id => {
    setSelectedStudyIds(prev => (prev.includes(id) ? prev.filter(x => x !== id) : [...prev, id]));
  };

  const submitNewOrder = async e => {
    e.preventDefault();
    setNotice(null);
    if (isIp && !selectedIpAdmission) {
      setNotice({ type: 'error', text: 'Select an admitted IP patient first.' });
      return;
    }
    if (!isIp && !selectedOpPatient) {
      setNotice({ type: 'error', text: 'Search and select a registered OP patient first.' });
      return;
    }
    if (selectedStudyIds.length === 0) {
      setNotice({ type: 'error', text: 'Select at least one radiology study/procedure.' });
      return;
    }
    setCreateBusy(true);
    try {
      const res = await createRadiologyOrder({
        encounterType,
        patientId: isIp ? selectedIpAdmission.patientId : selectedOpPatient.id,
        opid: isIp ? selectedIpAdmission.opid : selectedOpPatient.opid,
        ipAdmissionId: isIp ? selectedIpAdmission.id : null,
        ipid: isIp ? selectedIpAdmission.ipid : null,
        orderingDoctor: isIp ? selectedIpAdmission.doctor : selectedOpPatient.doctor,
        priority,
        billingStatus: 'UNBILLED',
        clinicalIndication: clinicalIndication.trim(),
        notes: orderNotes.trim() || null,
        studyIds: selectedStudyIds
      });
      setNotice({ type: 'success', text: `Created Radiology Order ${res.data.radOrderNo} (${res.data.accessionNo}).` });
      setSelectedStudyIds([]);
      setClinicalIndication('');
      setOrderNotes('');
      setActiveOrder(res.data);
      await loadOrders(0, ordersPage.size);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to create radiology order.') });
    } finally {
      setCreateBusy(false);
    }
  };

  const openOrder = async orderId => {
    try {
      const res = await getRadiologyOrderById(orderId);
      setActiveOrder(res.data);
      setActiveItem(null);
      setItemActionMode('');
      setTimeout(() => scrollElementIntoView(workspaceRef.current, 'start'), 50);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to open order.') });
    }
  };

  const openItemAction = (item, mode) => {
    setActiveItem(item);
    setItemActionMode(mode);
    if (mode === 'schedule') {
      setSchedForm({
        scheduledAt: item.scheduledAt ? String(item.scheduledAt).slice(0, 16) : '',
        modalityRoom: item.modalityRoom || '',
        portableScan: Boolean(item.portableScan),
        contrastUsed: item.contrastUsed || (item.contrastApplicable ? 'IV' : 'NONE'),
        contrastDetails: item.contrastDetails || '',
        allergyScreened: Boolean(item.allergyScreened),
        renalCreatinineEgfr: item.renalCreatinineEgfr || '',
        pregnancyScreened: item.pregnancyScreened || 'N/A',
        consentObtained: Boolean(item.consentObtained)
      });
    } else if (mode === 'scan') {
      setScanForm({
        performedBy: item.performedBy || actorName || 'Radiology Technician',
        contrastUsed: item.contrastUsed || 'NONE',
        contrastDetails: item.contrastDetails || '',
        allergyScreened: Boolean(item.allergyScreened),
        renalCreatinineEgfr: item.renalCreatinineEgfr || '',
        pregnancyScreened: item.pregnancyScreened || 'N/A',
        consentObtained: Boolean(item.consentObtained),
        exposureOrDoseNotes: item.exposureOrDoseNotes || '',
        filmsOrMediaCount: String(item.filmsOrMediaCount ?? 1),
        pacsOrImageLink: item.pacsOrImageLink || '',
        technicianNotes: item.technicianNotes || ''
      });
    } else if (mode === 'report') {
      setReportForm({
        technique: item.technique || '',
        findings: item.findings || '',
        impression: item.impression || '',
        recommendation: item.recommendation || '',
        criticalFinding: Boolean(item.criticalFinding),
        criticalNotifiedTo: item.criticalNotifiedTo || '',
        reportedBy: item.reportedBy || actorName || 'Radiologist',
        verifiedBy: item.verifiedBy || actorName || 'Dr. Radiologist'
      });
    }
  };

  const submitSchedule = async e => {
    e.preventDefault();
    if (!activeItem) return;
    setNotice(null);
    try {
      const res = await scheduleRadiologyItem(activeItem.id, {
        ...schedForm,
        scheduledAt: schedForm.scheduledAt ? `${schedForm.scheduledAt}:00` : null
      });
      setActiveOrder(res.data);
      setActiveItem(null);
      setItemActionMode('');
      setNotice({ type: 'success', text: `Scheduled ${activeItem.studyName}.` });
      await loadOrders(ordersPage.page, ordersPage.size);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to schedule scan.') });
    }
  };

  const submitScanComplete = async e => {
    e.preventDefault();
    if (!activeItem) return;
    setNotice(null);
    try {
      const res = await completeRadiologyScan(activeItem.id, {
        ...scanForm,
        filmsOrMediaCount: Number(scanForm.filmsOrMediaCount || 0)
      });
      setActiveOrder(res.data);
      setActiveItem(null);
      setItemActionMode('');
      setNotice({ type: 'success', text: `Scan acquisition completed for ${activeItem.studyName}.` });
      await loadOrders(ordersPage.page, ordersPage.size);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Scan completion blocked by validation/safety check.') });
    }
  };

  const submitSaveReport = async e => {
    e.preventDefault();
    if (!activeItem) return;
    setNotice(null);
    try {
      const res = await saveRadiologyReport(activeItem.id, reportForm);
      setActiveOrder(res.data);
      setActiveItem(null);
      setItemActionMode('');
      setNotice({ type: 'success', text: `Preliminary report saved for ${activeItem.studyName}.` });
      await loadOrders(ordersPage.page, ordersPage.size);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to save report.') });
    }
  };

  const submitVerifyReport = async () => {
    if (!activeItem) return;
    setNotice(null);
    try {
      const res = await verifyRadiologyReport(activeItem.id, {
        verifiedBy: reportForm.verifiedBy,
        technique: reportForm.technique,
        findings: reportForm.findings,
        impression: reportForm.impression,
        recommendation: reportForm.recommendation,
        criticalFinding: reportForm.criticalFinding,
        criticalNotifiedTo: reportForm.criticalNotifiedTo
      });
      setActiveOrder(res.data);
      setActiveItem(null);
      setItemActionMode('');
      setNotice({ type: 'success', text: `Verified & released report for ${activeItem.studyName}.` });
      await loadOrders(ordersPage.page, ordersPage.size);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Verification failed.') });
    }
  };

  const applyTemplate = tplId => {
    const tpl = templates.find(t => String(t.id) === String(tplId));
    if (!tpl) return;
    setReportForm(f => ({
      ...f,
      technique: tpl.defaultTechnique || f.technique,
      findings: tpl.defaultFindings || f.findings,
      impression: tpl.defaultImpression || f.impression
    }));
  };

  return (
    <div className="old-reg-stack">
      {notice && <div className={`notice ${notice.type}`}>{notice.text}</div>}

      {canWorkbench && (
        <form className="card form-card" onSubmit={submitNewOrder}>
          <div className="section-title" style={{ marginTop: 0 }}>
            <div className="section-icon"><Scan size={18} /></div>
            <div>
              <h2>{isIp ? 'New IP Radiology Order' : 'New OP Radiology Order'}</h2>
              <p>Create manual requisitions or manage orders auto-generated from {isIp ? 'IP Billing / Ward Services' : 'OP Billing'}.</p>
            </div>
          </div>

          <div className="four-col-grid" style={{ marginBottom: 14 }}>
            <div className="field span-2">
              <label>{isIp ? 'Select Admitted IP Patient *' : 'Search OP Patient (UHID / OPID / Name) *'}</label>
              {isIp ? (
                <IpPatientPicker
                  patients={admissions}
                  selectedIpid={selectedIpAdmission?.ipid || ''}
                  onSelect={p => setSelectedIpAdmission(p)}
                />
              ) : (
                <AsyncPatientSearchInput
                  value={patientQuery}
                  onChange={v => {
                    setPatientQuery(v);
                    if (!v) setSelectedOpPatient(null);
                  }}
                  onSelect={p => {
                    setSelectedOpPatient(p);
                    setPatientQuery(`${[p.firstName, p.lastName].filter(Boolean).join(' ')} (${p.pmrn})`);
                  }}
                  fetchResults={qry => searchPatients(qry).then(res => res.data || [])}
                  getOptionKey={p => p.id}
                  renderPrimary={p => `${[p.firstName, p.middleName, p.lastName].filter(Boolean).join(' ')} (${p.pmrn})`}
                  renderSecondary={p => `OPID: ${p.opid || '-'} · Dr. ${p.doctor || '-'}`}
                  placeholder="Type UHID, OPID, name, or mobile..."
                />
              )}
            </div>
            <div className="field">
              <label>Priority <b>*</b></label>
              <select value={priority} onChange={e => setPriority(e.target.value)}>
                <option value="ROUTINE">Routine</option>
                <option value="STAT">STAT (Urgent)</option>
              </select>
            </div>
            <div className="field">
              <label>Notes</label>
              <input value={orderNotes} onChange={e => setOrderNotes(e.target.value)} placeholder="Optional clinical note" />
            </div>
            <div className="field wide">
              <label>Clinical Indication / Provisional Diagnosis <b>*</b></label>
              <input
                required
                value={clinicalIndication}
                onChange={e => setClinicalIndication(e.target.value)}
                placeholder="Reason for imaging study (required for radiologist interpretation)"
              />
            </div>
          </div>

          <div className="dept-checklist-box" style={{ marginTop: 0 }}>
            <div className="dept-checklist-head">
              <b>Select Imaging Studies ({selectedStudyIds.length} selected)</b>
            </div>
            <div className="dept-checklist-grid" style={{ gridTemplateColumns: 'repeat(auto-fill, minmax(230px, 1fr))' }}>
              {studies.map(s => (
                <label key={s.id} className="check-pill">
                  <input
                    type="checkbox"
                    checked={selectedStudyIds.includes(s.id)}
                    onChange={() => toggleStudySelection(s.id)}
                  />
                  <span>
                    <b>{s.studyName}</b> ({s.modalityType})
                  </span>
                </label>
              ))}
            </div>
          </div>

          <div className="form-actions">
            <button type="submit" className="btn primary" disabled={createBusy}>
              <PlusCircle size={15} /> {createBusy ? 'Creating Order...' : 'Create Radiology Order'}
            </button>
          </div>
        </form>
      )}

      <div className="card search-card">
        <div className="section-title" style={{ marginTop: 0 }}>
          <div className="section-icon"><Search size={18} /></div>
          <div>
            <h2>{isIp ? 'IP Radiology Worklist' : 'OP Radiology Worklist'} ({ordersPage.totalElements})</h2>
            <p>Filter orders by investigation, workflow stage, STAT priority, or date range.</p>
          </div>
        </div>

        <div className="four-col-grid" style={{ marginBottom: 14 }}>
          <div className="field">
            <label>From Date</label>
            <DateInput value={fromDate} onChange={setFromDate} />
          </div>
          <div className="field">
            <label>To Date</label>
            <DateInput value={toDate} onChange={setToDate} />
          </div>
          <div className="field">
            <label>Investigation</label>
            <select value={modalityFilter} onChange={e => setModalityFilter(e.target.value)}>
              <option value="">All Investigations</option>
              <option value="XRAY">X-Ray</option>
              <option value="USG">USG</option>
              <option value="CT">CT</option>
              <option value="MRI">MRI</option>
              <option value="ECG">ECG</option>
              <option value="ECHO">ECHO</option>
            </select>
          </div>
          <div className="field">
            <label>Status</label>
            <select value={statusFilter} onChange={e => setStatusFilter(e.target.value)}>
              <option value="">All Statuses</option>
              <option value="ORDERED">Ordered</option>
              <option value="SCHEDULED">Scheduled</option>
              <option value="SCAN_COMPLETED">Scan Completed</option>
              <option value="REPORTED">Reported</option>
              <option value="VERIFIED">Verified</option>
            </select>
          </div>
          <div className="field">
            <label>Priority</label>
            <select value={priorityFilter} onChange={e => setPriorityFilter(e.target.value)}>
              <option value="">All Priorities</option>
              <option value="ROUTINE">Routine</option>
              <option value="STAT">STAT</option>
            </select>
          </div>
          <div className="field span-2">
            <label>Search Order / Accession / Patient</label>
            <input value={q} onChange={e => setQ(e.target.value)} placeholder="RAD- / ACC- / UHID / Name..." />
          </div>
          <div className="field" style={{ display: 'flex', alignItems: 'flex-end' }}>
            <button type="button" className="btn primary" style={{ width: '100%' }} onClick={() => loadOrders(0, ordersPage.size)}>
              <Search size={14} /> Search
            </button>
          </div>
        </div>

        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Order / Accession</th>
                <th>Patient</th>
                <th>Studies</th>
                <th>Billing / Priority</th>
                <th>Status</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {ordersPage.content.length === 0 ? (
                <tr><td colSpan={6} className="empty">No radiology orders found for selected filters.</td></tr>
              ) : ordersPage.content.map(o => (
                <tr key={o.id}>
                  <td><b>{o.radOrderNo}</b><small>{o.accessionNo}</small></td>
                  <td>
                    <b>{o.patientName}</b>
                    <small>{o.ipid || o.opid || o.pmrn}</small>
                  </td>
                  <td style={{ whiteSpace: 'normal' }}>{(o.items || []).map(i => i.studyName).join(', ')}</td>
                  <td>
                    <span className="badge locked-badge">{o.billingStatus}</span>{' '}
                    {o.priority === 'STAT' && <span className="badge" style={{ background: '#fee2e2', color: '#b91c1c' }}>STAT</span>}
                  </td>
                  <td>
                    <span className={`badge ${o.status === 'VERIFIED' ? 'source-actual' : 'source-system'}`}>{o.status}</span>
                    {o.hasCriticalFinding && <small style={{ color: '#b91c1c', fontWeight: 700 }}>CRITICAL ALERT</small>}
                  </td>
                  <td>
                    <div className="row-actions">
                      <button type="button" className="btn outline btn-sm" onClick={() => openOrder(o.id)}>Open</button>
                      <button type="button" className="btn light btn-sm" onClick={() => exportRadiologyReportPdf({ order: o, action: 'print' })}>
                        <Printer size={13} /> Print
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        <PaginationBar
          totalItems={ordersPage.totalElements}
          currentPage={ordersPage.page + 1}
          pageSize={ordersPage.size}
          onPageChange={p => loadOrders(p - 1, ordersPage.size)}
          onPageSizeChange={sz => loadOrders(0, sz)}
        />
      </div>

      {activeOrder && (
        <div className="card form-card" ref={workspaceRef}>
          <div className="old-reg-header" style={{ marginBottom: 14 }}>
            <div>
              <span className="badge">{activeOrder.radOrderNo}</span>{' '}
              <span className="badge locked-badge">{activeOrder.accessionNo}</span>{' '}
              <span className={`badge ${activeOrder.status === 'VERIFIED' ? 'source-actual' : 'source-system'}`}>
                {activeOrder.status}
              </span>
              <h2 className="selected-patient-name">{activeOrder.patientName} ({activeOrder.pmrn})</h2>
              <p style={{ margin: '4px 0 0', fontSize: 12, color: '#6d8095' }}>
                {activeOrder.encounterType === 'IP'
                  ? `IPID: ${activeOrder.ipid} (${activeOrder.wardName} / ${activeOrder.bedNumber})`
                  : `OPID: ${activeOrder.opid || '-'}`}{' '}
                · Dr. {activeOrder.orderingDoctor || '-'} · Indication: {activeOrder.clinicalIndication}
              </p>
            </div>
            <div className="actions">
              <button
                type="button"
                className="btn outline btn-sm"
                onClick={() => exportRadiologyReportPdf({ order: activeOrder, action: 'print' })}
              >
                <Printer size={14} /> Print Full Report
              </button>
            </div>
          </div>

          <div className="table-wrap" style={{ marginBottom: 16 }}>
            <table>
              <thead>
                <tr>
                  <th>Study</th>
                  <th>Investigation / Room</th>
                  <th>Safety / Contrast</th>
                  <th>Status</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {(activeOrder.items || []).map(it => (
                  <tr key={it.id}>
                    <td>
                      <b>{it.studyName}</b>
                      <small>{it.studyCode} · TAT {it.tatHours}h {it.overdueTat ? '· OVERDUE' : ''}</small>
                    </td>
                    <td>{it.modalityName} ({it.modalityRoom || '-'})</td>
                    <td>
                      {it.contrastUsed} · Consent: {it.consentObtained ? 'Yes' : 'No'} · Allergy: {it.allergyScreened ? 'Yes' : 'No'}
                    </td>
                    <td>
                      <span className={`badge ${it.itemStatus === 'VERIFIED' ? 'source-actual' : 'source-system'}`}>
                        {it.itemStatus}
                      </span>
                      {it.criticalFinding && <small style={{ color: '#b91c1c', fontWeight: 700 }}><AlertTriangle size={11} /> CRITICAL</small>}
                    </td>
                    <td>
                      <div className="row-actions">
                        {canWorkbench && (it.itemStatus === 'ORDERED' || it.itemStatus === 'SCHEDULED') && (
                          <>
                            <button type="button" className="btn light btn-sm" onClick={() => openItemAction(it, 'schedule')}>
                              <CalendarClock size={13} /> Schedule &amp; Safety
                            </button>
                            <button type="button" className="btn outline btn-sm" onClick={() => openItemAction(it, 'scan')}>
                              <CheckCircle2 size={13} /> Complete Scan
                            </button>
                          </>
                        )}
                        {(canWorkbench || canVerify) && it.itemStatus !== 'ORDERED' && it.itemStatus !== 'SCHEDULED' && (
                          <button type="button" className="btn primary btn-sm" onClick={() => openItemAction(it, 'report')}>
                            <ClipboardEdit size={13} /> {it.itemStatus === 'VERIFIED' ? 'View Report' : 'Report / Verify'}
                          </button>
                        )}
                        <button
                          type="button"
                          className="btn light btn-sm"
                          onClick={() => exportRadiologyReportPdf({ order: activeOrder, item: it, action: 'print' })}
                        >
                          <Printer size={13} /> PDF
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          {activeItem && itemActionMode === 'schedule' && (
            <form onSubmit={submitSchedule} className="readonly-grid" style={{ padding: 14 }}>
              <h3 style={{ marginTop: 0 }}>Schedule &amp; Pre-Scan Safety — {activeItem.studyName}</h3>
              <div className="four-col-grid">
                <div className="field">
                  <label>Scheduled Date &amp; Time</label>
                  <input type="datetime-local" value={schedForm.scheduledAt} onChange={e => setSchedForm(f => ({ ...f, scheduledAt: e.target.value }))} />
                </div>
                <div className="field">
                  <label>Investigation Room</label>
                  <input value={schedForm.modalityRoom} onChange={e => setSchedForm(f => ({ ...f, modalityRoom: e.target.value }))} />
                </div>
                <div className="field">
                  <label>Contrast Used</label>
                  <select value={schedForm.contrastUsed} onChange={e => setSchedForm(f => ({ ...f, contrastUsed: e.target.value }))}>
                    <option value="NONE">None</option>
                    <option value="IV">IV Contrast</option>
                    <option value="ORAL">Oral Contrast</option>
                    <option value="BOTH">IV + Oral</option>
                  </select>
                </div>
                <div className="field">
                  <label>Pregnancy Screening</label>
                  <select value={schedForm.pregnancyScreened} onChange={e => setSchedForm(f => ({ ...f, pregnancyScreened: e.target.value }))}>
                    <option value="N/A">N/A</option>
                    <option value="NEGATIVE">Negative</option>
                    <option value="PREGNANT_CAUTION">Pregnant / Caution</option>
                  </select>
                </div>
                <div className="field">
                  <label>Contrast Agent / Volume</label>
                  <input value={schedForm.contrastDetails} onChange={e => setSchedForm(f => ({ ...f, contrastDetails: e.target.value }))} placeholder="e.g. Iohexol 80ml" />
                </div>
                <div className="field">
                  <label>Renal Creatinine / eGFR</label>
                  <input value={schedForm.renalCreatinineEgfr} onChange={e => setSchedForm(f => ({ ...f, renalCreatinineEgfr: e.target.value }))} placeholder="e.g. 0.9 mg/dL (eGFR 88)" />
                </div>
                <div className="field span-2" style={{ display: 'flex', gap: 14, alignItems: 'center', flexWrap: 'wrap' }}>
                  <label style={{ display: 'flex', gap: 6, margin: 0 }}><input type="checkbox" checked={schedForm.portableScan} onChange={e => setSchedForm(f => ({ ...f, portableScan: e.target.checked }))} /> Portable / Bedside</label>
                  <label style={{ display: 'flex', gap: 6, margin: 0 }}><input type="checkbox" checked={schedForm.allergyScreened} onChange={e => setSchedForm(f => ({ ...f, allergyScreened: e.target.checked }))} /> Allergy Screened</label>
                  <label style={{ display: 'flex', gap: 6, margin: 0 }}><input type="checkbox" checked={schedForm.consentObtained} onChange={e => setSchedForm(f => ({ ...f, consentObtained: e.target.checked }))} /> Consent Signed</label>
                </div>
              </div>
              <div className="form-actions">
                <button type="button" className="btn light btn-sm" onClick={() => setActiveItem(null)}>Cancel</button>
                <button type="submit" className="btn primary btn-sm">Save Schedule &amp; Safety</button>
              </div>
            </form>
          )}

          {activeItem && itemActionMode === 'scan' && (
            <form onSubmit={submitScanComplete} className="readonly-grid" style={{ padding: 14 }}>
              <h3 style={{ marginTop: 0 }}>Scan Acquisition — {activeItem.studyName}</h3>
              <div className="four-col-grid">
                <div className="field">
                  <label>Performed By (Technician) <b>*</b></label>
                  <input required value={scanForm.performedBy} onChange={e => setScanForm(f => ({ ...f, performedBy: e.target.value }))} />
                </div>
                <div className="field">
                  <label>Contrast Used</label>
                  <select value={scanForm.contrastUsed} onChange={e => setScanForm(f => ({ ...f, contrastUsed: e.target.value }))}>
                    <option value="NONE">None</option>
                    <option value="IV">IV Contrast</option>
                    <option value="ORAL">Oral Contrast</option>
                    <option value="BOTH">IV + Oral</option>
                  </select>
                </div>
                <div className="field">
                  <label>Contrast Agent / Dose</label>
                  <input value={scanForm.contrastDetails} onChange={e => setScanForm(f => ({ ...f, contrastDetails: e.target.value }))} />
                </div>
                <div className="field">
                  <label>Renal Creatinine / eGFR</label>
                  <input value={scanForm.renalCreatinineEgfr} onChange={e => setScanForm(f => ({ ...f, renalCreatinineEgfr: e.target.value }))} />
                </div>
                <div className="field">
                  <label>Dose / Exposure (kVp/mAs/DLP)</label>
                  <input value={scanForm.exposureOrDoseNotes} onChange={e => setScanForm(f => ({ ...f, exposureOrDoseNotes: e.target.value }))} />
                </div>
                <div className="field">
                  <label>Films / CDs Issued</label>
                  <input type="number" min="0" value={scanForm.filmsOrMediaCount} onChange={e => setScanForm(f => ({ ...f, filmsOrMediaCount: e.target.value }))} />
                </div>
                <div className="field span-2">
                  <label>PACS / DICOM Viewer Link</label>
                  <input value={scanForm.pacsOrImageLink} onChange={e => setScanForm(f => ({ ...f, pacsOrImageLink: e.target.value }))} placeholder="https://pacs.../study/..." />
                </div>
                <div className="field span-2" style={{ display: 'flex', gap: 14, alignItems: 'center' }}>
                  <label style={{ display: 'flex', gap: 6, margin: 0 }}><input type="checkbox" checked={scanForm.allergyScreened} onChange={e => setScanForm(f => ({ ...f, allergyScreened: e.target.checked }))} /> Allergy Screened</label>
                  <label style={{ display: 'flex', gap: 6, margin: 0 }}><input type="checkbox" checked={scanForm.consentObtained} onChange={e => setScanForm(f => ({ ...f, consentObtained: e.target.checked }))} /> Consent Obtained</label>
                </div>
                <div className="field span-2">
                  <label>Technician Notes</label>
                  <input value={scanForm.technicianNotes} onChange={e => setScanForm(f => ({ ...f, technicianNotes: e.target.value }))} />
                </div>
              </div>
              <div className="form-actions">
                <button type="button" className="btn light btn-sm" onClick={() => setActiveItem(null)}>Cancel</button>
                <button type="submit" className="btn primary btn-sm">Complete Scan Acquisition</button>
              </div>
            </form>
          )}

          {activeItem && itemActionMode === 'report' && (
            <form onSubmit={submitSaveReport} className="readonly-grid" style={{ padding: 14 }}>
              <div className="section-heading-row" style={{ marginBottom: 10 }}>
                <h3 style={{ margin: 0 }}>Radiology Reporting &amp; Verification — {activeItem.studyName}</h3>
                {activeItem.itemStatus !== 'VERIFIED' && (
                  <select style={{ width: 'auto' }} defaultValue="" onChange={e => applyTemplate(e.target.value)}>
                    <option value="">Load Normal Template...</option>
                    {templates
                      .filter(t => t.modalityType === activeItem.modalityType)
                      .map(t => (
                        <option key={t.id} value={t.id}>{t.templateName}</option>
                      ))}
                  </select>
                )}
              </div>
              <div className="four-col-grid">
                <div className="field wide">
                  <label>Technique / Protocol <b>*</b></label>
                  <input required disabled={activeItem.itemStatus === 'VERIFIED'} value={reportForm.technique} onChange={e => setReportForm(f => ({ ...f, technique: e.target.value }))} />
                </div>
                <div className="field wide">
                  <label>Findings <b>*</b></label>
                  <textarea rows={4} required disabled={activeItem.itemStatus === 'VERIFIED'} value={reportForm.findings} onChange={e => setReportForm(f => ({ ...f, findings: e.target.value }))} />
                </div>
                <div className="field wide">
                  <label>Impression / Conclusion <b>*</b></label>
                  <textarea rows={2} required disabled={activeItem.itemStatus === 'VERIFIED'} value={reportForm.impression} onChange={e => setReportForm(f => ({ ...f, impression: e.target.value }))} />
                </div>
                <div className="field span-2">
                  <label>Recommendation</label>
                  <input disabled={activeItem.itemStatus === 'VERIFIED'} value={reportForm.recommendation} onChange={e => setReportForm(f => ({ ...f, recommendation: e.target.value }))} />
                </div>
                <div className="field">
                  <label>Reported By <b>*</b></label>
                  <input required disabled={activeItem.itemStatus === 'VERIFIED'} value={reportForm.reportedBy} onChange={e => setReportForm(f => ({ ...f, reportedBy: e.target.value }))} />
                </div>
                <div className="field">
                  <label>Verified By (Radiologist)</label>
                  <input disabled={activeItem.itemStatus === 'VERIFIED'} value={reportForm.verifiedBy} onChange={e => setReportForm(f => ({ ...f, verifiedBy: e.target.value }))} />
                </div>
                <div className="field span-2" style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                  <label style={{ display: 'flex', alignItems: 'center', gap: 6, margin: 0, color: '#b91c1c' }}>
                    <input type="checkbox" disabled={activeItem.itemStatus === 'VERIFIED'} checked={reportForm.criticalFinding} onChange={e => setReportForm(f => ({ ...f, criticalFinding: e.target.checked }))} />
                    Flag Critical Clinical Finding Alert
                  </label>
                </div>
                {reportForm.criticalFinding && (
                  <div className="field span-2">
                    <label>Critical Finding Notified To (Doctor / Time) <b>*</b></label>
                    <input required disabled={activeItem.itemStatus === 'VERIFIED'} value={reportForm.criticalNotifiedTo} onChange={e => setReportForm(f => ({ ...f, criticalNotifiedTo: e.target.value }))} placeholder="e.g. Dr. Mehta at 17:45" />
                  </div>
                )}
              </div>
              <div className="form-actions">
                <button type="button" className="btn light btn-sm" onClick={() => setActiveItem(null)}>Close</button>
                {activeItem.itemStatus !== 'VERIFIED' && (
                  <>
                    <button type="submit" className="btn outline btn-sm">Save Preliminary Report</button>
                    {canVerify && (
                      <button type="button" className="btn primary btn-sm" onClick={submitVerifyReport}>
                        <ShieldCheck size={14} /> Verify &amp; Release Report
                      </button>
                    )}
                  </>
                )}
              </div>
            </form>
          )}
        </div>
      )}
    </div>
  );
}
