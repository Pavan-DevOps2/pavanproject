import React, { useEffect, useState } from 'react';
import { createCustomStoreItem } from './api';
import { extractErrorMessage } from './opUtils';

export default function QuickStoreItemModal({
  open,
  initialName = '',
  targetLabel = 'Form',
  onCreated,
  onClose,
  onOpenMaster = null
}) {
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [form, setForm] = useState({
    itemCode: '',
    name: initialName || '',
    genericOrSpec: '',
    itemGroup: 'CUSTOM_GENERAL',
    uom: 'NOS',
    purchaseRate: '',
    mrp: '',
    gstPercent: '12.00'
  });

  useEffect(() => {
    if (open) {
      setError('');
      setForm(f => ({ ...f, name: initialName || '', itemCode: '' }));
    }
  }, [open, initialName]);

  if (!open) return null;

  const handleSubmit = async e => {
    e.preventDefault();
    if (!form.name.trim()) return;
    setBusy(true);
    setError('');
    try {
      const { data } = await createCustomStoreItem({
        itemCode: form.itemCode.trim() || null,
        name: form.name.trim(),
        genericOrSpec: form.genericOrSpec.trim() || null,
        itemGroup: form.itemGroup || 'CUSTOM_GENERAL',
        uom: form.uom.trim() || 'NOS',
        purchaseRate: form.purchaseRate !== '' ? Number(form.purchaseRate) : 0,
        mrp: form.mrp !== '' ? Number(form.mrp) : 0,
        gstPercent: form.gstPercent !== '' ? Number(form.gstPercent) : 12
      });
      onCreated?.(data);
      onClose?.();
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to create general store item.'));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div style={{ position: 'fixed', inset: 0, background: 'rgba(15,23,42,0.55)', display: 'grid', placeItems: 'center', zIndex: 9999, padding: 16 }}>
      <form className="card" style={{ width: '100%', maxWidth: 560, padding: 20 }} onSubmit={handleSubmit}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 10, marginBottom: 6 }}>
          <h3 style={{ margin: 0 }}>Add New General Store Item</h3>
          {onOpenMaster && (
            <button
              type="button"
              className="btn light btn-sm"
              onClick={() => {
                onClose?.();
                onOpenMaster();
              }}
            >
              Open Item Master
            </button>
          )}
        </div>
        <p style={{ fontSize: 13, color: '#475569', marginTop: 0 }}>
          Creates a General Store item directly (code auto-generated if blank) and selects it right in {targetLabel}.
        </p>

        {error && <div className="notice error" style={{ marginBottom: 10 }}>{error}</div>}

        <div className="form-grid" style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(175px, 1fr))', gap: 10, marginBottom: 14 }}>
          <div className="field">
            <label>Item Name *</label>
            <input required value={form.name} onChange={e => setForm(f => ({ ...f, name: e.target.value }))} placeholder="e.g., Thermal Barcode Label Roll" />
          </div>
          <div className="field">
            <label>Code (Optional)</label>
            <input value={form.itemCode} onChange={e => setForm(f => ({ ...f, itemCode: e.target.value }))} placeholder="Auto GEN-CUST-..." />
          </div>
          <div className="field">
            <label>Item Group</label>
            <select value={form.itemGroup} onChange={e => setForm(f => ({ ...f, itemGroup: e.target.value }))}>
              <option value="CUSTOM_GENERAL">CUSTOM_GENERAL</option>
              <option value="STATIONERY_PRINTING">STATIONERY_PRINTING</option>
              <option value="HOUSEKEEPING">HOUSEKEEPING</option>
              <option value="SURGICAL_CONSUMABLE">SURGICAL_CONSUMABLE</option>
              <option value="LINEN_CSSD">LINEN_CSSD</option>
              <option value="LAB_REAGENT">LAB_REAGENT</option>
              <option value="RADIOLOGY_SUPPLY">RADIOLOGY_SUPPLY</option>
              <option value="IMPLANT">IMPLANT</option>
              <option value="GENERAL">GENERAL</option>
            </select>
          </div>
          <div className="field">
            <label>UOM</label>
            <input value={form.uom} onChange={e => setForm(f => ({ ...f, uom: e.target.value }))} placeholder="NOS / BOX / ROLL" />
          </div>
          <div className="field">
            <label>Specification</label>
            <input value={form.genericOrSpec} onChange={e => setForm(f => ({ ...f, genericOrSpec: e.target.value }))} placeholder="Size / make / details" />
          </div>
          <div className="field">
            <label>Purchase Rate (₹)</label>
            <input type="number" step="0.01" min={0} value={form.purchaseRate} onChange={e => setForm(f => ({ ...f, purchaseRate: e.target.value }))} />
          </div>
        </div>
        <div className="form-actions">
          <button type="button" className="btn light" onClick={onClose}>Cancel</button>
          <button type="submit" className="btn primary" disabled={busy}>
            {busy ? 'Creating...' : 'Create & Add Item'}
          </button>
        </div>
      </form>
    </div>
  );
}
