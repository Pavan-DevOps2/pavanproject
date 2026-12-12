import React, { useEffect, useRef, useState } from 'react';
import {
  FileText,
  Printer,
  Receipt,
  RotateCcw,
  Save,
  Search,
  Trash2,
  Wallet,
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
import { extractErrorMessage, formatMoney, formatWholeMoney, getTodayIso, isFormFieldInteraction, roundRupee } from './opUtils';

export default function OpBillingScreen() {
  const { hasPermission } = useAuth();
  const canCancelBill = hasPermission('BILLING_CANCEL');
  const [lookupQuery, setLookupQuery] = useState('');
  const [lookupResults, setLookupResults] = useState([]);
  const [selectedVisit, setSelectedVisit] = useState(null);

  const [services, setServices] = useState([]);
  const [serviceSearch, setServiceSearch] = useState('');
  const [items, setItems] = useState([]);
  const [discountAmount, setDiscountAmount] = useState('0');
  const [paymentMode, setPaymentMode] = useState('CASH');
  const [paidAmount, setPaidAmount] = useState('');
  const [paidManuallyEdited, setPaidManuallyEdited] = useState(false);
  const [referenceNo, setReferenceNo] = useState('');
  const [remarks, setRemarks] = useState('');

  const [bills, setBills] = useState([]);
  const [totalBills, setTotalBills] = useState(0);
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(10);
  const [billSearch, setBillSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [fromDate, setFromDate] = useState(() => getTodayIso());
  const [toDate, setToDate] = useState(() => getTodayIso());
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState('');
  const [isSuccess, setIsSuccess] = useState(false);
  const saveShortcutRef = useRef(null);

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
      const params = { page: nextPage - 1, size: nextSize };
      if (nextSearch.trim()) params.search = nextSearch.trim();
      if (nextStatus) params.status = nextStatus;
      if (nextFrom) params.fromDate = nextFrom;
      if (nextTo) params.toDate = nextTo;
      const { data } = await getOpBills(params);
      setBills(data.content || []);
      setTotalBills(data.totalElements || 0);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to load OP bills.'));
    }
  };

  useEffect(() => {
    loadServices();
  }, []);

  useEffect(() => {
    loadBills();
  }, [page, pageSize]);

  const grossTotal = roundRupee(items.reduce((sum, item) => {
    const lineGross = Number(item.unitPrice || 0) * Number(item.quantity || 1);
    const lineNet = Math.max(0, lineGross - Number(item.discountAmount || 0));
    return sum + lineNet;
  }, 0));
  const isCredit = paymentMode === 'CREDIT';
  const isFree = paymentMode === 'FREE';
  const requiresRemarks = isCredit || isFree;
  const showReferenceNo = paymentMode === 'CARD' || paymentMode === 'UPI';
  const netTotal = Math.max(0, roundRupee(grossTotal - roundRupee(discountAmount || 0)));
  const displayedNetPayable = isCredit ? 0 : netTotal;

  useEffect(() => {
    if (!paidManuallyEdited) {
      setPaidAmount(isFree || isCredit ? '0' : String(roundRupee(netTotal)));
    }
  }, [netTotal, isFree, isCredit, paidManuallyEdited]);

  const handleSearchPatient = async e => {
    e.preventDefault();
    try {
      const { data } = await lookupOpForIp(lookupQuery);
      setLookupResults(data || []);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to search OP patients.'));
    }
  };

  const loadPendingDoctorOrders = async (visit, autoAdd = true) => {
    if (!visit) {
      return;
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
            .filter(o => !existingKeys.has(`${o.orderType === 'LAB' ? o.orderId : ''}-${o.orderType === 'RADIOLOGY' ? o.orderId : ''}-${o.itemCode || o.itemName}`))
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
          setIsSuccess(true);
          setNotice(`Auto-loaded ${addedCount} pending Doctor Lab/Radiology order item(s) into bill.`);
        }
      }
    } catch {
      // ignore pending order fetch failure
    }
  };

  useEffect(() => {
    if (selectedVisit) {
      loadPendingDoctorOrders(selectedVisit, true);
    }
  }, [selectedVisit]);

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

  const saveBill = async (andPrint = false) => {
    if (!selectedVisit) {
      setIsSuccess(false);
      setNotice('Search and select an OP patient first.');
      return;
    }
    if (items.length === 0) {
      setIsSuccess(false);
      setNotice('Add at least one service or lab test to bill.');
      return;
    }
    if (requiresRemarks && !remarks.trim()) {
      setIsSuccess(false);
      setNotice(`Remarks is mandatory when Payment Mode is ${isCredit ? 'Credit' : 'Free'}.`);
      return;
    }
    const resolvedPaidAmount = isCredit
      ? roundRupee(paidAmount || 0)
      : isFree
        ? 0
        : roundRupee(netTotal);
    setBusy(true);
    setNotice('');
    try {
      const { data } = await createOpBill({
        patientId: selectedVisit.patientId,
        opid: selectedVisit.opid,
        discountAmount: roundRupee(discountAmount || 0),
        charityAmount: 0,
        paidAmount: resolvedPaidAmount,
        paymentMode,
        referenceNo: showReferenceNo ? referenceNo.trim() || null : null,
        remarks: requiresRemarks ? remarks.trim() || null : null,
        items: items.map(i => ({
          serviceId: i.serviceId,
          itemCode: i.itemCode,
          itemName: i.itemName,
          categoryName: i.categoryName,
          quantity: Number(i.quantity || 1),
          unitPrice: Number(i.unitPrice || 0),
          discountAmount: Number(i.discountAmount || 0),
          labTestId: i.labTestId,
          labOrderId: i.labOrderId || null,
          radiologyOrderId: i.radiologyOrderId || null
        }))
      });
      const hasLabItems = items.some(i => Boolean(i.labTestId));
      setIsSuccess(true);
      setNotice(
        `OP Bill ${data.billNo} created (Net ₹${formatWholeMoney(data.netAmount)}).` +
        (hasLabItems ? ' Lab investigations queued in OP Laboratory for sample collection.' : '')
      );
      if (andPrint) {
        printBill(data, 'print');
      }
      setItems([]);
      setDiscountAmount('0');
      setPaidManuallyEdited(false);
      setReferenceNo('');
      setRemarks('');
      setPage(1);
      loadBills(1, pageSize, billSearch, statusFilter);
      if (selectedVisit) {
        loadPendingDoctorOrders(selectedVisit, false);
      }
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to create OP bill.'));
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
  }, []);

  const handleGenerateBill = e => {
    e.preventDefault();
    triggerBillSave(false);
  };

  const clearErrorOnInteract = e => {
    if (notice && !isSuccess && isFormFieldInteraction(e)) {
      setNotice('');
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
      onPopupBlocked: msg => {
        setIsSuccess(false);
        setNotice(msg);
      }
    });
  };

  const handleCollectDue = async bill => {
    const entered = window.prompt(
      `Enter amount to collect for ${bill.billNo} (Due: ₹${formatWholeMoney(bill.dueAmount)}):`,
      formatWholeMoney(bill.dueAmount)
    );
    if (!entered) return;
    const amt = roundRupee(entered);
    if (Number.isNaN(Number(entered)) || amt <= 0) {
      setIsSuccess(false);
      setNotice('Enter a valid positive payment amount.');
      return;
    }
    try {
      const { data } = await collectOpBillPayment(bill.id, {
        amount: amt,
        paymentMode: 'CASH',
        remarks: 'Due settlement'
      });
      setIsSuccess(true);
      setNotice(`Collected ₹${formatWholeMoney(amt)} on ${data.billNo}. Remaining due: ₹${formatWholeMoney(data.dueAmount)}.`);
      loadBills();
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to record due payment.'));
    }
  };

  return (
    <div className="old-reg-stack">
      <div
        className="card form-card"
        onMouseDownCapture={clearErrorOnInteract}
        onFocusCapture={clearErrorOnInteract}
        onChangeCapture={clearErrorOnInteract}
      >
        <div className="section-title">
          <div className="section-icon">
            <Receipt size={18} />
          </div>
          <div>
            <h2>OP Billing</h2>
            <p>Lookup an outpatient visit (`OPID` / `UHID`), bill services or lab tests, and print receipts.</p>
          </div>
        </div>

        {notice && (
          <div className={`notice ${isSuccess ? 'success' : ''}`}>
            <span>{notice}</span>
            <button type="button" className="notice-close" onClick={() => setNotice('')} aria-label="Dismiss message">
              ×
            </button>
          </div>
        )}

        <form className="searchbar" onSubmit={handleSearchPatient} style={{ marginTop: 6 }}>
          <AsyncPatientSearchInput
            value={lookupQuery}
            onChange={setLookupQuery}
            fetchResults={q => lookupOpForIp(q).then(r => r.data || [])}
            getOptionKey={v => v.opid}
            renderPrimary={v =>
              `${[v.title, v.firstName, v.middleName, v.lastName].filter(Boolean).join(' ')} (${v.opid})`
            }
            renderSecondary={v =>
              `UHID: ${v.pmrn || '-'} · ${v.specialization || '-'} · Dr. ${v.doctor || '-'} · ${v.mobileNumber || '-'}`
            }
            onSelect={v => {
              setLookupQuery(v.opid || '');
              setSelectedVisit(v);
              setLookupResults([]);
            }}
            placeholder="Enter min 3 characters (OPID, UHID, Name, or Mobile)..."
            emptyText="No matching OP patients found."
          />
          <button type="submit" className="btn primary">
            <Search size={15} /> Find OP Visit
          </button>
        </form>

        {lookupResults.length > 0 && !selectedVisit && (
          <div className="table-wrap" style={{ marginBottom: 16 }}>
            <table>
              <thead>
                <tr>
                  <th>OPID / UHID</th>
                  <th>Patient</th>
                  <th>Department / Doctor</th>
                  <th>Date</th>
                  <th>Select</th>
                </tr>
              </thead>
              <tbody>
                {lookupResults.slice(0, 8).map(v => (
                  <tr key={v.opid}>
                    <td>
                      <b>{v.opid}</b>
                      <small>{v.pmrn}</small>
                    </td>
                    <td>
                      <b>{[v.title, v.firstName, v.lastName].filter(Boolean).join(' ')}</b>
                      <small>{v.age} / {v.gender} · {v.mobileNumber}</small>
                    </td>
                    <td>
                      {v.specialization}
                      <small>{v.doctor}</small>
                    </td>
                    <td>{v.registrationDate}</td>
                    <td>
                      <button
                        type="button"
                        className="btn outline btn-sm"
                        onClick={() => {
                          setSelectedVisit(v);
                          setLookupResults([]);
                        }}
                      >
                        Select
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {selectedVisit && (
          <div className="old-reg-header" style={{ background: '#f6fafc', padding: 14, borderRadius: 9 }}>
            <div>
              <span className="badge">{selectedVisit.opid}</span>{' '}
              <span className="badge locked-badge">{selectedVisit.pmrn}</span>
              <h2 className="selected-patient-name">
                {[selectedVisit.title, selectedVisit.firstName, selectedVisit.lastName].filter(Boolean).join(' ')}
              </h2>
              <small>
                {selectedVisit.specialization} · {selectedVisit.doctor} · Mobile: {selectedVisit.mobileNumber}
              </small>
            </div>
            <button
              type="button"
              className="btn light btn-sm"
              onClick={() => {
                setSelectedVisit(null);
                setItems([]);
              }}
            >
              <RotateCcw size={14} /> Change Patient
            </button>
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
            clearOnSelect
          />
        </div>

        {items.length > 0 && (
          <div className="table-wrap" style={{ marginBottom: 18 }}>
            <table>
              <thead>
                <tr>
                  <th>Code / Item</th>
                  <th>Category</th>
                  <th>Qty</th>
                  <th>Unit Price</th>
                  <th>Discount</th>
                  <th>Net</th>
                  <th>Remove</th>
                </tr>
              </thead>
              <tbody>
                {items.map((it, idx) => {
                  const lineNet = Math.max(
                    0,
                    Number(it.unitPrice || 0) * Number(it.quantity || 1) - Number(it.discountAmount || 0)
                  );
                  return (
                    <tr key={`${it.serviceId}-${idx}`}>
                      <td>
                        <b>{it.itemName}</b>
                        <small>{it.itemCode}</small>
                      </td>
                      <td>{it.categoryName}</td>
                      <td>
                        <input
                          type="number"
                          min="1"
                          className="count-input"
                          style={{ width: 68 }}
                          value={it.quantity}
                          onChange={e =>
                            setItems(prev =>
                              prev.map((x, i) => (i === idx ? { ...x, quantity: Number(e.target.value || 1) } : x))
                            )
                          }
                        />
                      </td>
                      <td>
                        <input
                          type="number"
                          min="0"
                          step="0.01"
                          className="count-input"
                          value={it.unitPrice}
                          onChange={e =>
                            setItems(prev =>
                              prev.map((x, i) => (i === idx ? { ...x, unitPrice: e.target.value } : x))
                            )
                          }
                        />
                      </td>
                      <td>
                        <input
                          type="number"
                          min="0"
                          step="0.01"
                          className="count-input"
                          value={it.discountAmount}
                          onChange={e =>
                            setItems(prev =>
                              prev.map((x, i) => (i === idx ? { ...x, discountAmount: e.target.value } : x))
                            )
                          }
                        />
                      </td>
                      <td><b>₹{formatMoney(lineNet)}</b></td>
                      <td>
                        <button
                          type="button"
                          className="icon-btn"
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

        <form onSubmit={handleGenerateBill}>
          <div className="four-col-grid" style={{ marginBottom: 18 }}>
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
              <label>Gross Total</label>
              <input readOnly value={`₹ ${formatWholeMoney(grossTotal)}`} />
            </div>
            <div className="field">
              <label>Bill Discount (₹)</label>
              <input
                type="number"
                min="0"
                step="1"
                value={discountAmount}
                onChange={e => setDiscountAmount(e.target.value)}
              />
            </div>
            <div className="field">
              <label>Net Payable</label>
              <input readOnly value={`₹ ${formatWholeMoney(displayedNetPayable)}`} style={{ fontWeight: 700 }} />
            </div>
            {isCredit && (
              <div className="field">
                <label>Paid Now (₹)</label>
                <input
                  type="number"
                  min="0"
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
                <input value={referenceNo} onChange={e => setReferenceNo(e.target.value)} placeholder="UPI / Card ref" />
              </div>
            )}
            {requiresRemarks && (
              <div className="field span-2">
                <label>
                  Remarks <b> *</b>
                </label>
                <input
                  value={remarks}
                  onChange={e => setRemarks(e.target.value)}
                  required
                  placeholder={
                    isCredit
                      ? 'Mandatory credit remarks (e.g. corporate/staff/authorized by)...'
                      : 'Mandatory free bill remarks (e.g. camp/indigent/authorized by)...'
                  }
                />
              </div>
            )}
          </div>

          <div className="form-actions">
            <button
              type="submit"
              disabled={busy}
              className="btn outline"
              accessKey="s"
              title="Shortcut: Alt + S"
            >
              <Save size={16} />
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
              <Printer size={16} />
              <span>
                {busy ? 'Saving...' : (
                  <>
                    Save &amp; <u style={{ textUnderlineOffset: 3 }}>P</u>rint
                  </>
                )}
              </span>
            </button>
          </div>
        </form>
      </div>

      <div className="card search-card">
        <h2>OP Bills ({totalBills})</h2>
        <form
          className="searchbar"
          onSubmit={e => {
            e.preventDefault();
            setPage(1);
            loadBills(1, pageSize, billSearch, statusFilter, fromDate, toDate);
          }}
        >
          <input
            value={billSearch}
            onChange={e => setBillSearch(e.target.value)}
            placeholder="Search by Bill No, OPID, UHID, or patient name..."
          />
          <div style={{ minWidth: 145 }}>
            <DateInput
              value={fromDate}
              onChange={val => {
                setFromDate(val);
                setPage(1);
                loadBills(1, pageSize, billSearch, statusFilter, val, toDate);
              }}
            />
          </div>
          <div style={{ minWidth: 145 }}>
            <DateInput
              value={toDate}
              onChange={val => {
                setToDate(val);
                setPage(1);
                loadBills(1, pageSize, billSearch, statusFilter, fromDate, val);
              }}
            />
          </div>
          <select
            value={statusFilter}
            onChange={e => {
              const next = e.target.value;
              setStatusFilter(next);
              setPage(1);
              loadBills(1, pageSize, billSearch, next, fromDate, toDate);
            }}
            style={{ maxWidth: 150 }}
          >
            <option value="">All Status</option>
            <option value="PAID">PAID</option>
            <option value="PARTIAL">PARTIAL</option>
            <option value="DUE">DUE</option>
            <option value="CANCELLED">CANCELLED</option>
          </select>
          <button type="submit" className="btn primary">
            <Search size={15} /> Search
          </button>
        </form>

        {bills.length > 0 ? (
          <>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Bill No / Date</th>
                    <th>Patient / OPID</th>
                    <th>Items</th>
                    <th>Net / Paid / Due</th>
                    <th>Status</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {bills.map(b => (
                    <tr key={b.id}>
                      <td>
                        <b>{b.billNo}</b>
                        <small>{b.billDate}</small>
                      </td>
                      <td>
                        <b>{b.patientName}</b>
                        <small>{b.pmrn} · {b.opid || '—'}</small>
                      </td>
                      <td>{(b.items || []).map(i => i.itemName).join(', ')}</td>
                      <td>
                        <b>₹{formatWholeMoney(b.netAmount)}</b>
                        <small>
                          Paid: ₹{formatWholeMoney(b.paidAmount)} · Due: ₹{formatWholeMoney(b.dueAmount)}
                        </small>
                      </td>
                      <td>
                        <span
                          className={`badge ${
                            b.status === 'PAID'
                              ? 'reg-new'
                              : b.status === 'CANCELLED'
                                ? 'locked-badge'
                                : ''
                          }`}
                        >
                          {b.status}
                        </span>
                      </td>
                      <td>
                        <div className="row-actions">
                          <button type="button" className="badge-btn" onClick={() => printBill(b, 'print')}>
                            <Printer size={12} /> Print
                          </button>
                          <button type="button" className="badge-btn" onClick={() => printBill(b, 'download')}>
                            <FileText size={12} /> PDF
                          </button>
                          {Number(b.dueAmount) > 0 && b.status !== 'CANCELLED' && (
                            <button type="button" className="badge-btn" onClick={() => handleCollectDue(b)}>
                              <Wallet size={12} /> Collect Due
                            </button>
                          )}
                          {canCancelBill && b.status !== 'CANCELLED' && (
                            <button
                              type="button"
                              className="icon-btn"
                              title="Cancel bill"
                              onClick={async () => {
                                if (!window.confirm(`Cancel OP bill ${b.billNo}?`)) return;
                                await cancelOpBill(b.id);
                                loadBills();
                              }}
                            >
                              <XCircle size={14} />
                            </button>
                          )}
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <PaginationBar
              totalItems={totalBills}
              currentPage={page}
              pageSize={pageSize}
              onPageChange={setPage}
              onPageSizeChange={setPageSize}
              pageSizeOptions={[10, 25, 50]}
            />
          </>
        ) : (
          <div className="empty">No OP bills found.</div>
        )}
      </div>
    </div>
  );
}
