import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  ArrowLeftRight,
  Banknote,
  CheckCircle2,
  Download,
  FileText,
  Printer,
  Receipt,
  Save,
  Search,
  Trash2,
  User,
  XCircle
} from 'lucide-react';
import {
  cancelOpBill,
  collectOpBillPayment,
  createOpBill,
  getBillingServices,
  getOpBills,
  getPendingOpDoctorOrders,
  lookupOpForIp
} from './api';
import { useAuth } from './AuthContext';
import PaginationBar from './PaginationBar';
import AsyncPatientSearchInput from './AsyncPatientSearchInput';
import DateInput from './DateInput';
import SuggestionSelectInput from './SuggestionSelectInput';
import { exportBillingReceiptPdf } from './pdfReportUtils';
import {
  extractErrorMessage,
  formatMoney,
  formatWholeMoney,
  getTodayIso,
  isFormFieldInteraction,
  roundRupee,
  scrollElementIntoView
} from './opUtils';

const formatDoctorLabel = name => {
  const raw = String(name || '').trim();
  if (!raw) return '-';
  return /^dr(?:\.|\s|$)/i.test(raw) ? raw : `Dr. ${raw}`;
};

export default function OpBillingScreen() {
  const { hasPermission } = useAuth();
  const canCancelBill = hasPermission('BILLING_CANCEL');

  const [notice, setNotice] = useState(null);
  const [lookupQuery, setLookupQuery] = useState('');
  const [selectedVisit, setSelectedVisit] = useState(null);
  const [pendingOrdersLoading, setPendingOrdersLoading] = useState(false);

  const [services, setServices] = useState([]);
  const [serviceSearch, setServiceSearch] = useState('');
  const [items, setItems] = useState([]);
  const [discountAmount, setDiscountAmount] = useState('0');
  const [paymentMode, setPaymentMode] = useState('CASH');
  const [paidAmount, setPaidAmount] = useState('0');
  const [paidManuallyEdited, setPaidManuallyEdited] = useState(false);
  const [referenceNo, setReferenceNo] = useState('');
  const [remarks, setRemarks] = useState('');
  const [busy, setBusy] = useState(false);
  const [lastBill, setLastBill] = useState(null);
  const saveShortcutRef = useRef(null);

  const [bills, setBills] = useState([]);
  const [totalBills, setTotalBills] = useState(0);
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(15);
  const [billSearch, setBillSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [fromDate, setFromDate] = useState(() => getTodayIso());
  const [toDate, setToDate] = useState(() => getTodayIso());

  const [collectTarget, setCollectTarget] = useState(null);
  const [collectAmount, setCollectAmount] = useState('');
  const [collectMode, setCollectMode] = useState('CASH');
  const [collectRef, setCollectRef] = useState('');
  const [collectRemarks, setCollectRemarks] = useState('Due settlement');
  const [collectBusy, setCollectBusy] = useState(false);
  const collectFormRef = useRef(null);

  const loadServices = async () => {
    try {
      const { data } = await getBillingServices({ active: true, size: 300 });
      setServices(data.content || []);
    } catch {
      // ignore
    }
  };

  const loadBills = async (
    nextPage = page,
    nextSize = pageSize,
    nextSearch = billSearch,
    nextStatus = statusFilter,
    nextFrom = fromDate,
    nextTo = toDate
  ) => {
    try {
      const params = { page: Math.max(0, nextPage - 1), size: nextSize };
      if (nextSearch.trim()) params.search = nextSearch.trim();
      if (nextStatus) params.status = nextStatus;
      if (nextFrom) params.fromDate = nextFrom;
      if (nextTo) params.toDate = nextTo;
      const { data } = await getOpBills(params);
      setBills(data.content || []);
      setTotalBills(data.totalElements || 0);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load OP bills.') });
    }
  };

  useEffect(() => {
    loadServices();
  }, []);

  useEffect(() => {
    loadBills();
  }, [page, pageSize]);

  useEffect(() => {
    if (collectTarget && collectFormRef.current) {
      scrollElementIntoView(collectFormRef.current, 'start');
    }
  }, [collectTarget]);

  const totals = useMemo(() => {
    let rawGross = 0;
    let itemDiscounts = 0;
    let lineNetSum = 0;
    for (const item of items) {
      const qty = Math.max(0, Number(item.quantity || 0));
      const rate = Math.max(0, Number(item.unitPrice || 0));
      const lineGross = Number((qty * rate).toFixed(2));
      const lineDisc = Math.min(lineGross, Math.max(0, Number(item.discountAmount || 0)));
      const lineNet = Number(Math.max(0, lineGross - lineDisc).toFixed(2));
      rawGross = Number((rawGross + lineGross).toFixed(2));
      itemDiscounts = Number((itemDiscounts + lineDisc).toFixed(2));
      lineNetSum = Number((lineNetSum + lineNet).toFixed(2));
    }
    const subtotal = roundRupee(lineNetSum);
    const billDisc = Math.max(0, roundRupee(discountAmount || 0));
    const net = Math.max(0, roundRupee(subtotal - billDisc));
    return { rawGross, itemDiscounts, subtotal, billDisc, net };
  }, [items, discountAmount]);

  const isCredit = paymentMode === 'CREDIT';
  const isFree = paymentMode === 'FREE';
  const requiresRemarks = isCredit || isFree;
  const showReferenceNo = paymentMode === 'CARD' || paymentMode === 'UPI';

  useEffect(() => {
    if (isCredit) {
      if (!paidManuallyEdited) {
        setPaidAmount('0');
      }
    } else if (isFree) {
      setPaidAmount('0');
    } else {
      setPaidAmount(String(roundRupee(totals.net)));
    }
  }, [totals.net, isFree, isCredit, paidManuallyEdited]);

  const loadPendingDoctorOrders = async (visit, autoAdd = true) => {
    if (!visit) return;
    if (autoAdd) {
      setPendingOrdersLoading(true);
    }
    try {
      const { data } = await getPendingOpDoctorOrders({
        opid: visit.opid,
        patientId: visit.patientId
      });
      const list = Array.isArray(data) ? data : [];
      if (autoAdd && list.length > 0) {
        let addedCount = 0;
        setItems(prev => {
          const existingKeys = new Set(
            prev.map(x => `${x.labOrderId || ''}-${x.radiologyOrderId || ''}-${x.itemCode || x.itemName}`)
          );
          const toAdd = list
            .filter(
              o =>
                !existingKeys.has(
                  `${o.orderType === 'LAB' ? o.orderId : ''}-${o.orderType === 'RADIOLOGY' ? o.orderId : ''}-${o.itemCode || o.itemName}`
                )
            )
            .map(o => ({
              serviceId: o.serviceId || null,
              itemCode: o.itemCode,
              itemName: `${o.itemName} (${o.orderNo})`,
              categoryName: o.categoryName || (o.orderType === 'LAB' ? 'Laboratory' : 'Radiology'),
              quantity: 1,
              unitPrice: Number(o.unitPrice || 0),
              discountAmount: 0,
              labTestId: o.labTestId || null,
              labOrderId: o.orderType === 'LAB' ? o.orderId : null,
              radiologyOrderId: o.orderType === 'RADIOLOGY' ? o.orderId : null
            }));
          addedCount = toAdd.length;
          return toAdd.length > 0 ? [...prev, ...toAdd] : prev;
        });
        if (addedCount > 0) {
          setNotice({
            type: 'success',
            text: `Auto-loaded ${addedCount} pending Doctor Lab/Radiology order item(s) into bill.`
          });
        }
      }
    } catch {
      // ignore pending order fetch failure
    } finally {
      if (autoAdd) {
        setPendingOrdersLoading(false);
      }
    }
  };

  const resetBillForm = () => {
    setSelectedVisit(null);
    setLookupQuery('');
    setPendingOrdersLoading(false);
    setItems([]);
    setServiceSearch('');
    setDiscountAmount('0');
    setPaymentMode('CASH');
    setPaidAmount('0');
    setPaidManuallyEdited(false);
    setReferenceNo('');
    setRemarks('');
  };

  const handleChooseVisit = v => {
    setSelectedVisit(v);
    const fullName = [v.title, v.firstName, v.middleName, v.lastName].filter(Boolean).join(' ');
    setLookupQuery(`${fullName} (${v.opid || v.pmrn})`);
    setItems([]);
    loadPendingDoctorOrders(v, true);
  };

  const addServiceLine = svc => {
    if (!svc) return;
    setItems(prev => [
      ...prev,
      {
        serviceId: svc.id,
        itemCode: svc.code,
        itemName: svc.name,
        categoryName: svc.categoryName,
        quantity: 1,
        unitPrice: Number(svc.opRate || 0),
        discountAmount: 0,
        labTestId: svc.labTestId || null
      }
    ]);
  };

  const updateItem = (idx, patch) => {
    setItems(prev => prev.map((x, i) => (i === idx ? { ...x, ...patch } : x)));
  };

  const paidPreview = isCredit
    ? Math.max(0, roundRupee(paidAmount || 0))
    : isFree
      ? 0
      : roundRupee(totals.net);
  const duePreview = isCredit ? Math.max(0, roundRupee(totals.net - paidPreview)) : 0;

  const saveBill = async (andPrint = false) => {
    setNotice(null);
    if (!selectedVisit) {
      setNotice({ type: 'error', text: 'Search and select a registered OP patient first.' });
      return;
    }
    if (items.length === 0) {
      setNotice({ type: 'error', text: 'Add at least one service or lab test to bill.' });
      return;
    }
    if (requiresRemarks && !remarks.trim()) {
      setNotice({
        type: 'error',
        text: `Remarks is mandatory when Payment Mode is ${isCredit ? 'Credit' : 'Free'}.`
      });
      return;
    }
    if (isCredit && paidPreview > totals.net) {
      setNotice({ type: 'error', text: 'Paid amount cannot exceed net bill amount.' });
      return;
    }
    const resolvedPaidAmount = isCredit
      ? (paidAmount === '' ? 0 : roundRupee(paidAmount))
      : isFree
        ? 0
        : roundRupee(totals.net);

    setBusy(true);
    try {
      const { data } = await createOpBill({
        patientId: selectedVisit.patientId,
        opid: selectedVisit.opid,
        discountAmount: totals.billDisc,
        charityAmount: 0,
        paidAmount: resolvedPaidAmount,
        paymentMode,
        referenceNo: showReferenceNo ? referenceNo.trim() || null : null,
        remarks: remarks.trim() || null,
        items: items.map(i => ({
          serviceId: i.serviceId,
          itemCode: i.itemCode,
          itemName: i.itemName,
          categoryName: i.categoryName,
          quantity: Math.max(1, Number(i.quantity || 1)),
          unitPrice: Math.max(0, Number(i.unitPrice || 0)),
          discountAmount: Math.max(0, Number(i.discountAmount || 0)),
          labTestId: i.labTestId,
          labOrderId: i.labOrderId || null,
          radiologyOrderId: i.radiologyOrderId || null
        }))
      });
      const hasLabItems = items.some(i => Boolean(i.labTestId));
      setLastBill(data);
      setNotice({
        type: 'success',
        text:
          `Generated OP Bill ${data.billNo} (Net ₹${formatWholeMoney(data.netAmount)}).` +
          (hasLabItems ? ' Lab investigations queued in OP Laboratory for sample collection.' : '')
      });
      if (andPrint) {
        printBill(data, 'print');
      }
      resetBillForm();
      setPage(1);
      await loadBills(1, pageSize, billSearch, statusFilter, fromDate, toDate);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to create OP bill.') });
    } finally {
      setBusy(false);
    }
  };

  const triggerBillSave = (andPrint = false) => {
    if (busy) return;
    saveBill(andPrint);
  };

  saveShortcutRef.current = triggerBillSave;

  useEffect(() => {
    if (collectTarget) return;
    const onKeyDown = e => {
      if (e.altKey && !e.ctrlKey && !e.metaKey) {
        const key = e.key.toLowerCase();
        if (key === 's') {
          e.preventDefault();
          saveShortcutRef.current?.(false);
        } else if (key === 'p') {
          e.preventDefault();
          saveShortcutRef.current?.(true);
        }
      } else if ((e.ctrlKey || e.metaKey) && !e.altKey && e.key.toLowerCase() === 's') {
        e.preventDefault();
        saveShortcutRef.current?.(false);
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [collectTarget]);

  const handleGenerateBill = e => {
    e.preventDefault();
    triggerBillSave(false);
  };

  const clearErrorOnInteract = e => {
    if (notice?.type === 'error' && isFormFieldInteraction(e)) {
      setNotice(null);
    }
  };

  const printBill = (bill, action) => {
    exportBillingReceiptPdf({
      action,
      filename: `${bill.billNo.toLowerCase()}.pdf`,
      billTitle: null,
      billNo: bill.billNo,
      billDate: bill.billDate,
      status: bill.status,
      feeType: bill.paymentMode || 'CASH',
      patient: {
        name: bill.patientName,
        pmrn: bill.pmrn,
        ageSex: `${bill.age ?? '-'}${bill.ageUnit || 'Y'} / ${bill.gender || '-'}`,
        visitLabel: 'OPID',
        visitRef: bill.opid || '-',
        mobile: bill.mobileNumber || '-',
        department: bill.specialization || 'Outpatient Department',
        patientType: bill.patientType || 'GENERAL'
      },
      lineRows: (bill.items || []).map((it, idx) => [
        idx + 1,
        it.itemName,
        it.categoryName || '-',
        it.quantity,
        formatMoney(it.unitPrice),
        formatMoney(it.discountAmount),
        formatMoney(it.netAmount)
      ]),
      summaryRows: [
        ['Gross Amount', `Rs. ${formatMoney(bill.grossAmount)}`],
        ['Discount', `Rs. ${formatMoney(bill.discountAmount)}`],
        ...(Number(bill.charityAmount || 0) > 0 ? [['Charity', `Rs. ${formatMoney(bill.charityAmount)}`]] : []),
        ['Net Payable', `Rs. ${formatMoney(bill.netAmount)}`],
        ['Total Paid', `Rs. ${formatMoney(bill.paidAmount)}`],
        ['Due Balance', `Rs. ${formatMoney(bill.dueAmount)}`]
      ],
      onPopupBlocked: msg => setNotice({ type: 'error', text: msg })
    });
  };

  const submitCollectDue = async e => {
    e.preventDefault();
    if (!collectTarget) return;
    const amt = roundRupee(collectAmount);
    if (Number.isNaN(Number(collectAmount)) || amt <= 0) {
      setNotice({ type: 'error', text: 'Enter a valid positive payment amount.' });
      return;
    }
    setNotice(null);
    setCollectBusy(true);
    try {
      const { data } = await collectOpBillPayment(collectTarget.id, {
        amount: amt,
        paymentMode: collectMode,
        referenceNo: (collectMode === 'UPI' || collectMode === 'CARD') ? collectRef.trim() || null : null,
        remarks: collectRemarks.trim() || 'Due settlement'
      });
      setNotice({
        type: 'success',
        text: `Collected ₹${formatWholeMoney(amt)} on ${data.billNo}. Remaining due: ₹${formatWholeMoney(data.dueAmount)}.`
      });
      setCollectTarget(null);
      await loadBills();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to record due payment.') });
    } finally {
      setCollectBusy(false);
    }
  };

  const handleCancelBill = async bill => {
    if (!window.confirm(`Cancel OP bill ${bill.billNo}?`)) return;
    setNotice(null);
    try {
      await cancelOpBill(bill.id);
      setNotice({ type: 'success', text: `Cancelled OP bill ${bill.billNo}.` });
      await loadBills();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to cancel OP bill.') });
    }
  };

  const handleMatchPayable = () => {
    setPaidManuallyEdited(false);
    setPaidAmount(String(roundRupee(totals.net)));
  };

  const selectedFullName = selectedVisit
    ? [selectedVisit.title, selectedVisit.firstName, selectedVisit.middleName, selectedVisit.lastName]
        .filter(Boolean)
        .join(' ')
    : '';
  const totalCombinedDiscount = roundRupee(totals.itemDiscounts + totals.billDisc);

  return (
    <div className="old-reg-stack">
      {notice && (
        <div className={`notice ${notice.type}`}>
          <span>{notice.text}</span>
          <button type="button" className="notice-close" onClick={() => setNotice(null)} aria-label="Dismiss message">
            ×
          </button>
        </div>
      )}

      <form
        className="card form-card"
        style={{ padding: '20px 22px' }}
        onSubmit={handleGenerateBill}
        onMouseDownCapture={clearErrorOnInteract}
        onFocusCapture={clearErrorOnInteract}
        onChangeCapture={clearErrorOnInteract}
      >
        <div className="section-title" style={{ marginTop: 0 }}>
          <div className="section-icon">
            <Receipt size={18} />
          </div>
          <div>
            <h2>OP Billing</h2>
            <p>Search a registered OP visit (OPID / UHID), bill services or lab tests, and generate receipts.</p>
          </div>
        </div>

        <div className="four-col-grid" style={{ marginBottom: 14 }}>
          <div className="field span-2">
            <label>
              Search Registered OP Patient (OPID / UHID / Name / Mobile) <b>*</b>
            </label>
            <AsyncPatientSearchInput
              value={lookupQuery}
              onChange={v => {
                setLookupQuery(v);
                if (!v) {
                  setSelectedVisit(null);
                  setItems([]);
                }
              }}
              fetchResults={q => lookupOpForIp(q).then(r => r.data || [])}
              getOptionKey={v => v.opid || v.patientId}
              renderPrimary={v =>
                `${[v.title, v.firstName, v.middleName, v.lastName].filter(Boolean).join(' ')} (${v.opid || v.pmrn})`
              }
              renderSecondary={v =>
                `UHID: ${v.pmrn || '-'} · ${v.specialization || '-'} · ${formatDoctorLabel(v.doctor)} · ${v.mobileNumber || '-'}`
              }
              onSelect={handleChooseVisit}
              placeholder="Enter min 3 characters (OPID, UHID, Name, or Mobile)..."
              emptyText="No matching OP patients found."
              leadingIcon={<User size={15} />}
            />
          </div>
          <div className="field">
            <label>Consulting Doctor</label>
            <input
              value={selectedVisit ? formatDoctorLabel(selectedVisit.doctor) : ''}
              readOnly
              placeholder="Auto-filled from OP record"
            />
          </div>
          <div className="field">
            <label>Patient Mobile</label>
            <input
              value={selectedVisit?.mobileNumber || ''}
              readOnly
              placeholder="Auto-filled from OP record"
            />
          </div>
        </div>

        {selectedVisit && (
          <div className="phm-op-patient-strip">
            <div>
              <div className="phm-ip-patient-line">
                <span className="phm-pill neutral">UHID: {selectedVisit.pmrn}</span>
                {selectedVisit.opid && <span className="phm-pill teal">OPID: {selectedVisit.opid}</span>}
                <strong style={{ fontSize: 15, color: '#0f172a' }}>{selectedFullName}</strong>
              </div>
              <p className="phm-ip-submeta">
                {selectedVisit.age ?? '-'} {selectedVisit.ageUnit || 'Y'} / {selectedVisit.gender || '-'} ·{' '}
                {selectedVisit.specialization || 'Outpatient'} · {formatDoctorLabel(selectedVisit.doctor)}
                {selectedVisit.registrationDate ? ` · Visit: ${selectedVisit.registrationDate}` : ''}
              </p>
            </div>
            <button
              type="button"
              className="btn outline btn-sm"
              onClick={resetBillForm}
            >
              <ArrowLeftRight size={14} /> Change Patient
            </button>
          </div>
        )}

        {selectedVisit && pendingOrdersLoading && (
          <div
            style={{
              border: '1px solid #fde68a',
              borderRadius: 8,
              padding: '8px 12px',
              marginBottom: 14,
              background: '#fffbeb',
              fontSize: 12.5,
              color: '#92400e'
            }}
          >
            Checking pending Doctor Lab / Radiology orders...
          </div>
        )}

        <div className="searchbar" style={{ marginBottom: 14 }}>
          <SuggestionSelectInput
            options={services}
            value={serviceSearch}
            onChange={setServiceSearch}
            onSelect={addServiceLine}
            getSearchText={s => `${s.code} ${s.name} ${s.categoryName || ''} ${s.labTestCode || ''}`}
            renderPrimary={s => `${s.code} — ${s.name}`}
            renderSecondary={s => `${s.categoryName} · OP Rate: ₹${formatMoney(s.opRate)}`}
            placeholder="Enter min 3 characters to search service or lab investigation (e.g. CBC, LFT, ECG)..."
            emptyText="No matching service or investigation found."
            leadingIcon={<Search size={16} />}
            clearOnSelect
          />
        </div>

        {items.length === 0 ? (
          <div className="empty" style={{ marginBottom: 18 }}>
            Search and select a service or lab investigation above to add items to this OP bill.
          </div>
        ) : (
          <div className="phm-lines-box">
            <table className="phm-lines-table">
              <thead>
                <tr>
                  <th style={{ minWidth: 220 }}>Service / Investigation</th>
                  <th style={{ minWidth: 140 }}>Category</th>
                  <th style={{ width: 82 }}>Qty</th>
                  <th style={{ width: 105 }}>Rate (₹)</th>
                  <th style={{ width: 105 }}>Discount (₹)</th>
                  <th style={{ width: 110, textAlign: 'right' }}>Line Net</th>
                  <th style={{ width: 52 }}></th>
                </tr>
              </thead>
              <tbody>
                {items.map((it, idx) => {
                  const lineGross = Number(it.unitPrice || 0) * Number(it.quantity || 1);
                  const lineNet = Math.max(0, lineGross - Number(it.discountAmount || 0));
                  return (
                    <tr key={`${it.serviceId || it.labOrderId || it.radiologyOrderId || 'item'}-${idx}`}>
                      <td>
                        <b>{it.itemName}</b>
                        <small>{it.itemCode || '-'}</small>
                      </td>
                      <td>
                        <span className="phm-pill neutral">{it.categoryName || 'General'}</span>
                      </td>
                      <td>
                        <input
                          type="number"
                          min="1"
                          className="count-input phm-line-input"
                          style={{ width: 68 }}
                          value={it.quantity}
                          onChange={e => updateItem(idx, { quantity: Number(e.target.value || 1) })}
                        />
                      </td>
                      <td>
                        <input
                          type="number"
                          min="0"
                          step="0.01"
                          className="count-input phm-line-input"
                          style={{ width: 90 }}
                          value={it.unitPrice}
                          onChange={e => updateItem(idx, { unitPrice: e.target.value })}
                        />
                      </td>
                      <td>
                        <input
                          type="number"
                          min="0"
                          step="0.01"
                          className="count-input phm-line-input"
                          style={{ width: 90 }}
                          value={it.discountAmount}
                          onChange={e => updateItem(idx, { discountAmount: e.target.value })}
                        />
                      </td>
                      <td style={{ textAlign: 'right' }}>
                        <b>₹{formatMoney(lineNet)}</b>
                      </td>
                      <td style={{ textAlign: 'center' }}>
                        <button
                          type="button"
                          className="phm-line-del"
                          title="Remove item"
                          onClick={() => setItems(prev => prev.filter((_, i) => i !== idx))}
                        >
                          <Trash2 size={14} />
                        </button>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}

        <div className="phm-bill-split">
          <div>
            <h3 className="phm-panel-title">Settlement &amp; Payment</h3>
            <div className="phm-settle-grid">
              <div className="field">
                <label>Payment Mode</label>
                <select
                  value={paymentMode}
                  onChange={e => {
                    setPaymentMode(e.target.value);
                    setPaidManuallyEdited(false);
                  }}
                >
                  <option value="CASH">Cash</option>
                  <option value="UPI">UPI</option>
                  <option value="CARD">Card</option>
                  <option value="CREDIT">Credit</option>
                  <option value="FREE">Free</option>
                </select>
              </div>

              <div className="field">
                <div className="phm-field-label-row">
                  <label>Bill Discount (₹)</label>
                  <span className="phm-field-hint">-₹{formatWholeMoney(totals.billDisc)}</span>
                </div>
                <input
                  type="number"
                  min="0"
                  step="1"
                  value={discountAmount}
                  onChange={e => setDiscountAmount(e.target.value)}
                  placeholder="0"
                />
              </div>

              {isCredit && (
                <div className="field">
                  <div className="phm-field-label-row">
                    <label>Paid Now (₹)</label>
                    <button type="button" className="phm-match-link" onClick={handleMatchPayable}>
                      Match payable
                    </button>
                  </div>
                  <input
                    type="number"
                    min="0"
                    max={totals.net}
                    step="1"
                    value={paidAmount}
                    onChange={e => {
                      setPaidManuallyEdited(true);
                      setPaidAmount(e.target.value);
                    }}
                  />
                </div>
              )}

              {showReferenceNo && (
                <div className="field">
                  <label>Reference / Transaction No</label>
                  <input
                    value={referenceNo}
                    onChange={e => setReferenceNo(e.target.value)}
                    placeholder="UPI / Card transaction ref"
                  />
                </div>
              )}

              <div className="field">
                <label>
                  Remarks {requiresRemarks && <b>*</b>}
                </label>
                <input
                  value={remarks}
                  onChange={e => setRemarks(e.target.value)}
                  required={requiresRemarks}
                  placeholder={
                    isCredit
                      ? 'Mandatory credit remarks (corporate/staff/authorized by)...'
                      : isFree
                        ? 'Mandatory free bill remarks (camp/indigent/authorized by)...'
                        : 'Optional billing note'
                  }
                />
              </div>
            </div>
          </div>

          <div>
            <div className="phm-panel-title">
              <span>Bill Summary</span>
              <span
                className={`phm-pill ${
                  items.length === 0 ? 'neutral' : duePreview <= 0 ? 'success' : 'amber'
                }`}
              >
                {items.length === 0
                  ? 'No Items'
                  : isCredit
                    ? duePreview <= 0
                      ? 'Settled'
                      : `Due ₹${formatWholeMoney(duePreview)}`
                    : isFree
                      ? 'Free'
                      : 'Settled'}
              </span>
            </div>
            <div className="phm-calc-box">
              <div className="phm-calc-row">
                <span>1. Services Gross Amount</span>
                <strong>₹{formatMoney(totals.rawGross)}</strong>
              </div>
              <div className="phm-calc-row discount">
                <span>2. Less: Discount</span>
                <span>-₹{formatWholeMoney(totalCombinedDiscount)}</span>
              </div>
              <div className="phm-calc-row net">
                <span>3. Net Payable</span>
                <span>₹{formatWholeMoney(totals.net)}</span>
              </div>
              {isCredit && (
                <>
                  <div className="phm-calc-row">
                    <span>4. Less: Paid Now</span>
                    <strong>-₹{formatWholeMoney(paidPreview)}</strong>
                  </div>
                  <div className="phm-calc-row due">
                    <span>5. Bill Due Balance</span>
                    <span style={{ color: duePreview > 0 ? '#b91c1c' : '#0f766e' }}>
                      ₹{formatWholeMoney(duePreview)}
                    </span>
                  </div>
                </>
              )}
            </div>
          </div>
        </div>

        <div className="phm-bill-footer">
          <div className="phm-bill-footer-summary">
            <CheckCircle2 size={15} color="#0f766e" />
            <span>
              Total ₹{formatWholeMoney(totals.net)} · Discount ₹{formatWholeMoney(totalCombinedDiscount)}
              {isCredit
                ? ` · Paid ₹${formatWholeMoney(paidPreview)} · Due ₹${formatWholeMoney(duePreview)}`
                : ` · ${isFree ? 'Free' : `Paid ₹${formatWholeMoney(paidPreview)}`}`}
            </span>
          </div>
          <div className="actions">
            <button
              type="submit"
              disabled={busy}
              className="btn outline"
              accessKey="s"
              title="Shortcut: Alt + S"
            >
              <Save size={15} />
              <span>
                {busy ? 'Saving...' : (
                  <>
                    <u style={{ textUnderlineOffset: 3 }}>S</u>ave
                  </>
                )}
              </span>
            </button>
            <button
              type="button"
              disabled={busy}
              className="btn primary"
              accessKey="p"
              title="Shortcut: Alt + P"
              onClick={() => triggerBillSave(true)}
            >
              <Printer size={15} />
              <span>
                {busy ? 'Saving...' : (
                  <>
                    Save &amp; <u style={{ textUnderlineOffset: 3 }}>P</u>rint
                  </>
                )}
              </span>
            </button>
          </div>
        </div>
      </form>

      {lastBill && (
        <div className="saved-ticket">
          <div>
            <b>Latest Bill Generated: {lastBill.billNo}</b>
            <span>
              {lastBill.patientName} ({lastBill.pmrn}
              {lastBill.opid ? ` · ${lastBill.opid}` : ''}) · Net ₹{formatWholeMoney(lastBill.netAmount)} · Status {lastBill.status}
            </span>
          </div>
          <div className="actions">
            <button
              type="button"
              className="btn outline btn-sm"
              onClick={() => printBill(lastBill, 'print')}
            >
              <Printer size={14} /> Print Bill
            </button>
            <button
              type="button"
              className="btn light btn-sm"
              onClick={() => printBill(lastBill, 'download')}
            >
              <Download size={14} /> Download PDF
            </button>
          </div>
        </div>
      )}

      {collectTarget && (
        <form ref={collectFormRef} className="card form-card" onSubmit={submitCollectDue}>
          <div className="section-heading-row" style={{ marginBottom: 14 }}>
            <h2 style={{ margin: 0, fontSize: 16 }}>
              Collect Due for {collectTarget.billNo} (Due: ₹{formatWholeMoney(collectTarget.dueAmount)})
            </h2>
            <button type="button" className="btn light btn-sm" onClick={() => setCollectTarget(null)}>
              Cancel
            </button>
          </div>
          <div className="four-col-grid">
            <div className="field">
              <label>
                Collect Amount <b>*</b>
              </label>
              <input
                type="number"
                step="1"
                min="1"
                max={roundRupee(collectTarget.dueAmount)}
                value={collectAmount}
                onChange={e => setCollectAmount(e.target.value)}
                required
              />
            </div>
            <div className="field">
              <label>Payment Mode</label>
              <select value={collectMode} onChange={e => setCollectMode(e.target.value)}>
                <option value="CASH">Cash</option>
                <option value="UPI">UPI</option>
                <option value="CARD">Card</option>
              </select>
            </div>
            {(collectMode === 'UPI' || collectMode === 'CARD') && (
              <div className="field">
                <label>Reference No</label>
                <input
                  value={collectRef}
                  onChange={e => setCollectRef(e.target.value)}
                  placeholder="UPI / Card ref"
                />
              </div>
            )}
            <div className="field">
              <label>Remarks</label>
              <input
                value={collectRemarks}
                onChange={e => setCollectRemarks(e.target.value)}
                placeholder="Due settlement"
              />
            </div>
          </div>
          <div className="form-actions">
            <button type="submit" disabled={collectBusy} className="btn primary btn-sm">
              {collectBusy ? 'Recording...' : 'Confirm Payment'}
            </button>
          </div>
        </form>
      )}

      <div className="card search-card">
        <div className="section-title" style={{ marginTop: 0 }}>
          <div className="section-icon">
            <FileText size={18} />
          </div>
          <div>
            <h2>OP Bills Register ({totalBills})</h2>
            <p>Search OP service and diagnostic bills by bill number, OPID, UHID, or patient name.</p>
          </div>
        </div>

        <form
          className="five-col-grid"
          style={{ marginBottom: 18 }}
          onSubmit={e => {
            e.preventDefault();
            setPage(1);
            loadBills(1, pageSize, billSearch, statusFilter, fromDate, toDate);
          }}
        >
          <div className="field">
            <label>From Date</label>
            <DateInput
              value={fromDate}
              onChange={val => {
                setFromDate(val);
                setPage(1);
                loadBills(1, pageSize, billSearch, statusFilter, val, toDate);
              }}
            />
          </div>
          <div className="field">
            <label>To Date</label>
            <DateInput
              value={toDate}
              onChange={val => {
                setToDate(val);
                setPage(1);
                loadBills(1, pageSize, billSearch, statusFilter, fromDate, val);
              }}
            />
          </div>
          <div className="field">
            <label>Status</label>
            <select
              value={statusFilter}
              onChange={e => {
                const next = e.target.value;
                setStatusFilter(next);
                setPage(1);
                loadBills(1, pageSize, billSearch, next, fromDate, toDate);
              }}
            >
              <option value="">All Status</option>
              <option value="PAID">PAID</option>
              <option value="PARTIAL">PARTIAL</option>
              <option value="DUE">DUE</option>
              <option value="CANCELLED">CANCELLED</option>
            </select>
          </div>
          <div className="field">
            <label>Bill / Patient Search</label>
            <input
              value={billSearch}
              onChange={e => setBillSearch(e.target.value)}
              placeholder="Bill No / OPID / UHID / Name..."
            />
          </div>
          <div className="field" style={{ display: 'flex', alignItems: 'flex-end' }}>
            <button type="submit" className="btn primary" style={{ width: '100%' }}>
              <Search size={14} /> Search Bills
            </button>
          </div>
        </form>

        <div className="phm-lines-box" style={{ marginBottom: 0 }}>
          <table className="phm-lines-table">
            <thead>
              <tr>
                <th>Bill No / Date</th>
                <th>Patient / OPID</th>
                <th>Items</th>
                <th>Net Amount</th>
                <th>Paid / Due</th>
                <th>Status</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {bills.length === 0 ? (
                <tr>
                  <td colSpan={7} className="empty">
                    No OP bills found for the selected filters.
                  </td>
                </tr>
              ) : (
                bills.map(b => (
                  <tr key={b.id}>
                    <td>
                      <b>{b.billNo}</b>
                      <small>{b.billDate}</small>
                    </td>
                    <td>
                      <b>{b.patientName}</b>
                      <small>
                        {b.pmrn} · {b.opid || '—'}
                      </small>
                    </td>
                    <td>
                      <b>{(b.items || []).length} item(s)</b>
                      <small style={{ whiteSpace: 'normal', maxWidth: 260 }}>
                        {(b.items || []).map(i => i.itemName).join(', ') || '—'}
                      </small>
                    </td>
                    <td>
                      <b>₹{formatWholeMoney(b.netAmount)}</b>
                    </td>
                    <td>
                      ₹{formatWholeMoney(b.paidAmount)} /{' '}
                      <b style={{ color: roundRupee(b.dueAmount) > 0 ? '#b91c1c' : '#0f766e' }}>
                        ₹{formatWholeMoney(b.dueAmount)}
                      </b>
                    </td>
                    <td>
                      <span
                        className={`badge ${
                          b.status === 'PAID'
                            ? 'source-actual'
                            : b.status === 'CANCELLED'
                              ? 'locked-badge'
                              : 'source-system'
                        }`}
                      >
                        {b.status}
                      </span>
                    </td>
                    <td>
                      <div className="row-actions">
                        <button
                          type="button"
                          className="btn light btn-sm"
                          onClick={() => printBill(b, 'print')}
                        >
                          <Printer size={13} /> Print
                        </button>
                        <button
                          type="button"
                          className="btn light btn-sm"
                          onClick={() => printBill(b, 'download')}
                        >
                          <Download size={13} /> PDF
                        </button>
                        {Number(b.dueAmount) > 0 && b.status !== 'CANCELLED' && (
                          <button
                            type="button"
                            className="btn outline btn-sm"
                            onClick={() => {
                              setCollectTarget(b);
                              setCollectAmount(String(roundRupee(b.dueAmount)));
                              setCollectMode('CASH');
                              setCollectRef('');
                              setCollectRemarks('Due settlement');
                            }}
                          >
                            <Banknote size={13} /> Pay
                          </button>
                        )}
                        {canCancelBill && b.status !== 'CANCELLED' && (
                          <button
                            type="button"
                            className="btn light btn-sm"
                            title="Cancel bill"
                            onClick={() => handleCancelBill(b)}
                          >
                            <XCircle size={13} /> Cancel
                          </button>
                        )}
                      </div>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
        <PaginationBar
          totalItems={totalBills}
          currentPage={page}
          pageSize={pageSize}
          pageSizeOptions={[5, 10, 15, 25, 50]}
          onPageChange={setPage}
          onPageSizeChange={sz => {
            setPageSize(sz);
            setPage(1);
          }}
        />
      </div>
    </div>
  );
}
