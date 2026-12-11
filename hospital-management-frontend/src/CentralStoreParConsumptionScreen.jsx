import React, { useEffect, useState } from 'react';
import { Sliders } from 'lucide-react';
import {
  getStoreItemOptions,
  getStoreLocations,
  getStoreParLevels,
  upsertStoreParLevel
} from './api';
import { useAuth } from './AuthContext';
import SuggestionSelectInput from './SuggestionSelectInput';
import { extractErrorMessage } from './opUtils';

export default function CentralStoreParConsumptionScreen({ fixedStoreId = null }) {
  const { hasAnyPermission } = useAuth();
  const canEditPar = hasAnyPermission('STORE_MASTER', 'STORE_ISSUE');

  const [stores, setStores] = useState([]);
  const [items, setItems] = useState([]);
  const [notice, setNotice] = useState(null);
  const [busy, setBusy] = useState(false);

  const [selectedStoreId, setSelectedStoreId] = useState(fixedStoreId ? String(fixedStoreId) : '');
  const [parList, setParList] = useState([]);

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

  useEffect(() => {
    loadPar();
  }, [selectedStoreId]);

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

      <div className="tabs" style={{ marginBottom: 12, flexWrap: 'wrap' }}>
        <button type="button" className="selected">
          <Sliders size={15} /> Ward &amp; Dept Par Levels (Min / Reorder / Max)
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
              <table className="store-fit-table">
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
    </div>
  );
}
