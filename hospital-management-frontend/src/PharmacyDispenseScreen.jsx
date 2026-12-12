import React, { useEffect, useMemo, useRef, useState } from 'react';
import { Banknote, Download, Plus, Printer, RotateCcw, Save, Search, ShoppingBag, Trash2 } from 'lucide-react';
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
import { extractErrorMessage, formatMoney, getTodayIso, isFormFieldInteraction } from './opUtils';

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

export default function PharmacyDispenseScreen() {
  const { hasPermission } = useAuth();
  const canDispense = hasPermission('PHARMACY_DISPENSE');

  const [notice, setNotice] = useState(null);
  const [medicines, setMedicines] = useState([]);

  const [patientQuery, setPatientQuery] = useState('');
  const [selectedPatient, setSelectedPatient] = useState(null);
  const [doctorName, setDoctorName] = useState('');
  const [discountPercent, setDiscountPercent] = useState('0');
  const [paidAmount, setPaidAmount] = useState('0.00');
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
  const [salesQuery, setSalesQuery] = useState('');
  const [salesTypeFilter, setSalesTypeFilter] = useState('');
  const [fromDate, setFromDate] = useState(getTodayIso());
  const [toDate, setToDate] = useState(getTodayIso());

  const [collectTarget, setCollectTarget] = useState(null);
  const [collectAmount, setCollectAmount] = useState('');
  const [collectMode, setCollectMode] = useState('CASH');

  const [returnTarget, setReturnTarget] = useState(null);
  const [returnQtys, setReturnQtys] = useState({});
  const [returnRemarks, setReturnRemarks] = useState('');

  const loadMedicines = async () => {
    try {
      const res = await getPharmacyMedicines({ activeOnly: true });
      setMedicines(res.data || []);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load medicines.') });
    }
  };

  const loadSales = async (page = 0, size = salesPage.size) => {
    try {
      const res = await getPharmacySales({
        q: salesQuery,
        encounterType: salesTypeFilter,
        fromDate: fromDate || undefined,
        toDate: toDate || undefined,
        page,
        size
      });
      setSalesPage(res.data || { content: [], page: 0, size, totalElements: 0, totalPages: 0 });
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
      const g = qty * rate;
      const t = (g * gst) / 100;
      gross += g;
      tax += t;
    }
    const pct = Math.min(100, Math.max(0, Number(discountPercent || 0)));
    const preDiscountTotal = gross + tax;
    const disc = Number(((preDiscountTotal * pct) / 100).toFixed(2));
    const net = Math.max(0, Number((preDiscountTotal - disc).toFixed(2)));
    return { gross, tax, pct, disc, net };
  }, [lines, discountPercent]);

  useEffect(() => {
    if (!paidManuallyEdited) {
      setPaidAmount(totals.net.toFixed(2));
    }
  }, [totals.net, paidManuallyEdited]);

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
        discountAmount: Number(totals.disc.toFixed(2)),
        paidAmount: paidAmount === '' ? null : Number(paidAmount),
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
      setNotice({ type: 'success', text: `Generated Pharmacy Bill ${res.data.billNo} (₹${formatMoney(res.data.netAmount)}).` });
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
      setPaidAmount('0.00');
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
        amount: Number(collectAmount),
        paymentMode: collectMode,
        remarks: 'Due payment collected'
      });
      setNotice({ type: 'success', text: `Collected ₹${formatMoney(collectAmount)} for bill ${res.data.billNo}.` });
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
    setNotice(null);
    try {
      const res = await returnPharmacyItems(returnTarget.id, {
        remarks: returnRemarks || 'OP return',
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

          <div className="four-col-grid">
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
                renderSecondary={p => `OPID: ${p.opid || '-'} · Dr. ${p.doctor || '-'} · ${p.mobileNumber || '-'}`}
                emptyText="No matching OP patients found."
                placeholder="Enter min 3 characters to search OP patient..."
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
            <div className="old-reg-header" style={{ background: '#f6fafc', padding: 14, borderRadius: 9 }}>
              <div>
                <span className="badge">{selectedPatient.opid}</span>{' '}
                <span className="badge locked-badge">{selectedPatient.pmrn}</span>
                <h2 className="selected-patient-name" style={{ fontSize: 17 }}>{selectedFullName}</h2>
                <p style={{ margin: '4px 0 0', fontSize: 12, color: '#6d8095' }}>
                  {selectedPatient.age} {selectedPatient.ageUnit || 'Y'} / {selectedPatient.gender || '-'} ·{' '}
                  {selectedPatient.specialization || '-'} · Dr. {selectedPatient.doctor || '-'}
                </p>
              </div>
              <button
                type="button"
                className="btn light btn-sm"
                onClick={() => {
                  setSelectedPatient(null);
                  setPatientQuery('');
                  setDoctorName('');
                  setOpPrescriptions([]);
                }}
              >
                Change Patient
              </button>
            </div>
          )}

          {selectedPatient && (() => {
            const latest = opPrescriptions[0];
            const unavailable = (latest?.items || []).filter(it => !it.matchedMedicineId || !it.inStock);
            if (!rxLoading && unavailable.length === 0 && !(latest?.existingBillNos?.length > 0)) {
              return null;
            }
            return (
              <div style={{ border: '1px solid #fde68a', borderRadius: 8, padding: '8px 12px', marginBottom: 14, background: '#fffbeb', fontSize: 12.5, color: '#92400e' }}>
                {rxLoading ? (
                  <span>Checking doctor prescriptions...</span>
                ) : (
                  <>
                    {(latest?.existingBillNos || []).length > 0 && (
                      <div>
                        <b>Existing Pharmacy Bill(s) for {latest.opid}:</b> {latest.existingBillNos.join(', ')}
                      </div>
                    )}
                    {unavailable.length > 0 && (
                      <div>
                        <b>Prescribed meds not in Pharmacy Stock (external / 0 stock):</b>{' '}
                        {unavailable.map(u => `${u.drugName}${u.dose ? ` (${u.dose})` : ''}`).join(', ')}
                      </div>
                    )}
                  </>
                )}
              </div>
            );
          })()}

          <div className="searchbar" style={{ marginBottom: 14 }}>
            <SuggestionSelectInput
              options={medicines}
              value={medicineSearch}
              onChange={setMedicineSearch}
              onSelect={handleAddMedicine}
              getSearchText={m => `${m.itemCode} ${m.name} ${m.genericName || ''} ${m.manufacturer || ''}`}
              renderPrimary={m => `${m.name} (${m.itemCode})`}
              renderSecondary={m =>
                `${m.genericName || '-'} · Usable Stock: ${m.totalAvailableQty} ${m.unitName} · Rate: ₹${formatMoney(m.defaultSaleRate)}`
              }
              placeholder="Enter min 3 characters to search medicine by name, generic, or code..."
              emptyText="No matching medicines found."
              clearOnSelect
            />
          </div>

          {lines.length === 0 ? (
            <div className="empty" style={{ marginBottom: 20 }}>
              Search and select a medicine above to add items to this OP pharmacy bill.
            </div>
          ) : (
            <div className="table-wrap" style={{ marginBottom: 22 }}>
              <table>
                <thead>
                  <tr>
                    <th style={{ minWidth: 220 }}>Medicine</th>
                    <th style={{ minWidth: 190 }}>Batch (FEFO)</th>
                    <th style={{ width: 90 }}>Qty</th>
                    <th style={{ width: 110 }}>Rate (₹)</th>
                    <th style={{ width: 85 }}>GST%</th>
                    <th style={{ width: 110 }}>Line Total</th>
                    <th style={{ width: 50 }}></th>
                  </tr>
                </thead>
                <tbody>
                  {lines.map((l, idx) => {
                    const lineGross = Number(l.quantity || 0) * Number(l.unitPrice || 0);
                    const lineTotal = lineGross + (lineGross * Number(l.gstPercent || 0)) / 100;
                    return (
                      <tr key={`${l.medicineId}-${idx}`}>
                        <td>
                          <b>{l.medicineName}</b>
                          <small>{l.itemCode} · Stock: {l.availableQty} {l.unitName}</small>
                        </td>
                        <td>
                          <select
                            className="id-entry-input"
                            style={{ marginTop: 0, minHeight: 38 }}
                            value={l.batchId}
                            onChange={e => handleBatchChange(idx, e.target.value)}
                          >
                            <option value="">Auto FEFO ({l.availableQty} {l.unitName})</option>
                            {(l.batches || []).map(b => (
                              <option key={b.id} value={b.id}>
                                {b.batchNo} · Exp {b.expiryDate} ({b.availableQty})
                              </option>
                            ))}
                          </select>
                        </td>
                        <td>
                          <input
                            type="number"
                            min="1"
                            className="count-input"
                            style={{ width: 78 }}
                            value={l.quantity}
                            onChange={e => updateLine(idx, { quantity: e.target.value })}
                          />
                        </td>
                        <td>
                          <input
                            type="number"
                            step="0.01"
                            min="0"
                            className="count-input"
                            style={{ width: 96 }}
                            value={l.unitPrice}
                            onChange={e => updateLine(idx, { unitPrice: e.target.value })}
                          />
                        </td>
                        <td>
                          <input
                            type="number"
                            step="0.01"
                            min="0"
                            className="count-input"
                            style={{ width: 74 }}
                            value={l.gstPercent}
                            onChange={e => updateLine(idx, { gstPercent: e.target.value })}
                          />
                        </td>
                        <td><b>₹{formatMoney(lineTotal)}</b></td>
                        <td>
                          <button
                            type="button"
                            className="btn light btn-sm"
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

          <div className="four-col-grid">
            <div className="field">
              <label>Payment Mode</label>
              <select value={paymentMode} onChange={e => setPaymentMode(e.target.value)}>
                <option value="CASH">Cash</option>
                <option value="UPI">UPI</option>
                <option value="CARD">Card</option>
              </select>
            </div>
            <div className="field">
              <label>Discount (%)</label>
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
            <div className="field">
              <label>Paid Amount (₹)</label>
              <input
                type="number"
                step="0.01"
                min="0"
                value={paidAmount}
                onChange={e => {
                  setPaidManuallyEdited(true);
                  setPaidAmount(e.target.value);
                }}
              />
            </div>
            <div className="field">
              <label>Remarks</label>
              <input
                value={remarks}
                onChange={e => setRemarks(e.target.value)}
                placeholder="Optional note"
              />
            </div>
          </div>

          <div className="id-row" style={{ gridTemplateColumns: 'repeat(4, 1fr)', marginBottom: 20 }}>
            <div>
              <small>GROSS AMOUNT</small>
              <strong>₹{formatMoney(totals.gross)}</strong>
            </div>
            <div>
              <small>GST TAX</small>
              <strong>₹{formatMoney(totals.tax)}</strong>
            </div>
            <div>
              <small>DISCOUNT ({totals.pct.toFixed(2).replace(/\.00$/, '')}%)</small>
              <strong>₹{formatMoney(totals.disc)}</strong>
            </div>
            <div>
              <small>NET PAYABLE</small>
              <strong>₹{formatMoney(totals.net)}</strong>
            </div>
          </div>

          <div className="form-actions">
            <button
              type="submit"
              disabled={saleBusy}
              className="btn outline"
              accessKey="s"
              title="Shortcut: Alt + S"
            >
              <Save size={16} />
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
              <Printer size={16} />
              <span>
                {saleBusy ? 'Saving...' : (
                  <>
                    Save &amp; <u style={{ textUnderlineOffset: 3 }}>P</u>rint
                  </>
                )}
              </span>
            </button>
          </div>
        </form>
      )}

      {lastBill && (
        <div className="saved-ticket">
          <div>
            <b>Latest Bill Generated: {lastBill.billNo}</b>
            <span>
              {lastBill.customerName} ({lastBill.pmrn || lastBill.opid}) · Net ₹{formatMoney(lastBill.netAmount)} · Status {lastBill.status}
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
        <form className="card form-card" onSubmit={submitCollectDue}>
          <div className="section-heading-row" style={{ marginBottom: 14 }}>
            <h2 style={{ margin: 0, fontSize: 16 }}>
              Collect Due for {collectTarget.billNo} (Due: ₹{formatMoney(collectTarget.dueAmount)})
            </h2>
            <button type="button" className="btn light btn-sm" onClick={() => setCollectTarget(null)}>Cancel</button>
          </div>
          <div className="four-col-grid">
            <div className="field">
              <label>Collect Amount <b>*</b></label>
              <input
                type="number"
                step="0.01"
                min="0.01"
                max={collectTarget.dueAmount}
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
        <form className="card form-card" onSubmit={submitReturn}>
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
          <div className="searchbar" style={{ margin: 0 }}>
            <input
              value={returnRemarks}
              onChange={e => setReturnRemarks(e.target.value)}
              placeholder="Return reason..."
            />
            <button type="submit" className="btn primary">Process Return &amp; Restore Stock</button>
          </div>
        </form>
      )}

      <div className="card search-card">
        <div className="section-title" style={{ marginTop: 0 }}>
          <div className="section-icon"><Search size={18} /></div>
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

        <div className="table-wrap">
          <table>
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
                  <td><b>₹{formatMoney(s.netAmount)}</b></td>
                  <td>
                    ₹{formatMoney(s.paidAmount)} /{' '}
                    <b style={{ color: Number(s.dueAmount) > 0 ? '#b91c1c' : '#0f766e' }}>
                      ₹{formatMoney(s.dueAmount)}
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
                            setCollectAmount(s.dueAmount);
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
          page={salesPage.page}
          size={salesPage.size}
          totalElements={salesPage.totalElements}
          totalPages={salesPage.totalPages}
          onPageChange={p => loadSales(p, salesPage.size)}
          onSizeChange={s => loadSales(0, s)}
        />
      </div>
    </div>
  );
}
