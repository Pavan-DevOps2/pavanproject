import React, { useEffect, useRef, useState } from 'react';
import { ClipboardCheck, PackagePlus, Plus, Trash2 } from 'lucide-react';
import {
  createCustomStoreItem,
  createStorePurchaseOrder,
  getPharmacySuppliers,
  getStoreGrns,
  getStoreItemOptions,
  getStoreLocations,
  getStorePurchaseOrder,
  getStorePurchaseOrders,
  receiveStoreGrn,
  updateStorePoStatus
} from './api';
import { useAuth } from './AuthContext';
import DateInput from './DateInput';
import PaginationBar from './PaginationBar';
import SuggestionSelectInput from './SuggestionSelectInput';
import { extractErrorMessage, formatIsoToDdMmYyyy, formatMoney, getTodayIso, scrollElementIntoView } from './opUtils';

const EMPTY_PO_LINE = () => ({ itemId: '', itemLabel: '', orderedQty: '', unitRate: '', gstPercent: '12.00' });
const EMPTY_GRN_LINE = () => ({
  itemId: '',
  itemLabel: '',
  poItemId: null,
  batchNo: '',
  expiryDate: '',
  receivedQty: '',
  freeQty: 0,
  purchaseRate: '',
  mrp: '',
  saleRate: '',
  gstPercent: '12.00'
});

export default function CentralStoreProcurementScreen() {
  const { hasPermission } = useAuth();
  const canProcure = hasPermission('STORE_PROCUREMENT');

  const [subTab, setSubTab] = useState('grn'); // grn | po
  const [notice, setNotice] = useState(null);
  const [busy, setBusy] = useState(false);

  const [suppliers, setSuppliers] = useState([]);
  const [stores, setStores] = useState([]);
  const [items, setItems] = useState([]);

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

  const topRef = useRef(null);
  const noticeRef = useRef(null);
  const grnTableRef = useRef(null);
  const poTableRef = useRef(null);

  useEffect(() => {
    if (notice && noticeRef.current) {
      scrollElementIntoView(noticeRef.current, 'center');
    }
  }, [notice]);

  // Inline Quick Custom Item modal (for PO / GRN)
  const [showCustomModal, setShowCustomModal] = useState(false);
  const [customTarget, setCustomTarget] = useState('grn'); // grn | po
  const [customForm, setCustomForm] = useState({
    itemCode: '',
    name: '',
    genericOrSpec: '',
    itemGroup: 'CUSTOM_GENERAL',
    uom: 'NOS',
    purchaseRate: '',
    mrp: '',
    gstPercent: '12.00'
  });

  const handleSaveCustomItem = async e => {
    e.preventDefault();
    if (!customForm.name.trim()) return;
    setBusy(true);
    try {
      const { data } = await createCustomStoreItem({
        itemCode: customForm.itemCode || null,
        name: customForm.name.trim(),
        genericOrSpec: customForm.genericOrSpec || null,
        itemGroup: customForm.itemGroup || 'CUSTOM_GENERAL',
        uom: customForm.uom || 'NOS',
        purchaseRate: customForm.purchaseRate !== '' ? Number(customForm.purchaseRate) : 0,
        mrp: customForm.mrp !== '' ? Number(customForm.mrp) : 0,
        gstPercent: customForm.gstPercent !== '' ? Number(customForm.gstPercent) : 12
      });
      setItems(prev => [data, ...prev]);
      if (customTarget === 'po') {
        setPoRows(rs => [
          ...rs.filter(r => r.itemId),
          {
            itemId: data.id,
            itemCode: data.itemCode,
            itemLabel: `${data.itemCode} - ${data.name}`,
            orderedQty: '',
            unitRate: String(data.purchaseRate || ''),
            gstPercent: String(data.gstPercent ?? '12.00')
          }
        ]);
      } else {
        setGrnRows(rs => [
          ...rs.filter(r => r.itemId),
          {
            ...EMPTY_GRN_LINE(),
            itemId: data.id,
            itemLabel: `${data.itemCode} - ${data.name}`,
            purchaseRate: String(data.purchaseRate || ''),
            mrp: String(data.mrp || ''),
            saleRate: String(data.saleRate || data.mrp || ''),
            gstPercent: String(data.gstPercent ?? '12.00')
          }
        ]);
      }
      setNotice({ type: 'success', text: `Created custom general item ${data.itemCode} — ${data.name} and added to form.` });
      setCustomForm({ itemCode: '', name: '', genericOrSpec: '', itemGroup: 'CUSTOM_GENERAL', uom: 'NOS', purchaseRate: '', mrp: '', gstPercent: '12.00' });
      setShowCustomModal(false);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to create custom item.') });
    } finally {
      setBusy(false);
    }
  };

  const loadLookups = async () => {
    try {
      const [supRes, locRes, itemRes, poRes] = await Promise.all([
        getPharmacySuppliers({ activeOnly: true }),
        getStoreLocations({ activeOnly: true }),
        getStoreItemOptions({}),
        getStorePurchaseOrders({ page: 0, size: 50 })
      ]);
      setSuppliers(supRes.data || []);
      const grnStores = (locRes.data || []).filter(s => s.allowDirectGrn);
      setStores(grnStores);
      const central = grnStores.find(s => s.storeType === 'CENTRAL') || grnStores[0];
      if (central && !grnStoreId) setGrnStoreId(String(central.id));
      setItems(itemRes.data || []);
      setApprovedPos((poRes.data?.content || []).filter(p => p.status === 'APPROVED' || p.status === 'PARTIAL_RECEIVED'));
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load procurement lookups.') });
    }
  };

  const loadPoList = async (page = 0, size = poPage.size) => {
    try {
      const { data } = await getStorePurchaseOrders({ page, size });
      setPoPage(data);
    } catch {}
  };

  const loadGrnList = async (page = 0, size = grnPage.size) => {
    try {
      const { data } = await getStoreGrns({ page, size });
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
      setGrnRows([EMPTY_GRN_LINE()]);
      return;
    }
    try {
      const { data } = await getStorePurchaseOrder(poId);
      setGrnSupplierId(String(data.supplierId || ''));
      setGrnStoreId(String(data.storeLocationId || grnStoreId));
      const pendingLines = (data.items || [])
        .filter(it => it.orderedQty > it.receivedQty)
        .map(it => ({
          itemId: it.itemId,
          itemLabel: `${it.itemCode} - ${it.itemName}`,
          poItemId: it.id,
          batchNo: '',
          expiryDate: '',
          receivedQty: it.orderedQty - it.receivedQty,
          freeQty: 0,
          purchaseRate: String(it.unitRate || ''),
          mrp: '',
          saleRate: '',
          gstPercent: String(it.gstPercent || '12.00')
        }));
      setGrnRows(pendingLines.length ? pendingLines : [EMPTY_GRN_LINE()]);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load PO details.') });
    }
  };

  const handleSavePo = async e => {
    e.preventDefault();
    if (!poSupplierId) {
      setNotice({ type: 'error', text: 'Select a supplier for Purchase Order.' });
      return;
    }
    const valid = poRows.filter(r => r.itemId && Number(r.orderedQty) > 0);
    if (!valid.length) {
      setNotice({ type: 'error', text: 'Add at least one valid PO item.' });
      return;
    }
    setBusy(true);
    setNotice(null);
    try {
      const { data } = await createStorePurchaseOrder({
        supplierId: Number(poSupplierId),
        storeLocationId: grnStoreId ? Number(grnStoreId) : null,
        expectedDate: poExpectedDate || null,
        status: 'APPROVED',
        remarks: poRemarks,
        items: valid.map(r => ({
          itemId: Number(r.itemId),
          orderedQty: Number(r.orderedQty),
          unitRate: Number(r.unitRate || 0),
          gstPercent: Number(r.gstPercent || 0)
        }))
      });
      setNotice({ type: 'success', text: `Purchase Order ${data.poNo} created & approved.` });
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
    const valid = grnRows.filter(r => r.itemId && r.batchNo.trim() && Number(r.receivedQty) > 0);
    if (!valid.length) {
      setNotice({ type: 'error', text: 'Add at least one GRN item with Batch No and Quantity.' });
      return;
    }
    setBusy(true);
    setNotice(null);
    try {
      const { data } = await receiveStoreGrn({
        purchaseOrderId: grnPoId ? Number(grnPoId) : null,
        supplierId: grnSupplierId ? Number(grnSupplierId) : null,
        storeLocationId: grnStoreId ? Number(grnStoreId) : null,
        invoiceNo: grnInvoiceNo,
        invoiceDate: grnInvoiceDate || null,
        receivedDate: grnReceivedDate || getTodayIso(),
        remarks: grnRemarks,
        items: valid.map(r => ({
          itemId: Number(r.itemId),
          poItemId: r.poItemId || null,
          batchNo: r.batchNo.trim(),
          expiryDate: r.expiryDate || null,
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
      await Promise.all([loadLookups(), loadPoList(0, poPage.size), loadGrnList(0, grnPage.size)]);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to receive GRN.') });
    } finally {
      setBusy(false);
    }
  };

  return (
    <div ref={topRef}>
      {notice && <div ref={noticeRef} className={`notice ${notice.type}`} style={{ marginBottom: 12 }}>{notice.text}</div>}

      <div className="tabs" style={{ marginBottom: 12 }}>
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
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10, gap: 10, flexWrap: 'wrap' }}>
                <h4 style={{ margin: 0 }}>Receive Vendor GRN into Central Store (General Items)</h4>
                <button
                  type="button"
                  className="btn light btn-sm"
                  onClick={() => { setCustomTarget('grn'); setShowCustomModal(true); }}
                >
                  <Plus size={14} /> Quick Custom General Item
                </button>
              </div>
              <div className="form-grid" style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(185px, 1fr))', gap: 10, marginBottom: 12 }}>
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
                  <label>Supplier / Vendor</label>
                  <select value={grnSupplierId} onChange={e => setGrnSupplierId(e.target.value)}>
                    <option value="">Select Supplier</option>
                    {suppliers.map(s => (
                      <option key={s.id} value={s.id}>{s.name}</option>
                    ))}
                  </select>
                </div>
                <div className="field">
                  <label>Supplier Invoice No</label>
                  <input value={grnInvoiceNo} onChange={e => setGrnInvoiceNo(e.target.value)} placeholder="INV-..." />
                </div>
                <div className="field">
                  <label>Received Date</label>
                  <DateInput value={grnReceivedDate} onChange={setGrnReceivedDate} />
                </div>
                <div className="field">
                  <label>Remarks</label>
                  <input value={grnRemarks} onChange={e => setGrnRemarks(e.target.value)} placeholder="Challan / delivery note" />
                </div>
              </div>

              <div className="searchbar" style={{ marginBottom: 12 }}>
                <SuggestionSelectInput
                  options={items}
                  value={grnSearch}
                  onChange={setGrnSearch}
                  onSelect={item => {
                    setGrnRows(rs => [
                      ...rs,
                      {
                        ...EMPTY_GRN_LINE(),
                        itemId: item.id,
                        itemLabel: `${item.itemCode} - ${item.name} (${item.uom})`,
                        purchaseRate: String(item.purchaseRate || ''),
                        mrp: String(item.mrp || ''),
                        saleRate: String(item.saleRate || item.mrp || ''),
                        gstPercent: String(item.gstPercent ?? '12.00')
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
                  getOptionKey={it => it.id}
                  getSearchText={it => `${it.itemCode || ''} ${it.name || ''} ${it.genericOrSpec || ''} ${it.itemGroup || ''}`}
                  renderPrimary={it => `${it.name} (${it.itemCode})`}
                  renderSecondary={it => `${it.itemGroup} · ${it.uom}`}
                  placeholder="Search general store item by name or code & press Enter to add GRN line..."
                  emptyText="No matching items found."
                  minChars={1}
                  clearOnSelect
                />
              </div>

              {grnRows.length === 0 ? (
                <div className="empty" style={{ marginBottom: 12 }}>
                  Search and select items above (or choose an Approved PO) to add GRN lines.
                </div>
              ) : (
                <div ref={grnTableRef} className="table-wrap" style={{ marginBottom: 10 }}>
                  <table>
                    <thead>
                      <tr>
                        <th style={{ minWidth: 220 }}>Item</th>
                        <th>Batch No *</th>
                        <th>Expiry Date</th>
                        <th>Qty *</th>
                        <th>Free</th>
                        <th>Purchase Rate *</th>
                        <th>MRP</th>
                        <th>GST %</th>
                        <th></th>
                      </tr>
                    </thead>
                    <tbody>
                      {grnRows.map((row, idx) => (
                        <tr key={`${row.itemId}-${idx}`}>
                          <td><b>{row.itemLabel}</b></td>
                          <td><input className="id-entry-input" style={{ marginTop: 0, minHeight: 36, width: 115 }} value={row.batchNo} onChange={e => setGrnRows(rs => rs.map((r, i) => i === idx ? { ...r, batchNo: e.target.value } : r))} placeholder="BATCH" /></td>
                          <td><DateInput value={row.expiryDate} onChange={val => setGrnRows(rs => rs.map((r, i) => i === idx ? { ...r, expiryDate: val } : r))} /></td>
                          <td><input type="number" min={1} required placeholder="Qty" className="count-input" style={{ width: 76 }} value={row.receivedQty} onChange={e => setGrnRows(rs => rs.map((r, i) => i === idx ? { ...r, receivedQty: e.target.value } : r))} /></td>
                          <td><input type="number" min={0} className="count-input" style={{ width: 68 }} value={row.freeQty} onChange={e => setGrnRows(rs => rs.map((r, i) => i === idx ? { ...r, freeQty: e.target.value } : r))} /></td>
                          <td><input type="number" step="0.01" min={0} className="count-input" style={{ width: 94 }} value={row.purchaseRate} onChange={e => setGrnRows(rs => rs.map((r, i) => i === idx ? { ...r, purchaseRate: e.target.value } : r))} /></td>
                          <td><input type="number" step="0.01" min={0} className="count-input" style={{ width: 94 }} value={row.mrp} onChange={e => setGrnRows(rs => rs.map((r, i) => i === idx ? { ...r, mrp: e.target.value } : r))} /></td>
                          <td><input type="number" step="0.01" min={0} className="count-input" style={{ width: 72 }} value={row.gstPercent} onChange={e => setGrnRows(rs => rs.map((r, i) => i === idx ? { ...r, gstPercent: e.target.value } : r))} /></td>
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
            <h4 style={{ marginTop: 0 }}>Recent Store GRNs</h4>
            <div className="table-wrap">
              <table>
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
                    </tr>
                  ))}
                  {(!grnPage.content || grnPage.content.length === 0) && (
                    <tr><td colSpan={8} className="empty">No GRNs recorded yet.</td></tr>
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
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10, gap: 10, flexWrap: 'wrap' }}>
                <h4 style={{ margin: 0 }}>Create Vendor Purchase Order (General Store)</h4>
                <button
                  type="button"
                  className="btn light btn-sm"
                  onClick={() => { setCustomTarget('po'); setShowCustomModal(true); }}
                >
                  <Plus size={14} /> Quick Custom General Item
                </button>
              </div>
              <div className="form-grid" style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(190px, 1fr))', gap: 10, marginBottom: 12 }}>
                <div className="field">
                  <label>Supplier *</label>
                  <select value={poSupplierId} onChange={e => setPoSupplierId(e.target.value)} required>
                    <option value="">Select Supplier</option>
                    {suppliers.map(s => <option key={s.id} value={s.id}>{s.name}</option>)}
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

              <div className="searchbar" style={{ marginBottom: 12 }}>
                <SuggestionSelectInput
                  options={items}
                  value={poSearch}
                  onChange={setPoSearch}
                  onSelect={item => {
                    setPoRows(rs => [
                      ...rs,
                      {
                        ...EMPTY_PO_LINE(),
                        itemId: item.id,
                        itemLabel: `${item.itemCode} - ${item.name} (${item.uom})`,
                        unitRate: String(item.purchaseRate || ''),
                        gstPercent: String(item.gstPercent ?? '12.00')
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
                  getOptionKey={it => it.id}
                  getSearchText={it => `${it.itemCode || ''} ${it.name || ''} ${it.genericOrSpec || ''} ${it.itemGroup || ''}`}
                  renderPrimary={it => `${it.name} (${it.itemCode})`}
                  renderSecondary={it => `${it.itemGroup} · ${it.uom}`}
                  placeholder="Search general store item by name or code & press Enter to add to PO..."
                  emptyText="No matching items found."
                  minChars={1}
                  clearOnSelect
                />
              </div>

              {poRows.length === 0 ? (
                <div className="empty" style={{ marginBottom: 12 }}>
                  Search and select general items above to build this Purchase Order.
                </div>
              ) : (
                <div ref={poTableRef} className="table-wrap" style={{ marginBottom: 10 }}>
                  <table>
                    <thead>
                      <tr>
                        <th style={{ minWidth: 230 }}>Item</th>
                        <th>Ordered Qty</th>
                        <th>Unit Rate (₹)</th>
                        <th>GST %</th>
                        <th></th>
                      </tr>
                    </thead>
                    <tbody>
                      {poRows.map((row, idx) => (
                        <tr key={`${row.itemId}-${idx}`}>
                          <td><b>{row.itemLabel}</b></td>
                          <td><input type="number" min={1} required placeholder="Qty" className="count-input" style={{ width: 88 }} value={row.orderedQty} onChange={e => setPoRows(rs => rs.map((r, i) => i === idx ? { ...r, orderedQty: e.target.value } : r))} /></td>
                          <td><input type="number" step="0.01" min={0} className="count-input" style={{ width: 100 }} value={row.unitRate} onChange={e => setPoRows(rs => rs.map((r, i) => i === idx ? { ...r, unitRate: e.target.value } : r))} /></td>
                          <td><input type="number" step="0.01" min={0} className="count-input" style={{ width: 74 }} value={row.gstPercent} onChange={e => setPoRows(rs => rs.map((r, i) => i === idx ? { ...r, gstPercent: e.target.value } : r))} /></td>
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
            <h4 style={{ marginTop: 0 }}>Purchase Orders</h4>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>PO No</th>
                    <th>PO Date</th>
                    <th>Supplier</th>
                    <th>Target Store</th>
                    <th>Status</th>
                    <th style={{ textAlign: 'right' }}>Total (₹)</th>
                    {canProcure && <th>Actions</th>}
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
                      {canProcure && (
                        <td style={{ display: 'flex', gap: 6 }}>
                          {(p.status === 'APPROVED' || p.status === 'PARTIAL_RECEIVED') && (
                            <button type="button" className="btn primary btn-sm" onClick={() => { setSubTab('grn'); handleSelectPoForGrn(String(p.id)); }}>
                              Receive GRN
                            </button>
                          )}
                          {(p.status === 'DRAFT' || p.status === 'APPROVED') && (
                            <button
                              type="button"
                              className="btn light btn-sm"
                              onClick={async () => {
                                await updateStorePoStatus(p.id, 'CANCEL');
                                loadPoList(poPage.page, poPage.size);
                              }}
                            >
                              Cancel
                            </button>
                          )}
                        </td>
                      )}
                    </tr>
                  ))}
                  {(!poPage.content || poPage.content.length === 0) && (
                    <tr><td colSpan={canProcure ? 7 : 6} className="empty">No purchase orders created yet.</td></tr>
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
      {showCustomModal && (
        <div style={{ position: 'fixed', inset: 0, background: 'rgba(15,23,42,0.55)', display: 'grid', placeItems: 'center', zIndex: 9999, padding: 16 }}>
          <form className="card" style={{ width: '100%', maxWidth: 560, padding: 20 }} onSubmit={handleSaveCustomItem}>
            <h3 style={{ marginTop: 0 }}>Create Custom General Item</h3>
            <p style={{ fontSize: 13, color: '#475569', marginTop: 0 }}>
              Creates a general/non-pharmacy item (code auto-generated if left blank) and selects it right in your {customTarget.toUpperCase()}.
            </p>
            <div className="form-grid" style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(175px, 1fr))', gap: 10, marginBottom: 14 }}>
              <div className="field">
                <label>Item Name *</label>
                <input required value={customForm.name} onChange={e => setCustomForm(f => ({ ...f, name: e.target.value }))} placeholder="e.g., Thermal Barcode Label Roll" />
              </div>
              <div className="field">
                <label>Code (Optional)</label>
                <input value={customForm.itemCode} onChange={e => setCustomForm(f => ({ ...f, itemCode: e.target.value }))} placeholder="Auto GEN-CUST-..." />
              </div>
              <div className="field">
                <label>Group</label>
                <select value={customForm.itemGroup} onChange={e => setCustomForm(f => ({ ...f, itemGroup: e.target.value }))}>
                  <option value="CUSTOM_GENERAL">CUSTOM_GENERAL</option>
                  <option value="STATIONERY_PRINTING">STATIONERY_PRINTING</option>
                  <option value="HOUSEKEEPING">HOUSEKEEPING</option>
                  <option value="SURGICAL_CONSUMABLE">SURGICAL_CONSUMABLE</option>
                  <option value="LINEN_CSSD">LINEN_CSSD</option>
                  <option value="LAB_REAGENT">LAB_REAGENT</option>
                  <option value="RADIOLOGY_SUPPLY">RADIOLOGY_SUPPLY</option>
                  <option value="GENERAL">GENERAL</option>
                </select>
              </div>
              <div className="field">
                <label>UOM</label>
                <input value={customForm.uom} onChange={e => setCustomForm(f => ({ ...f, uom: e.target.value }))} placeholder="NOS / BOX / ROLL" />
              </div>
              <div className="field">
                <label>Specification</label>
                <input value={customForm.genericOrSpec} onChange={e => setCustomForm(f => ({ ...f, genericOrSpec: e.target.value }))} placeholder="Size / make / details" />
              </div>
              <div className="field">
                <label>Purchase Rate (₹)</label>
                <input type="number" step="0.01" min={0} value={customForm.purchaseRate} onChange={e => setCustomForm(f => ({ ...f, purchaseRate: e.target.value }))} />
              </div>
            </div>
            <div className="form-actions">
              <button type="button" className="btn light" onClick={() => setShowCustomModal(false)}>Cancel</button>
              <button type="submit" className="btn primary" disabled={busy}>
                {busy ? 'Creating...' : 'Create & Select Item'}
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
}
