import React, { useEffect, useState } from 'react';
import { createQuickPharmacyMedicine } from './api';
import { extractErrorMessage } from './opUtils';

const CATEGORIES = ['TABLET', 'CAPSULE', 'INJECTION', 'SYRUP', 'IV_FLUID', 'OINTMENT', 'DROPS', 'SURGICAL'];
const SCHEDULES = ['OTC', 'H', 'H1', 'X'];
const UNITS = ['TAB', 'CAP', 'VIAL', 'AMP', 'BOTTLE', 'TUBE', 'SACHET', 'UNIT'];

export default function QuickPharmacyMedicineModal({
  open,
  initialName = '',
  targetLabel = 'Form',
  onCreated,
  onClose
}) {
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [form, setForm] = useState({
    itemCode: '',
    name: initialName || '',
    genericName: '',
    category: 'TABLET',
    manufacturer: '',
    hsnCode: '3004',
    gstPercent: '5.00',
    scheduleType: 'OTC',
    unitName: 'TAB',
    mrp: '',
    defaultSaleRate: ''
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
      const { data } = await createQuickPharmacyMedicine({
        itemCode: form.itemCode.trim() || null,
        name: form.name.trim(),
        genericName: form.genericName.trim() || null,
        category: form.category || 'TABLET',
        manufacturer: form.manufacturer.trim() || null,
        hsnCode: form.hsnCode.trim() || '3004',
        gstPercent: form.gstPercent !== '' ? Number(form.gstPercent) : 5,
        scheduleType: form.scheduleType || 'OTC',
        unitName: form.unitName || 'TAB',
        mrp: form.mrp !== '' ? Number(form.mrp) : 0,
        defaultSaleRate: form.defaultSaleRate !== '' ? Number(form.defaultSaleRate) : (form.mrp !== '' ? Number(form.mrp) : 0)
      });
      onCreated?.(data);
      onClose?.();
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to create medicine.'));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div style={{ position: 'fixed', inset: 0, background: 'rgba(15,23,42,0.55)', display: 'grid', placeItems: 'center', zIndex: 9999, padding: 16 }}>
      <form className="card" style={{ width: '100%', maxWidth: 620, padding: 20 }} onSubmit={handleSubmit}>
        <h3 style={{ margin: '0 0 4px 0' }}>Add New Medicine to Catalogue</h3>
        <p style={{ fontSize: 13, color: '#475569', marginTop: 0 }}>
          Creates the medicine in Medicine Master (code auto-generated if blank) and selects it right in {targetLabel}.
        </p>

        {error && <div className="notice error" style={{ marginBottom: 10 }}>{error}</div>}

        <div className="form-grid" style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(175px, 1fr))', gap: 10, marginBottom: 14 }}>
          <div className="field">
            <label>Medicine / Brand Name *</label>
            <input required value={form.name} onChange={e => setForm(f => ({ ...f, name: e.target.value }))} placeholder="e.g., Dolo 650" />
          </div>
          <div className="field">
            <label>Item Code (Optional)</label>
            <input value={form.itemCode} onChange={e => setForm(f => ({ ...f, itemCode: e.target.value }))} placeholder="Auto MED-CUST-..." />
          </div>
          <div className="field">
            <label>Generic Composition</label>
            <input value={form.genericName} onChange={e => setForm(f => ({ ...f, genericName: e.target.value }))} placeholder="e.g., Paracetamol 650mg" />
          </div>
          <div className="field">
            <label>Category</label>
            <select value={form.category} onChange={e => setForm(f => ({ ...f, category: e.target.value }))}>
              {CATEGORIES.map(c => <option key={c} value={c}>{c}</option>)}
            </select>
          </div>
          <div className="field">
            <label>Unit</label>
            <select value={form.unitName} onChange={e => setForm(f => ({ ...f, unitName: e.target.value }))}>
              {UNITS.map(u => <option key={u} value={u}>{u}</option>)}
            </select>
          </div>
          <div className="field">
            <label>Schedule</label>
            <select value={form.scheduleType} onChange={e => setForm(f => ({ ...f, scheduleType: e.target.value }))}>
              {SCHEDULES.map(s => <option key={s} value={s}>{s}</option>)}
            </select>
          </div>
          <div className="field">
            <label>GST %</label>
            <input type="number" step="0.01" min={0} value={form.gstPercent} onChange={e => setForm(f => ({ ...f, gstPercent: e.target.value }))} />
          </div>
          <div className="field">
            <label>MRP (₹)</label>
            <input type="number" step="0.01" min={0} value={form.mrp} onChange={e => setForm(f => ({ ...f, mrp: e.target.value }))} placeholder="0.00" />
          </div>
          <div className="field">
            <label>Default Sale Rate (₹)</label>
            <input type="number" step="0.01" min={0} value={form.defaultSaleRate} onChange={e => setForm(f => ({ ...f, defaultSaleRate: e.target.value }))} placeholder="Same as MRP if blank" />
          </div>
        </div>
        <div className="form-actions">
          <button type="button" className="btn light" onClick={onClose}>Cancel</button>
          <button type="submit" className="btn primary" disabled={busy}>
            {busy ? 'Creating...' : 'Create & Add Medicine'}
          </button>
        </div>
      </form>
    </div>
  );
}
