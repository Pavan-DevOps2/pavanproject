import React, { useEffect, useRef, useState } from 'react';
import { Edit3, Pill, Plus, RotateCcw, Save, Search, Truck } from 'lucide-react';
import {
  createPharmacyMedicine,
  createPharmacySupplier,
  getPharmacyMedicines,
  getPharmacySuppliers,
  togglePharmacyMedicineStatus,
  togglePharmacySupplierStatus,
  updatePharmacyMedicine,
  updatePharmacySupplier
} from './api';
import { useAuth } from './AuthContext';
import PaginationBar, { usePagination } from './PaginationBar';
import { extractErrorMessage, formatMoney, scrollElementIntoView } from './opUtils';

const CATEGORIES = ['TABLET', 'CAPSULE', 'INJECTION', 'SYRUP', 'IV_FLUID', 'OINTMENT', 'DROPS', 'SURGICAL'];
const SCHEDULES = ['OTC', 'H', 'H1', 'X'];
const UNITS = ['TAB', 'CAP', 'VIAL', 'AMP', 'BOTTLE', 'TUBE', 'SACHET', 'UNIT'];

const EMPTY_MED = {
  itemCode: '',
  name: '',
  genericName: '',
  category: 'TABLET',
  manufacturer: '',
  hsnCode: '3004',
  gstPercent: '5.00',
  scheduleType: 'OTC',
  unitName: 'TAB',
  packSize: 1,
  reorderLevel: 20,
  mrp: '',
  defaultSaleRate: ''
};

const EMPTY_SUPPLIER = {
  supplierCode: '',
  name: '',
  contactPerson: '',
  phone: '',
  email: '',
  gstin: '',
  drugLicenseNo: '',
  address: '',
  paymentTerms: '30 Days Credit'
};

export default function PharmacyMasterScreen() {
  const { hasPermission } = useAuth();
  const canEdit = hasPermission('PHARMACY_MASTER');

  const [subTab, setSubTab] = useState('medicines');
  const [notice, setNotice] = useState(null);

  const [meds, setMeds] = useState([]);
  const [medQuery, setMedQuery] = useState('');
  const [medCategory, setMedCategory] = useState('');
  const [editingMedId, setEditingMedId] = useState(null);
  const [medForm, setMedForm] = useState(EMPTY_MED);
  const [medBusy, setMedBusy] = useState(false);
  const medFormRef = useRef(null);

  const [suppliers, setSuppliers] = useState([]);
  const [supQuery, setSupQuery] = useState('');
  const [editingSupId, setEditingSupId] = useState(null);
  const [supForm, setSupForm] = useState(EMPTY_SUPPLIER);
  const [supBusy, setSupBusy] = useState(false);
  const supFormRef = useRef(null);
  const medsPag = usePagination(meds, 10);
  const supsPag = usePagination(suppliers, 10);

  const loadMedicines = async (q = medQuery, cat = medCategory) => {
    try {
      const res = await getPharmacyMedicines({ q, category: cat, activeOnly: false });
      setMeds(res.data || []);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load medicines.') });
    }
  };

  const loadSuppliers = async (q = supQuery) => {
    try {
      const res = await getPharmacySuppliers({ q, activeOnly: false });
      setSuppliers(res.data || []);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load suppliers.') });
    }
  };

  useEffect(() => {
    loadMedicines('', '');
    loadSuppliers('');
  }, []);

  const submitMed = async e => {
    e.preventDefault();
    setNotice(null);
    if (!medForm.itemCode.trim() || !medForm.name.trim()) {
      setNotice({ type: 'error', text: 'Item code and medicine name are required.' });
      return;
    }
    setMedBusy(true);
    try {
      const payload = {
        ...medForm,
        gstPercent: Number(medForm.gstPercent || 0),
        packSize: Number(medForm.packSize || 1),
        reorderLevel: Number(medForm.reorderLevel || 0),
        mrp: Number(medForm.mrp || 0),
        defaultSaleRate: Number(medForm.defaultSaleRate || medForm.mrp || 0)
      };
      if (editingMedId) {
        await updatePharmacyMedicine(editingMedId, payload);
        setNotice({ type: 'success', text: `Updated medicine ${medForm.name}.` });
      } else {
        await createPharmacyMedicine(payload);
        setNotice({ type: 'success', text: `Added medicine ${medForm.name} to catalogue.` });
      }
      setEditingMedId(null);
      setMedForm(EMPTY_MED);
      await loadMedicines();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to save medicine.') });
    } finally {
      setMedBusy(false);
    }
  };

  const startEditMed = m => {
    setEditingMedId(m.id);
    setMedForm({
      itemCode: m.itemCode || '',
      name: m.name || '',
      genericName: m.genericName || '',
      category: m.category || 'TABLET',
      manufacturer: m.manufacturer || '',
      hsnCode: m.hsnCode || '',
      gstPercent: m.gstPercent ?? '5.00',
      scheduleType: m.scheduleType || 'OTC',
      unitName: m.unitName || 'TAB',
      packSize: m.packSize ?? 1,
      reorderLevel: m.reorderLevel ?? 20,
      mrp: m.mrp ?? '',
      defaultSaleRate: m.defaultSaleRate ?? ''
    });
    scrollElementIntoView(medFormRef.current);
  };

  const handleToggleMed = async m => {
    setNotice(null);
    try {
      await togglePharmacyMedicineStatus(m.id);
      await loadMedicines();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to update medicine status.') });
    }
  };

  const submitSupplier = async e => {
    e.preventDefault();
    setNotice(null);
    if (!supForm.supplierCode.trim() || !supForm.name.trim()) {
      setNotice({ type: 'error', text: 'Supplier code and supplier name are required.' });
      return;
    }
    setSupBusy(true);
    try {
      if (editingSupId) {
        await updatePharmacySupplier(editingSupId, supForm);
        setNotice({ type: 'success', text: `Updated supplier ${supForm.name}.` });
      } else {
        await createPharmacySupplier(supForm);
        setNotice({ type: 'success', text: `Added supplier ${supForm.name}.` });
      }
      setEditingSupId(null);
      setSupForm(EMPTY_SUPPLIER);
      await loadSuppliers();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to save supplier.') });
    } finally {
      setSupBusy(false);
    }
  };

  const startEditSup = s => {
    setEditingSupId(s.id);
    setSupForm({
      supplierCode: s.supplierCode || '',
      name: s.name || '',
      contactPerson: s.contactPerson || '',
      phone: s.phone || '',
      email: s.email || '',
      gstin: s.gstin || '',
      drugLicenseNo: s.drugLicenseNo || '',
      address: s.address || '',
      paymentTerms: s.paymentTerms || ''
    });
    scrollElementIntoView(supFormRef.current);
  };

  const handleToggleSup = async s => {
    setNotice(null);
    try {
      await togglePharmacySupplierStatus(s.id);
      await loadSuppliers();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to update supplier status.') });
    }
  };

  return (
    <div className="old-reg-stack">
      <div className="report-modes" style={{ gridTemplateColumns: 'repeat(2, minmax(0, 1fr))', marginBottom: 0 }}>
        <button
          type="button"
          className={`report-mode-card ${subTab === 'medicines' ? 'active' : ''}`}
          onClick={() => setSubTab('medicines')}
        >
          <div className="report-mode-icon"><Pill size={18} /></div>
          <div>
            <strong>Medicine Catalogue ({meds.length})</strong>
            <small>Drugs, generics, HSN/GST %, schedule, MRP &amp; reorder levels</small>
          </div>
        </button>
        <button
          type="button"
          className={`report-mode-card ${subTab === 'suppliers' ? 'active' : ''}`}
          onClick={() => setSubTab('suppliers')}
        >
          <div className="report-mode-icon"><Truck size={18} /></div>
          <div>
            <strong>Suppliers &amp; Distributors ({suppliers.length})</strong>
            <small>Vendors, GSTIN, drug license numbers &amp; credit terms</small>
          </div>
        </button>
      </div>

      {notice && <div className={`notice ${notice.type}`}>{notice.text}</div>}

      {subTab === 'medicines' && (
        <>
          {canEdit && (
            <form ref={medFormRef} className="card form-card" onSubmit={submitMed}>
              <div className="section-title" style={{ marginTop: 0 }}>
                <div className="section-icon"><Pill size={18} /></div>
                <div className="section-heading-row">
                  <div>
                    <h2>{editingMedId ? 'Edit Medicine' : 'Add Medicine to Catalogue'}</h2>
                    <p>Configure drug classification, GST rate, pack size, and reorder alerts.</p>
                  </div>
                  {editingMedId && (
                    <button
                      type="button"
                      className="btn light btn-sm"
                      onClick={() => {
                        setEditingMedId(null);
                        setMedForm(EMPTY_MED);
                      }}
                    >
                      <RotateCcw size={14} /> Cancel Edit
                    </button>
                  )}
                </div>
              </div>

              <div className="four-col-grid">
                <div className="field">
                  <label>Item Code <b>*</b></label>
                  <input
                    value={medForm.itemCode}
                    onChange={e => setMedForm(f => ({ ...f, itemCode: e.target.value }))}
                    placeholder="e.g. MED-PCM650"
                    required
                  />
                </div>
                <div className="field">
                  <label>Brand / Medicine Name <b>*</b></label>
                  <input
                    value={medForm.name}
                    onChange={e => setMedForm(f => ({ ...f, name: e.target.value }))}
                    placeholder="e.g. Dolo 650"
                    required
                  />
                </div>
                <div className="field">
                  <label>Generic Composition</label>
                  <input
                    value={medForm.genericName}
                    onChange={e => setMedForm(f => ({ ...f, genericName: e.target.value }))}
                    placeholder="e.g. Paracetamol 650mg"
                  />
                </div>
                <div className="field">
                  <label>Category <b>*</b></label>
                  <select
                    value={medForm.category}
                    onChange={e => setMedForm(f => ({ ...f, category: e.target.value }))}
                  >
                    {CATEGORIES.map(c => <option key={c} value={c}>{c}</option>)}
                  </select>
                </div>
                <div className="field">
                  <label>Manufacturer</label>
                  <input
                    value={medForm.manufacturer}
                    onChange={e => setMedForm(f => ({ ...f, manufacturer: e.target.value }))}
                    placeholder="e.g. Micro Labs"
                  />
                </div>
                <div className="field">
                  <label>HSN Code</label>
                  <input
                    value={medForm.hsnCode}
                    onChange={e => setMedForm(f => ({ ...f, hsnCode: e.target.value }))}
                  />
                </div>
                <div className="field">
                  <label>GST %</label>
                  <input
                    type="number"
                    step="0.01"
                    min="0"
                    value={medForm.gstPercent}
                    onChange={e => setMedForm(f => ({ ...f, gstPercent: e.target.value }))}
                  />
                </div>
                <div className="field">
                  <label>Schedule Type</label>
                  <select
                    value={medForm.scheduleType}
                    onChange={e => setMedForm(f => ({ ...f, scheduleType: e.target.value }))}
                  >
                    {SCHEDULES.map(s => <option key={s} value={s}>{s}</option>)}
                  </select>
                </div>
                <div className="field">
                  <label>Dispensing Unit</label>
                  <select
                    value={medForm.unitName}
                    onChange={e => setMedForm(f => ({ ...f, unitName: e.target.value }))}
                  >
                    {UNITS.map(u => <option key={u} value={u}>{u}</option>)}
                  </select>
                </div>
                <div className="field">
                  <label>Pack Size</label>
                  <input
                    type="number"
                    min="1"
                    value={medForm.packSize}
                    onChange={e => setMedForm(f => ({ ...f, packSize: e.target.value }))}
                  />
                </div>
                <div className="field">
                  <label>Reorder Alert Level</label>
                  <input
                    type="number"
                    min="0"
                    value={medForm.reorderLevel}
                    onChange={e => setMedForm(f => ({ ...f, reorderLevel: e.target.value }))}
                  />
                </div>
                <div className="field">
                  <label>MRP (per Unit)</label>
                  <input
                    type="number"
                    step="0.01"
                    min="0"
                    value={medForm.mrp}
                    onChange={e => setMedForm(f => ({ ...f, mrp: e.target.value }))}
                    placeholder="0.00"
                  />
                </div>
                <div className="field">
                  <label>Default Sale Rate (excl. GST)</label>
                  <input
                    type="number"
                    step="0.01"
                    min="0"
                    value={medForm.defaultSaleRate}
                    onChange={e => setMedForm(f => ({ ...f, defaultSaleRate: e.target.value }))}
                    placeholder="0.00"
                  />
                </div>
              </div>

              <div className="form-actions">
                <button type="submit" className="btn primary" disabled={medBusy}>
                  {editingMedId ? <Save size={15} /> : <Plus size={15} />}
                  {medBusy ? 'Saving...' : editingMedId ? 'Update Medicine' : 'Save Medicine'}
                </button>
              </div>
            </form>
          )}

          <div className="card search-card">
            <div className="section-title" style={{ marginTop: 0 }}>
              <div className="section-icon"><Pill size={18} /></div>
              <div>
                <h2>Medicine Master List ({meds.length})</h2>
                <p>Live available non-expired stock balances across all batches.</p>
              </div>
            </div>

            <div className="four-col-grid" style={{ marginBottom: 18 }}>
              <div className="field span-2">
                <label>Search Medicine</label>
                <input
                  value={medQuery}
                  onChange={e => setMedQuery(e.target.value)}
                  placeholder="Search item code, brand, generic or manufacturer..."
                />
              </div>
              <div className="field">
                <label>Category</label>
                <select value={medCategory} onChange={e => setMedCategory(e.target.value)}>
                  <option value="">All Categories</option>
                  {CATEGORIES.map(c => <option key={c} value={c}>{c}</option>)}
                </select>
              </div>
              <div className="field" style={{ display: 'flex', alignItems: 'flex-end' }}>
                <button
                  type="button"
                  className="btn primary"
                  style={{ width: '100%' }}
                  onClick={() => loadMedicines(medQuery, medCategory)}
                >
                  <Search size={14} /> Filter Medicines
                </button>
              </div>
            </div>

            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Item Code</th>
                    <th>Medicine &amp; Generic</th>
                    <th>Category</th>
                    <th>Sch</th>
                    <th>GST%</th>
                    <th>Sale Rate / MRP</th>
                    <th>Main Pharmacy Stock</th>
                    <th>Status</th>
                    {canEdit && <th>Actions</th>}
                  </tr>
                </thead>
                <tbody>
                  {meds.length === 0 ? (
                    <tr>
                      <td colSpan={canEdit ? 9 : 8} className="empty">No medicines matched the selected filter.</td>
                    </tr>
                  ) : medsPag.pagedItems.map(m => (
                    <tr key={m.id}>
                      <td><b>{m.itemCode}</b></td>
                      <td>
                        <b>{m.name}</b>
                        <small>{m.genericName || '-'}{m.manufacturer ? ` · ${m.manufacturer}` : ''}</small>
                      </td>
                      <td>{m.category}</td>
                      <td><span className="badge locked-badge">{m.scheduleType}</span></td>
                      <td>{Number(m.gstPercent || 0).toFixed(1)}%</td>
                      <td>₹{formatMoney(m.defaultSaleRate)} / ₹{formatMoney(m.mrp)}</td>
                      <td>
                        {m.lowStock ? (
                          <span className="badge" style={{ background: '#fee2e2', color: '#b91c1c' }}>
                            {m.totalAvailableQty} {m.unitName}
                          </span>
                        ) : (
                          <span className="badge source-actual">
                            {m.totalAvailableQty} {m.unitName}
                          </span>
                        )}
                      </td>
                      <td>
                        <span className={`badge ${m.active ? 'source-actual' : 'locked-badge'}`}>
                          {m.active ? 'ACTIVE' : 'INACTIVE'}
                        </span>
                      </td>
                      {canEdit && (
                        <td>
                          <div className="row-actions">
                            <button type="button" className="btn light btn-sm" onClick={() => startEditMed(m)}>
                              <Edit3 size={13} /> Edit
                            </button>
                            <button type="button" className="btn outline btn-sm" onClick={() => handleToggleMed(m)}>
                              {m.active ? 'Deactivate' : 'Activate'}
                            </button>
                          </div>
                        </td>
                      )}
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <PaginationBar {...medsPag.paginationProps} />
          </div>
        </>
      )}

      {subTab === 'suppliers' && (
        <>
          {canEdit && (
            <form ref={supFormRef} className="card form-card" onSubmit={submitSupplier}>
              <div className="section-title" style={{ marginTop: 0 }}>
                <div className="section-icon"><Truck size={18} /></div>
                <div className="section-heading-row">
                  <div>
                    <h2>{editingSupId ? 'Edit Supplier' : 'Add Pharmacy Supplier'}</h2>
                    <p>Maintain distributor contact details, GSTIN, and drug license compliance.</p>
                  </div>
                  {editingSupId && (
                    <button
                      type="button"
                      className="btn light btn-sm"
                      onClick={() => {
                        setEditingSupId(null);
                        setSupForm(EMPTY_SUPPLIER);
                      }}
                    >
                      <RotateCcw size={14} /> Cancel Edit
                    </button>
                  )}
                </div>
              </div>

              <div className="four-col-grid">
                <div className="field">
                  <label>Supplier Code <b>*</b></label>
                  <input
                    value={supForm.supplierCode}
                    onChange={e => setSupForm(f => ({ ...f, supplierCode: e.target.value }))}
                    placeholder="e.g. SUP-APOLLO"
                    required
                  />
                </div>
                <div className="field">
                  <label>Supplier Name <b>*</b></label>
                  <input
                    value={supForm.name}
                    onChange={e => setSupForm(f => ({ ...f, name: e.target.value }))}
                    placeholder="Distributor company name"
                    required
                  />
                </div>
                <div className="field">
                  <label>Contact Person</label>
                  <input
                    value={supForm.contactPerson}
                    onChange={e => setSupForm(f => ({ ...f, contactPerson: e.target.value }))}
                  />
                </div>
                <div className="field">
                  <label>Phone</label>
                  <input
                    value={supForm.phone}
                    onChange={e => setSupForm(f => ({ ...f, phone: e.target.value }))}
                  />
                </div>
                <div className="field">
                  <label>Email</label>
                  <input
                    type="email"
                    value={supForm.email}
                    onChange={e => setSupForm(f => ({ ...f, email: e.target.value }))}
                  />
                </div>
                <div className="field">
                  <label>GSTIN</label>
                  <input
                    value={supForm.gstin}
                    onChange={e => setSupForm(f => ({ ...f, gstin: e.target.value }))}
                  />
                </div>
                <div className="field">
                  <label>Drug License No</label>
                  <input
                    value={supForm.drugLicenseNo}
                    onChange={e => setSupForm(f => ({ ...f, drugLicenseNo: e.target.value }))}
                  />
                </div>
                <div className="field">
                  <label>Payment Terms</label>
                  <input
                    value={supForm.paymentTerms}
                    onChange={e => setSupForm(f => ({ ...f, paymentTerms: e.target.value }))}
                  />
                </div>
                <div className="field wide">
                  <label>Address</label>
                  <input
                    value={supForm.address}
                    onChange={e => setSupForm(f => ({ ...f, address: e.target.value }))}
                  />
                </div>
              </div>

              <div className="form-actions">
                <button type="submit" className="btn primary" disabled={supBusy}>
                  {editingSupId ? <Save size={15} /> : <Plus size={15} />}
                  {supBusy ? 'Saving...' : editingSupId ? 'Update Supplier' : 'Save Supplier'}
                </button>
              </div>
            </form>
          )}

          <div className="card search-card">
            <div className="section-title" style={{ marginTop: 0 }}>
              <div className="section-icon"><Truck size={18} /></div>
              <div>
                <h2>Supplier Directory ({suppliers.length})</h2>
                <p>Authorized pharmaceutical suppliers linked to GRN stock receipts.</p>
              </div>
            </div>

            <div className="searchbar" style={{ marginTop: 10 }}>
              <input
                value={supQuery}
                onChange={e => setSupQuery(e.target.value)}
                placeholder="Search supplier code, name, contact person, or phone..."
              />
              <button type="button" className="btn primary" onClick={() => loadSuppliers(supQuery)}>
                <Search size={14} /> Search
              </button>
            </div>

            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Code</th>
                    <th>Supplier Name</th>
                    <th>Contact</th>
                    <th>GSTIN / Drug License</th>
                    <th>Payment Terms</th>
                    <th>Status</th>
                    {canEdit && <th>Actions</th>}
                  </tr>
                </thead>
                <tbody>
                  {suppliers.length === 0 ? (
                    <tr>
                      <td colSpan={canEdit ? 7 : 6} className="empty">No suppliers found.</td>
                    </tr>
                  ) : supsPag.pagedItems.map(s => (
                    <tr key={s.id}>
                      <td><b>{s.supplierCode}</b></td>
                      <td>
                        <b>{s.name}</b>
                        <small>{s.address || '-'}</small>
                      </td>
                      <td>
                        {s.contactPerson || '-'}
                        <small>{s.phone || '-'}</small>
                      </td>
                      <td>
                        {s.gstin || '-'}
                        <small>{s.drugLicenseNo || '-'}</small>
                      </td>
                      <td>{s.paymentTerms || '-'}</td>
                      <td>
                        <span className={`badge ${s.active ? 'source-actual' : 'locked-badge'}`}>
                          {s.active ? 'ACTIVE' : 'INACTIVE'}
                        </span>
                      </td>
                      {canEdit && (
                        <td>
                          <div className="row-actions">
                            <button type="button" className="btn light btn-sm" onClick={() => startEditSup(s)}>
                              <Edit3 size={13} /> Edit
                            </button>
                            <button type="button" className="btn outline btn-sm" onClick={() => handleToggleSup(s)}>
                              {s.active ? 'Deactivate' : 'Activate'}
                            </button>
                          </div>
                        </td>
                      )}
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <PaginationBar {...supsPag.paginationProps} />
          </div>
        </>
      )}
    </div>
  );
}
