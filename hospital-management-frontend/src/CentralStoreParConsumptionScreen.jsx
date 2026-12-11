import React, { useEffect, useState } from 'react';
import { Activity, Sliders } from 'lucide-react';
import {
  getStoreItemOptions,
  getStoreLocations,
  getStoreParLevels,
  getWardConsumptions,
  recordWardConsumption,
  upsertStoreParLevel
} from './api';
import { useAuth } from './AuthContext';
import PaginationBar from './PaginationBar';
import SuggestionSelectInput from './SuggestionSelectInput';
import { extractErrorMessage, formatDateTime, formatMoney } from './opUtils';

export default function CentralStoreParConsumptionScreen({ fixedStoreId = null, sourceModule = 'STORE' }) {
  const { hasAnyPermission } = useAuth();
  const canEditPar = hasAnyPermission('STORE_MASTER', 'STORE_ISSUE');

  const [subTab, setSubTab] = useState('consume'); // consume | par
  const [stores, setStores] = useState([]);
  const [items, setItems] = useState([]);
  const [notice, setNotice] = useState(null);
  const [busy, setBusy] = useState(false);

  const [selectedStoreId, setSelectedStoreId] = useState(fixedStoreId ? String(fixedStoreId) : '');
  const [parList, setParList] = useState([]);
  const [consPage, setConsPage] = useState({ content: [], page: 0, size: 15, totalElements: 0, totalPages: 0 });

  // Consumption form
  const [consForm, setConsForm] = useState({
    itemId: '',
    itemLabel: '',
    qty: 1,
    consumptionMode: 'FLOOR_STOCK',
    ipid: '',
    postToIpBilling: true,
    remarks: ''
  });

  // Par form
  const [parForm, setParForm] = useState({
    storeLocationId: fixedStoreId ? String(fixedStoreId) : '',
    itemId: '',
    itemLabel: '',
    minQty: 10,
    reorderQty: 25,
    maxQty: 60
  });

  useEffect(() => {
    if (fixedStoreId) {
      setSelectedStoreId(String(fixedStoreId));
      setParForm(f => ({ ...f, storeLocationId: String(fixedStoreId) }));
    }
  }, [fixedStoreId]);

  useEffect(() => {
    Promise.all([getStoreLocations({ activeOnly: true }), getStoreItemOptions({})])
      .then(([locRes, itemRes]) => {
        const locs = locRes.data || [];
        setStores(locs);
        setItems(itemRes.data || []);
        const sub = locs.find(s => s.storeType === 'WARD') || locs.find(s => s.storeType !== 'CENTRAL');
        if (!fixedStoreId && sub && !selectedStoreId) {
          setSelectedStoreId(String(sub.id));
          setParForm(f => ({ ...f, storeLocationId: String(sub.id) }));
        }
      })
      .catch(() => {});
  }, []);

  const loadPar = async () => {
    try {
      const { data } = await getStoreParLevels({ storeId: selectedStoreId || undefined });
      setParList(data || []);
    } catch {}
  };

  const loadConsumptions = async (page = 0, size = consPage.size) => {
    try {
      const { data } = await getWardConsumptions({ storeId: selectedStoreId || undefined, page, size });
      setConsPage(data);
    } catch {}
  };

  useEffect(() => {
    loadPar();
    loadConsumptions(0, 15);
  }, [selectedStoreId]);

  const handleRecordConsumption = async e => {
    e.preventDefault();
    const storeId = fixedStoreId || selectedStoreId;
    if (!storeId || !consForm.itemId) {
      setNotice({ type: 'error', text: 'Select a Ward/Dept store and an item.' });
      return;
    }
    setBusy(true);
    setNotice(null);
    try {
      await recordWardConsumption({
        storeLocationId: Number(storeId),
        itemId: Number(consForm.itemId),
        qty: Number(consForm.qty),
        consumptionMode: consForm.consumptionMode,
        ipid: consForm.consumptionMode === 'PATIENT_BILLABLE' ? consForm.ipid.trim() : null,
        sourceModule,
        postToIpBilling: consForm.consumptionMode === 'PATIENT_BILLABLE' && consForm.postToIpBilling,
        remarks: consForm.remarks
      });
      setNotice({ type: 'success', text: 'Consumption logged and ward stock updated (FEFO).' });
      setConsForm(f => ({ ...f, itemId: '', itemLabel: '', qty: 1, remarks: '' }));
      loadConsumptions(0, consPage.size);
      loadPar();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to record consumption.') });
    } finally {
      setBusy(false);
    }
  };

  const handleSavePar = async e => {
    e.preventDefault();
    if (!parForm.storeLocationId || !parForm.itemId) {
      setNotice({ type: 'error', text: 'Select store and item for Par Level.' });
      return;
    }
    setBusy(true);
    setNotice(null);
    try {
      await upsertStoreParLevel({
        storeLocationId: Number(parForm.storeLocationId),
        itemId: Number(parForm.itemId),
        minQty: Number(parForm.minQty),
        reorderQty: Number(parForm.reorderQty),
        maxQty: Number(parForm.maxQty)
      });
      setNotice({ type: 'success', text: 'Ward Par Level saved.' });
      loadPar();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to save Par Level.') });
    } finally {
      setBusy(false);
    }
  };

  return (
    <div>
      {notice && <div className={`notice ${notice.type}`} style={{ marginBottom: 12 }}>{notice.text}</div>}

      <div className="tabs" style={{ marginBottom: 12 }}>
        <button type="button" className={subTab === 'consume' ? 'selected' : ''} onClick={() => setSubTab('consume')}>
          <Activity size={15} /> Ward Consumption Logging
        </button>
        <button type="button" className={subTab === 'par' ? 'selected' : ''} onClick={() => setSubTab('par')}>
          <Sliders size={15} /> Ward Par Levels (Min / Reorder / Max)
        </button>
      </div>

      {!fixedStoreId && (
        <div className="card" style={{ padding: 12, marginBottom: 12 }}>
          <div className="field" style={{ maxWidth: 320 }}>
            <label>Filter by Ward / Department Store</label>
            <select value={selectedStoreId} onChange={e => setSelectedStoreId(e.target.value)}>
              <option value="">All Stores &amp; Wards</option>
              {stores.filter(s => s.storeType !== 'CENTRAL').map(s => (
                <option key={s.id} value={s.id}>{s.storeName} ({s.storeType})</option>
              ))}
            </select>
          </div>
        </div>
      )}

      {subTab === 'consume' && (
        <>
          <form className="card" style={{ padding: 16, marginBottom: 16 }} onSubmit={handleRecordConsumption}>
            <h4 style={{ marginTop: 0 }}>Record Ward / Dept Stock Usage</h4>
            <div className="form-grid" style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(190px, 1fr))', gap: 10 }}>
              <div className="field">
                <label>Item *</label>
                <SuggestionSelectInput
                  options={items}
                  value={consForm.itemLabel}
                  onChange={val => setConsForm(f => ({ ...f, itemLabel: val, itemId: '' }))}
                  onSelect={item => setConsForm(f => ({
                    ...f,
                    itemId: item.id,
                    itemLabel: `${item.itemCode} - ${item.name} (${item.uom})`,
                    consumptionMode: item.isBillable && f.ipid ? 'PATIENT_BILLABLE' : f.consumptionMode
                  }))}
                  getOptionKey={it => it.id}
                  getSearchText={it => `${it.itemCode || ''} ${it.name || ''} ${it.genericOrSpec || ''} ${it.itemGroup || ''}`}
                  renderPrimary={it => `${it.name} (${it.itemCode})`}
                  renderSecondary={it => `${it.itemGroup} · ${it.uom}`}
                  placeholder="Search item..."
                  minChars={1}
                  clearOnSelect={false}
                />
              </div>
              <div className="field">
                <label>Quantity *</label>
                <input type="number" min={1} required value={consForm.qty} onChange={e => setConsForm(f => ({ ...f, qty: e.target.value }))} />
              </div>
              <div className="field">
                <label>Usage Mode</label>
                <select value={consForm.consumptionMode} onChange={e => setConsForm(f => ({ ...f, consumptionMode: e.target.value }))}>
                  <option value="FLOOR_STOCK">Floor Stock (Ward Cost Center)</option>
                  <option value="PATIENT_BILLABLE">Patient Billable (IPID)</option>
                </select>
              </div>
              {consForm.consumptionMode === 'PATIENT_BILLABLE' && (
                <>
                  <div className="field">
                    <label>Patient IPID *</label>
                    <input required value={consForm.ipid} onChange={e => setConsForm(f => ({ ...f, ipid: e.target.value }))} placeholder="IP-20261211001" />
                  </div>
                  <div className="field" style={{ flexDirection: 'row', alignItems: 'center', gap: 8, paddingTop: 20 }}>
                    <input
                      id="csPostIp"
                      type="checkbox"
                      checked={consForm.postToIpBilling}
                      onChange={e => setConsForm(f => ({ ...f, postToIpBilling: e.target.checked }))}
                      style={{ width: 'auto' }}
                    />
                    <label htmlFor="csPostIp" style={{ margin: 0 }}>Auto-post to IP Billing</label>
                  </div>
                </>
              )}
              <div className="field">
                <label>Remarks</label>
                <input value={consForm.remarks} onChange={e => setConsForm(f => ({ ...f, remarks: e.target.value }))} placeholder="Shift dressing / procedure" />
              </div>
            </div>
            <div className="form-actions" style={{ marginTop: 12 }}>
              <button type="submit" className="btn primary" disabled={busy}>
                {busy ? 'Recording...' : 'Record Consumption'}
              </button>
            </div>
          </form>

          <div className="card" style={{ padding: 14 }}>
            <h4 style={{ marginTop: 0 }}>Consumption History</h4>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Ref No</th>
                    <th>Date/Time</th>
                    <th>Store / Ward</th>
                    <th>Item</th>
                    <th>Batch</th>
                    <th style={{ textAlign: 'right' }}>Qty</th>
                    <th style={{ textAlign: 'right' }}>Cost (₹)</th>
                    <th>Mode / IPID</th>
                    <th>By</th>
                  </tr>
                </thead>
                <tbody>
                  {(consPage.content || []).map(c => (
                    <tr key={c.id}>
                      <td><b>{c.consumptionNo}</b></td>
                      <td>{formatDateTime(null, c.consumedAt)}</td>
                      <td>{c.storeName}</td>
                      <td>{c.itemName}</td>
                      <td>{c.batchNo}</td>
                      <td style={{ textAlign: 'right' }}>{c.qty} {c.uom}</td>
                      <td style={{ textAlign: 'right' }}>₹ {formatMoney(c.totalCost)}</td>
                      <td>
                        <span className="badge">{c.consumptionMode}</span>
                        {c.ipid && <small style={{ marginLeft: 6 }}>{c.ipid}{c.billedChargeId ? ' (Billed)' : ''}</small>}
                      </td>
                      <td>{c.consumedBy}</td>
                    </tr>
                  ))}
                  {(!consPage.content || consPage.content.length === 0) && (
                    <tr><td colSpan={9} className="empty">No consumption entries logged yet.</td></tr>
                  )}
                </tbody>
              </table>
            </div>
            <PaginationBar
              page={(consPage.page || 0) + 1}
              totalPages={Math.max(1, consPage.totalPages || 1)}
              totalItems={consPage.totalElements || 0}
              pageSize={consPage.size || 15}
              onPageChange={p => loadConsumptions(p - 1, consPage.size || 15)}
              onPageSizeChange={sz => loadConsumptions(0, sz)}
            />
          </div>
        </>
      )}

      {subTab === 'par' && (
        <>
          {canEditPar && (
            <form className="card" style={{ padding: 16, marginBottom: 16 }} onSubmit={handleSavePar}>
              <h4 style={{ marginTop: 0 }}>Configure Ward / Dept Par Level</h4>
              <div className="form-grid" style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(170px, 1fr))', gap: 10 }}>
                <div className="field">
                  <label>Store / Ward *</label>
                  <select value={parForm.storeLocationId} onChange={e => setParForm(f => ({ ...f, storeLocationId: e.target.value }))} required>
                    <option value="">Select Store</option>
                    {stores.filter(s => s.storeType !== 'CENTRAL').map(s => (
                      <option key={s.id} value={s.id}>{s.storeName}</option>
                    ))}
                  </select>
                </div>
                <div className="field">
                  <label>Item *</label>
                  <SuggestionSelectInput
                    options={items}
                    value={parForm.itemLabel}
                    onChange={val => setParForm(f => ({ ...f, itemLabel: val, itemId: '' }))}
                    onSelect={item => setParForm(f => ({ ...f, itemId: item.id, itemLabel: `${item.itemCode} - ${item.name}` }))}
                    getOptionKey={it => it.id}
                    getSearchText={it => `${it.itemCode || ''} ${it.name || ''} ${it.genericOrSpec || ''} ${it.itemGroup || ''}`}
                    renderPrimary={it => `${it.name} (${it.itemCode})`}
                    renderSecondary={it => `${it.itemGroup} · ${it.uom}`}
                    placeholder="Search item..."
                    minChars={1}
                    clearOnSelect={false}
                  />
                </div>
                <div className="field">
                  <label>Min Qty</label>
                  <input type="number" min={0} required value={parForm.minQty} onChange={e => setParForm(f => ({ ...f, minQty: e.target.value }))} />
                </div>
                <div className="field">
                  <label>Reorder Point</label>
                  <input type="number" min={1} required value={parForm.reorderQty} onChange={e => setParForm(f => ({ ...f, reorderQty: e.target.value }))} />
                </div>
                <div className="field">
                  <label>Max Qty</label>
                  <input type="number" min={1} required value={parForm.maxQty} onChange={e => setParForm(f => ({ ...f, maxQty: e.target.value }))} />
                </div>
              </div>
              <div className="form-actions" style={{ marginTop: 12 }}>
                <button type="submit" className="btn primary" disabled={busy}>Save Par Level</button>
              </div>
            </form>
          )}

          <div className="card" style={{ padding: 14 }}>
            <h4 style={{ marginTop: 0 }}>Configured Par Levels &amp; Replenishment Status</h4>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Ward / Store</th>
                    <th>Item</th>
                    <th style={{ textAlign: 'right' }}>Current Stock</th>
                    <th style={{ textAlign: 'right' }}>Min</th>
                    <th style={{ textAlign: 'right' }}>Reorder</th>
                    <th style={{ textAlign: 'right' }}>Max</th>
                    <th style={{ textAlign: 'right' }}>Suggested Indent</th>
                    <th>Status</th>
                  </tr>
                </thead>
                <tbody>
                  {parList.map(p => (
                    <tr key={p.id}>
                      <td><b>{p.storeName}</b></td>
                      <td>{p.itemName} <small>({p.uom})</small></td>
                      <td style={{ textAlign: 'right', fontWeight: 700 }}>{p.currentQty}</td>
                      <td style={{ textAlign: 'right' }}>{p.minQty}</td>
                      <td style={{ textAlign: 'right' }}>{p.reorderQty}</td>
                      <td style={{ textAlign: 'right' }}>{p.maxQty}</td>
                      <td style={{ textAlign: 'right', color: '#0f766e', fontWeight: 600 }}>{p.suggestedIndentQty}</td>
                      <td><span className={`badge ${p.parStatus === 'OK' ? 'source-actual' : ''}`}>{p.parStatus}</span></td>
                    </tr>
                  ))}
                  {parList.length === 0 && (
                    <tr><td colSpan={8} className="empty">No par levels configured yet.</td></tr>
                  )}
                </tbody>
              </table>
            </div>
          </div>
        </>
      )}
    </div>
  );
}
