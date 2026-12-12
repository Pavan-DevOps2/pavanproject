import React, { useEffect, useMemo, useRef, useState } from 'react';
import { ArrowLeftRight, Banknote, CheckCircle2, Download, FileText, Printer, RotateCcw, Save, Search, ShoppingBag, Trash2, User } from 'lucide-react';
import {
  collectPharmacyPayment,
  createPharmacySale,
  getPharmacyBatches,
  getPharmacyMedicines,
  getPharmacyOpPrescriptions,
  getPharmacySales,
  returnPharmacyItems,
  searchPatients
} from './api';
import { useAuth } from './AuthContext';
import { calculateRxQuantity } from './clinicalOptions';
import DateInput from './DateInput';
import PaginationBar from './PaginationBar';
import AsyncPatientSearchInput from './AsyncPatientSearchInput';
import SuggestionSelectInput from './SuggestionSelectInput';
import { exportPharmacyBillPdf } from './pdfReportUtils';
import { extractErrorMessage, formatMoney, formatWholeMoney, getTodayIso, isFormFieldInteraction, roundRupee, scrollElementIntoView } from './opUtils';

const EMPTY_CART_LINE = () => ({
  medicineId: '',
  medicineLabel: '',
  unitName: 'TAB',
  availableQty: 0,
  batchId: '',
  quantity: 1,
  unitPrice: 0,
  gstPercent: 5,
  batches: []
});

const formatDoctorLabel = name => {
  const raw = String(name || '').trim();
  if (!raw) return '-';
  return /^dr(?:\.|\s|$)/i.test(raw) ? raw : `Dr. ${raw}`;
};

export default function PharmacyDispenseScreen() {
  const { hasPermission } = useAuth();
  const canDispense = hasPermission('PHARMACY_DISPENSE');

  const [notice, setNotice] = useState(null);
  const [medicines, setMedicines] = useState([]);

  const [patientQuery, setPatientQuery] = useState('');
  const [selectedPatient, setSelectedPatient] = useState(null);
  const [doctorName, setDoctorName] = useState('');
  const [discountPercent, setDiscountPercent] = useState('0');
  const [paidAmount, setPaidAmount] = useState('0');
  const [paidManuallyEdited, setPaidManuallyEdited] = useState(false);
  const [paymentMode, setPaymentMode] = useState('CASH');
  const [remarks, setRemarks] = useState('');
  const [medicineSearch, setMedicineSearch] = useState('');
  const [lines, setLines] = useState([]);
  const [saleBusy, setSaleBusy] = useState(false);
  const [lastBill, setLastBill] = useState(null);
  const [opPrescriptions, setOpPrescriptions] = useState([]);
  const [rxLoading, setRxLoading] = useState(false);
  const saleShortcutRef = useRef(null);

  const [salesPage, setSalesPage] = useState({ content: [], page: 0, size: 15, totalElements: 0, totalPages: 0 });
  const salesSizeRef = useRef(15);
  const [salesQuery, setSalesQuery] = useState('');
  const [salesTypeFilter, setSalesTypeFilter] = useState('');
  const [fromDate, setFromDate] = useState(getTodayIso());
  const [toDate, setToDate] = useState(getTodayIso());

  const [collectTarget, setCollectTarget] = useState(null);
  const [collectAmount, setCollectAmount] = useState('');
  const [collectMode, setCollectMode] = useState('CASH');
  const collectFormRef = useRef(null);

  const [returnTarget, setReturnTarget] = useState(null);
  const [returnQtys, setReturnQtys] = useState({});
  const [returnRemarks, setReturnRemarks] = useState('');
  const returnFormRef = useRef(null);

  const loadMedicines = async () => {
    try {
      const res = await getPharmacyMedicines({ activeOnly: true });
      setMedicines(res.data || []);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load medicines.') });
    }
  };

  const loadSales = async (page = 0, size = salesSizeRef.current) => {
    const resolvedSize = Number(size) || 15;
    salesSizeRef.current = resolvedSize;
    try {
      const res = await getPharmacySales({
        q: salesQuery,
        encounterType: salesTypeFilter,
        fromDate: fromDate || undefined,
        toDate: toDate || undefined,
        page,
        size: resolvedSize
      });
      setSalesPage(res.data || { content: [], page: 0, size: resolvedSize, totalElements: 0, totalPages: 0 });
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load pharmacy bills.') });
    }
  };

  useEffect(() => {
    loadMedicines();
    loadSales(0, 15);
  }, []);

  const totals = useMemo(() => {
    let gross = 0;
    let tax = 0;
    for (const l of lines) {
      const qty = Math.max(0, Number(l.quantity || 0));
      const rate = Math.max(0, Number(l.unitPrice || 0));
      const gst = Math.max(0, Number(l.gstPercent || 0));
      const g = Number((qty * rate).toFixed(2));
      const t = Number(((g * gst) / 100).toFixed(2));
      gross = Number((gross + g).toFixed(2));
      tax = Number((tax + t).toFixed(2));
    }
    const pct = Math.min(100, Math.max(0, Number(discountPercent || 0)));
    const preDiscountTotal = roundRupee(gross + tax);
    const disc = roundRupee((preDiscountTotal * pct) / 100);
    const net = Math.max(0, preDiscountTotal - disc);
    return { gross, tax, preDiscount: preDiscountTotal, pct, disc, net };
  }, [lines, discountPercent]);

  useEffect(() => {
    if (paymentMode === 'CREDIT') {
      if (!paidManuallyEdited) {
        setPaidAmount('0');
      }
    } else if (paymentMode === 'FREE' || paymentMode === 'AAROGYASRI') {
      setPaidAmount('0');
    } else {
      setPaidAmount(String(roundRupee(totals.net)));
    }
  }, [totals.net, paymentMode, paidManuallyEdited]);

  const updateLine = (idx, patch) => {
    setLines(prev => prev.map((r, i) => (i === idx ? { ...r, ...patch } : r)));
  };

  const handleAddMedicine = async (med, initialQty = 1) => {
    if (!med) return;
    let validBatches = [];
    try {
      const bRes = await getPharmacyBatches({ medicineId: med.id, inStockOnly: true, page: 0, size: 50 });
      validBatches = (bRes.data?.content || []).filter(b => !b.expired && b.active);
    } catch {
      validBatches = [];
    }
    const fefoRate = validBatches[0]?.saleRate ?? med.defaultSaleRate ?? med.mrp ?? 0;
    const fefoGst = validBatches[0]?.gstPercent ?? med.gstPercent ?? 5;
    setLines(prev => [
      ...prev,
      {
        medicineId: med.id,
        itemCode: med.itemCode,
        medicineName: med.name,
        genericName: med.genericName || '',
        unitName: med.unitName || 'TAB',
        availableQty: med.totalAvailableQty || 0,
        batchId: '',
        quantity: Math.max(1, Number(initialQty || 1)),
        unitPrice: fefoRate,
        gstPercent: fefoGst,
        batches: validBatches
      }
    ]);
  };

  const addPrescriptionItemsToCart = async (rxList, replaceCart = false) => {
    const inStockItems = (rxList || []).filter(it => it.matchedMedicineId && it.inStock);
    if (inStockItems.length === 0) return 0;
    let currentMeds = medicines;
    if (currentMeds.length === 0) {
      try {
        const res = await getPharmacyMedicines({ activeOnly: true });
        currentMeds = res.data || [];
      } catch {
        currentMeds = [];
      }
    }
    if (replaceCart) {
      setLines([]);
    }
    let added = 0;
    for (const item of inStockItems) {
      const med = currentMeds.find(m => Number(m.id) === Number(item.matchedMedicineId)) || {
        id: item.matchedMedicineId,
        itemCode: item.matchedItemCode,
        name: item.matchedMedicineName || item.drugName,
        genericName: '',
        unitName: item.unitName || 'TAB',
        totalAvailableQty: item.availableQty || 0,
        defaultSaleRate: item.defaultSaleRate || 0,
        gstPercent: 5
      };
      const qty = (item.quantity && Number(item.quantity) > 0)
        ? Number(item.quantity)
        : calculateRxQuantity(item.frequency, item.durationDays);
      await handleAddMedicine(med, qty);
      added++;
    }
    return added;
  };

  const handleChooseOpPatient = async p => {
    setSelectedPatient(p);
    const fullName = [p.title, p.firstName, p.middleName, p.lastName].filter(Boolean).join(' ');
    setPatientQuery(`${fullName} (${p.pmrn})`);
    setDoctorName(p.doctor || '');
    setOpPrescriptions([]);
    setRxLoading(true);
    try {
      const res = await getPharmacyOpPrescriptions({ patientId: p.id, pmrn: p.pmrn, opid: p.opid });
      const list = res.data || [];
      setOpPrescriptions(list);
      const latest = list[0];
      if (latest && (latest.items || []).length > 0 && (!latest.existingBillNos || latest.existingBillNos.length === 0)) {
        const addedCount = await addPrescriptionItemsToCart(latest.items, true);
        if (addedCount > 0) {
          setNotice({
            type: 'success',
            text: `Auto-loaded ${addedCount} in-stock prescribed medicine(s) from ${latest.opid} (${latest.doctorName || 'Doctor'}).`
          });
        }
      }
    } catch {
      setOpPrescriptions([]);
    } finally {
      setRxLoading(false);
    }
  };

  const saveSale = async (andPrint = false) => {
    setNotice(null);
    if (!selectedPatient) {
      setNotice({ type: 'error', text: 'Search and select a registered OP patient first.' });
      return;
    }
    const validItems = lines.filter(l => l.medicineId && Number(l.quantity) > 0);
    if (validItems.length === 0) {
      setNotice({ type: 'error', text: 'Add at least one medicine line to bill.' });
      return;
    }
    setSaleBusy(true);
    try {
      const res = await createPharmacySale({
        encounterType: 'OP',
        patientId: selectedPatient.id,
        pmrn: selectedPatient.pmrn,
        opid: selectedPatient.opid,
        doctorName: doctorName.trim() || selectedPatient.doctor || null,
        billDate: getTodayIso(),
        discountAmount: roundRupee(totals.disc),
        paidAmount:
          paymentMode === 'CREDIT'
            ? (paidAmount === '' ? 0 : roundRupee(paidAmount))
            : paymentMode === 'FREE' || paymentMode === 'AAROGYASRI'
              ? 0
              : roundRupee(totals.net),
        paymentMode,
        remarks: remarks.trim() || null,
        items: validItems.map(l => ({
          medicineId: Number(l.medicineId),
          batchId: l.batchId ? Number(l.batchId) : null,
          quantity: Number(l.quantity),
          unitPrice: Number(l.unitPrice),
          gstPercent: Number(l.gstPercent)
        }))
      });
      setLastBill(res.data);
      setNotice({ type: 'success', text: `Generated Pharmacy Bill ${res.data.billNo} (₹${formatWholeMoney(res.data.netAmount)}).` });
      if (andPrint) {
        exportPharmacyBillPdf({
          sale: res.data,
          action: 'print',
          onPopupBlocked: msg => setNotice({ type: 'error', text: msg })
        });
      }
      setLines([]);
      setMedicineSearch('');
      setDiscountPercent('0');
      setPaidAmount('0');
      setPaidManuallyEdited(false);
      setRemarks('');
      await Promise.all([loadMedicines(), loadSales(0, salesPage.size)]);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to create pharmacy bill.') });
    } finally {
      setSaleBusy(false);
    }
  };

  const triggerSaleSave = (andPrint = false) => {
    if (saleBusy || !canDispense) return;
    saveSale(andPrint);
  };

  saleShortcutRef.current = triggerSaleSave;

  useEffect(() => {
    if (!canDispense || collectTarget || returnTarget) return;
    const onKeyDown = e => {
      if (e.altKey && !e.ctrlKey && !e.metaKey) {
        const key = e.key.toLowerCase();
        if (key === 's') {
          e.preventDefault();
          saleShortcutRef.current?.(false);
        } else if (key === 'p') {
          e.preventDefault();
          saleShortcutRef.current?.(true);
        }
      } else if ((e.ctrlKey || e.metaKey) && !e.altKey && e.key.toLowerCase() === 's') {
        e.preventDefault();
        saleShortcutRef.current?.(false);
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [canDispense, collectTarget, returnTarget]);

  const submitSale = e => {
    e.preventDefault();
    triggerSaleSave(false);
  };

  useEffect(() => {
    if (returnTarget && returnFormRef.current) {
      scrollElementIntoView(returnFormRef.current, 'start');
    }
  }, [returnTarget]);

  useEffect(() => {
    if (collectTarget && collectFormRef.current) {
      scrollElementIntoView(collectFormRef.current, 'start');
    }
  }, [collectTarget]);

  const clearErrorOnInteract = e => {
    if (notice?.type === 'error' && isFormFieldInteraction(e)) {
      setNotice(null);
    }
  };

  const submitCollectDue = async e => {
    e.preventDefault();
    if (!collectTarget) return;
    setNotice(null);
    try {
      const res = await collectPharmacyPayment(collectTarget.id, {
        amount: roundRupee(collectAmount),
        paymentMode: collectMode,
        remarks: 'Due payment collected'
      });
      setNotice({ type: 'success', text: `Collected ₹${formatWholeMoney(collectAmount)} for bill ${res.data.billNo}.` });
      setCollectTarget(null);
      await loadSales(salesPage.page, salesPage.size);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Payment collection failed.') });
    }
  };

  const submitReturn = async e => {
    e.preventDefault();
    if (!returnTarget) return;
    const reqItems = Object.entries(returnQtys)
      .filter(([, q]) => Number(q) > 0)
      .map(([saleItemId, returnQty]) => ({ saleItemId: Number(saleItemId), returnQty: Number(returnQty) }));
    if (reqItems.length === 0) {
      setNotice({ type: 'error', text: 'Specify return quantity for at least one line item.' });
      return;
    }
    if (!returnRemarks.trim()) {
      setNotice({ type: 'error', text: 'Return reason is required.' });
      return;
    }
    setNotice(null);
    try {
      const res = await returnPharmacyItems(returnTarget.id, {
        remarks: returnRemarks.trim(),
        items: reqItems
      });
      setNotice({ type: 'success', text: `Processed return on ${res.data.billNo}; stock restored.` });
      setReturnTarget(null);
      await Promise.all([loadMedicines(), loadSales(salesPage.page, salesPage.size)]);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Sales return failed.') });
    }
  };

  const selectedFullName = selectedPatient
    ? [selectedPatient.title, selectedPatient.firstName, selectedPatient.middleName, selectedPatient.lastName]
        .filter(Boolean)
        .join(' ')
    : '';
  const isCreditMode = paymentMode === 'CREDIT';
  const isWaivedMode = paymentMode === 'FREE' || paymentMode === 'AAROGYASRI';
  const paidPreview = isCreditMode
    ? Math.max(0, roundRupee(paidAmount || 0))
    : isWaivedMode
      ? 0
      : roundRupee(totals.net);
  const duePreview = isCreditMode ? Math.max(0, roundRupee(totals.net - paidPreview)) : 0;
  const discountPctLabel = totals.pct.toFixed(2).replace(/\.00$/, '');
  const latestRx = opPrescriptions[0];
  const unavailableRx = (latestRx?.items || []).filter(it => !it.matchedMedicineId || !it.inStock);

  const handleMatchPayable = () => {
    setPaidManuallyEdited(false);
    setPaidAmount(String(roundRupee(totals.net)));
  };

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

      {canDispense && (
        <form
          className="card form-card"
          style={{ padding: '20px 22px' }}
          onSubmit={submitSale}
          onMouseDownCapture={clearErrorOnInteract}
          onFocusCapture={clearErrorOnInteract}
          onChangeCapture={clearErrorOnInteract}
        >
          <div className="section-title" style={{ marginTop: 0 }}>
            <div className="section-icon"><ShoppingBag size={18} /></div>
            <div>
              <h2>OP Pharmacy Billing</h2>
              <p>Search a registered OP patient and issue prescribed medications using FEFO non-expired stock.</p>
            </div>
          </div>

          <div className="four-col-grid" style={{ marginBottom: 14 }}>
            <div className="field span-2">
              <label>Search Registered OP Patient (UHID / OPID / Name / Mobile) <b>*</b></label>
              <AsyncPatientSearchInput
                value={patientQuery}
                onChange={v => {
                  setPatientQuery(v);
                  if (!v) {
                    setSelectedPatient(null);
                    setOpPrescriptions([]);
                  }
                }}
                onSelect={handleChooseOpPatient}
                fetchResults={q => searchPatients(q).then(res => res.data || [])}
                getOptionKey={p => p.id}
                renderPrimary={p =>
                  `${p.title ? `${p.title} ` : ''}${[p.firstName, p.middleName, p.lastName].filter(Boolean).join(' ')} (${p.pmrn})`
                }
                renderSecondary={p => `OPID: ${p.opid || '-'} · ${formatDoctorLabel(p.doctor)} · ${p.mobileNumber || '-'}`}
                emptyText="No matching OP patients found."
                placeholder="Enter min 3 characters (UHID, OPID, Name, or Mobile)..."
                leadingIcon={<User size={15} />}
              />
            </div>
            <div className="field">
              <label>Prescribing Doctor</label>
              <input
                value={doctorName}
                onChange={e => setDoctorName(e.target.value)}
                placeholder="Doctor name"
              />
            </div>
            <div className="field">
              <label>Patient Mobile</label>
              <input value={selectedPatient?.mobileNumber || ''} readOnly placeholder="Auto-filled from OP record" />
            </div>
          </div>

          {selectedPatient && (
            <div className="phm-op-patient-strip">
              <div>
                <div className="phm-ip-patient-line">
                  <span className="phm-pill neutral">UHID: {selectedPatient.pmrn}</span>
                  {selectedPatient.opid && <span className="phm-pill teal">OPID: {selectedPatient.opid}</span>}
                  <strong style={{ fontSize: 15, color: '#0f172a' }}>{selectedFullName}</strong>
                </div>
                <p className="phm-ip-submeta">
                  {selectedPatient.age} {selectedPatient.ageUnit || 'Y'} / {selectedPatient.gender || '-'} ·{' '}
                  {selectedPatient.specialization || 'General'} · {formatDoctorLabel(doctorName || selectedPatient.doctor)}
                </p>
              </div>
              <button
                type="button"
                className="btn outline btn-sm"
                onClick={() => {
                  setSelectedPatient(null);
                  setPatientQuery('');
                  setDoctorName('');
                  setOpPrescriptions([]);
                }}
              >
                <ArrowLeftRight size={14} /> Change Patient
              </button>
            </div>
          )}

          {selectedPatient && (rxLoading || unavailableRx.length > 0 || (latestRx?.existingBillNos?.length > 0)) && (
            <div style={{ border: '1px solid #fde68a', borderRadius: 8, padding: '8px 12px', marginBottom: 14, background: '#fffbeb', fontSize: 12.5, color: '#92400e' }}>
              {rxLoading ? (
                <span>Checking doctor prescriptions...</span>
              ) : (
                <>
                  {(latestRx?.existingBillNos || []).length > 0 && (
                    <div>
                      <b>Existing Pharmacy Bill(s) for {latestRx.opid}:</b> {latestRx.existingBillNos.join(', ')}
                    </div>
                  )}
                  {unavailableRx.length > 0 && (
                    <div>
                      <b>Prescribed meds not in Pharmacy Stock (external / 0 stock):</b>{' '}
                      {unavailableRx.map(u => `${u.drugName}${u.dose ? ` (${u.dose})` : ''}`).join(', ')}
                    </div>
                  )}
                </>
              )}
            </div>
          )}

          <div className="searchbar" style={{ marginBottom: 14 }}>
            <SuggestionSelectInput
              options={medicines}
              value={medicineSearch}
              onChange={setMedicineSearch}
              onSelect={handleAddMedicine}
              getSearchText={m => `${m.itemCode} ${m.name} ${m.genericName || ''} ${m.manufacturer || ''}`}
              renderPrimary={m => `${m.name} (${m.itemCode})`}
              renderSecondary={m =>
                `${m.genericName || '-'} · FEFO Stock: ${m.totalAvailableQty} ${m.unitName} · Rate: ₹${formatMoney(m.defaultSaleRate)}`
              }
              placeholder="Enter min 3 characters to search medicine by name, generic, or code..."
              emptyText="No matching medicines found."
              leadingIcon={<Search size={16} />}
              clearOnSelect
            />
          </div>

          {lines.length === 0 ? (
            <div className="empty" style={{ marginBottom: 18 }}>
              Search and select a medicine above to add items to this OP pharmacy bill.
            </div>
          ) : (
            <div className="phm-lines-box">
              <table className="phm-lines-table">
                <thead>
                  <tr>
                    <th style={{ minWidth: 210 }}>Medicine</th>
                    <th style={{ minWidth: 225 }}>Batch (FEFO)</th>
                    <th style={{ width: 82 }}>Qty</th>
                    <th style={{ width: 102 }}>Rate (₹)</th>
                    <th style={{ width: 82 }}>GST%</th>
                    <th style={{ width: 105, textAlign: 'right' }}>Line Total</th>
                    <th style={{ width: 52 }}></th>
                  </tr>
                </thead>
                <tbody>
                  {lines.map((l, idx) => {
                    const lineGross = Number((Number(l.quantity || 0) * Number(l.unitPrice || 0)).toFixed(2));
                    const lineTax = Number(((lineGross * Number(l.gstPercent || 0)) / 100).toFixed(2));
                    const lineTotal = Number((lineGross + lineTax).toFixed(2));
                    const selectedBatch = l.batchId
                      ? (l.batches || []).find(b => String(b.id) === String(l.batchId))
                      : (l.batches || [])[0];
                    return (
                      <tr key={`${l.medicineId}-${idx}`}>
                        <td>
                          <b>{l.medicineName}</b>
                          <small>{l.itemCode} · Stock: {l.availableQty} {l.unitName}</small>
                        </td>
                        <td>
                          <div className="phm-batch-cell">
                            <select
                              className="phm-batch-select"
                              value={l.batchId}
                              onChange={e => handleBatchChange(idx, e.target.value)}
                            >
                              <option value="">
                                FEFO (Auto{selectedBatch && !l.batchId ? ` · ${selectedBatch.batchNo}` : ''})
                              </option>
                              {(l.batches || []).map(b => (
                                <option key={b.id} value={b.id}>
                                  {b.batchNo} · Qty {b.availableQty} · Exp {b.expiryDate}
                                </option>
                              ))}
                            </select>
                            {selectedBatch && (
                              <span className="phm-batch-meta">
                                <i className="phm-batch-dot" />
                                {l.batchId ? 'Batch' : 'Next FEFO'}: {selectedBatch.batchNo} · Qty {selectedBatch.availableQty} · Exp {selectedBatch.expiryDate}
                              </span>
                            )}
                          </div>
                        </td>
                        <td>
                          <input
                            type="number"
                            min="1"
                            className="count-input phm-line-input"
                            style={{ width: 68 }}
                            value={l.quantity}
                            onChange={e => updateLine(idx, { quantity: e.target.value })}
                          />
                        </td>
                        <td>
                          <input
                            type="number"
                            step="0.01"
                            min="0"
                            className="count-input phm-line-input"
                            style={{ width: 88 }}
                            value={l.unitPrice}
                            onChange={e => updateLine(idx, { unitPrice: e.target.value })}
                          />
                        </td>
                        <td>
                          <input
                            type="number"
                            step="0.01"
                            min="0"
                            className="count-input phm-line-input"
                            style={{ width: 68 }}
                            value={l.gstPercent}
                            onChange={e => updateLine(idx, { gstPercent: e.target.value })}
                          />
                        </td>
                        <td style={{ textAlign: 'right' }}><b>₹{formatMoney(lineTotal)}</b></td>
                        <td style={{ textAlign: 'center' }}>
                          <button
                            type="button"
                            className="phm-line-del"
                            title="Remove item"
                            onClick={() => setLines(ls => ls.filter((_, i) => i !== idx))}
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
                    <option value="FREE">Free</option>
                    <option value="CREDIT">Credit</option>
                    <option value="AAROGYASRI">Aarogyasri</option>
                  </select>
                </div>

                <div className="field">
                  <div className="phm-field-label-row">
                    <label>Discount (%)</label>
                    <span className="phm-field-hint">-₹{formatWholeMoney(totals.disc)}</span>
                  </div>
                  <input
                    type="number"
                    step="0.01"
                    min="0"
                    max="100"
                    value={discountPercent}
                    onChange={e => setDiscountPercent(e.target.value)}
                    placeholder="0"
                  />
                </div>

                {isCreditMode && (
                  <div className="field">
                    <div className="phm-field-label-row">
                      <label>Paid Now (₹)</label>
                      <button type="button" className="phm-match-link" onClick={handleMatchPayable}>
                        Match payable
                      </button>
                    </div>
                    <input
                      type="number"
                      step="1"
                      min="0"
                      max={totals.net}
                      value={paidAmount}
                      onChange={e => {
                        setPaidManuallyEdited(true);
                        setPaidAmount(e.target.value);
                      }}
                    />
                  </div>
                )}

                <div className="field">
                  <label>Remarks</label>
                  <input
                    value={remarks}
                    onChange={e => setRemarks(e.target.value)}
                    placeholder="Optional billing note"
                  />
                </div>
              </div>
            </div>

            <div>
              <div className="phm-panel-title">
                <span>Bill Summary (Calculation Order)</span>
                <span
                  className={`phm-pill ${
                    lines.length === 0 ? 'neutral' : duePreview <= 0 ? 'success' : 'amber'
                  }`}
                >
                  {lines.length === 0
                    ? 'No Items'
                    : isCreditMode
                      ? duePreview <= 0
                        ? 'Settled'
                        : `Due ₹${formatWholeMoney(duePreview)}`
                      : paymentMode === 'FREE'
                        ? 'Free'
                        : paymentMode === 'AAROGYASRI'
                          ? 'Aarogyasri'
                          : 'Settled'}
                </span>
              </div>
              <div className="phm-calc-box">
                <div className="phm-calc-row">
                  <span>1. Gross Amount (Excl. GST)</span>
                  <strong>₹{formatMoney(totals.gross)}</strong>
                </div>
                <div className="phm-calc-row">
                  <span>2. Add: GST Tax</span>
                  <strong>+₹{formatMoney(totals.tax)}</strong>
                </div>
                <div className="phm-calc-row subtotal">
                  <span>3. Total Amount (Incl. GST)</span>
                  <span>₹{formatWholeMoney(totals.preDiscount)}</span>
                </div>
                <div className="phm-calc-row discount">
                  <span>4. Less: Discount ({discountPctLabel}%)</span>
                  <span>-₹{formatWholeMoney(totals.disc)}</span>
                </div>
                <div className="phm-calc-row net">
                  <span>5. Net Payable (After Discount)</span>
                  <span>₹{formatWholeMoney(totals.net)}</span>
                </div>
                {isCreditMode && (
                  <>
                    <div className="phm-calc-row">
                      <span>6. Less: Paid Now</span>
                      <strong>-₹{formatWholeMoney(paidPreview)}</strong>
                    </div>
                    <div className="phm-calc-row due">
                      <span>7. Bill Due Balance</span>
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
                Total ₹{formatWholeMoney(totals.net)} · Discount ₹{formatWholeMoney(totals.disc)}
                {isCreditMode
                  ? ` · Paid ₹${formatWholeMoney(paidPreview)} · Due ₹${formatWholeMoney(duePreview)}`
                  : ` · ${paymentMode === 'FREE' ? 'Free' : paymentMode === 'AAROGYASRI' ? 'Aarogyasri' : `Paid ₹${formatWholeMoney(paidPreview)}`}`}
              </span>
            </div>
            <div className="actions">
              <button
                type="submit"
                disabled={saleBusy}
                className="btn outline"
                accessKey="s"
                title="Shortcut: Alt + S"
              >
                <Save size={15} />
                <span>
                  {saleBusy ? 'Saving...' : (
                    <>
                      <u style={{ textUnderlineOffset: 3 }}>S</u>ave
                    </>
                  )}
                </span>
              </button>
              <button
                type="button"
                disabled={saleBusy}
                className="btn primary"
                accessKey="p"
                title="Shortcut: Alt + P"
                onClick={() => triggerSaleSave(true)}
              >
                <Printer size={15} />
                <span>
                  {saleBusy ? 'Saving...' : (
                    <>
                      Save &amp; <u style={{ textUnderlineOffset: 3 }}>P</u>rint
                    </>
                  )}
                </span>
              </button>
            </div>
          </div>
        </form>
      )}

      {lastBill && (
        <div className="saved-ticket">
          <div>
            <b>Latest Bill Generated: {lastBill.billNo}</b>
            <span>
              {lastBill.customerName} ({lastBill.pmrn || lastBill.opid}) · Net ₹{formatWholeMoney(lastBill.netAmount)} · Status {lastBill.status}
            </span>
          </div>
          <div className="actions">
            <button
              type="button"
              className="btn outline btn-sm"
              onClick={() => exportPharmacyBillPdf({ sale: lastBill, action: 'print' })}
            >
              <Printer size={14} /> Print Bill
            </button>
            <button
              type="button"
              className="btn light btn-sm"
              onClick={() => exportPharmacyBillPdf({ sale: lastBill, action: 'download' })}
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
            <button type="button" className="btn light btn-sm" onClick={() => setCollectTarget(null)}>Cancel</button>
          </div>
          <div className="four-col-grid">
            <div className="field">
              <label>Collect Amount <b>*</b></label>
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
                {collectTarget.encounterType === 'IP' && (
                  <option value="ADVANCE_ADJ">IP Pharmacy Advance</option>
                )}
              </select>
            </div>
          </div>
          <div className="form-actions">
            <button type="submit" className="btn primary btn-sm">Confirm Payment</button>
          </div>
        </form>
      )}

      {returnTarget && (
        <form ref={returnFormRef} className="card form-card" onSubmit={submitReturn}>
          <div className="section-heading-row" style={{ marginBottom: 14 }}>
            <h2 style={{ margin: 0, fontSize: 16 }}>Return Items — Bill {returnTarget.billNo}</h2>
            <button type="button" className="btn light btn-sm" onClick={() => setReturnTarget(null)}>Cancel</button>
          </div>
          <div className="table-wrap" style={{ marginBottom: 16 }}>
            <table>
              <thead>
                <tr>
                  <th>Medicine</th>
                  <th>Batch</th>
                  <th>Billed Qty</th>
                  <th>Already Returned</th>
                  <th>Return Now</th>
                </tr>
              </thead>
              <tbody>
                {(returnTarget.items || []).map(it => {
                  const maxRet = Math.max(0, it.quantity - (it.returnedQty || 0));
                  return (
                    <tr key={it.id}>
                      <td>{it.medicineName}</td>
                      <td><b>{it.batchNo}</b></td>
                      <td>{it.quantity}</td>
                      <td>{it.returnedQty || 0}</td>
                      <td>
                        <input
                          type="number"
                          min="0"
                          max={maxRet}
                          disabled={maxRet === 0}
                          className="count-input"
                          style={{ width: 85 }}
                          value={returnQtys[it.id] ?? 0}
                          onChange={e => setReturnQtys(q => ({ ...q, [it.id]: e.target.value }))}
                        />
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
          <div style={{ display: 'flex', gap: 12, alignItems: 'flex-end', flexWrap: 'wrap' }}>
            <div className="field" style={{ flex: 1, minWidth: 240 }}>
              <label>Return Reason <b>*</b></label>
              <input
                value={returnRemarks}
                onChange={e => setReturnRemarks(e.target.value)}
                placeholder="Enter mandatory return reason..."
                required
              />
            </div>
            <button type="submit" className="btn primary">Process Return &amp; Restore Stock</button>
          </div>
        </form>
      )}

      <div className="card search-card">
        <div className="section-title" style={{ marginTop: 0 }}>
          <div className="section-icon"><FileText size={18} /></div>
          <div>
            <h2>Pharmacy Sales &amp; Issue Register ({salesPage.totalElements})</h2>
            <p>Search OP bills and IP pharmacy vouchers by bill number, UHID, IPID, or patient name.</p>
          </div>
        </div>

        <div className="five-col-grid" style={{ marginBottom: 18 }}>
          <div className="field">
            <label>From Date</label>
            <DateInput value={fromDate} onChange={setFromDate} />
          </div>
          <div className="field">
            <label>To Date</label>
            <DateInput value={toDate} onChange={setToDate} />
          </div>
          <div className="field">
            <label>Encounter Type</label>
            <select value={salesTypeFilter} onChange={e => setSalesTypeFilter(e.target.value)}>
              <option value="">All Encounters</option>
              <option value="OP">OP</option>
              <option value="IP">IP Issues</option>
            </select>
          </div>
          <div className="field">
            <label>Bill / Patient Search</label>
            <input
              value={salesQuery}
              onChange={e => setSalesQuery(e.target.value)}
              placeholder="Bill No / UHID / Name..."
            />
          </div>
          <div className="field" style={{ display: 'flex', alignItems: 'flex-end' }}>
            <button
              type="button"
              className="btn primary"
              style={{ width: '100%' }}
              onClick={() => loadSales(0, salesPage.size)}
            >
              <Search size={14} /> Search Bills
            </button>
          </div>
        </div>

        <div className="phm-lines-box" style={{ marginBottom: 0 }}>
          <table className="phm-lines-table">
            <thead>
              <tr>
                <th>Bill No</th>
                <th>Type</th>
                <th>Patient</th>
                <th>Items</th>
                <th>Net Amount</th>
                <th>Paid / Due</th>
                <th>Status</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {salesPage.content.length === 0 ? (
                <tr>
                  <td colSpan={8} className="empty">No pharmacy bills found for the selected filters.</td>
                </tr>
              ) : salesPage.content.map(s => (
                <tr key={s.id}>
                  <td>
                    <b>{s.billNo}</b>
                    <small>{s.billDate}</small>
                  </td>
                  <td><span className="badge locked-badge">{s.encounterType}</span></td>
                  <td>
                    <b>{s.customerName}</b>
                    <small>{s.ipid || s.pmrn || s.opid || '-'}</small>
                  </td>
                  <td>{(s.items || []).length} line(s)</td>
                  <td><b>₹{formatWholeMoney(s.netAmount)}</b></td>
                  <td>
                    ₹{formatWholeMoney(s.paidAmount)} /{' '}
                    <b style={{ color: roundRupee(s.dueAmount) > 0 ? '#b91c1c' : '#0f766e' }}>
                      ₹{formatWholeMoney(s.dueAmount)}
                    </b>
                  </td>
                  <td>
                    <span
                      className={`badge ${
                        s.status === 'PAID' || s.status === 'BILLED_TO_IP'
                          ? 'source-actual'
                          : s.status === 'RETURNED'
                            ? 'locked-badge'
                            : 'source-system'
                      }`}
                    >
                      {s.status}
                    </span>
                  </td>
                  <td>
                    <div className="row-actions">
                      <button
                        type="button"
                        className="btn light btn-sm"
                        onClick={() => exportPharmacyBillPdf({ sale: s, action: 'print' })}
                      >
                        <Printer size={13} /> Print
                      </button>
                      {canDispense && Number(s.dueAmount) > 0 && s.status !== 'RETURNED' && s.status !== 'CANCELLED' && (
                        <button
                          type="button"
                          className="btn outline btn-sm"
                          onClick={() => {
                            setCollectTarget(s);
                            setCollectAmount(String(roundRupee(s.dueAmount)));
                            setCollectMode('CASH');
                          }}
                        >
                          <Banknote size={13} /> Pay
                        </button>
                      )}
                      {canDispense && s.status !== 'RETURNED' && s.status !== 'CANCELLED' && (
                        <button
                          type="button"
                          className="btn light btn-sm"
                          onClick={() => {
                            setReturnTarget(s);
                            setReturnQtys({});
                            setReturnRemarks('');
                          }}
                        >
                          <RotateCcw size={13} /> Return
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
          totalItems={salesPage.totalElements || 0}
          currentPage={(salesPage.page || 0) + 1}
          pageSize={salesPage.size || salesSizeRef.current}
          pageSizeOptions={[5, 10, 15, 25, 50]}
          onPageChange={p => loadSales(p - 1, salesSizeRef.current)}
          onPageSizeChange={sz => {
            salesSizeRef.current = sz;
          }}
        />
      </div>
    </div>
  );
}
