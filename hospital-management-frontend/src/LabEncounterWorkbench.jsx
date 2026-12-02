import React, { useEffect, useState } from 'react';
import {
  CheckCircle2,
  ClipboardEdit,
  FileText,
  FlaskConical,
  PlusCircle,
  Printer,
  RotateCcw,
  Search,
  ShieldCheck,
  Trash2
} from 'lucide-react';
import {
  collectLabSample,
  createLabOrder,
  enterLabResults,
  getLabOrderById,
  getLabOrders,
  getLabTests,
  lookupOpForIp,
  searchIpAdmissions,
  verifyLabTest
} from './api';
import PaginationBar from './PaginationBar';
import SuggestionSelectInput from './SuggestionSelectInput';
import { exportLabReportPdf } from './pdfReportUtils';
import { extractErrorMessage, formatMoney } from './opUtils';

function parseSensitivity(jsonStr) {
  if (!jsonStr) {
    return [
      { antibiotic: 'Amikacin', sensitivity: 'Sensitive (S)' },
      { antibiotic: 'Ciprofloxacin', sensitivity: 'Resistant (R)' },
      { antibiotic: 'Nitrofurantoin', sensitivity: 'Sensitive (S)' }
    ];
  }
  try {
    const parsed = JSON.parse(jsonStr);
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

export default function LabEncounterWorkbench({ encounterType = 'OP' }) {
  const isIp = encounterType === 'IP';

  const [lookupQuery, setLookupQuery] = useState('');
  const [lookupRows, setLookupRows] = useState([]);
  const [selectedPatientCtx, setSelectedPatientCtx] = useState(null);

  const [availableTests, setAvailableTests] = useState([]);
  const [testSearch, setTestSearch] = useState('');
  const [orderTests, setOrderTests] = useState([]);
  const [priority, setPriority] = useState(isIp ? 'STAT' : 'ROUTINE');
  const [orderingDoctor, setOrderingDoctor] = useState('');
  const [postChargeToIp, setPostChargeToIp] = useState(true);
  const [notes, setNotes] = useState('');

  const [orders, setOrders] = useState([]);
  const [totalOrders, setTotalOrders] = useState(0);
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(10);
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [priorityFilter, setPriorityFilter] = useState('');

  const [activeOrder, setActiveOrder] = useState(null);
  const [activeOrderTest, setActiveOrderTest] = useState(null);
  const [resultInputs, setResultInputs] = useState([]);
  const [enteredBy, setEnteredBy] = useState('Lab Technician');
  const [descriptiveFindings, setDescriptiveFindings] = useState('');
  const [descriptiveImpression, setDescriptiveImpression] = useState('');
  const [cultureOrganism, setCultureOrganism] = useState('');
  const [cultureColonyCount, setCultureColonyCount] = useState('');
  const [antibiotics, setAntibiotics] = useState([]);
  const [pathologistNote, setPathologistNote] = useState('');
  const [verifiedBy, setVerifiedBy] = useState('Dr. Pathologist');

  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState('');
  const [isSuccess, setIsSuccess] = useState(false);

  const loadQueue = async (
    nextPage = page,
    nextSize = pageSize,
    nextSearch = search,
    nextStatus = statusFilter,
    nextPriority = priorityFilter
  ) => {
    try {
      const params = {
        encounterType,
        page: nextPage - 1,
        size: nextSize
      };
      if (nextSearch.trim()) params.search = nextSearch.trim();
      if (nextStatus) params.status = nextStatus;
      if (nextPriority) params.priority = nextPriority;
      const { data } = await getLabOrders(params);
      setOrders(data.content || []);
      setTotalOrders(data.totalElements || 0);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, `Failed to load ${encounterType} lab worklist.`));
    }
  };

  useEffect(() => {
    setSelectedPatientCtx(null);
    setLookupRows([]);
    setLookupQuery('');
    setOrderTests([]);
    setActiveOrder(null);
    setActiveOrderTest(null);
    setPriority(isIp ? 'STAT' : 'ROUTINE');
    setPage(1);
    loadQueue(1, pageSize, '', '', '');
  }, [encounterType]);

  useEffect(() => {
    getLabTests({ active: true, size: 200 })
      .then(({ data }) => setAvailableTests(data.content || []))
      .catch(() => {});
  }, []);

  useEffect(() => {
    loadQueue();
  }, [page, pageSize]);

  const handleLookupPatient = async e => {
    e.preventDefault();
    try {
      if (isIp) {
        const { data } = await searchIpAdmissions(lookupQuery, 'ADMITTED');
        setLookupRows(data || []);
      } else {
        const { data } = await lookupOpForIp(lookupQuery);
        setLookupRows(data || []);
      }
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to search patients.'));
    }
  };

  const selectLookupRow = row => {
    if (isIp) {
      setSelectedPatientCtx({
        ipAdmissionId: row.id,
        ipid: row.ipid,
        pmrn: row.pmrn,
        name: row.patientName,
        meta: `${row.wardName} / Bed ${row.bedNumber} · ${row.doctor}`,
        doctor: row.doctor || ''
      });
      setOrderingDoctor(row.doctor || '');
    } else {
      const fullName = [row.title, row.firstName, row.lastName].filter(Boolean).join(' ');
      setSelectedPatientCtx({
        patientId: row.patientId,
        opid: row.opid,
        pmrn: row.pmrn,
        name: fullName,
        meta: `${row.specialization} · ${row.doctor}`,
        doctor: row.doctor || ''
      });
      setOrderingDoctor(row.doctor || '');
    }
    setLookupRows([]);
  };

  const addTestToOrder = test => {
    if (!test) return;
    if (orderTests.some(t => t.id === test.id)) return;
    setOrderTests(prev => [...prev, test]);
  };

  const handlePlaceOrder = async e => {
    e.preventDefault();
    if (!selectedPatientCtx) {
      setIsSuccess(false);
      setNotice(`Search and select an ${encounterType} patient first.`);
      return;
    }
    if (orderTests.length === 0) {
      setIsSuccess(false);
      setNotice('Add at least one investigation.');
      return;
    }
    setBusy(true);
    setNotice('');
    try {
      const { data } = await createLabOrder({
        encounterType,
        patientId: selectedPatientCtx.patientId || null,
        opid: selectedPatientCtx.opid || null,
        ipAdmissionId: selectedPatientCtx.ipAdmissionId || null,
        ipid: selectedPatientCtx.ipid || null,
        orderingDoctor: orderingDoctor.trim() || null,
        priority,
        postChargeToIp: isIp ? postChargeToIp : false,
        notes: notes.trim() || null,
        testIds: orderTests.map(t => t.id)
      });
      setIsSuccess(true);
      setNotice(`${encounterType} Lab Order ${data.labOrderNo} created cleanly.`);
      setOrderTests([]);
      setNotes('');
      setActiveOrder(data);
      setPage(1);
      loadQueue(1, pageSize, search, statusFilter, priorityFilter);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to create lab order.'));
    } finally {
      setBusy(false);
    }
  };

  const openOrderWorkspace = async orderId => {
    try {
      const { data } = await getLabOrderById(orderId);
      setActiveOrder(data);
      if (data.tests?.length) {
        selectOrderTestForEntry(data.tests[0]);
      } else {
        setActiveOrderTest(null);
      }
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to open lab order.'));
    }
  };

  const selectOrderTestForEntry = ot => {
    setActiveOrderTest(ot);
    setResultInputs(
      (ot.values || []).map(v => ({
        ...v,
        resultValue: v.resultValue ?? '',
        abnormalFlag: v.abnormalFlag || 'NORMAL',
        remarks: v.remarks ?? ''
      }))
    );
    setDescriptiveFindings(ot.descriptiveFindings || '');
    setDescriptiveImpression(ot.descriptiveImpression || '');
    setCultureOrganism(ot.cultureOrganism || '');
    setCultureColonyCount(ot.cultureColonyCount || '');
    setAntibiotics(parseSensitivity(ot.sensitivityJson));
    setPathologistNote(ot.pathologistNote || '');
  };

  const syncOrderUpdate = updatedOrder => {
    setActiveOrder(updatedOrder);
    if (activeOrderTest) {
      const refreshed = updatedOrder.tests?.find(t => t.id === activeOrderTest.id);
      if (refreshed) selectOrderTestForEntry(refreshed);
    }
    loadQueue();
  };

  const handleCollect = async ot => {
    setBusy(true);
    setNotice('');
    try {
      const { data } = await collectLabSample(ot.id);
      setIsSuccess(true);
      setNotice(`Sample collected for ${ot.testName}.`);
      syncOrderUpdate(data);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to mark sample collected.'));
    } finally {
      setBusy(false);
    }
  };

  const handleSaveResults = async e => {
    e.preventDefault();
    if (!activeOrderTest) return;
    setBusy(true);
    setNotice('');
    try {
      const { data } = await enterLabResults(activeOrderTest.id, {
        enteredBy,
        descriptiveFindings,
        descriptiveImpression,
        cultureOrganism,
        cultureColonyCount,
        sensitivityJson:
          activeOrderTest.templateType === 'CULTURE' ? JSON.stringify(antibiotics) : null,
        pathologistNote,
        values: resultInputs.map(v => ({
          id: v.id,
          resultValue: v.resultValue,
          abnormalFlag: v.abnormalFlag,
          remarks: v.remarks
        }))
      });
      setIsSuccess(true);
      setNotice(`Results saved for ${activeOrderTest.testName}. Ready for verification.`);
      syncOrderUpdate(data);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to save results.'));
    } finally {
      setBusy(false);
    }
  };

  const handleVerify = async () => {
    if (!activeOrderTest || !verifiedBy.trim()) {
      setIsSuccess(false);
      setNotice('Enter pathologist / verifier name.');
      return;
    }
    setBusy(true);
    setNotice('');
    try {
      const { data } = await verifyLabTest(activeOrderTest.id, {
        verifiedBy: verifiedBy.trim(),
        pathologistNote
      });
      setIsSuccess(true);
      setNotice(`Verified "${activeOrderTest.testName}" cleanly.`);
      syncOrderUpdate(data);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to verify test.'));
    } finally {
      setBusy(false);
    }
  };

  const printFinalTestReport = (order, ot, action) => {
    if (ot.status !== 'VERIFIED') {
      setIsSuccess(false);
      setNotice('Only VERIFIED investigations can be printed as final patient reports.');
      return;
    }
    const visitRef = isIp
      ? `${order.ipid || '-'} (${order.wardName || '-'} / ${order.bedNumber || '-'})`
      : order.opid || '-';

    exportLabReportPdf({
      action,
      filename: `${order.labOrderNo.toLowerCase()}-${ot.testCode.toLowerCase()}.pdf`,
      template: {
        templateName: ot.templateName,
        templateType: ot.templateType,
        headerNote: ot.headerNote,
        footerDisclaimer: ot.footerDisclaimer,
        signatoryTitle: ot.signatoryTitle
      },
      test: {
        testName: ot.testName,
        departmentName: ot.departmentName,
        defaultSampleName: ot.sampleName || 'Specimen'
      },
      patient: {
        name: order.patientName,
        pmrn: order.pmrn,
        opid: visitRef,
        ageSex: `${order.age ?? '-'}${order.ageUnit || 'Y'} / ${order.gender || '-'}`,
        doctorName: order.orderingDoctor || '-',
        collectedAt: ot.collectedAt?.replace('T', ' ').slice(0, 16) || '-',
        reportedAt: ot.verifiedAt?.replace('T', ' ').slice(0, 16) || '-'
      },
      rows: (ot.values || []).map(v => [
        v.groupHeader ? `${v.parameterName} (${v.groupHeader})` : v.parameterName,
        v.resultValue || '-',
        v.unit || '-',
        v.referenceRange || '-',
        v.abnormalFlag || 'NORMAL'
      ]),
      narrativeText: [
        ot.descriptiveFindings ? `Findings:\n${ot.descriptiveFindings}` : '',
        ot.descriptiveImpression ? `\nImpression:\n${ot.descriptiveImpression}` : '',
        ot.pathologistNote ? `\nComments:\n${ot.pathologistNote}` : ''
      ]
        .filter(Boolean)
        .join('\n'),
      cultureInfo:
        ot.templateType === 'CULTURE'
          ? {
              organism: ot.cultureOrganism || 'No growth isolated',
              colonyCount: ot.cultureColonyCount || '-',
              antibiotics: parseSensitivity(ot.sensitivityJson).map(a => [
                a.antibiotic,
                a.sensitivity
              ])
            }
          : null,
      verification: {
        verifiedBy: ot.verifiedBy,
        status: ot.status
      },
      onPopupBlocked: msg => {
        setIsSuccess(false);
        setNotice(msg);
      }
    });
  };

  return (
    <div className="old-reg-stack">
      <div className="card form-card">
        <div className="section-title">
          <div className="section-icon">
            <FlaskConical size={18} />
          </div>
          <div>
            <h2>{isIp ? 'IP Laboratory — Order & Bedside Queue' : 'OP Laboratory — Order & Reporting'}</h2>
            <p>
              {isIp
                ? 'Order investigations for admitted inpatients, prioritize STAT requests, auto-post to IP billing, and print ward reports.'
                : 'Auto-receives billed OP lab tests or place direct OP lab orders, collect samples, verify results, and print custom PDF formats.'}
            </p>
          </div>
        </div>

        {notice && <div className={`notice ${isSuccess ? 'success' : ''}`}>{notice}</div>}

        <form className="searchbar" onSubmit={handleLookupPatient} style={{ marginTop: 6 }}>
          <input
            value={lookupQuery}
            onChange={e => setLookupQuery(e.target.value)}
            placeholder={
              isIp
                ? 'Search admitted IP patient by IPID, PMRN, or Name...'
                : 'Search OP visit by OPID, PMRN, Name, or Mobile...'
            }
          />
          <button type="submit" className="btn primary">
            <Search size={15} /> Find {encounterType} Patient
          </button>
        </form>

        {lookupRows.length > 0 && !selectedPatientCtx && (
          <div className="table-wrap" style={{ marginBottom: 16 }}>
            <table>
              <thead>
                <tr>
                  <th>{isIp ? 'IPID / PMRN' : 'OPID / PMRN'}</th>
                  <th>Patient</th>
                  <th>{isIp ? 'Ward / Bed' : 'Department'}</th>
                  <th>Doctor</th>
                  <th>Select</th>
                </tr>
              </thead>
              <tbody>
                {lookupRows.slice(0, 8).map(r => (
                  <tr key={r.id || r.opid}>
                    <td>
                      <b>{isIp ? r.ipid : r.opid}</b>
                      <small>{r.pmrn}</small>
                    </td>
                    <td>
                      <b>{isIp ? r.patientName : [r.title, r.firstName, r.lastName].filter(Boolean).join(' ')}</b>
                      <small>{r.age} / {r.gender}</small>
                    </td>
                    <td>{isIp ? `${r.wardName} / ${r.bedNumber}` : r.specialization}</td>
                    <td>{r.doctor}</td>
                    <td>
                      <button type="button" className="btn outline btn-sm" onClick={() => selectLookupRow(r)}>
                        Select
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {selectedPatientCtx && (
          <div className="old-reg-header" style={{ background: '#f6fafc', padding: 14, borderRadius: 9 }}>
            <div>
              <span className="badge">{isIp ? selectedPatientCtx.ipid : selectedPatientCtx.opid}</span>{' '}
              <span className="badge locked-badge">{selectedPatientCtx.pmrn}</span>
              <h2 className="selected-patient-name">{selectedPatientCtx.name}</h2>
              <small>{selectedPatientCtx.meta}</small>
            </div>
            <button
              type="button"
              className="btn light btn-sm"
              onClick={() => {
                setSelectedPatientCtx(null);
                setOrderTests([]);
              }}
            >
              <RotateCcw size={14} /> Change Patient
            </button>
          </div>
        )}

        <form onSubmit={handlePlaceOrder}>
          <div className="searchbar" style={{ marginBottom: 12 }}>
            <SuggestionSelectInput
              options={availableTests}
              value={testSearch}
              onChange={setTestSearch}
              onSelect={addTestToOrder}
              getSearchText={t => `${t.testCode} ${t.testName} ${t.departmentName || ''} ${t.testCategory || ''}`}
              renderPrimary={t => `${t.testCode} — ${t.testName}`}
              renderSecondary={t => `${t.departmentName} · ${t.testType} · ₹${formatMoney(t.testPrice)}`}
              placeholder="Search investigation by code or name (e.g. CBC, LFT, Culture, HEM001)..."
              emptyText="No matching investigation found."
              clearOnSelect
            />
          </div>

          {orderTests.length > 0 && (
            <div className="dept-checklist-box" style={{ marginBottom: 16 }}>
              <div className="dept-checklist-head">
                <strong>Selected Investigations ({orderTests.length})</strong>
              </div>
              <div className="row-actions" style={{ flexWrap: 'wrap' }}>
                {orderTests.map(t => (
                  <span key={t.id} className="badge">
                    {t.testCode} — {t.testName}
                    <button
                      type="button"
                      onClick={() => setOrderTests(prev => prev.filter(x => x.id !== t.id))}
                      style={{ border: 0, background: 'none', cursor: 'pointer', padding: 0, color: '#0f766e' }}
                    >
                      ×
                    </button>
                  </span>
                ))}
              </div>
            </div>
          )}

          <div className="form-grid">
            <div className="field">
              <label>Ordering Doctor</label>
              <input value={orderingDoctor} onChange={e => setOrderingDoctor(e.target.value)} />
            </div>
            <div className="field">
              <label>Priority</label>
              <select value={priority} onChange={e => setPriority(e.target.value)}>
                <option value="ROUTINE">ROUTINE</option>
                <option value="STAT">STAT (Urgent)</option>
              </select>
            </div>
            {isIp && (
              <div className="field">
                <label>Post Charges to IP Ledger</label>
                <select
                  value={postChargeToIp ? 'YES' : 'NO'}
                  onChange={e => setPostChargeToIp(e.target.value === 'YES')}
                >
                  <option value="YES">Yes (Auto-add to IP Billing)</option>
                  <option value="NO">No (Lab Order Only)</option>
                </select>
              </div>
            )}
            <div className="field wide">
              <label>Clinical Notes</label>
              <input value={notes} onChange={e => setNotes(e.target.value)} placeholder="Optional clinical history or collection note" />
            </div>
          </div>

          <div className="form-actions">
            <button type="submit" className="btn primary" disabled={busy}>
              <PlusCircle size={15} /> Place {encounterType} Lab Order
            </button>
          </div>
        </form>
      </div>

      <div className="card search-card">
        <h2>{encounterType} Laboratory Worklist ({totalOrders})</h2>
        <form
          className="searchbar"
          onSubmit={e => {
            e.preventDefault();
            setPage(1);
            loadQueue(1, pageSize, search, statusFilter, priorityFilter);
          }}
        >
          <input
            value={search}
            onChange={e => setSearch(e.target.value)}
            placeholder={`Search by Order No, ${isIp ? 'IPID' : 'OPID'}, PMRN, or patient name...`}
          />
          <select
            value={statusFilter}
            onChange={e => {
              const next = e.target.value;
              setStatusFilter(next);
              setPage(1);
              loadQueue(1, pageSize, search, next, priorityFilter);
            }}
            style={{ maxWidth: 170 }}
          >
            <option value="">All Status</option>
            <option value="ORDERED">ORDERED</option>
            <option value="SAMPLE_COLLECTED">SAMPLE_COLLECTED</option>
            <option value="IN_PROGRESS">IN_PROGRESS</option>
            <option value="VERIFIED">VERIFIED</option>
          </select>
          <select
            value={priorityFilter}
            onChange={e => {
              const next = e.target.value;
              setPriorityFilter(next);
              setPage(1);
              loadQueue(1, pageSize, search, statusFilter, next);
            }}
            style={{ maxWidth: 140 }}
          >
            <option value="">All Priority</option>
            <option value="STAT">STAT</option>
            <option value="ROUTINE">ROUTINE</option>
          </select>
          <button type="submit" className="btn primary">
            <Search size={15} /> Search
          </button>
        </form>

        {orders.length > 0 ? (
          <>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Order No / Date</th>
                    <th>Patient / {isIp ? 'IPID' : 'OPID'}</th>
                    {isIp && <th>Ward / Bed</th>}
                    <th>Tests</th>
                    <th>Priority / Billing</th>
                    <th>Status</th>
                    <th>Process</th>
                  </tr>
                </thead>
                <tbody>
                  {orders.map(o => (
                    <tr key={o.id} className={activeOrder?.id === o.id ? 'highlight-row' : ''}>
                      <td>
                        <b>{o.labOrderNo}</b>
                        <small>{o.orderDateTime?.replace('T', ' ').slice(0, 16)}</small>
                      </td>
                      <td>
                        <b>{o.patientName}</b>
                        <small>{o.pmrn} · {isIp ? o.ipid : o.opid || '—'}</small>
                      </td>
                      {isIp && <td>{o.wardName || '—'} / {o.bedNumber || '—'}</td>}
                      <td>{(o.tests || []).map(t => t.testName).join(', ')}</td>
                      <td>
                        <span className={`badge ${o.priority === 'STAT' ? 'source-system' : 'locked-badge'}`}>
                          {o.priority}
                        </span>
                        <small>{o.billingStatus}{o.billRefNo ? ` (${o.billRefNo})` : ''}</small>
                      </td>
                      <td>
                        <span className={`badge ${o.status === 'VERIFIED' ? 'reg-new' : ''}`}>
                          {o.status}
                        </span>
                      </td>
                      <td>
                        <button
                          type="button"
                          className="btn outline btn-sm"
                          onClick={() => openOrderWorkspace(o.id)}
                        >
                          Open Results
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <PaginationBar
              totalItems={totalOrders}
              currentPage={page}
              pageSize={pageSize}
              onPageChange={setPage}
              onPageSizeChange={setPageSize}
              pageSizeOptions={[10, 25, 50]}
            />
          </>
        ) : (
          <div className="empty">No {encounterType} laboratory orders found.</div>
        )}
      </div>

      {activeOrder && (
        <div className="card form-card">
          <div className="old-reg-header">
            <div>
              <span className="badge">{activeOrder.labOrderNo}</span>{' '}
              <span className="badge locked-badge">
                {activeOrder.pmrn} · {isIp ? `${activeOrder.ipid} (${activeOrder.wardName}/${activeOrder.bedNumber})` : activeOrder.opid || 'OP'}
              </span>
              <h2 className="selected-patient-name">{activeOrder.patientName}</h2>
            </div>
            <button type="button" className="btn light btn-sm" onClick={() => setActiveOrder(null)}>
              Close Workspace
            </button>
          </div>

          <div className="table-wrap" style={{ marginBottom: 18 }}>
            <table>
              <thead>
                <tr>
                  <th>Investigation</th>
                  <th>Sample / Barcode</th>
                  <th>Template</th>
                  <th>Status</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {(activeOrder.tests || []).map(ot => (
                  <tr key={ot.id} className={activeOrderTest?.id === ot.id ? 'highlight-row' : ''}>
                    <td>
                      <b>{ot.testName}</b>
                      <small>{ot.testCode} · {ot.departmentName}</small>
                    </td>
                    <td>
                      {ot.sampleName || '—'}
                      <small>{ot.sampleBarcode}</small>
                    </td>
                    <td>
                      {ot.templateName}
                      <small>{ot.templateType}</small>
                    </td>
                    <td>
                      <span className={`badge ${ot.status === 'VERIFIED' ? 'reg-new' : ''}`}>
                        {ot.status}
                      </span>
                      {ot.verifiedBy && <small>By {ot.verifiedBy}</small>}
                    </td>
                    <td>
                      <div className="row-actions">
                        {ot.status === 'PENDING' && (
                          <button
                            type="button"
                            className="badge-btn"
                            disabled={busy}
                            onClick={() => handleCollect(ot)}
                          >
                            Collect Sample
                          </button>
                        )}
                        <button
                          type="button"
                          className="badge-btn"
                          onClick={() => selectOrderTestForEntry(ot)}
                        >
                          <ClipboardEdit size={12} /> {ot.status === 'VERIFIED' ? 'View' : 'Enter Results'}
                        </button>
                        <button
                          type="button"
                          className="badge-btn"
                          disabled={ot.status !== 'VERIFIED'}
                          onClick={() => printFinalTestReport(activeOrder, ot, 'print')}
                        >
                          <Printer size={12} /> Print PDF
                        </button>
                        <button
                          type="button"
                          className="badge-btn"
                          disabled={ot.status !== 'VERIFIED'}
                          onClick={() => printFinalTestReport(activeOrder, ot, 'download')}
                        >
                          <FileText size={12} /> PDF
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          {activeOrderTest && (
            <form onSubmit={handleSaveResults}>
              <h3>
                {activeOrderTest.testName} — {activeOrderTest.templateName} ({activeOrderTest.status})
              </h3>

              {activeOrderTest.templateType === 'DESCRIPTIVE' ? (
                <div className="form-grid">
                  <div className="field wide">
                    <label>Gross & Microscopic Findings</label>
                    <textarea
                      rows={4}
                      disabled={activeOrderTest.status === 'VERIFIED'}
                      value={descriptiveFindings}
                      onChange={e => setDescriptiveFindings(e.target.value)}
                    />
                  </div>
                  <div className="field wide">
                    <label>Impression / Conclusion</label>
                    <textarea
                      rows={3}
                      disabled={activeOrderTest.status === 'VERIFIED'}
                      value={descriptiveImpression}
                      onChange={e => setDescriptiveImpression(e.target.value)}
                    />
                  </div>
                </div>
              ) : activeOrderTest.templateType === 'CULTURE' ? (
                <div>
                  <div className="form-grid">
                    <div className="field">
                      <label>Organism Isolated</label>
                      <input
                        disabled={activeOrderTest.status === 'VERIFIED'}
                        value={cultureOrganism}
                        onChange={e => setCultureOrganism(e.target.value)}
                        placeholder="e.g. Escherichia coli"
                      />
                    </div>
                    <div className="field">
                      <label>Colony Count</label>
                      <input
                        disabled={activeOrderTest.status === 'VERIFIED'}
                        value={cultureColonyCount}
                        onChange={e => setCultureColonyCount(e.target.value)}
                        placeholder="e.g. > 100,000 CFU/mL"
                      />
                    </div>
                  </div>
                  <div className="table-wrap" style={{ marginBottom: 16 }}>
                    <table>
                      <thead>
                        <tr>
                          <th>Antibiotic</th>
                          <th>Sensitivity</th>
                          <th>Remove</th>
                        </tr>
                      </thead>
                      <tbody>
                        {antibiotics.map((row, idx) => (
                          <tr key={idx}>
                            <td>
                              <input
                                disabled={activeOrderTest.status === 'VERIFIED'}
                                value={row.antibiotic}
                                onChange={e =>
                                  setAntibiotics(prev =>
                                    prev.map((x, i) => (i === idx ? { ...x, antibiotic: e.target.value } : x))
                                  )
                                }
                              />
                            </td>
                            <td>
                              <select
                                disabled={activeOrderTest.status === 'VERIFIED'}
                                value={row.sensitivity}
                                onChange={e =>
                                  setAntibiotics(prev =>
                                    prev.map((x, i) => (i === idx ? { ...x, sensitivity: e.target.value } : x))
                                  )
                                }
                              >
                                <option value="Sensitive (S)">Sensitive (S)</option>
                                <option value="Intermediate (I)">Intermediate (I)</option>
                                <option value="Resistant (R)">Resistant (R)</option>
                              </select>
                            </td>
                            <td>
                              {activeOrderTest.status !== 'VERIFIED' && (
                                <button
                                  type="button"
                                  className="icon-btn"
                                  onClick={() => setAntibiotics(prev => prev.filter((_, i) => i !== idx))}
                                >
                                  <Trash2 size={14} />
                                </button>
                              )}
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                    {activeOrderTest.status !== 'VERIFIED' && (
                      <button
                        type="button"
                        className="btn light btn-sm"
                        style={{ marginTop: 8 }}
                        onClick={() =>
                          setAntibiotics(prev => [...prev, { antibiotic: '', sensitivity: 'Sensitive (S)' }])
                        }
                      >
                        + Add Antibiotic
                      </button>
                    )}
                  </div>
                </div>
              ) : (
                <div className="table-wrap" style={{ marginBottom: 16 }}>
                  <table>
                    <thead>
                      <tr>
                        <th>Parameter</th>
                        <th>Result</th>
                        <th>Unit</th>
                        <th>Age/Sex Reference Range</th>
                        <th>Flag</th>
                      </tr>
                    </thead>
                    <tbody>
                      {resultInputs.map((rv, idx) => (
                        <tr key={rv.id}>
                          <td>
                            <b>{rv.parameterName}</b>
                            {rv.groupHeader && <small>{rv.groupHeader}</small>}
                          </td>
                          <td>
                            {rv.dataType === 'DROPDOWN' && rv.allowedOptions ? (
                              <select
                                disabled={activeOrderTest.status === 'VERIFIED'}
                                value={rv.resultValue}
                                onChange={e => {
                                  const val = e.target.value;
                                  setResultInputs(prev =>
                                    prev.map((x, i) => (i === idx ? { ...x, resultValue: val } : x))
                                  );
                                }}
                              >
                                <option value="">Select</option>
                                {rv.allowedOptions.split(',').map(opt => (
                                  <option key={opt.trim()} value={opt.trim()}>
                                    {opt.trim()}
                                  </option>
                                ))}
                              </select>
                            ) : (
                              <input
                                disabled={activeOrderTest.status === 'VERIFIED'}
                                value={rv.resultValue}
                                onChange={e => {
                                  const val = e.target.value;
                                  setResultInputs(prev =>
                                    prev.map((x, i) => (i === idx ? { ...x, resultValue: val } : x))
                                  );
                                }}
                                placeholder="Enter result"
                                style={{ padding: '6px 8px', border: '1px solid #dce5ed', borderRadius: 6 }}
                              />
                            )}
                          </td>
                          <td>{rv.unit || '—'}</td>
                          <td>{rv.referenceRange || '—'}</td>
                          <td>
                            <span
                              className={`badge ${
                                rv.abnormalFlag && rv.abnormalFlag !== 'NORMAL' ? 'source-system' : 'reg-new'
                              }`}
                            >
                              {rv.abnormalFlag || 'NORMAL'}
                            </span>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}

              <div className="form-grid">
                <div className="field">
                  <label>Entered By Technician</label>
                  <input
                    disabled={activeOrderTest.status === 'VERIFIED'}
                    value={enteredBy}
                    onChange={e => setEnteredBy(e.target.value)}
                  />
                </div>
                <div className="field">
                  <label>Verified By Pathologist</label>
                  <input
                    disabled={activeOrderTest.status === 'VERIFIED'}
                    value={verifiedBy}
                    onChange={e => setVerifiedBy(e.target.value)}
                  />
                </div>
                <div className="field wide">
                  <label>Pathologist / Clinical Note</label>
                  <input
                    disabled={activeOrderTest.status === 'VERIFIED'}
                    value={pathologistNote}
                    onChange={e => setPathologistNote(e.target.value)}
                  />
                </div>
              </div>

              <div className="form-actions report-actions">
                {activeOrderTest.status !== 'VERIFIED' && (
                  <>
                    <button type="submit" className="btn outline" disabled={busy}>
                      <CheckCircle2 size={15} /> Save Results
                    </button>
                    <button
                      type="button"
                      className="btn primary"
                      disabled={busy || activeOrderTest.status === 'PENDING' || activeOrderTest.status === 'COLLECTED'}
                      onClick={handleVerify}
                    >
                      <ShieldCheck size={15} /> Verify & Authorize Report
                    </button>
                  </>
                )}
                {activeOrderTest.status === 'VERIFIED' && (
                  <>
                    <button
                      type="button"
                      className="btn outline"
                      onClick={() => printFinalTestReport(activeOrder, activeOrderTest, 'download')}
                    >
                      <FileText size={15} /> Download Patient PDF
                    </button>
                    <button
                      type="button"
                      className="btn primary"
                      onClick={() => printFinalTestReport(activeOrder, activeOrderTest, 'print')}
                    >
                      <Printer size={15} /> Print Patient PDF
                    </button>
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
