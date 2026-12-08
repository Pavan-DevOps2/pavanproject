import React, { useEffect, useState } from 'react';
import { History, Layers, PackagePlus, Plus, Search, SlidersHorizontal, Trash2 } from 'lucide-react';
import {
  adjustPharmacyStock,
  getPharmacyBatches,
  getPharmacyMedicines,
  getPharmacyMovements,
  getPharmacySuppliers,
  receivePharmacyGrn
} from './api';
import { useAuth } from './AuthContext';
import DateInput from './DateInput';
import PaginationBar from './PaginationBar';
import SuggestionSelectInput from './SuggestionSelectInput';
import { extractErrorMessage, formatMoney, getTodayIso } from './opUtils';

const EMPTY_GRN_ROW = () => ({
  medicineId: '',
  medicineLabel: '',
  batchNo: '',
  expiryDate: '',
  quantity: 10,
  purchaseRate: '',
  mrp: '',
  saleRate: '',
  gstPercent: '5.00'
});

export default function PharmacyStockScreen() {
  const { hasPermission } = useAuth();
  const canManageStock = hasPermission('PHARMACY_STOCK');

  const [subTab, setSubTab] = useState('batches');
  const [notice, setNotice] = useState(null);

  const [medicines, setMedicines] = useState([]);
  const [suppliers, setSuppliers] = useState([]);

  const [batchesPage, setBatchesPage] = useState({ content: [], page: 0, size: 15, totalElements: 0, totalPages: 0 });
  const [batchQuery, setBatchQuery] = useState('');
  const [inStockOnly, setInStockOnly] = useState(true);
  const [adjustingBatch, setAdjustingBatch] = useState(null);
  const [adjustForm, setAdjustForm] = useState({ movementType: 'DAMAGE', qtyDelta: 1, remarks: '' });

  const [grnSupplierId, setGrnSupplierId] = useState('');
  const [grnInvoiceNo, setGrnInvoiceNo] = useState('');
  const [grnDate, setGrnDate] = useState(getTodayIso());
  const [grnRemarks, setGrnRemarks] = useState('');
  const [grnRows, setGrnRows] = useState([EMPTY_GRN_ROW()]);
  const [grnBusy, setGrnBusy] = useState(false);

  const [movPage, setMovPage] = useState({ content: [], page: 0, size: 15, totalElements: 0, totalPages: 0 });
  const [movType, setMovType] = useState('');
  const [movQuery, setMovQuery] = useState('');

  const loadLookups = async () => {
    try {
      const [mRes, sRes] = await Promise.all([
        getPharmacyMedicines({ activeOnly: true }),
        getPharmacySuppliers({ activeOnly: true })
      ]);
      setMedicines(mRes.data || []);
      setSuppliers(sRes.data || []);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load stock lookups.') });
    }
  };

  const loadBatches = async (page = 0, size = batchesPage.size) => {
    try {
      const res = await getPharmacyBatches({
        q: batchQuery,
        inStockOnly,
        page,
        size
      });
      setBatchesPage(res.data || { content: [], page: 0, size, totalElements: 0, totalPages: 0 });
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load batches.') });
    }
  };

  const loadMovements = async (page = 0, size = movPage.size) => {
    try {
      const res = await getPharmacyMovements({
        movementType: movType,
        q: movQuery,
        page,
        size
      });
      setMovPage(res.data || { content: [], page: 0, size, totalElements: 0, totalPages: 0 });
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load stock movements.') });
    }
  };

  useEffect(() => {
    loadLookups();
    loadBatches(0, 15);
    loadMovements(0, 15);
  }, []);

  const updateGrnRow = (idx, patch) => {
    setGrnRows(rows => rows.map((r, i) => (i === idx ? { ...r, ...patch } : r)));
  };

  const handleSelectGrnMed = (idx, med) => {
    updateGrnRow(idx, {
      medicineId: med.id,
      medicineLabel: `${med.name} (${med.itemCode})`,
      mrp: med.mrp ?? '',
      saleRate: med.defaultSaleRate ?? med.mrp ?? '',
      gstPercent: med.gstPercent ?? '5.00'
    });
  };

  const submitGrn = async e => {
    e.preventDefault();
    setNotice(null);
    for (let i = 0; i < grnRows.length; i++) {
      const r = grnRows[i];
      if (!r.medicineId || !r.batchNo.trim() || !r.expiryDate || Number(r.quantity) < 1) {
        setNotice({ type: 'error', text: `Row ${i + 1}: select medicine, batch no, expiry date, and quantity >= 1.` });
        return;
      }
    }
    setGrnBusy(true);
    try {
      await receivePharmacyGrn({
        supplierId: grnSupplierId ? Number(grnSupplierId) : null,
        invoiceNo: grnInvoiceNo || null,
        receivedDate: grnDate || getTodayIso(),
        remarks: grnRemarks || null,
        items: grnRows.map(r => ({
          medicineId: Number(r.medicineId),
          batchNo: r.batchNo.trim(),
          expiryDate: r.expiryDate,
          quantity: Number(r.quantity),
          purchaseRate: Number(r.purchaseRate || 0),
          mrp: Number(r.mrp || 0),
          saleRate: Number(r.saleRate || r.mrp || 0),
          gstPercent: Number(r.gstPercent || 0)
        }))
      });
      setNotice({ type: 'success', text: `Received ${grnRows.length} GRN batch item(s) into pharmacy stock.` });
      setGrnInvoiceNo('');
      setGrnRemarks('');
      setGrnRows([EMPTY_GRN_ROW()]);
      await Promise.all([loadBatches(0, batchesPage.size), loadMovements(0, movPage.size), loadLookups()]);
      setSubTab('batches');
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to post GRN.') });
    } finally {
      setGrnBusy(false);
    }
  };

  const submitAdjustment = async e => {
    e.preventDefault();
    if (!adjustingBatch) return;
    setNotice(null);
    try {
      await adjustPharmacyStock({
        batchId: adjustingBatch.id,
        movementType: adjustForm.movementType,
        qtyDelta: Number(adjustForm.qtyDelta),
        remarks: adjustForm.remarks
      });
      setNotice({ type: 'success', text: `Adjusted stock for batch ${adjustingBatch.batchNo}.` });
      setAdjustingBatch(null);
      await Promise.all([loadBatches(batchesPage.page, batchesPage.size), loadMovements(0, movPage.size)]);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Stock adjustment failed.') });
    }
  };

  return (
    <div className="old-reg-stack">
      <div
        className="source-modes"
        style={{
          gridTemplateColumns: canManageStock ? 'repeat(3, minmax(0, 1fr))' : 'repeat(2, minmax(0, 1fr))',
          marginBottom: 0
        }}
      >
        <button
          type="button"
          className={`report-mode-card ${subTab === 'batches' ? 'active' : ''}`}
          onClick={() => setSubTab('batches')}
        >
          <div className="report-mode-icon"><Layers size={18} /></div>
          <div>
            <strong>Batch-Wise Stock ({batchesPage.totalElements})</strong>
            <small>FEFO expiry order, available stock &amp; write-offs</small>
          </div>
        </button>
        {canManageStock && (
          <button
            type="button"
            className={`report-mode-card ${subTab === 'grn' ? 'active' : ''}`}
            onClick={() => setSubTab('grn')}
          >
            <div className="report-mode-icon"><PackagePlus size={18} /></div>
            <div>
              <strong>Receive GRN Stock</strong>
              <small>Goods receipt note intake with batch &amp; expiry validation</small>
            </div>
          </button>
        )}
        <button
          type="button"
          className={`report-mode-card ${subTab === 'movements' ? 'active' : ''}`}
          onClick={() => setSubTab('movements')}
        >
          <div className="report-mode-icon"><History size={18} /></div>
          <div>
            <strong>Movement Audit Log ({movPage.totalElements})</strong>
            <small>Every GRN, OP/IP dispense, return &amp; manual adjustment</small>
          </div>
        </button>
      </div>

      {notice && <div className={`notice ${notice.type}`}>{notice.text}</div>}

      {subTab === 'grn' && canManageStock && (
        <form className="card form-card" onSubmit={submitGrn}>
          <div className="section-title" style={{ marginTop: 0 }}>
            <div className="section-icon"><PackagePlus size={18} /></div>
            <div className="section-heading-row">
              <div>
                <h2>Receive Goods Receipt Note (GRN Stock Entry)</h2>
                <p>Enter supplier invoice and batch-level purchase, expiry, sale rate, and GST details.</p>
              </div>
              <button
                type="button"
                className="btn outline btn-sm"
                onClick={() => setGrnRows(r => [...r, EMPTY_GRN_ROW()])}
              >
                <Plus size={14} /> Add Medicine Line
              </button>
            </div>
          </div>

          <div className="four-col-grid">
            <div className="field">
              <label>Supplier</label>
              <select value={grnSupplierId} onChange={e => setGrnSupplierId(e.target.value)}>
                <option value="">-- Direct / Cash Purchase --</option>
                {suppliers.map(s => (
                  <option key={s.id} value={s.id}>{s.name} ({s.supplierCode})</option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Supplier Invoice No</label>
              <input
                value={grnInvoiceNo}
                onChange={e => setGrnInvoiceNo(e.target.value)}
                placeholder="Auto GRN-... if blank"
              />
            </div>
            <div className="field">
              <label>Received Date</label>
              <DateInput value={grnDate} onChange={setGrnDate} />
            </div>
            <div className="field">
              <label>Remarks</label>
              <input
                value={grnRemarks}
                onChange={e => setGrnRemarks(e.target.value)}
                placeholder="Optional GRN notes"
              />
            </div>
          </div>

          <div style={{ display: 'grid', gap: 14, marginBottom: 20 }}>
            {grnRows.map((row, idx) => (
              <div key={idx} className="readonly-grid" style={{ padding: 16 }}>
                <div className="four-col-grid" style={{ marginBottom: 0 }}>
                  <div className="field span-2">
                    <label>Medicine <b>*</b></label>
                    <SuggestionSelectInput
                      options={medicines}
                      value={row.medicineLabel}
                      onChange={v => updateGrnRow(idx, { medicineLabel: v, medicineId: '' })}
                      onSelect={m => handleSelectGrnMed(idx, m)}
                      clearOnSelect={false}
                      getSearchText={m => `${m.itemCode} ${m.name} ${m.genericName || ''}`}
                      renderPrimary={m => `${m.name} (${m.itemCode})`}
                      renderSecondary={m => `${m.genericName || '-'} · Stock: ${m.totalAvailableQty} ${m.unitName}`}
                      placeholder="Enter min 3 characters to search medicine by name or code..."
                    />
                  </div>
                  <div className="field">
                    <label>Batch No <b>*</b></label>
                    <input
                      value={row.batchNo}
                      onChange={e => updateGrnRow(idx, { batchNo: e.target.value })}
                      placeholder="e.g. B26-09A"
                      required
                    />
                  </div>
                  <div className="field">
                    <label>Expiry Date <b>*</b></label>
                    <DateInput
                      value={row.expiryDate}
                      onChange={v => updateGrnRow(idx, { expiryDate: v })}
                      required
                    />
                  </div>
                  <div className="field">
                    <label>Quantity ({medicines.find(m => m.id === Number(row.medicineId))?.unitName || 'Units'}) <b>*</b></label>
                    <input
                      type="number"
                      min="1"
                      value={row.quantity}
                      onChange={e => updateGrnRow(idx, { quantity: e.target.value })}
                      required
                    />
                  </div>
                  <div className="field">
                    <label>Purchase Rate</label>
                    <input
                      type="number"
                      step="0.01"
                      min="0"
                      value={row.purchaseRate}
                      onChange={e => updateGrnRow(idx, { purchaseRate: e.target.value })}
                      placeholder="0.00"
                    />
                  </div>
                  <div className="field">
                    <label>Sale Rate (excl. GST)</label>
                    <input
                      type="number"
                      step="0.01"
                      min="0"
                      value={row.saleRate}
                      onChange={e => updateGrnRow(idx, { saleRate: e.target.value })}
                      placeholder="0.00"
                    />
                  </div>
                  <div className="field">
                    <label>GST %</label>
                    <div className="actions" style={{ flexWrap: 'nowrap', gap: 8 }}>
                      <input
                        type="number"
                        step="0.01"
                        min="0"
                        value={row.gstPercent}
                        onChange={e => updateGrnRow(idx, { gstPercent: e.target.value })}
                      />
                      {grnRows.length > 1 && (
                        <button
                          type="button"
                          className="btn light btn-sm"
                          title="Remove row"
                          onClick={() => setGrnRows(rs => rs.filter((_, i) => i !== idx))}
                        >
                          <Trash2 size={14} />
                        </button>
                      )}
                    </div>
                  </div>
                </div>
              </div>
            ))}
          </div>

          <div className="form-actions">
            <button type="submit" className="btn primary" disabled={grnBusy}>
              <PackagePlus size={15} /> {grnBusy ? 'Receiving Stock...' : 'Receive GRN Into Stock'}
            </button>
          </div>
        </form>
      )}

      {subTab === 'batches' && (
        <div className="card search-card">
          <div className="section-title" style={{ marginTop: 0 }}>
            <div className="section-icon"><Layers size={18} /></div>
            <div className="section-heading-row">
              <div>
                <h2>Batch-Wise Inventory (FEFO Sorted)</h2>
                <p>Sorted by earliest expiry date first so soon-to-expire stock is consumed cleanly.</p>
              </div>
              <label className="check-pill">
                <input
                  type="checkbox"
                  checked={inStockOnly}
                  onChange={e => setInStockOnly(e.target.checked)}
                />
                In-stock only
              </label>
            </div>
          </div>

          <div className="searchbar" style={{ marginTop: 8 }}>
            <input
              value={batchQuery}
              onChange={e => setBatchQuery(e.target.value)}
              placeholder="Search medicine, batch number, or invoice..."
            />
            <button type="button" className="btn primary" onClick={() => loadBatches(0, batchesPage.size)}>
              <Search size={14} /> Search Stock
            </button>
          </div>

          {adjustingBatch && canManageStock && (
            <form
              onSubmit={submitAdjustment}
              className="readonly-grid"
              style={{ marginBottom: 18, borderColor: '#f5d08a', background: '#fffaf0' }}
            >
              <div className="section-heading-row" style={{ marginBottom: 12 }}>
                <strong style={{ fontSize: 13 }}>
                  Adjust Batch: {adjustingBatch.medicineName} · {adjustingBatch.batchNo} (Avail: {adjustingBatch.availableQty})
                </strong>
                <button type="button" className="btn light btn-sm" onClick={() => setAdjustingBatch(null)}>
                  Cancel
                </button>
              </div>
              <div className="four-col-grid" style={{ marginBottom: 14 }}>
                <div className="field">
                  <label>Adjustment Type</label>
                  <select
                    value={adjustForm.movementType}
                    onChange={e => setAdjustForm(f => ({ ...f, movementType: e.target.value }))}
                  >
                    <option value="DAMAGE">Damage / Breakage (-)</option>
                    <option value="EXPIRED_WRITE_OFF">Expired Write-Off (-)</option>
                    <option value="ADJUSTMENT_OUT">Audit Shortage (-)</option>
                    <option value="ADJUSTMENT_IN">Audit Excess (+)</option>
                  </select>
                </div>
                <div className="field">
                  <label>Quantity</label>
                  <input
                    type="number"
                    min="1"
                    value={adjustForm.qtyDelta}
                    onChange={e => setAdjustForm(f => ({ ...f, qtyDelta: e.target.value }))}
                    required
                  />
                </div>
                <div className="field span-2">
                  <label>Remarks</label>
                  <input
                    value={adjustForm.remarks}
                    onChange={e => setAdjustForm(f => ({ ...f, remarks: e.target.value }))}
                    placeholder="Reason for adjustment..."
                  />
                </div>
              </div>
              <div className="actions">
                <button type="submit" className="btn primary btn-sm">Confirm Adjustment</button>
              </div>
            </form>
          )}

          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Medicine</th>
                  <th>Batch No</th>
                  <th>Expiry Date</th>
                  <th>Supplier / Invoice</th>
                  <th>Received</th>
                  <th>Available</th>
                  <th>Rate / GST</th>
                  <th>State</th>
                  {canManageStock && <th>Action</th>}
                </tr>
              </thead>
              <tbody>
                {batchesPage.content.length === 0 ? (
                  <tr>
                    <td colSpan={canManageStock ? 9 : 8} className="empty">No stock batches found.</td>
                  </tr>
                ) : batchesPage.content.map(b => (
                  <tr key={b.id}>
                    <td>
                      <b>{b.medicineName}</b>
                      <small>{b.itemCode}</small>
                    </td>
                    <td><b>{b.batchNo}</b></td>
                    <td>{b.expiryDate}</td>
                    <td>
                      {b.supplierName || 'Direct'}
                      <small>{b.invoiceNo || '-'}</small>
                    </td>
                    <td>{b.receivedQty}</td>
                    <td><b>{b.availableQty} {b.unitName}</b></td>
                    <td>₹{formatMoney(b.saleRate)} ({Number(b.gstPercent || 0).toFixed(0)}%)</td>
                    <td>
                      {b.expired ? (
                        <span className="badge" style={{ background: '#fee2e2', color: '#b91c1c' }}>EXPIRED</span>
                      ) : b.expiringSoon ? (
                        <span className="badge source-system">EXPIRING SOON</span>
                      ) : (
                        <span className="badge source-actual">VALID</span>
                      )}
                    </td>
                    {canManageStock && (
                      <td>
                        <button
                          type="button"
                          className="btn light btn-sm"
                          onClick={() => {
                            setAdjustingBatch(b);
                            setAdjustForm({
                              movementType: b.expired ? 'EXPIRED_WRITE_OFF' : 'DAMAGE',
                              qtyDelta: b.expired ? b.availableQty : 1,
                              remarks: ''
                            });
                          }}
                        >
                          <SlidersHorizontal size={13} /> Adjust
                        </button>
                      </td>
                    )}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <PaginationBar
            page={batchesPage.page}
            size={batchesPage.size}
            totalElements={batchesPage.totalElements}
            totalPages={batchesPage.totalPages}
            onPageChange={p => loadBatches(p, batchesPage.size)}
            onSizeChange={s => loadBatches(0, s)}
          />
        </div>
      )}

      {subTab === 'movements' && (
        <div className="card search-card">
          <div className="section-title" style={{ marginTop: 0 }}>
            <div className="section-icon"><History size={18} /></div>
            <div>
              <h2>Stock Movement Ledger</h2>
              <p>Complete batch-level audit log of receipts, issues, returns, and adjustments.</p>
            </div>
          </div>

          <div className="four-col-grid" style={{ marginBottom: 18 }}>
            <div className="field">
              <label>Movement Type</label>
              <select value={movType} onChange={e => setMovType(e.target.value)}>
                <option value="">All Movement Types</option>
                <option value="GRN">GRN (+)</option>
                <option value="OP_SALE">OP Sale (-)</option>
                <option value="IP_ISSUE">IP Issue (-)</option>
                <option value="RETURN_IN">Return In (+)</option>
                <option value="DAMAGE">Damage (-)</option>
                <option value="EXPIRED_WRITE_OFF">Expired Write-Off (-)</option>
                <option value="ADJUSTMENT_IN">Adjustment In (+)</option>
                <option value="ADJUSTMENT_OUT">Adjustment Out (-)</option>
              </select>
            </div>
            <div className="field span-2">
              <label>Search Medicine / Batch / Reference</label>
              <input
                value={movQuery}
                onChange={e => setMovQuery(e.target.value)}
                placeholder="Medicine name, batch no, or bill reference..."
              />
            </div>
            <div className="field" style={{ display: 'flex', alignItems: 'flex-end' }}>
              <button
                type="button"
                className="btn primary"
                style={{ width: '100%' }}
                onClick={() => loadMovements(0, movPage.size)}
              >
                <Search size={14} /> Filter Movements
              </button>
            </div>
          </div>

          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Date/Time</th>
                  <th>Medicine</th>
                  <th>Batch</th>
                  <th>Type</th>
                  <th>Qty Change</th>
                  <th>Balance</th>
                  <th>Ref / Bill</th>
                  <th>User</th>
                </tr>
              </thead>
              <tbody>
                {movPage.content.length === 0 ? (
                  <tr>
                    <td colSpan={8} className="empty">No stock movements found.</td>
                  </tr>
                ) : movPage.content.map(mv => (
                  <tr key={mv.id}>
                    <td>{mv.movedAt ? mv.movedAt.replace('T', ' ').slice(0, 16) : '-'}</td>
                    <td><b>{mv.medicineName}</b></td>
                    <td><b>{mv.batchNo}</b></td>
                    <td><span className="badge locked-badge">{mv.movementType}</span></td>
                    <td>
                      <b style={{ color: mv.qtyChange >= 0 ? '#0f766e' : '#b91c1c' }}>
                        {mv.qtyChange >= 0 ? `+${mv.qtyChange}` : mv.qtyChange}
                      </b>
                    </td>
                    <td>{mv.balanceAfter}</td>
                    <td>{mv.referenceCode || '-'}</td>
                    <td>{mv.movedBy || '-'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <PaginationBar
            page={movPage.page}
            size={movPage.size}
            totalElements={movPage.totalElements}
            totalPages={movPage.totalPages}
            onPageChange={p => loadMovements(p, movPage.size)}
            onSizeChange={s => loadMovements(0, s)}
          />
        </div>
      )}
    </div>
  );
}
