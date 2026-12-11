import React, { useEffect, useRef, useState } from 'react';
import { ClipboardCheck, Eye, FileText, PackagePlus, Plus, Printer, Trash2, Upload, X } from 'lucide-react';
import {
  createPharmacyStorePurchaseOrder,
  getPharmacyStoreGrn,
  getPharmacyStoreGrnInvoiceFile,
  getPharmacyStoreGrns,
  getPharmacyStoreLocations,
  getPharmacyStoreMedicineOptions,
  getPharmacyStorePurchaseOrder,
  getPharmacyStorePurchaseOrders,
  getPharmacySuppliers,
  receivePharmacyStoreGrn,
  updatePharmacyStorePoStatus
} from './api';
import { useAuth } from './AuthContext';
import DateInput from './DateInput';
import PaginationBar from './PaginationBar';
import QuickPharmacyMedicineModal from './QuickPharmacyMedicineModal';
import SuggestionSelectInput from './SuggestionSelectInput';
import { exportPharmacyPurchaseOrderPdf } from './pdfReportUtils';
import { extractErrorMessage, formatIsoToDdMmYyyy, formatMoney, getTodayIso, scrollElementIntoView } from './opUtils';

const MAX_INVOICE_BYTES = 2 * 1024 * 1024;
const ALLOWED_INVOICE_TYPES = new Set(['application/pdf', 'image/jpeg', 'image/jpg', 'image/png']);
const EMPTY_INVOICE_FILE = () => ({ name: '', type: '', size: 0, data: '' });

const EMPTY_PO_LINE = () => ({ medicineId: '', itemLabel: '', orderedQty: '', unitRate: '', gstPercent: '5.00' });
const EMPTY_GRN_LINE = () => ({
  medicineId: '',
  itemLabel: '',
  poItemId: null,
  batchNo: '',
  expiryDate: '',
  receivedQty: '',
  freeQty: 0,
  purchaseRate: '',
  mrp: '',
  saleRate: '',
  gstPercent: '5.00'
});

export default function PharmacyProcurementScreen() {
  const { hasAnyPermission } = useAuth();
  const canProcure = hasAnyPermission('PHARMACY_STOCK', 'PHARMACY_MASTER');

  const [subTab, setSubTab] = useState('grn'); // grn | po
  const [notice, setNotice] = useState(null);
  const [busy, setBusy] = useState(false);

  const [suppliers, setSuppliers] = useState([]);
  const [stores, setStores] = useState([]);
  const [medicines, setMedicines] = useState([]);

  const [poPage, setPoPage] = useState({ content: [], page: 0, size: 15, totalElements: 0, totalPages: 0 });
  const [grnPage, setGrnPage] = useState({ content: [], page: 0, size: 15, totalElements: 0, totalPages: 0 });
  const [approvedPos, setApprovedPos] = useState([]);

  // PO Form
  const [poSupplierId, setPoSupplierId] = useState('');
  const [poExpectedDate, setPoExpectedDate] = useState('');
  const [poRemarks, setPoRemarks] = useState('');
  const [poSearch, setPoSearch] = useState('');
  const [poRows, setPoRows] = useState([]);

  // GRN Form
  const [grnPoId, setGrnPoId] = useState('');
  const [grnSupplierId, setGrnSupplierId] = useState('');
  const [grnStoreId, setGrnStoreId] = useState('');
  const [grnInvoiceNo, setGrnInvoiceNo] = useState('');
  const [grnInvoiceDate, setGrnInvoiceDate] = useState(getTodayIso());
  const [grnReceivedDate, setGrnReceivedDate] = useState(getTodayIso());
  const [grnRemarks, setGrnRemarks] = useState('');
  const [grnSearch, setGrnSearch] = useState('');
  const [grnRows, setGrnRows] = useState([]);
  const [grnInvoiceFile, setGrnInvoiceFile] = useState(EMPTY_INVOICE_FILE());
  const [lastCreatedPo, setLastCreatedPo] = useState(null);
  const [viewingGrn, setViewingGrn] = useState(null);

  const topRef = useRef(null);
  const noticeRef = useRef(null);
  const grnTableRef = useRef(null);
  const poTableRef = useRef(null);
  const invoiceInputRef = useRef(null);
  const invoiceUploadRef = useRef(null);

  useEffect(() => {
    if (notice && noticeRef.current) {
      scrollElementIntoView(noticeRef.current, 'center');
    }
  }, [notice]);

  const [showCustomModal, setShowCustomModal] = useState(false);
  const [customTarget, setCustomTarget] = useState('grn'); // grn | po
  const [customInitialName, setCustomInitialName] = useState('');

  const openQuickMedCreator = (target, seedName = '') => {
    setCustomTarget(target);
    setCustomInitialName(seedName.trim());
    setShowCustomModal(true);
  };

  const handleCreatedQuickMedicine = data => {
    const opt = {
      id: data.id,
      itemCode: data.itemCode,
      name: data.name,
      genericName: data.genericName,
      category: data.category,
      unitName: data.unitName,
      mrp: data.mrp,
      defaultSaleRate: data.defaultSaleRate,
      gstPercent: data.gstPercent,
      mainPharmacyAvailableQty: 0
    };
    setMedicines(prev => [opt, ...prev]);
    if (customTarget === 'po') {
      setPoSearch('');
      setPoRows(rs => [
        ...rs.filter(r => r.medicineId),
        {
          ...EMPTY_PO_LINE(),
          medicineId: data.id,
          itemLabel: `${data.itemCode} - ${data.name} (${data.unitName})`,
          unitRate: String(data.mrp || ''),
          gstPercent: String(data.gstPercent ?? '5.00')
        }
      ]);
      requestAnimationFrame(() => {
        const target = poTableRef.current?.querySelector('tbody tr:last-child input[type="number"]');
        if (target) {
          scrollElementIntoView(target, 'center');
          target.focus();
        }
      });
    } else {
      setGrnSearch('');
      setGrnRows(rs => [
        ...rs.filter(r => r.medicineId),
        {
          ...EMPTY_GRN_LINE(),
          medicineId: data.id,
          itemLabel: `${data.itemCode} - ${data.name} (${data.unitName})`,
          mrp: String(data.mrp || ''),
          saleRate: String(data.defaultSaleRate || data.mrp || ''),
          gstPercent: String(data.gstPercent ?? '5.00')
        }
      ]);
      requestAnimationFrame(() => {
        const target = grnTableRef.current?.querySelector('tbody tr:last-child input');
        if (target) {
          scrollElementIntoView(target, 'center');
          target.focus();
        }
      });
    }
    setNotice({ type: 'success', text: `Created medicine ${data.itemCode} — ${data.name} and added to form.` });
  };

  const loadLookups = async () => {
    try {
      const [supRes, locRes, medRes, poRes] = await Promise.all([
        getPharmacySuppliers({ activeOnly: true }),
        getPharmacyStoreLocations({ activeOnly: true }),
        getPharmacyStoreMedicineOptions({}),
        getPharmacyStorePurchaseOrders({ page: 0, size: 50 })
      ]);
      setSuppliers(supRes.data || []);
      const grnStores = (locRes.data || []).filter(s => s.allowDirectGrn);
      setStores(grnStores);
      const main = grnStores.find(s => s.storeType === 'MAIN_PHARMACY') || grnStores[0];
      if (main && !grnStoreId) setGrnStoreId(String(main.id));
      setMedicines(medRes.data || []);
      setApprovedPos((poRes.data?.content || []).filter(p => p.status === 'APPROVED' || p.status === 'PARTIAL_RECEIVED'));
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load pharmacy procurement lookups.') });
    }
  };

  const loadPoList = async (page = 0, size = poPage.size) => {
    try {
      const { data } = await getPharmacyStorePurchaseOrders({ page, size });
      setPoPage(data);
    } catch {}
  };

  const loadGrnList = async (page = 0, size = grnPage.size) => {
    try {
      const { data } = await getPharmacyStoreGrns({ page, size });
      setGrnPage(data);
    } catch {}
  };

  useEffect(() => {
    loadLookups();
    loadPoList(0, 15);
    loadGrnList(0, 15);
  }, []);

  const handleSelectPoForGrn = async poId => {
    setGrnPoId(poId);
    if (!poId) {
      setGrnRows([]);
      return;
    }
    try {
      const { data } = await getPharmacyStorePurchaseOrder(poId);
      setGrnSupplierId(String(data.supplierId || ''));
      setGrnStoreId(String(data.storeLocationId || grnStoreId));
      const pendingLines = (data.items || [])
        .filter(it => it.orderedQty > it.receivedQty)
        .map(it => {
          const med = medicines.find(m => Number(m.id) === Number(it.medicineId));
          return {
            medicineId: it.medicineId,
            itemLabel: `${it.itemCode} - ${it.medicineName} (${it.unitName})`,
            poItemId: it.id,
            batchNo: '',
            expiryDate: '',
            receivedQty: it.orderedQty - it.receivedQty,
            freeQty: 0,
            purchaseRate: String(it.unitRate || ''),
            mrp: String(med?.mrp ?? ''),
            saleRate: String(med?.defaultSaleRate ?? med?.mrp ?? ''),
            gstPercent: String(it.gstPercent || '5.00')
          };
        });
      setGrnRows(pendingLines);
      scrollElementIntoView(topRef.current, 'start');
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load PO details.') });
    }
  };

  const handleInvoiceFileSelect = e => {
    const file = e.target.files?.[0];
    if (!file) {
      setGrnInvoiceFile(EMPTY_INVOICE_FILE());
      return;
    }
    if (file.size > MAX_INVOICE_BYTES) {
      setNotice({
        type: 'error',
        text: `Invoice file "${file.name}" is ${(file.size / (1024 * 1024)).toFixed(2)} MB, which exceeds the 2 MB maximum limit.`
      });
      e.target.value = '';
      setGrnInvoiceFile(EMPTY_INVOICE_FILE());
      return;
    }
    if (file.type && !ALLOWED_INVOICE_TYPES.has(file.type.toLowerCase())) {
      setNotice({ type: 'error', text: 'Only PDF, JPG, or PNG vendor invoice files are allowed.' });
      e.target.value = '';
      setGrnInvoiceFile(EMPTY_INVOICE_FILE());
      return;
    }
    const reader = new FileReader();
    reader.onload = () => {
      setGrnInvoiceFile({
        name: file.name,
        type: file.type || 'application/pdf',
        size: file.size,
        data: String(reader.result || '')
      });
      setNotice(null);
    };
    reader.onerror = () => {
      setNotice({ type: 'error', text: 'Failed to read selected invoice file.' });
    };
    reader.readAsDataURL(file);
  };

  const handleClearInvoiceFile = () => {
    setGrnInvoiceFile(EMPTY_INVOICE_FILE());
    if (invoiceInputRef.current) invoiceInputRef.current.value = '';
  };

  const handleViewGrnDetails = async grnId => {
    try {
      const { data } = await getPharmacyStoreGrn(grnId);
      setViewingGrn(data);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load GRN details.') });
    }
  };

  const handleViewGrnInvoice = async grnId => {
    try {
      const { data } = await getPharmacyStoreGrnInvoiceFile(grnId);
      if (!data?.invoiceFileData) return;
      const win = window.open('', '_blank');
      if (win) {
        if (String(data.invoiceFileType || '').includes('pdf')) {
          win.document.write(
            `<html><head><title>${data.invoiceFileName || data.grnNo}</title></head><body style="margin:0"><iframe src="${data.invoiceFileData}" style="border:0;width:100vw;height:100vh"></iframe></body></html>`
          );
        } else {
          win.document.write(
            `<html><head><title>${data.invoiceFileName || data.grnNo}</title></head><body style="margin:0;display:grid;place-items:center;background:#0f172a"><img src="${data.invoiceFileData}" style="max-width:100%;max-height:100vh"/></body></html>`
          );
        }
        win.document.close();
      } else {
        const a = document.createElement('a');
        a.href = data.invoiceFileData;
        a.download = data.invoiceFileName || `${data.grnNo}-invoice`;
        a.click();
      }
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load GRN invoice file.') });
    }
  };

  const handlePrintPo = async poId => {
    try {
      const { data } = await getPharmacyStorePurchaseOrder(poId);
      exportPharmacyPurchaseOrderPdf({
        po: data,
        action: 'print',
        onPopupBlocked: () => exportPharmacyPurchaseOrderPdf({ po: data, action: 'download' })
      });
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load Purchase Order for printing.') });
    }
  };

  const handleSavePo = async e => {
    e.preventDefault();
    if (!poSupplierId) {
      setNotice({ type: 'error', text: 'Select a supplier for Purchase Order.' });
      return;
    }
    const valid = poRows.filter(r => r.medicineId && Number(r.orderedQty) > 0);
    if (!valid.length) {
      setNotice({ type: 'error', text: 'Add at least one valid PO medicine.' });
      return;
    }
    setBusy(true);
    setNotice(null);
    try {
      const { data } = await createPharmacyStorePurchaseOrder({
        supplierId: Number(poSupplierId),
        storeLocationId: grnStoreId ? Number(grnStoreId) : null,
        expectedDate: poExpectedDate || null,
        status: 'APPROVED',
        remarks: poRemarks,
        items: valid.map(r => ({
          medicineId: Number(r.medicineId),
          orderedQty: Number(r.orderedQty),
          unitRate: Number(r.unitRate || 0),
          gstPercent: Number(r.gstPercent || 0)
        }))
      });
      setLastCreatedPo(data);
      setNotice({ type: 'success', text: `Pharmacy Purchase Order ${data.poNo} created & approved.` });
      setPoSearch('');
      setPoRows([]);
      setPoRemarks('');
      await Promise.all([loadLookups(), loadPoList(0, poPage.size)]);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to save Purchase Order.') });
    } finally {
      setBusy(false);
    }
  };

  const handleSaveGrn = async e => {
    e.preventDefault();
    const valid = grnRows.filter(r => r.medicineId && r.batchNo.trim() && r.expiryDate && Number(r.receivedQty) > 0);
    if (!valid.length) {
      setNotice({ type: 'error', text: 'Add at least one GRN medicine with Batch No, Expiry Date, and Quantity.' });
      return;
    }
    if (!grnInvoiceFile.data) {
      setNotice({ type: 'error', text: 'Vendor Invoice upload is mandatory before receiving GRN (PDF/JPG/PNG, max 2 MB).' });
      scrollElementIntoView(invoiceUploadRef.current, 'center');
      invoiceUploadRef.current?.focus();
      return;
    }
    setBusy(true);
    setNotice(null);
    try {
      const { data } = await receivePharmacyStoreGrn({
        purchaseOrderId: grnPoId ? Number(grnPoId) : null,
        supplierId: grnSupplierId ? Number(grnSupplierId) : null,
        storeLocationId: grnStoreId ? Number(grnStoreId) : null,
        invoiceNo: grnInvoiceNo,
        invoiceDate: grnInvoiceDate || null,
        receivedDate: grnReceivedDate || getTodayIso(),
        remarks: grnRemarks,
        invoiceFileName: grnInvoiceFile.name,
        invoiceFileType: grnInvoiceFile.type,
        invoiceFileSize: grnInvoiceFile.size,
        invoiceFileData: grnInvoiceFile.data,
        items: valid.map(r => ({
          medicineId: Number(r.medicineId),
          poItemId: r.poItemId || null,
          batchNo: r.batchNo.trim(),
          expiryDate: r.expiryDate,
          receivedQty: Number(r.receivedQty),
          freeQty: Number(r.freeQty || 0),
          purchaseRate: Number(r.purchaseRate || 0),
          mrp: r.mrp !== '' ? Number(r.mrp) : null,
          saleRate: r.saleRate !== '' ? Number(r.saleRate) : null,
          gstPercent: Number(r.gstPercent || 0)
        }))
      });
      setNotice({ type: 'success', text: `GRN ${data.grnNo} received (₹ ${formatMoney(data.totalAmount)}) into ${data.storeName}.` });
      setGrnPoId('');
      setGrnInvoiceNo('');
      setGrnRemarks('');
      setGrnSearch('');
      setGrnRows([]);
      setGrnInvoiceFile(EMPTY_INVOICE_FILE());
      if (invoiceInputRef.current) invoiceInputRef.current.value = '';
      await Promise.all([loadLookups(), loadPoList(0, poPage.size), loadGrnList(0, grnPage.size)]);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to receive GRN.') });
    } finally {
      setBusy(false);
    }
  };

  return (
    <div ref={topRef}>
      {notice && (
        <div ref={noticeRef} className={`notice ${notice.type}`} style={{ marginBottom: 12 }}>
          <span>{notice.text}</span>
          {lastCreatedPo && notice.type === 'success' && subTab === 'po' && (
            <button type="button" className="btn light btn-sm" onClick={() => exportPharmacyPurchaseOrderPdf({ po: lastCreatedPo })}>
              <Printer size={14} /> Print {lastCreatedPo.poNo}
            </button>
          )}
        </div>
      )}

      <div className="tabs" style={{ marginBottom: 12, flexWrap: 'wrap' }}>
        <button type="button" className={subTab === 'grn' ? 'selected' : ''} onClick={() => { setSubTab('grn'); scrollElementIntoView(topRef.current, 'start'); }}>
          <PackagePlus size={15} /> GRN Stock Receipt
        </button>
        <button type="button" className={subTab === 'po' ? 'selected' : ''} onClick={() => { setSubTab('po'); scrollElementIntoView(topRef.current, 'start'); }}>
          <ClipboardCheck size={15} /> Purchase Orders (PO)
        </button>
      </div>

      {subTab === 'grn' && (
        <>
          {canProcure && (
            <form className="card" style={{ padding: 16, marginBottom: 16 }} onSubmit={handleSaveGrn}>
              <h4 style={{ marginTop: 0, marginBottom: 10 }}>Receive Vendor GRN into Pharmacy Store</h4>
              <div className="store-form-grid">
                <div className="field">
                  <label>Against Approved PO (Optional)</label>
                  <select value={grnPoId} onChange={e => handleSelectPoForGrn(e.target.value)}>
                    <option value="">Direct GRN (No PO)</option>
                    {approvedPos.map(p => (
                      <option key={p.id} value={p.id}>{p.poNo} — {p.supplierName}</option>
                    ))}
                  </select>
                </div>
                <div className="field">
                  <label>Receiving Store</label>
                  <select value={grnStoreId} onChange={e => setGrnStoreId(e.target.value)} required>
                    {stores.map(s => (
                      <option key={s.id} value={s.id}>{s.storeName}</option>
                    ))}
                  </select>
                </div>
                <div className="field">
                  <label>Pharmacy Supplier / Distributor</label>
                  <select value={grnSupplierId} onChange={e => setGrnSupplierId(e.target.value)}>
                    <option value="">Select Supplier</option>
                    {suppliers.map(s => (
                      <option key={s.id} value={s.id}>{s.name} ({s.supplierCode})</option>
                    ))}
                  </select>
                </div>
                <div className="field">
                  <label>Supplier Invoice No</label>
                  <input value={grnInvoiceNo} onChange={e => setGrnInvoiceNo(e.target.value)} placeholder="INV-..." />
                </div>
                <div className="field">
                  <label>Invoice Date</label>
                  <DateInput value={grnInvoiceDate} onChange={setGrnInvoiceDate} />
                </div>
                <div className="field">
                  <label>Received Date</label>
                  <DateInput value={grnReceivedDate} onChange={setGrnReceivedDate} />
                </div>
                <div className="field">
                  <label>Remarks</label>
                  <input value={grnRemarks} onChange={e => setGrnRemarks(e.target.value)} placeholder="Challan / delivery note" />
                </div>
                <div className="field store-upload-span">
                  <label>
                    Upload Vendor Invoice <b>*</b>{' '}
                    <small style={{ fontWeight: 400, color: '#64748b' }}>(PDF / JPG / PNG, Max 2 MB)</small>
                  </label>
                  <input
                    ref={invoiceInputRef}
                    type="file"
                    accept=".pdf,.jpg,.jpeg,.png,application/pdf,image/jpeg,image/png"
                    onChange={handleInvoiceFileSelect}
                    style={{ display: 'none' }}
                  />
                  <div
                    style={{
                      display: 'flex',
                      alignItems: 'center',
                      justifyContent: 'space-between',
                      gap: 10,
                      flexWrap: 'wrap',
                      minHeight: 40,
                      padding: '5px 10px',
                      borderRadius: 8,
                      border: grnInvoiceFile.name ? '1.5px solid #0d9488' : '1.5px dashed #cbd5e1',
                      background: grnInvoiceFile.name ? '#f0fdfa' : '#f8fafc'
                    }}
                  >
                    <div style={{ display: 'flex', alignItems: 'center', gap: 10, minWidth: 0, flex: 1 }}>
                      <button
                        ref={invoiceUploadRef}
                        type="button"
                        className="btn light btn-sm"
                        onClick={() => invoiceInputRef.current?.click()}
                        style={{
                          display: 'inline-flex',
                          alignItems: 'center',
                          gap: 6,
                          flexShrink: 0,
                          background: '#fff',
                          border: '1px solid #cbd5e1'
                        }}
                      >
                        <Upload size={13} />
                        {grnInvoiceFile.name ? 'Replace File' : 'Choose File'}
                      </button>
                      {grnInvoiceFile.name ? (
                        <span
                          title={grnInvoiceFile.name}
                          style={{
                            display: 'inline-flex',
                            alignItems: 'center',
                            gap: 6,
                            fontSize: 12.5,
                            fontWeight: 600,
                            color: '#0f766e',
                            minWidth: 0,
                            overflow: 'hidden',
                            textOverflow: 'ellipsis',
                            whiteSpace: 'nowrap'
                          }}
                        >
                          <FileText size={14} style={{ flexShrink: 0 }} />
                          <span style={{ overflow: 'hidden', textOverflow: 'ellipsis' }}>{grnInvoiceFile.name}</span>
                          <small style={{ fontWeight: 500, color: '#475569', flexShrink: 0 }}>
                            ({(grnInvoiceFile.size / 1024).toFixed(0)} KB)
                          </small>
                        </span>
                      ) : (
                        <span style={{ fontSize: 12.5, color: '#64748b' }}>
                          No invoice selected
                        </span>
                      )}
                    </div>
                    {grnInvoiceFile.name && (
                      <button
                        type="button"
                        className="icon-btn"
                        title="Remove selected invoice"
                        aria-label="Remove selected invoice"
                        onClick={handleClearInvoiceFile}
                        style={{ color: '#64748b', flexShrink: 0 }}
                      >
                        <X size={15} />
                      </button>
                    )}
                  </div>
                </div>
              </div>

              <div className="searchbar" style={{ marginTop: 0, marginBottom: 12, alignItems: 'center', flexWrap: 'wrap', gap: 10 }}>
                <div style={{ flex: '1 1 280px', maxWidth: 420, minWidth: 0 }}>
                  <SuggestionSelectInput
                    options={medicines}
                    value={grnSearch}
                    onChange={setGrnSearch}
                    onSelect={med => {
                      setGrnRows(rs => [
                        ...rs,
                        {
                          ...EMPTY_GRN_LINE(),
                          medicineId: med.id,
                          itemLabel: `${med.itemCode} - ${med.name} (${med.unitName})`,
                          mrp: String(med.mrp ?? ''),
                          saleRate: String(med.defaultSaleRate ?? med.mrp ?? ''),
                          gstPercent: String(med.gstPercent ?? '5.00')
                        }
                      ]);
                      requestAnimationFrame(() => {
                        const target = grnTableRef.current?.querySelector('tbody tr:last-child input');
                        if (target) {
                          scrollElementIntoView(target, 'center');
                          target.focus();
                        }
                      });
                    }}
                    getOptionKey={m => m.id}
                    getSearchText={m => `${m.itemCode || ''} ${m.name || ''} ${m.genericName || ''} ${m.category || ''}`}
                    renderPrimary={m => `${m.name} (${m.itemCode})`}
                    renderSecondary={m => `${m.genericName || m.category} · Main Avail: ${m.mainPharmacyAvailableQty} ${m.unitName}`}
                    placeholder="Search medicine by name, generic, or code & press Enter..."
                    emptyText={(
                      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
                        <span>Medicine not found in catalogue.</span>
                        <button type="button" className="btn primary btn-sm" onMouseDown={e => { e.preventDefault(); openQuickMedCreator('grn', grnSearch); }}>
                          + Add &quot;{grnSearch.trim() || 'New Medicine'}&quot; Directly
                        </button>
                      </div>
                    )}
                    minChars={1}
                    clearOnSelect
                  />
                </div>
                <button
                  type="button"
                  className="btn light"
                  style={{ minHeight: 40, border: '1px solid #cbd5e1', whiteSpace: 'nowrap', flexShrink: 0 }}
                  onClick={() => openQuickMedCreator('grn', grnSearch)}
                >
                  <Plus size={14} /> Add Missing Medicine
                </button>
              </div>

              {grnRows.length === 0 ? (
                <div className="empty" style={{ marginBottom: 12 }}>
                  Search and select medicines above (or choose an Approved PO) to add GRN lines.
                </div>
              ) : (
                <div ref={grnTableRef} className="table-wrap" style={{ marginBottom: 10 }}>
                  <table className="store-fit-table">
                    <thead>
                      <tr>
                        <th>Medicine</th>
                        <th style={{ width: 96 }}>Batch No *</th>
                        <th style={{ width: 128 }}>Expiry Date *</th>
                        <th style={{ width: 64 }}>Qty *</th>
                        <th style={{ width: 54 }}>Free</th>
                        <th style={{ width: 82 }}>Purchase *</th>
                        <th style={{ width: 74 }}>MRP</th>
                        <th style={{ width: 76 }}>Sale Rate</th>
                        <th style={{ width: 60 }}>GST %</th>
                        <th style={{ width: 34 }}></th>
                      </tr>
                    </thead>
                    <tbody>
                      {grnRows.map((row, idx) => (
                        <tr key={`${row.medicineId}-${idx}`}>
                          <td><b>{row.itemLabel}</b></td>
                          <td><input className="id-entry-input" style={{ marginTop: 0, height: 36, minHeight: 36, width: '100%' }} value={row.batchNo} onChange={e => setGrnRows(rs => rs.map((r, i) => i === idx ? { ...r, batchNo: e.target.value } : r))} placeholder="BATCH" /></td>
                          <td>
                            <div className="field" style={{ margin: 0, width: '100%' }}>
                              <DateInput
                                value={row.expiryDate}
                                onChange={val => setGrnRows(rs => rs.map((r, i) => i === idx ? { ...r, expiryDate: val } : r))}
                                inputStyle={{ minHeight: 36, height: 36, padding: '6px 26px 6px 8px', fontSize: 12, borderRadius: 6 }}
                              />
                            </div>
                          </td>
                          <td><input type="number" min={1} required placeholder="Qty" className="count-input" style={{ width: '100%', height: 36, padding: '6px 8px' }} value={row.receivedQty} onChange={e => setGrnRows(rs => rs.map((r, i) => i === idx ? { ...r, receivedQty: e.target.value } : r))} /></td>
                          <td><input type="number" min={0} className="count-input" style={{ width: '100%', height: 36, padding: '6px 8px' }} value={row.freeQty} onChange={e => setGrnRows(rs => rs.map((r, i) => i === idx ? { ...r, freeQty: e.target.value } : r))} /></td>
                          <td><input type="number" step="0.01" min={0} className="count-input" style={{ width: '100%', height: 36, padding: '6px 8px' }} value={row.purchaseRate} onChange={e => setGrnRows(rs => rs.map((r, i) => i === idx ? { ...r, purchaseRate: e.target.value } : r))} /></td>
                          <td><input type="number" step="0.01" min={0} className="count-input" style={{ width: '100%', height: 36, padding: '6px 8px' }} value={row.mrp} onChange={e => setGrnRows(rs => rs.map((r, i) => i === idx ? { ...r, mrp: e.target.value } : r))} /></td>
                          <td><input type="number" step="0.01" min={0} className="count-input" style={{ width: '100%', height: 36, padding: '6px 8px' }} value={row.saleRate} onChange={e => setGrnRows(rs => rs.map((r, i) => i === idx ? { ...r, saleRate: e.target.value } : r))} /></td>
                          <td><input type="number" step="0.01" min={0} className="count-input" style={{ width: '100%', height: 36, padding: '6px 8px' }} value={row.gstPercent} onChange={e => setGrnRows(rs => rs.map((r, i) => i === idx ? { ...r, gstPercent: e.target.value } : r))} /></td>
                          <td>
                            <button type="button" className="icon-btn" onClick={() => setGrnRows(rs => rs.filter((_, i) => i !== idx))}>
                              <Trash2 size={15} />
                            </button>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}

              <div className="form-actions" style={{ justifyContent: 'flex-end' }}>
                <button type="submit" className="btn primary" disabled={busy || grnRows.length === 0}>
                  {busy ? 'Receiving...' : 'Receive GRN & Post Stock'}
                </button>
              </div>
            </form>
          )}

          <div className="card" style={{ padding: 14 }}>
            <h4 style={{ marginTop: 0 }}>Recent Pharmacy GRNs</h4>
            <div className="table-wrap">
              <table className="store-fit-table">
                <thead>
                  <tr>
                    <th>GRN No</th>
                    <th>Received Date</th>
                    <th>Store</th>
                    <th>Supplier</th>
                    <th>PO Ref</th>
                    <th>Invoice No</th>
                    <th style={{ textAlign: 'right' }}>GST (₹)</th>
                    <th style={{ textAlign: 'right' }}>Total (₹)</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {(grnPage.content || []).map(g => (
                    <tr key={g.id}>
                      <td><b>{g.grnNo}</b></td>
                      <td>{formatIsoToDdMmYyyy(g.receivedDate)}</td>
                      <td>{g.storeName}</td>
                      <td>{g.supplierName || '—'}</td>
                      <td>{g.poNo || 'Direct'}</td>
                      <td>{g.invoiceNo || '—'}</td>
                      <td style={{ textAlign: 'right' }}>₹ {formatMoney(g.gstAmount)}</td>
                      <td style={{ textAlign: 'right', fontWeight: 700 }}>₹ {formatMoney(g.totalAmount)}</td>
                      <td>
                        <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                          <button type="button" className="btn light btn-sm" onClick={() => handleViewGrnDetails(g.id)}>
                            <Eye size={13} /> View GRN
                          </button>
                          {g.hasInvoiceFile && (
                            <button type="button" className="btn light btn-sm" onClick={() => handleViewGrnInvoice(g.id)}>
                              <FileText size={13} /> View Invoice
                            </button>
                          )}
                        </div>
                      </td>
                    </tr>
                  ))}
                  {(!grnPage.content || grnPage.content.length === 0) && (
                    <tr><td colSpan={9} className="empty">No Pharmacy GRNs recorded yet.</td></tr>
                  )}
                </tbody>
              </table>
            </div>
            <PaginationBar
              page={(grnPage.page || 0) + 1}
              totalPages={Math.max(1, grnPage.totalPages || 1)}
              totalItems={grnPage.totalElements || 0}
              pageSize={grnPage.size || 15}
              onPageChange={p => loadGrnList(p - 1, grnPage.size || 15)}
              onPageSizeChange={sz => loadGrnList(0, sz)}
            />
          </div>
        </>
      )}

      {subTab === 'po' && (
        <>
          {canProcure && (
            <form className="card" style={{ padding: 16, marginBottom: 16 }} onSubmit={handleSavePo}>
              <h4 style={{ marginTop: 0, marginBottom: 10 }}>Create Vendor Purchase Order (Pharmacy Store)</h4>
              <div className="store-form-grid">
                <div className="field">
                  <label>Pharmacy Supplier *</label>
                  <select value={poSupplierId} onChange={e => setPoSupplierId(e.target.value)} required>
                    <option value="">Select Supplier</option>
                    {suppliers.map(s => <option key={s.id} value={s.id}>{s.name} ({s.supplierCode})</option>)}
                  </select>
                </div>
                <div className="field">
                  <label>Expected Delivery Date</label>
                  <DateInput value={poExpectedDate} onChange={setPoExpectedDate} />
                </div>
                <div className="field">
                  <label>Remarks</label>
                  <input value={poRemarks} onChange={e => setPoRemarks(e.target.value)} placeholder="Monthly replenishment" />
                </div>
              </div>

              <div className="searchbar" style={{ marginTop: 0, marginBottom: 12, alignItems: 'center', flexWrap: 'wrap', gap: 10 }}>
                <div style={{ flex: '1 1 280px', maxWidth: 420, minWidth: 0 }}>
                  <SuggestionSelectInput
                    options={medicines}
                    value={poSearch}
                    onChange={setPoSearch}
                    onSelect={med => {
                      setPoRows(rs => [
                        ...rs,
                        {
                          ...EMPTY_PO_LINE(),
                          medicineId: med.id,
                          itemLabel: `${med.itemCode} - ${med.name} (${med.unitName})`,
                          unitRate: String(med.mrp || ''),
                          gstPercent: String(med.gstPercent ?? '5.00')
                        }
                      ]);
                      requestAnimationFrame(() => {
                        const target = poTableRef.current?.querySelector('tbody tr:last-child input[type="number"]');
                        if (target) {
                          scrollElementIntoView(target, 'center');
                          target.focus();
                        }
                      });
                    }}
                    getOptionKey={m => m.id}
                    getSearchText={m => `${m.itemCode || ''} ${m.name || ''} ${m.genericName || ''} ${m.category || ''}`}
                    renderPrimary={m => `${m.name} (${m.itemCode})`}
                    renderSecondary={m => `${m.genericName || m.category} · ${m.unitName}`}
                    placeholder="Search medicine by name or code & press Enter..."
                    emptyText={(
                      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
                        <span>Medicine not found in catalogue.</span>
                        <button type="button" className="btn primary btn-sm" onMouseDown={e => { e.preventDefault(); openQuickMedCreator('po', poSearch); }}>
                          + Add &quot;{poSearch.trim() || 'New Medicine'}&quot; Directly
                        </button>
                      </div>
                    )}
                    minChars={1}
                    clearOnSelect
                  />
                </div>
                <button
                  type="button"
                  className="btn light"
                  style={{ minHeight: 40, border: '1px solid #cbd5e1', whiteSpace: 'nowrap', flexShrink: 0 }}
                  onClick={() => openQuickMedCreator('po', poSearch)}
                >
                  <Plus size={14} /> Add Missing Medicine
                </button>
              </div>

              {poRows.length === 0 ? (
                <div className="empty" style={{ marginBottom: 12 }}>
                  Search and select medicines above to build this Purchase Order.
                </div>
              ) : (
                <div ref={poTableRef} className="table-wrap" style={{ marginBottom: 10 }}>
                  <table className="store-fit-table">
                    <thead>
                      <tr>
                        <th>Medicine</th>
                        <th style={{ width: 104 }}>Ordered Qty</th>
                        <th style={{ width: 110 }}>Unit Rate (₹)</th>
                        <th style={{ width: 80 }}>GST %</th>
                        <th style={{ width: 38 }}></th>
                      </tr>
                    </thead>
                    <tbody>
                      {poRows.map((row, idx) => (
                        <tr key={`${row.medicineId}-${idx}`}>
                          <td><b>{row.itemLabel}</b></td>
                          <td><input type="number" min={1} required placeholder="Qty" className="count-input" style={{ width: '100%', height: 36, padding: '6px 8px' }} value={row.orderedQty} onChange={e => setPoRows(rs => rs.map((r, i) => i === idx ? { ...r, orderedQty: e.target.value } : r))} /></td>
                          <td><input type="number" step="0.01" min={0} className="count-input" style={{ width: '100%', height: 36, padding: '6px 8px' }} value={row.unitRate} onChange={e => setPoRows(rs => rs.map((r, i) => i === idx ? { ...r, unitRate: e.target.value } : r))} /></td>
                          <td><input type="number" step="0.01" min={0} className="count-input" style={{ width: '100%', height: 36, padding: '6px 8px' }} value={row.gstPercent} onChange={e => setPoRows(rs => rs.map((r, i) => i === idx ? { ...r, gstPercent: e.target.value } : r))} /></td>
                          <td>
                            <button type="button" className="icon-btn" onClick={() => setPoRows(rs => rs.filter((_, i) => i !== idx))}>
                              <Trash2 size={15} />
                            </button>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}

              <div className="form-actions" style={{ justifyContent: 'flex-end' }}>
                <button type="submit" className="btn primary" disabled={busy || poRows.length === 0}>
                  {busy ? 'Creating PO...' : 'Create & Approve PO'}
                </button>
              </div>
            </form>
          )}

          <div className="card" style={{ padding: 14 }}>
            <h4 style={{ marginTop: 0 }}>Pharmacy Purchase Orders</h4>
            <div className="table-wrap">
              <table className="store-fit-table">
                <thead>
                  <tr>
                    <th>PO No</th>
                    <th>PO Date</th>
                    <th>Supplier</th>
                    <th>Target Store</th>
                    <th>Status</th>
                    <th style={{ textAlign: 'right' }}>Total (₹)</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {(poPage.content || []).map(p => (
                    <tr key={p.id}>
                      <td><b>{p.poNo}</b></td>
                      <td>{formatIsoToDdMmYyyy(p.poDate)}</td>
                      <td>{p.supplierName}</td>
                      <td>{p.storeName}</td>
                      <td><span className="badge">{p.status}</span></td>
                      <td style={{ textAlign: 'right', fontWeight: 700 }}>₹ {formatMoney(p.totalAmount)}</td>
                      <td style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                        <button type="button" className="btn light btn-sm" onClick={() => handlePrintPo(p.id)}>
                          <Printer size={13} /> Print PO
                        </button>
                        {canProcure && (p.status === 'APPROVED' || p.status === 'PARTIAL_RECEIVED') && (
                          <button type="button" className="btn primary btn-sm" onClick={() => { setSubTab('grn'); handleSelectPoForGrn(String(p.id)); }}>
                            Receive GRN
                          </button>
                        )}
                        {canProcure && (p.status === 'DRAFT' || p.status === 'APPROVED') && (
                          <button
                            type="button"
                            className="btn light btn-sm"
                            onClick={async () => {
                              await updatePharmacyStorePoStatus(p.id, 'CANCEL');
                              loadPoList(poPage.page, poPage.size);
                            }}
                          >
                            Cancel
                          </button>
                        )}
                      </td>
                    </tr>
                  ))}
                  {(!poPage.content || poPage.content.length === 0) && (
                    <tr><td colSpan={7} className="empty">No purchase orders created yet.</td></tr>
                  )}
                </tbody>
              </table>
            </div>
            <PaginationBar
              page={(poPage.page || 0) + 1}
              totalPages={Math.max(1, poPage.totalPages || 1)}
              totalItems={poPage.totalElements || 0}
              pageSize={poPage.size || 15}
              onPageChange={p => loadPoList(p - 1, poPage.size || 15)}
              onPageSizeChange={sz => loadPoList(0, sz)}
            />
          </div>
        </>
      )}

      <QuickPharmacyMedicineModal
        open={showCustomModal}
        initialName={customInitialName}
        targetLabel={customTarget === 'po' ? 'Purchase Order' : 'GRN Receipt'}
        onCreated={handleCreatedQuickMedicine}
        onClose={() => setShowCustomModal(false)}
      />

      {viewingGrn && (
        <div style={{ position: 'fixed', inset: 0, background: 'rgba(15,23,42,0.55)', display: 'grid', placeItems: 'center', zIndex: 9999, padding: 16 }}>
          <div className="card" style={{ width: '100%', maxWidth: 860, padding: 20, maxHeight: '88vh', overflowY: 'auto' }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 10, marginBottom: 8 }}>
              <h3 style={{ margin: 0 }}>Pharmacy GRN Details — {viewingGrn.grnNo}</h3>
              <button type="button" className="icon-btn" aria-label="Close GRN details" onClick={() => setViewingGrn(null)}>
                <X size={18} />
              </button>
            </div>
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(160px, 1fr))', gap: 8, padding: 10, borderRadius: 8, background: '#f8fafc', border: '1px solid #e2e8f0', fontSize: 12.5, marginBottom: 14 }}>
              <div><small style={{ color: '#64748b', display: 'block' }}>Received Date</small><b>{formatIsoToDdMmYyyy(viewingGrn.receivedDate)}</b></div>
              <div><small style={{ color: '#64748b', display: 'block' }}>Store</small><b>{viewingGrn.storeName}</b></div>
              <div><small style={{ color: '#64748b', display: 'block' }}>Supplier</small><b>{viewingGrn.supplierName || '—'}</b></div>
              <div><small style={{ color: '#64748b', display: 'block' }}>PO Ref</small><b>{viewingGrn.poNo || 'Direct'}</b></div>
              <div><small style={{ color: '#64748b', display: 'block' }}>Invoice No</small><b>{viewingGrn.invoiceNo || '—'}</b></div>
              <div><small style={{ color: '#64748b', display: 'block' }}>Total (incl. GST ₹ {formatMoney(viewingGrn.gstAmount)})</small><b>₹ {formatMoney(viewingGrn.totalAmount)}</b></div>
              {viewingGrn.remarks && (
                <div style={{ gridColumn: '1 / -1' }}><small style={{ color: '#64748b', display: 'block' }}>Remarks</small><span>{viewingGrn.remarks}</span></div>
              )}
            </div>
            <div className="table-wrap" style={{ marginBottom: 14 }}>
              <table className="store-fit-table">
                <thead>
                  <tr>
                    <th>Medicine</th>
                    <th>Batch</th>
                    <th>Expiry</th>
                    <th style={{ textAlign: 'right' }}>Qty</th>
                    <th style={{ textAlign: 'right' }}>Free</th>
                    <th style={{ textAlign: 'right' }}>Rate (₹)</th>
                    <th style={{ textAlign: 'right' }}>MRP (₹)</th>
                    <th style={{ textAlign: 'right' }}>Sale Rate (₹)</th>
                    <th style={{ textAlign: 'right' }}>GST %</th>
                    <th style={{ textAlign: 'right' }}>Line Total (₹)</th>
                  </tr>
                </thead>
                <tbody>
                  {(viewingGrn.items || []).map(it => (
                    <tr key={it.id}>
                      <td>
                        <b>{it.medicineName}</b>
                        <div><small style={{ color: '#64748b' }}>{it.itemCode} · {it.unitName}</small></div>
                      </td>
                      <td>{it.batchNo}</td>
                      <td>{it.expiryDate ? formatIsoToDdMmYyyy(it.expiryDate) : '—'}</td>
                      <td style={{ textAlign: 'right' }}>{it.receivedQty}</td>
                      <td style={{ textAlign: 'right' }}>{it.freeQty || 0}</td>
                      <td style={{ textAlign: 'right' }}>₹ {formatMoney(it.purchaseRate)}</td>
                      <td style={{ textAlign: 'right' }}>₹ {formatMoney(it.mrp)}</td>
                      <td style={{ textAlign: 'right' }}>₹ {formatMoney(it.saleRate)}</td>
                      <td style={{ textAlign: 'right' }}>{it.gstPercent ?? 0}%</td>
                      <td style={{ textAlign: 'right', fontWeight: 600 }}>₹ {formatMoney(it.lineTotal)}</td>
                    </tr>
                  ))}
                  {(!viewingGrn.items || viewingGrn.items.length === 0) && (
                    <tr><td colSpan={10} className="empty">No medicine lines recorded on this GRN.</td></tr>
                  )}
                </tbody>
              </table>
            </div>
            <div className="form-actions" style={{ justifyContent: 'flex-end', gap: 8 }}>
              {viewingGrn.hasInvoiceFile && (
                <button type="button" className="btn light" onClick={() => handleViewGrnInvoice(viewingGrn.id)}>
                  <FileText size={14} /> View Vendor Invoice {viewingGrn.invoiceFileName ? `(${viewingGrn.invoiceFileName})` : ''}
                </button>
              )}
              <button type="button" className="btn primary" onClick={() => setViewingGrn(null)}>Close</button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
