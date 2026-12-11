import React, { useEffect, useState } from 'react';
import { Building2, Grid3X3, History, Layers, Package, Search, SlidersHorizontal } from 'lucide-react';
import {
  adjustCentralStoreStock,
  getItemStoreMatrix,
  getStoreBatches,
  getStoreLocations,
  getStoreMovements,
  getStoreWiseStock,
  getTotalHospitalStock
} from './api';
import { useAuth } from './AuthContext';
import PaginationBar from './PaginationBar';
import { extractErrorMessage, formatDateTime, formatIsoToDdMmYyyy, formatMoney } from './opUtils';

const ITEM_GROUPS = [
  '',
  'SURGICAL_CONSUMABLE',
  'IMPLANT',
  'LAB_REAGENT',
  'RADIOLOGY_SUPPLY',
  'LINEN_CSSD',
  'STATIONERY_PRINTING',
  'HOUSEKEEPING',
  'CUSTOM_GENERAL',
  'GENERAL'
];

export default function CentralStoreStockScreen() {
  const { hasAnyPermission } = useAuth();
  const canAdjust = hasAnyPermission('STORE_ISSUE', 'STORE_MASTER');

  const [viewMode, setViewMode] = useState('total'); // total | central | ward | matrix | batches | movements
  const [stores, setStores] = useState([]);
  const [selectedStoreId, setSelectedStoreId] = useState('');
  const [itemGroup, setItemGroup] = useState('');
  const [query, setQuery] = useState('');
  const [inStockOnly, setInStockOnly] = useState(true);
  const [notice, setNotice] = useState(null);
  const [busy, setBusy] = useState(false);

  const [totalPage, setTotalPage] = useState({ content: [], page: 0, size: 20, totalElements: 0, totalPages: 0 });
  const [wardPage, setWardPage] = useState({ content: [], page: 0, size: 20, totalElements: 0, totalPages: 0 });
  const [matrixData, setMatrixData] = useState({ stores: [], page: { content: [], page: 0, size: 20, totalElements: 0, totalPages: 0 } });
  const [batchesPage, setBatchesPage] = useState({ content: [], page: 0, size: 20, totalElements: 0, totalPages: 0 });
  const [movPage, setMovPage] = useState({ content: [], page: 0, size: 20, totalElements: 0, totalPages: 0 });

  const [adjustingBatch, setAdjustingBatch] = useState(null);
  const [adjustForm, setAdjustForm] = useState({ movementType: 'DAMAGE', qty: 1, remarks: '' });

  useEffect(() => {
    getStoreLocations({ activeOnly: true })
      .then(({ data }) => setStores(data || []))
      .catch(() => setStores([]));
  }, []);

  const centralStore = stores.find(s => s.storeType === 'CENTRAL');

  const loadCurrentView = async (page = 0, size = 20) => {
    setBusy(true);
    setNotice(null);
    try {
      if (viewMode === 'total') {
        const { data } = await getTotalHospitalStock({ q: query, itemGroup, page, size });
        setTotalPage(data);
      } else if (viewMode === 'central') {
        const sid = centralStore?.id || '';
        const { data } = await getStoreWiseStock({ storeId: sid, q: query, itemGroup, page, size });
        setWardPage(data);
      } else if (viewMode === 'ward') {
        const { data } = await getStoreWiseStock({ storeId: selectedStoreId || undefined, q: query, itemGroup, page, size });
        setWardPage(data);
      } else if (viewMode === 'matrix') {
        const { data } = await getItemStoreMatrix({ q: query, itemGroup, page, size });
        setMatrixData(data);
      } else if (viewMode === 'batches') {
        const { data } = await getStoreBatches({
          storeId: selectedStoreId || undefined,
          itemGroup,
          q: query,
          inStockOnly,
          page,
          size
        });
        setBatchesPage(data);
      } else if (viewMode === 'movements') {
        const { data } = await getStoreMovements({
          storeId: selectedStoreId || undefined,
          q: query,
          page,
          size
        });
        setMovPage(data);
      }
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load stock view.') });
    } finally {
      setBusy(false);
    }
  };

  useEffect(() => {
    loadCurrentView(0, 20);
  }, [viewMode, selectedStoreId, itemGroup, inStockOnly, centralStore?.id]);

  const handleSearchSubmit = e => {
    e.preventDefault();
    loadCurrentView(0, 20);
  };

  const handleAdjustSubmit = async e => {
    e.preventDefault();
    if (!adjustingBatch) return;
    try {
      await adjustCentralStoreStock({
        batchId: adjustingBatch.id,
        movementType: adjustForm.movementType,
        qty: Number(adjustForm.qty),
        remarks: adjustForm.remarks
      });
      setNotice({ type: 'success', text: `Stock updated for batch ${adjustingBatch.batchNo}.` });
      setAdjustingBatch(null);
      loadCurrentView(batchesPage.page, batchesPage.size);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Stock adjustment failed.') });
    }
  };

  return (
    <div>
      {notice && <div className={`notice ${notice.type}`} style={{ marginBottom: 12 }}>{notice.text}</div>}

      <div className="tabs" style={{ marginBottom: 12, flexWrap: 'wrap' }}>
        <button type="button" className={viewMode === 'total' ? 'selected' : ''} onClick={() => setViewMode('total')}>
          <Layers size={15} /> Total General Stock
        </button>
        <button type="button" className={viewMode === 'central' ? 'selected' : ''} onClick={() => setViewMode('central')}>
          <Package size={15} /> Central Store Stock
        </button>
        <button type="button" className={viewMode === 'ward' ? 'selected' : ''} onClick={() => setViewMode('ward')}>
          <Building2 size={15} /> Ward / Sub-Store Stock
        </button>
        <button type="button" className={viewMode === 'matrix' ? 'selected' : ''} onClick={() => setViewMode('matrix')}>
          <Grid3X3 size={15} /> Item × Ward Matrix
        </button>
        <button type="button" className={viewMode === 'batches' ? 'selected' : ''} onClick={() => setViewMode('batches')}>
          <SlidersHorizontal size={15} /> Batch &amp; Expiry
        </button>
        <button type="button" className={viewMode === 'movements' ? 'selected' : ''} onClick={() => setViewMode('movements')}>
          <History size={15} /> Bin Card Ledger
        </button>
      </div>

      <form className="card" style={{ padding: 14, marginBottom: 14 }} onSubmit={handleSearchSubmit}>
        <div className="form-grid" style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(190px, 1fr))', gap: 10, alignItems: 'end' }}>
          <div className="field">
            <label>Search Item / Code / Batch</label>
            <input value={query} onChange={e => setQuery(e.target.value)} placeholder="Gloves, Syringe, CONS-..." />
          </div>
          {(viewMode === 'ward' || viewMode === 'batches' || viewMode === 'movements') && (
            <div className="field">
              <label>Store / Ward</label>
              <select value={selectedStoreId} onChange={e => setSelectedStoreId(e.target.value)}>
                <option value="">All Stores &amp; Wards</option>
                {stores.map(s => (
                  <option key={s.id} value={s.id}>{s.storeName} ({s.storeType})</option>
                ))}
              </select>
            </div>
          )}
          {viewMode !== 'movements' && (
            <div className="field">
              <label>Item Group</label>
              <select value={itemGroup} onChange={e => setItemGroup(e.target.value)}>
                {ITEM_GROUPS.map(g => (
                  <option key={g || 'ALL'} value={g}>{g || 'All Item Groups'}</option>
                ))}
              </select>
            </div>
          )}
          {viewMode === 'batches' && (
            <div className="field" style={{ flexDirection: 'row', alignItems: 'center', gap: 8 }}>
              <input id="csInStockOnly" type="checkbox" checked={inStockOnly} onChange={e => setInStockOnly(e.target.checked)} style={{ width: 'auto' }} />
              <label htmlFor="csInStockOnly" style={{ margin: 0 }}>In-stock only</label>
            </div>
          )}
          <div className="form-actions" style={{ margin: 0 }}>
            <button type="submit" className="btn primary btn-sm" disabled={busy}>
              <Search size={14} /> {busy ? 'Loading...' : 'Filter'}
            </button>
          </div>
        </div>
      </form>

      {viewMode === 'total' && (
        <div className="card" style={{ padding: 14 }}>
          <h4 style={{ marginTop: 0 }}>Consolidated General Store Stock (Central Store + Wards &amp; Departments)</h4>
          <div className="table-wrap">
            <table className="store-fit-table">
              <thead>
                <tr>
                  <th>Code</th>
                  <th>Item Name</th>
                  <th>Group</th>
                  <th>UOM</th>
                  <th style={{ textAlign: 'right' }}>Central Store</th>
                  <th style={{ textAlign: 'right' }}>Wards / Depts</th>
                  <th style={{ textAlign: 'right' }}>Total Stock</th>
                  <th style={{ textAlign: 'right' }}>In-Transit</th>
                  <th style={{ textAlign: 'right' }}>Total Value</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                {(totalPage.content || []).map(r => (
                  <tr key={r.itemId}>
                    <td><b>{r.itemCode}</b></td>
                    <td>{r.itemName}</td>
                    <td><small>{r.itemGroup}</small></td>
                    <td>{r.uom}</td>
                    <td style={{ textAlign: 'right' }}>{r.centralQty}</td>
                    <td style={{ textAlign: 'right' }}>{Number(r.wardAndDeptQty || 0)}</td>
                    <td style={{ textAlign: 'right', fontWeight: 700 }}>{r.totalOnHandQty}</td>
                    <td style={{ textAlign: 'right', color: '#7c3aed' }}>{r.inTransitQty}</td>
                    <td style={{ textAlign: 'right' }}>₹ {formatMoney(r.totalPurchaseValue)}</td>
                    <td>
                      <span className={`badge ${r.stockStatus === 'OK' ? 'source-actual' : ''}`}>
                        {r.stockStatus}
                      </span>
                    </td>
                  </tr>
                ))}
                {(!totalPage.content || totalPage.content.length === 0) && (
                  <tr><td colSpan={10} className="empty">No stock items match your filter.</td></tr>
                )}
              </tbody>
            </table>
          </div>
          <PaginationBar
            page={(totalPage.page || 0) + 1}
            totalPages={Math.max(1, totalPage.totalPages || 1)}
            totalItems={totalPage.totalElements || 0}
            pageSize={totalPage.size || 20}
            onPageChange={p => loadCurrentView(p - 1, totalPage.size || 20)}
            onPageSizeChange={sz => loadCurrentView(0, sz)}
          />
        </div>
      )}

      {(viewMode === 'central' || viewMode === 'ward') && (
        <div className="card" style={{ padding: 14 }}>
          <h4 style={{ marginTop: 0 }}>
            {viewMode === 'central' ? 'Central Store Stock' : 'Ward & Department Sub-Store Stock (with Par Levels)'}
          </h4>
          <div className="table-wrap">
            <table className="store-fit-table">
              <thead>
                <tr>
                  <th>Store / Ward</th>
                  <th>Code</th>
                  <th>Item Name</th>
                  <th>UOM</th>
                  <th style={{ textAlign: 'right' }}>On Hand</th>
                  <th style={{ textAlign: 'right' }}>In-Transit</th>
                  <th style={{ textAlign: 'right' }}>Par (Min / Reorder / Max)</th>
                  <th>Par Status</th>
                  <th>Nearest Expiry</th>
                  <th style={{ textAlign: 'right' }}>Value (₹)</th>
                </tr>
              </thead>
              <tbody>
                {(wardPage.content || []).map(r => (
                  <tr key={`${r.storeLocationId}-${r.itemId}`}>
                    <td><b>{r.storeName}</b> <small>({r.storeType})</small></td>
                    <td>{r.itemCode}</td>
                    <td>{r.itemName}</td>
                    <td>{r.uom}</td>
                    <td style={{ textAlign: 'right', fontWeight: 700 }}>{r.onHandQty}</td>
                    <td style={{ textAlign: 'right', color: '#7c3aed' }}>{r.inTransitQty}</td>
                    <td style={{ textAlign: 'right' }}>
                      {r.minQty != null ? `${r.minQty} / ${r.reorderQty} / ${r.maxQty}` : '—'}
                    </td>
                    <td>
                      <span className={`badge ${r.parStatus === 'OK' ? 'source-actual' : ''}`}>
                        {r.parStatus}
                      </span>
                    </td>
                    <td>{r.nearestExpiry ? formatIsoToDdMmYyyy(r.nearestExpiry) : '—'}</td>
                    <td style={{ textAlign: 'right' }}>₹ {formatMoney(r.purchaseValue)}</td>
                  </tr>
                ))}
                {(!wardPage.content || wardPage.content.length === 0) && (
                  <tr><td colSpan={10} className="empty">No stock found for the selected store/ward.</td></tr>
                )}
              </tbody>
            </table>
          </div>
          <PaginationBar
            page={(wardPage.page || 0) + 1}
            totalPages={Math.max(1, wardPage.totalPages || 1)}
            totalItems={wardPage.totalElements || 0}
            pageSize={wardPage.size || 20}
            onPageChange={p => loadCurrentView(p - 1, wardPage.size || 20)}
            onPageSizeChange={sz => loadCurrentView(0, sz)}
          />
        </div>
      )}

      {viewMode === 'matrix' && (
        <div className="card" style={{ padding: 14 }}>
          <h4 style={{ marginTop: 0 }}>Item × Store / Ward Distribution Matrix</h4>
          <div className="table-wrap">
            <table className="store-fit-table">
              <thead>
                <tr>
                  <th>Code</th>
                  <th>Item Name</th>
                  <th>UOM</th>
                  {(matrixData.stores || []).map(st => (
                    <th key={st.id} style={{ textAlign: 'right' }}>{st.storeName}</th>
                  ))}
                  <th style={{ textAlign: 'right' }}>Total</th>
                  <th style={{ textAlign: 'right' }}>In-Transit</th>
                </tr>
              </thead>
              <tbody>
                {(matrixData.page?.content || []).map(r => (
                  <tr key={r.itemId}>
                    <td><b>{r.itemCode}</b></td>
                    <td>{r.itemName}</td>
                    <td>{r.uom}</td>
                    {(matrixData.stores || []).map(st => {
                      const val = r.storeQuantities?.[st.storeCode] || 0;
                      return (
                        <td key={st.id} style={{ textAlign: 'right', fontWeight: val > 0 ? 600 : 400, color: val === 0 ? '#94a3b8' : '#0f172a' }}>
                          {val}
                        </td>
                      );
                    })}
                    <td style={{ textAlign: 'right', fontWeight: 700 }}>{r.totalQty}</td>
                    <td style={{ textAlign: 'right', color: '#7c3aed' }}>{r.inTransitQty}</td>
                  </tr>
                ))}
                {(!matrixData.page?.content || matrixData.page.content.length === 0) && (
                  <tr><td colSpan={(matrixData.stores?.length || 0) + 5} className="empty">No items found.</td></tr>
                )}
              </tbody>
            </table>
          </div>
          <PaginationBar
            page={(matrixData.page?.page || 0) + 1}
            totalPages={Math.max(1, matrixData.page?.totalPages || 1)}
            totalItems={matrixData.page?.totalElements || 0}
            pageSize={matrixData.page?.size || 20}
            onPageChange={p => loadCurrentView(p - 1, matrixData.page?.size || 20)}
            onPageSizeChange={sz => loadCurrentView(0, sz)}
          />
        </div>
      )}

      {viewMode === 'batches' && (
        <div className="card" style={{ padding: 14 }}>
          <h4 style={{ marginTop: 0 }}>Batch-Level Stock &amp; Adjustments</h4>
          <div className="table-wrap">
            <table className="store-fit-table">
              <thead>
                <tr>
                  <th>Store</th>
                  <th>Item</th>
                  <th>Batch No</th>
                  <th>Expiry</th>
                  <th style={{ textAlign: 'right' }}>Available</th>
                  <th style={{ textAlign: 'right' }}>Purchase Rate</th>
                  <th style={{ textAlign: 'right' }}>MRP</th>
                  <th>GRN / Ref</th>
                  {canAdjust && <th>Adjust</th>}
                </tr>
              </thead>
              <tbody>
                {(batchesPage.content || []).map(b => (
                  <tr key={b.id}>
                    <td>{b.storeName}</td>
                    <td><b>{b.itemName}</b> <small>({b.itemCode})</small></td>
                    <td>{b.batchNo}</td>
                    <td style={{ color: b.expired ? '#dc2626' : b.nearExpiry ? '#d97706' : '#0f172a' }}>
                      {b.expiryDate ? formatIsoToDdMmYyyy(b.expiryDate) : 'Non-expiring'}
                      {b.expired ? ' (EXPIRED)' : b.nearExpiry ? ' (SOON)' : ''}
                    </td>
                    <td style={{ textAlign: 'right', fontWeight: 700 }}>{b.availableQty} {b.uom}</td>
                    <td style={{ textAlign: 'right' }}>₹ {formatMoney(b.purchaseRate)}</td>
                    <td style={{ textAlign: 'right' }}>₹ {formatMoney(b.mrp)}</td>
                    <td>{b.grnNo || '—'}</td>
                    {canAdjust && (
                      <td>
                        <button
                          type="button"
                          className="btn light btn-sm"
                          onClick={() => {
                            setAdjustingBatch(b);
                            setAdjustForm({ movementType: b.expired ? 'EXPIRED_WRITEOFF' : 'DAMAGE', qty: 1, remarks: '' });
                          }}
                        >
                          Adjust
                        </button>
                      </td>
                    )}
                  </tr>
                ))}
                {(!batchesPage.content || batchesPage.content.length === 0) && (
                  <tr><td colSpan={canAdjust ? 9 : 8} className="empty">No batches found.</td></tr>
                )}
              </tbody>
            </table>
          </div>
          <PaginationBar
            page={(batchesPage.page || 0) + 1}
            totalPages={Math.max(1, batchesPage.totalPages || 1)}
            totalItems={batchesPage.totalElements || 0}
            pageSize={batchesPage.size || 20}
            onPageChange={p => loadCurrentView(p - 1, batchesPage.size || 20)}
            onPageSizeChange={sz => loadCurrentView(0, sz)}
          />
        </div>
      )}

      {viewMode === 'movements' && (
        <div className="card" style={{ padding: 14 }}>
          <h4 style={{ marginTop: 0 }}>Bin Card / Stock Movement Ledger</h4>
          <div className="table-wrap">
            <table className="store-fit-table">
              <thead>
                <tr>
                  <th>Date/Time</th>
                  <th>Store</th>
                  <th>Item</th>
                  <th>Batch</th>
                  <th>Type</th>
                  <th style={{ textAlign: 'right' }}>Qty Change</th>
                  <th style={{ textAlign: 'right' }}>Balance</th>
                  <th>Ref / Counterparty</th>
                  <th>By</th>
                </tr>
              </thead>
              <tbody>
                {(movPage.content || []).map(m => (
                  <tr key={m.id}>
                    <td>{formatDateTime(null, m.movedAt)}</td>
                    <td>{m.storeName}</td>
                    <td><b>{m.itemName}</b> <small>({m.itemCode})</small></td>
                    <td>{m.batchNo}</td>
                    <td><span className="badge">{m.movementType}</span></td>
                    <td style={{ textAlign: 'right', fontWeight: 700, color: m.qtyChange >= 0 ? '#059669' : '#dc2626' }}>
                      {m.qtyChange >= 0 ? `+${m.qtyChange}` : m.qtyChange}
                    </td>
                    <td style={{ textAlign: 'right' }}>{m.balanceAfter}</td>
                    <td>{m.referenceCode || '—'}{m.counterpartyStoreName ? ` · ${m.counterpartyStoreName}` : ''}</td>
                    <td>{m.movedBy}</td>
                  </tr>
                ))}
                {(!movPage.content || movPage.content.length === 0) && (
                  <tr><td colSpan={9} className="empty">No stock movements logged yet.</td></tr>
                )}
              </tbody>
            </table>
          </div>
          <PaginationBar
            page={(movPage.page || 0) + 1}
            totalPages={Math.max(1, movPage.totalPages || 1)}
            totalItems={movPage.totalElements || 0}
            pageSize={movPage.size || 20}
            onPageChange={p => loadCurrentView(p - 1, movPage.size || 20)}
            onPageSizeChange={sz => loadCurrentView(0, sz)}
          />
        </div>
      )}

      {adjustingBatch && (
        <div style={{ position: 'fixed', inset: 0, background: 'rgba(15,23,42,0.55)', display: 'grid', placeItems: 'center', zIndex: 9999, padding: 16 }}>
          <form className="card" style={{ width: '100%', maxWidth: 420, padding: 20 }} onSubmit={handleAdjustSubmit}>
            <h3 style={{ marginTop: 0 }}>Adjust Batch Stock</h3>
            <p style={{ fontSize: 13, color: '#475569' }}>
              {adjustingBatch.storeName} · <b>{adjustingBatch.itemName}</b> ({adjustingBatch.batchNo}) — Avail: {adjustingBatch.availableQty}
            </p>
            <div className="field" style={{ marginBottom: 10 }}>
              <label>Adjustment Type</label>
              <select value={adjustForm.movementType} onChange={e => setAdjustForm(f => ({ ...f, movementType: e.target.value }))}>
                <option value="DAMAGE">Damage Write-off (-)</option>
                <option value="EXPIRED_WRITEOFF">Expired Write-off (-)</option>
                <option value="ADJUSTMENT_OUT">Audit Shortage (-)</option>
                <option value="ADJUSTMENT_IN">Audit Surplus (+)</option>
              </select>
            </div>
            <div className="field" style={{ marginBottom: 10 }}>
              <label>Quantity</label>
              <input type="number" min={1} required value={adjustForm.qty} onChange={e => setAdjustForm(f => ({ ...f, qty: e.target.value }))} />
            </div>
            <div className="field" style={{ marginBottom: 14 }}>
              <label>Remarks</label>
              <input value={adjustForm.remarks} onChange={e => setAdjustForm(f => ({ ...f, remarks: e.target.value }))} placeholder="Reason for adjustment" />
            </div>
            <div className="form-actions">
              <button type="button" className="btn light" onClick={() => setAdjustingBatch(null)}>Cancel</button>
              <button type="submit" className="btn primary">Save Adjustment</button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
}
