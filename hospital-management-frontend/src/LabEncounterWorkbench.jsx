import React, { useEffect, useRef, useState } from 'react';
import {
  CheckCircle2,
  ClipboardEdit,
  FileText,
  FlaskConical,
  PhoneCall,
  Printer,
  RotateCcw,
  Search,
  ShieldCheck,
  Trash2
} from 'lucide-react';
import {
  collectLabSample,
  enterLabResults,
  getLabOrderById,
  getLabOrders,
  recordLabCriticalNotify,
  rejectLabSample,
  verifyLabTest
} from './api';
import { useAuth } from './AuthContext';
import PaginationBar from './PaginationBar';
import { exportLabReportPdf } from './pdfReportUtils';
import { extractErrorMessage, scrollElementIntoView } from './opUtils';

function parseReferenceBounds(referenceRange) {
  if (!referenceRange) return { low: null, high: null };
  const text = String(referenceRange).trim();
  const rangeMatch = text.match(/(-?\d+(?:\.\d+)?)\s*(?:-|to|–|—)\s*(-?\d+(?:\.\d+)?)/i);
  if (rangeMatch) {
    return { low: Number(rangeMatch[1]), high: Number(rangeMatch[2]) };
  }
  const upperMatch = text.match(/^(?:<=|<)\s*(-?\d+(?:\.\d+)?)/);
  if (upperMatch) {
    return { low: null, high: Number(upperMatch[1]) };
  }
  const lowerMatch = text.match(/^(?:>=|>)\s*(-?\d+(?:\.\d+)?)/);
  if (lowerMatch) {
    return { low: Number(lowerMatch[1]), high: null };
  }
  return { low: null, high: null };
}

function computeLiveFlag(rv, rawValue) {
  if (!rv || (rv.dataType && rv.dataType.toUpperCase() !== 'NUMERIC')) {
    return 'NORMAL';
  }
  const cleaned = String(rawValue ?? '').replace(/,/g, '').trim();
  if (!cleaned) return 'NORMAL';
  const num = Number(cleaned);
  if (Number.isNaN(num)) return 'NORMAL';

  if (rv.criticalLow != null && num < Number(rv.criticalLow)) return 'CRITICAL_LOW';
  if (rv.criticalHigh != null && num > Number(rv.criticalHigh)) return 'CRITICAL_HIGH';

  let low = rv.normalLow != null ? Number(rv.normalLow) : null;
  let high = rv.normalHigh != null ? Number(rv.normalHigh) : null;
  if (low == null && high == null) {
    const parsed = parseReferenceBounds(rv.referenceRange);
    low = parsed.low;
    high = parsed.high;
  }
  if (low != null && num < low) return 'LOW';
  if (high != null && num > high) return 'HIGH';
  return 'NORMAL';
}

function formatLabFlagLabel(flag) {
  const f = String(flag || 'NORMAL').trim().toUpperCase();
  if (!f || f === 'NORMAL') return 'NORMAL';
  if (f === 'ABNORMAL') return 'ABNORMAL';
  return `ABNORMAL (${f.replace(/_/g, ' ')})`;
}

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

export default function LabEncounterWorkbench({ encounterType = 'OP', initialOrderId = null }) {
  const { user, hasPermission } = useAuth();
  const canVerify = hasPermission('LAB_VERIFY');
  const isIp = encounterType === 'IP';
  const actorName = user?.fullName || user?.username || '';

  const [orders, setOrders] = useState([]);
  const [totalOrders, setTotalOrders] = useState(0);
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(10);
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [priorityFilter, setPriorityFilter] = useState('');
  const [billingStatusFilter, setBillingStatusFilter] = useState('BILLED');

  const [activeOrder, setActiveOrder] = useState(null);
  const [workspaceSeq, setWorkspaceSeq] = useState(0);
  const [activeOrderTest, setActiveOrderTest] = useState(null);
  const [entrySeq, setEntrySeq] = useState(0);
  const workspaceRef = useRef(null);
  const entryFormRef = useRef(null);
  const [resultInputs, setResultInputs] = useState([]);
  const [enteredBy, setEnteredBy] = useState(actorName || 'Lab Technician');
  const [descriptiveFindings, setDescriptiveFindings] = useState('');
  const [descriptiveImpression, setDescriptiveImpression] = useState('');
  const [cultureOrganism, setCultureOrganism] = useState('');
  const [cultureColonyCount, setCultureColonyCount] = useState('');
  const [antibiotics, setAntibiotics] = useState([]);
  const [pathologistNote, setPathologistNote] = useState('');
  const [verifiedBy, setVerifiedBy] = useState(actorName || 'Dr. Pathologist');

  useEffect(() => {
    if (!actorName) return;
    setEnteredBy(prev => (!prev || prev === 'Lab Technician' ? actorName : prev));
    setVerifiedBy(prev => (!prev || prev === 'Dr. Pathologist' ? actorName : prev));
  }, [actorName]);

  const [loading, setLoading] = useState(false);
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState('');
  const [isSuccess, setIsSuccess] = useState(false);

  // Sample rejection / redraw state
  const [rejectTarget, setRejectTarget] = useState(null);
  const [rejectReason, setRejectReason] = useState('');

  // Critical value call-back notification state
  const [critNotifiedTo, setCritNotifiedTo] = useState('');
  const [critNote, setCritNote] = useState('');

  const loadQueue = async (
    nextPage = page,
    nextSize = pageSize,
    nextSearch = search,
    nextStatus = statusFilter,
    nextPriority = priorityFilter,
    nextBillingStatus = billingStatusFilter
  ) => {
    setLoading(true);
    try {
      const params = {
        encounterType,
        page: nextPage - 1,
        size: nextSize
      };
      if (nextBillingStatus) params.billingStatus = nextBillingStatus;
      if (nextSearch.trim()) params.search = nextSearch.trim();
      if (nextStatus) params.status = nextStatus;
      if (nextPriority) params.priority = nextPriority;
      const { data } = await getLabOrders(params);
      setOrders(data.content || []);
      setTotalOrders(data.totalElements || 0);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, `Failed to load billed ${encounterType} lab queue.`));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    setPage(1);
    loadQueue(1, pageSize, '', '', '', 'BILLED');
  }, [encounterType]);

  useEffect(() => {
    if (!initialOrderId) return;
    openOrderWorkspace(initialOrderId);
  }, [initialOrderId]);

  useEffect(() => {
    loadQueue();
  }, [page, pageSize]);

  useEffect(() => {
    if (activeOrder && workspaceSeq > 0 && workspaceRef.current) {
      scrollElementIntoView(workspaceRef.current, 'start');
    }
  }, [activeOrder, workspaceSeq]);

  useEffect(() => {
    if (activeOrderTest && entrySeq > 0 && entryFormRef.current) {
      scrollElementIntoView(entryFormRef.current, 'start');
    }
  }, [activeOrderTest, entrySeq]);

  const openOrderWorkspace = async orderId => {
    try {
      const { data } = await getLabOrderById(orderId);
      setActiveOrder(data);
      setWorkspaceSeq(s => s + 1);
      if (data.tests?.length) {
        selectOrderTestForEntry(data.tests[0], false);
      } else {
        setActiveOrderTest(null);
      }
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to open lab order.'));
    }
  };

  const selectOrderTestForEntry = (ot, shouldScroll = true) => {
    setActiveOrderTest(ot);
    if (shouldScroll) {
      setEntrySeq(s => s + 1);
    }
    setResultInputs(
      (ot.values || []).map(v => {
        const valStr = v.resultValue ?? '';
        const computed = computeLiveFlag(v, valStr);
        return {
          ...v,
          resultValue: valStr,
          abnormalFlag:
            v.abnormalFlag && v.abnormalFlag !== 'NORMAL' ? v.abnormalFlag : computed,
          remarks: v.remarks ?? ''
        };
      })
    );
    setDescriptiveFindings(ot.descriptiveFindings || '');
    setDescriptiveImpression(ot.descriptiveImpression || '');
    setCultureOrganism(ot.cultureOrganism || '');
    setCultureColonyCount(ot.cultureColonyCount || '');
    setAntibiotics(parseSensitivity(ot.sensitivityJson));
    setPathologistNote(ot.pathologistNote || '');
    setCritNotifiedTo(ot.criticalNotifiedTo || activeOrder?.orderingDoctor || '');
    setCritNote(ot.criticalNotificationNote || '');
  };

  const handleConfirmRejectSample = async e => {
    e.preventDefault();
    if (!rejectTarget || !rejectReason.trim()) {
      setIsSuccess(false);
      setNotice('Enter a sample rejection reason.');
      return;
    }
    setBusy(true);
    setNotice('');
    try {
      const { data } = await rejectLabSample(rejectTarget.id, {
        reason: rejectReason.trim(),
        rejectedBy: enteredBy
      });
      setRejectTarget(null);
      setRejectReason('');
      setIsSuccess(true);
      setNotice(`Sample rejected for ${rejectTarget.testName}. Re-queued for phlebotomy redraw.`);
      syncOrderUpdate(data);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to reject sample.'));
    } finally {
      setBusy(false);
    }
  };

  const handleLogCriticalNotify = async () => {
    if (!activeOrderTest || !critNotifiedTo.trim()) {
      setIsSuccess(false);
      setNotice('Enter the clinician or ward nurse notified for the critical result.');
      return;
    }
    setBusy(true);
    setNotice('');
    try {
      const { data } = await recordLabCriticalNotify(activeOrderTest.id, {
        notifiedTo: critNotifiedTo.trim(),
        note: critNote.trim() || null,
        notifiedBy: actorName || enteredBy
      });
      setIsSuccess(true);
      setNotice(`Critical call-back logged for ${activeOrderTest.testName}.`);
      syncOrderUpdate(data);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to log critical call-back notification.'));
    } finally {
      setBusy(false);
    }
  };

  const syncOrderUpdate = updatedOrder => {
    setActiveOrder(updatedOrder);
    if (activeOrderTest && activeOrderTest.labOrderId === updatedOrder.id) {
      const refreshed = updatedOrder.tests?.find(t => t.id === activeOrderTest.id);
      if (refreshed) selectOrderTestForEntry(refreshed, false);
    } else if (updatedOrder.tests?.length) {
      selectOrderTestForEntry(updatedOrder.tests[0]);
    }
    loadQueue();
  };

  const handleCollect = async (ot, orderToOpen = null) => {
    setBusy(true);
    setNotice('');
    try {
      const { data } = await collectLabSample(ot.id);
      setIsSuccess(true);
      setNotice(`Sample collected for ${ot.testName} (${ot.sampleBarcode}).`);
      if (orderToOpen) {
        setActiveOrder(data);
        const target = data.tests?.find(t => t.id === ot.id) || data.tests?.[0];
        if (target) selectOrderTestForEntry(target);
        loadQueue();
      } else {
        syncOrderUpdate(data);
      }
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
          abnormalFlag: null,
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
        signatoryTitle: ot.signatoryTitle,
        technicianSignature: ot.technicianSignature,
        administratorSignature: ot.administratorSignature,
        pathologistSignature: ot.pathologistSignature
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
        formatLabFlagLabel(v.abnormalFlag)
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
        enteredBy: ot.enteredBy,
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
      <div className="card search-card">
        <div className="section-title">
          <div className="section-icon">
            <FlaskConical size={18} />
          </div>
          <div>
            <h2>
              {isIp
                ? `IP Laboratory — Billed Inpatient Sample Queue (${totalOrders})`
                : `OP Laboratory — Billed Outpatient Sample Queue (${totalOrders})`}
            </h2>
            <p>
              {isIp
                ? 'Automatically receives all lab investigations billed in IP Billing for bedside sample collection, result entry, verification, and custom PDF printing.'
                : 'Automatically receives all lab investigations billed in OP Billing for sample collection, result entry, verification, and custom PDF printing.'}
            </p>
          </div>
        </div>

        {notice && <div className={`notice ${isSuccess ? 'success' : ''}`}>{notice}</div>}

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
            placeholder={`Search by Order No, Bill Ref, ${isIp ? 'IPID' : 'OPID'}, UHID, or patient name...`}
          />
          <select
            className="lab-filter-select"
            value={statusFilter}
            onChange={e => {
              const next = e.target.value;
              setStatusFilter(next);
              setPage(1);
              loadQueue(1, pageSize, search, next, priorityFilter);
            }}
          >
            <option value="">All Status</option>
            <option value="ORDERED">ORDERED (Sample Pending)</option>
            <option value="SAMPLE_COLLECTED">SAMPLE_COLLECTED</option>
            <option value="IN_PROGRESS">IN_PROGRESS</option>
            <option value="VERIFIED">VERIFIED</option>
          </select>
          <select
            className="lab-filter-select"
            value={priorityFilter}
            onChange={e => {
              const next = e.target.value;
              setPriorityFilter(next);
              setPage(1);
              loadQueue(1, pageSize, search, statusFilter, next);
            }}
          >
            <option value="">All Priority</option>
            <option value="STAT">STAT</option>
            <option value="ROUTINE">ROUTINE</option>
          </select>
          <select
            className="lab-filter-select"
            value={billingStatusFilter}
            onChange={e => {
              const next = e.target.value;
              setBillingStatusFilter(next);
              setPage(1);
              loadQueue(1, pageSize, search, statusFilter, priorityFilter, next);
            }}
          >
            <option value="BILLED">Billed Queue</option>
            <option value="FREE">Bulk Free (Auto)</option>
            <option value="">All Billing Types</option>
          </select>
          <button type="submit" className="btn primary" disabled={loading}>
            <Search size={15} /> {loading ? 'Loading...' : 'Search'}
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
                    <th>Billed Investigations</th>
                    <th>Bill Ref / Priority</th>
                    <th>Status</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {orders.map(o => {
                    const firstPending = (o.tests || []).find(t => t.status === 'PENDING');
                    return (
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
                          <b>{o.billRefNo || o.billingStatus}</b>
                          <small>{o.priority}</small>
                        </td>
                        <td>
                          <span className={`badge ${o.status === 'VERIFIED' ? 'reg-new' : ''}`}>
                            {o.status}
                          </span>
                        </td>
                        <td>
                          <div className="row-actions">
                            {firstPending && (
                              <button
                                type="button"
                                className="badge-btn"
                                disabled={busy}
                                onClick={() => handleCollect(firstPending, o)}
                              >
                                Collect Sample
                              </button>
                            )}
                            <button
                              type="button"
                              className="btn outline btn-sm"
                              onClick={() => openOrderWorkspace(o.id)}
                            >
                              Open / Results
                            </button>
                          </div>
                        </td>
                      </tr>
                    );
                  })}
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
          <div className="empty">
            No billed {encounterType} lab investigations in the queue yet. Bill a lab test in {encounterType} Billing to see it here.
          </div>
        )}
      </div>

      {activeOrder && (
        <div ref={workspaceRef} className="card form-card">
          <div className="old-reg-header">
            <div>
              <span className="badge">{activeOrder.labOrderNo}</span>{' '}
              <span className="badge locked-badge">
                {activeOrder.pmrn} ·{' '}
                {isIp
                  ? `${activeOrder.ipid} (${activeOrder.wardName}/${activeOrder.bedNumber})`
                  : activeOrder.opid || 'OP'}
              </span>{' '}
              {activeOrder.billRefNo && (
                <span className="badge reg-new">{activeOrder.billRefNo}</span>
              )}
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
                      {(ot.sampleRejected || (ot.redrawCount || 0) > 0) && (
                        <small style={{ color: '#b45309', fontWeight: 600 }}>
                          {ot.sampleRejected ? 'Awaiting Redraw' : 'Recollected'} (#{ot.redrawCount || 1})
                          {ot.sampleRejectionReason ? ` · ${ot.sampleRejectionReason}` : ''}
                        </small>
                      )}
                      {ot.hasCriticalValue && (
                        <small style={{ color: ot.criticalNotifiedTo ? '#0c8563' : '#b91c1c', fontWeight: 600 }}>
                          {ot.criticalNotifiedTo ? `Critical Notified: ${ot.criticalNotifiedTo}` : 'Critical Call-Back Pending'}
                        </small>
                      )}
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
                        {(ot.status === 'COLLECTED' || ot.status === 'ENTERED') && (
                          <button
                            type="button"
                            className="badge-btn"
                            disabled={busy}
                            onClick={() => {
                              setRejectTarget(ot);
                              setRejectReason('');
                            }}
                          >
                            <RotateCcw size={12} /> Reject / Redraw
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

          {rejectTarget && (
            <form
              onSubmit={handleConfirmRejectSample}
              className="form-section"
              style={{ background: '#fffbeb', borderColor: '#fde68a', marginBottom: 18 }}
            >
              <div className="old-reg-header" style={{ marginBottom: 12, paddingBottom: 10 }}>
                <div>
                  <b style={{ color: '#92400e' }}>Reject Sample &amp; Request Redraw: {rejectTarget.testName}</b>
                  <small style={{ display: 'block', color: '#475569' }}>
                    Current Barcode: {rejectTarget.sampleBarcode} · Resetting to PENDING will generate a redraw barcode.
                  </small>
                </div>
                <button type="button" className="btn light btn-sm" onClick={() => setRejectTarget(null)}>
                  Cancel
                </button>
              </div>
              <div className="actions" style={{ marginBottom: 10 }}>
                {[
                  'Hemolyzed specimen',
                  'Insufficient quantity (QNS)',
                  'Clotted sample',
                  'Wrong tube / container',
                  'Unlabeled / mislabeled'
                ].map(preset => (
                  <button
                    key={preset}
                    type="button"
                    className={`badge-btn ${rejectReason === preset ? 'active' : ''}`}
                    onClick={() => setRejectReason(preset)}
                  >
                    {preset}
                  </button>
                ))}
              </div>
              <div className="form-grid" style={{ marginBottom: 12 }}>
                <div className="field wide">
                  <label>Rejection Reason <b>*</b></label>
                  <input
                    required
                    value={rejectReason}
                    onChange={e => setRejectReason(e.target.value)}
                    placeholder="Select a preset above or enter custom sample rejection reason..."
                  />
                </div>
              </div>
              <div className="form-actions" style={{ paddingTop: 10 }}>
                <button type="submit" className="btn primary btn-sm" disabled={busy}>
                  <RotateCcw size={13} /> Confirm Sample Rejection &amp; Redraw
                </button>
              </div>
            </form>
          )}

          {activeOrderTest && (
            <form ref={entryFormRef} onSubmit={handleSaveResults}>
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
                        <th>Reference Range</th>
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
                                    prev.map((x, i) =>
                                      i === idx
                                        ? {
                                            ...x,
                                            resultValue: val,
                                            abnormalFlag: computeLiveFlag(x, val)
                                          }
                                        : x
                                    )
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
                              className={`pill ${
                                rv.abnormalFlag && rv.abnormalFlag !== 'NORMAL' ? 'red' : 'green'
                              }`}
                              style={{ fontWeight: 700 }}
                            >
                              {formatLabFlagLabel(rv.abnormalFlag)}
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

              {(activeOrderTest.hasCriticalValue ||
                resultInputs.some(r => r.abnormalFlag === 'CRITICAL_LOW' || r.abnormalFlag === 'CRITICAL_HIGH')) && (
                <div
                  className="form-section"
                  style={{ background: '#fef2f2', borderColor: '#fecaca', marginBottom: 16 }}
                >
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10, gap: 10, flexWrap: 'wrap' }}>
                    <div>
                      <b style={{ color: '#991b1b' }}>Critical Value Call-Back Notification</b>
                      <small style={{ display: 'block', color: '#475569' }}>
                        {activeOrderTest.criticalNotifiedTo
                          ? `Logged: Notified ${activeOrderTest.criticalNotifiedTo} at ${activeOrderTest.criticalNotifiedAt?.replace('T', ' ').slice(0, 16) || ''}`
                          : 'Critical threshold crossed — notify ordering clinician / ward nurse and log read-back.'}
                      </small>
                    </div>
                  </div>
                  <div className="form-grid" style={{ marginBottom: 10 }}>
                    <div className="field">
                      <label>Notified To (Doctor / Nurse)</label>
                      <input
                        value={critNotifiedTo}
                        onChange={e => setCritNotifiedTo(e.target.value)}
                        placeholder="e.g. Dr. Rao / ICU Duty Nurse"
                      />
                    </div>
                    <div className="field span-2">
                      <label>Call-Back / Read-Back Notes</label>
                      <input
                        value={critNote}
                        onChange={e => setCritNote(e.target.value)}
                        placeholder="e.g. Read-back verified over phone"
                      />
                    </div>
                  </div>
                  <button
                    type="button"
                    className="btn outline btn-sm"
                    disabled={busy || activeOrderTest.status === 'PENDING' || activeOrderTest.status === 'COLLECTED'}
                    onClick={handleLogCriticalNotify}
                  >
                    <PhoneCall size={13} /> {activeOrderTest.criticalNotifiedTo ? 'Update Call-Back Log' : 'Log Critical Call-Back'}
                  </button>
                </div>
              )}

              <div className="form-actions report-actions">
                {activeOrderTest.status !== 'VERIFIED' && (
                  <>
                    <button type="submit" className="btn outline" disabled={busy}>
                      <CheckCircle2 size={15} /> Save Results
                    </button>
                    {canVerify && (
                      <button
                        type="button"
                        className="btn primary"
                        disabled={busy || activeOrderTest.status === 'PENDING' || activeOrderTest.status === 'COLLECTED'}
                        onClick={handleVerify}
                      >
                        <ShieldCheck size={15} /> Verify & Authorize Report
                      </button>
                    )}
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
