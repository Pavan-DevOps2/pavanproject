import React, { useEffect, useState } from 'react';
import { BarChart3, Building2, Download, Edit3, Package, Plus, RefreshCw, RotateCcw, Truck } from 'lucide-react';
import {
  createCustomStoreItem,
  createStoreItem,
  createStoreLocation,
  createStoreSupplier,
  getStoreAbcReport,
  getStoreExpiryReport,
  getStoreItems,
  getStoreLocations,
  getStorePurchaseRegister,
  getStoreSuppliers,
  getStoreWardConsumptionReport,
  syncWardStoreLocations,
  toggleStoreItemStatus,
  toggleStoreLocationStatus,
  toggleStoreSupplierStatus,
  updateStoreSupplier
} from './api';
import { useAuth } from './AuthContext';
import DateInput from './DateInput';
import PaginationBar from './PaginationBar';
import { exportTablePdf } from './pdfReportUtils';
import { extractErrorMessage, formatIsoToDdMmYyyy, formatMoney, getTodayIso } from './opUtils';

export function CentralStoreMastersScreen() {
  const { hasPermission } = useAuth();
  const canMaster = hasPermission('STORE_MASTER');

  const [subTab, setSubTab] = useState('items'); // items | suppliers | stores
  const [notice, setNotice] = useState(null);
  const [busy, setBusy] = useState(false);

  const [stores, setStores] = useState([]);
  const [suppliers, setSuppliers] = useState([]);
  const [supQuery, setSupQuery] = useState('');
  const [editingSupId, setEditingSupId] = useState(null);
  const [supForm, setSupForm] = useState({
    supplierCode: '',
    name: '',
    contactPerson: '',
    phone: '',
    email: '',
    gstin: '',
    address: '',
    paymentTerms: '30 Days Credit'
  });
  const [itemsPage, setItemsPage] = useState({ content: [], page: 0, size: 20, totalElements: 0, totalPages: 0 });
  const [itemQuery, setItemQuery] = useState('');

  const [locForm, setLocForm] = useState({
    storeCode: '',
    storeName: '',
    storeType: 'WARD',
    departmentName: '',
    allowDirectGrn: false,
    allowIndent: true
  });

  const [itemForm, setItemForm] = useState({
    itemCode: '',
    name: '',
    genericOrSpec: '',
    itemGroup: 'SURGICAL_CONSUMABLE',
    category: 'CONSUMABLE',
    uom: 'NOS',
    packSize: 1,
    gstPercent: '12.00',
    centralReorderLevel: 25,
    purchaseRate: '',
    mrp: '',
    saleRate: '',
    trackExpiry: true,
    isBillable: false
  });

  const loadStores = async () => {
    try {
      const { data } = await getStoreLocations({ activeOnly: false });
      setStores(data || []);
    } catch {}
  };

  const loadSuppliers = async (q = supQuery) => {
    try {
      const { data } = await getStoreSuppliers({ q, activeOnly: false });
      setSuppliers(data || []);
    } catch {}
  };

  const loadItems = async (page = 0, size = itemsPage.size) => {
    try {
      const { data } = await getStoreItems({ q: itemQuery, page, size });
      setItemsPage(data);
    } catch {}
  };

  useEffect(() => {
    loadStores();
    loadSuppliers('');
    loadItems(0, 20);
  }, []);

  const handleSyncWards = async () => {
    setBusy(true);
    try {
      const { data } = await syncWardStoreLocations();
      setNotice({ type: 'success', text: `Synced ward store locations (${(data || []).length} newly added).` });
      loadStores();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to sync ward locations.') });
    } finally {
      setBusy(false);
    }
  };

  const [customQuickMode, setCustomQuickMode] = useState(false);

  const handleQuickCustomCreate = async e => {
    e.preventDefault();
    setBusy(true);
    try {
      const { data } = await createCustomStoreItem({
        itemCode: itemForm.itemCode || null,
        name: itemForm.name,
        genericOrSpec: itemForm.genericOrSpec,
        itemGroup: itemForm.itemGroup || 'CUSTOM_GENERAL',
        uom: itemForm.uom || 'NOS',
        centralReorderLevel: Number(itemForm.centralReorderLevel || 10),
        purchaseRate: Number(itemForm.purchaseRate || 0),
        mrp: Number(itemForm.mrp || 0),
        gstPercent: Number(itemForm.gstPercent || 12)
      });
      setNotice({ type: 'success', text: `Custom general item ${data.itemCode} — ${data.name} created.` });
      setItemForm(f => ({ ...f, itemCode: '', name: '', genericOrSpec: '', purchaseRate: '', mrp: '', saleRate: '' }));
      setCustomQuickMode(false);
      loadItems(0, itemsPage.size);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to create custom general item.') });
    } finally {
      setBusy(false);
    }
  };

  const handleCreateStore = async e => {
    e.preventDefault();
    setBusy(true);
    try {
      await createStoreLocation(locForm);
      setNotice({ type: 'success', text: 'Store location created.' });
      setLocForm({ storeCode: '', storeName: '', storeType: 'WARD', departmentName: '', allowDirectGrn: false, allowIndent: true });
      loadStores();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to create store location.') });
    } finally {
      setBusy(false);
    }
  };

  const handleCreateItem = async e => {
    e.preventDefault();
    setBusy(true);
    try {
      await createStoreItem({
        ...itemForm,
        packSize: Number(itemForm.packSize || 1),
        gstPercent: Number(itemForm.gstPercent || 0),
        centralReorderLevel: Number(itemForm.centralReorderLevel || 0),
        purchaseRate: Number(itemForm.purchaseRate || 0),
        mrp: Number(itemForm.mrp || 0),
        saleRate: Number(itemForm.saleRate || itemForm.mrp || 0)
      });
      setNotice({ type: 'success', text: 'Store item created.' });
      setItemForm(f => ({ ...f, itemCode: '', name: '', genericOrSpec: '', purchaseRate: '', mrp: '', saleRate: '' }));
      loadItems(0, itemsPage.size);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to create store item.') });
    } finally {
      setBusy(false);
    }
  };

  return (
    <div>
      {notice && <div className={`notice ${notice.type}`} style={{ marginBottom: 12 }}>{notice.text}</div>}

      <div className="tabs" style={{ marginBottom: 12, flexWrap: 'wrap' }}>
        <button type="button" className={subTab === 'items' ? 'selected' : ''} onClick={() => setSubTab('items')}>
          <Package size={15} /> General Store Item Catalogue
        </button>
        <button type="button" className={subTab === 'suppliers' ? 'selected' : ''} onClick={() => setSubTab('suppliers')}>
          <Truck size={15} /> General Store Suppliers ({suppliers.length})
        </button>
        <button type="button" className={subTab === 'stores' ? 'selected' : ''} onClick={() => setSubTab('stores')}>
          <Building2 size={15} /> Store &amp; Dept Sub-Stores
        </button>
      </div>

      {subTab === 'items' && (
        <>
          {canMaster && (
            <form className="card" style={{ padding: 16, marginBottom: 16 }} onSubmit={customQuickMode ? handleQuickCustomCreate : handleCreateItem}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10, gap: 10, flexWrap: 'wrap' }}>
                <h4 style={{ margin: 0 }}>{customQuickMode ? 'Quick Create Custom General Item (Auto-Code)' : 'Add Central Store General Item'}</h4>
                <button
                  type="button"
                  className={`btn btn-sm ${customQuickMode ? 'primary' : 'light'}`}
                  onClick={() => {
                    setCustomQuickMode(m => !m);
                    setItemForm(f => ({ ...f, itemGroup: !customQuickMode ? 'CUSTOM_GENERAL' : 'SURGICAL_CONSUMABLE' }));
                  }}
                >
                  <Plus size={14} /> {customQuickMode ? 'Standard Code Entry' : 'Quick Custom Item Mode'}
                </button>
              </div>
              <div className="form-grid" style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(175px, 1fr))', gap: 10 }}>
                <div className="field">
                  <label>{customQuickMode ? 'Item Code (Auto if blank)' : 'Item Code *'}</label>
                  <input
                    required={!customQuickMode}
                    value={itemForm.itemCode}
                    onChange={e => setItemForm(f => ({ ...f, itemCode: e.target.value }))}
                    placeholder={customQuickMode ? 'Auto GEN-CUST-...' : 'GEN-... / STAT-...'}
                  />
                </div>
                <div className="field"><label>Item Name *</label><input required value={itemForm.name} onChange={e => setItemForm(f => ({ ...f, name: e.target.value }))} /></div>
                <div className="field">
                  <label>Item Group</label>
                  <select value={itemForm.itemGroup} onChange={e => setItemForm(f => ({ ...f, itemGroup: e.target.value }))}>
                    <option value="SURGICAL_CONSUMABLE">SURGICAL_CONSUMABLE</option>
                    <option value="IMPLANT">IMPLANT</option>
                    <option value="LAB_REAGENT">LAB_REAGENT</option>
                    <option value="RADIOLOGY_SUPPLY">RADIOLOGY_SUPPLY</option>
                    <option value="LINEN_CSSD">LINEN_CSSD</option>
                    <option value="STATIONERY_PRINTING">STATIONERY_PRINTING</option>
                    <option value="HOUSEKEEPING">HOUSEKEEPING</option>
                    <option value="CUSTOM_GENERAL">CUSTOM_GENERAL</option>
                    <option value="GENERAL">GENERAL</option>
                  </select>
                </div>
                <div className="field"><label>UOM</label><input value={itemForm.uom} onChange={e => setItemForm(f => ({ ...f, uom: e.target.value }))} /></div>
                <div className="field"><label>Purchase Rate (₹)</label><input type="number" step="0.01" value={itemForm.purchaseRate} onChange={e => setItemForm(f => ({ ...f, purchaseRate: e.target.value }))} /></div>
                <div className="field"><label>MRP (₹)</label><input type="number" step="0.01" value={itemForm.mrp} onChange={e => setItemForm(f => ({ ...f, mrp: e.target.value }))} /></div>
                <div className="field"><label>GST %</label><input type="number" step="0.01" value={itemForm.gstPercent} onChange={e => setItemForm(f => ({ ...f, gstPercent: e.target.value }))} /></div>
                <div className="field"><label>Central Reorder Level</label><input type="number" value={itemForm.centralReorderLevel} onChange={e => setItemForm(f => ({ ...f, centralReorderLevel: e.target.value }))} /></div>
                <div className="field" style={{ flexDirection: 'row', alignItems: 'center', gap: 8, paddingTop: 20 }}>
                  <input id="csBillable" type="checkbox" checked={itemForm.isBillable} onChange={e => setItemForm(f => ({ ...f, isBillable: e.target.checked }))} style={{ width: 'auto' }} />
                  <label htmlFor="csBillable" style={{ margin: 0 }}>Patient Billable</label>
                </div>
              </div>
              <div className="form-actions" style={{ marginTop: 12 }}>
                <button type="submit" className="btn primary" disabled={busy}>Save Item</button>
              </div>
            </form>
          )}

          <div className="card" style={{ padding: 14 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10, gap: 10, flexWrap: 'wrap' }}>
              <h4 style={{ margin: 0 }}>Store Item Catalogue</h4>
              <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                <input value={itemQuery} onChange={e => setItemQuery(e.target.value)} placeholder="Search code or name..." />
                <button type="button" className="btn light btn-sm" onClick={() => loadItems(0, itemsPage.size)}>Search</button>
              </div>
            </div>
            <div className="table-wrap">
              <table className="store-fit-table">
                <thead>
                  <tr>
                    <th>Code</th>
                    <th>Name</th>
                    <th>Group</th>
                    <th>UOM</th>
                    <th style={{ textAlign: 'right' }}>Purchase (₹)</th>
                    <th style={{ textAlign: 'right' }}>MRP (₹)</th>
                    <th style={{ textAlign: 'right' }}>Reorder</th>
                    <th>Billable</th>
                    <th>Status</th>
                    {canMaster && <th>Action</th>}
                  </tr>
                </thead>
                <tbody>
                  {(itemsPage.content || []).map(it => (
                    <tr key={it.id}>
                      <td><b>{it.itemCode}</b></td>
                      <td>{it.name}</td>
                      <td><small>{it.itemGroup}</small></td>
                      <td>{it.uom}</td>
                      <td style={{ textAlign: 'right' }}>₹ {formatMoney(it.purchaseRate)}</td>
                      <td style={{ textAlign: 'right' }}>₹ {formatMoney(it.mrp)}</td>
                      <td style={{ textAlign: 'right' }}>{it.centralReorderLevel}</td>
                      <td>{it.isBillable ? 'Yes' : 'Floor'}</td>
                      <td><span className={`badge ${it.active ? 'source-actual' : ''}`}>{it.active ? 'ACTIVE' : 'INACTIVE'}</span></td>
                      {canMaster && (
                        <td>
                          <button type="button" className="btn light btn-sm" onClick={async () => { await toggleStoreItemStatus(it.id); loadItems(itemsPage.page, itemsPage.size); }}>
                            {it.active ? 'Disable' : 'Enable'}
                          </button>
                        </td>
                      )}
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <PaginationBar
              page={(itemsPage.page || 0) + 1}
              totalPages={Math.max(1, itemsPage.totalPages || 1)}
              totalItems={itemsPage.totalElements || 0}
              pageSize={itemsPage.size || 20}
              onPageChange={p => loadItems(p - 1, itemsPage.size || 20)}
              onPageSizeChange={sz => loadItems(0, sz)}
            />
          </div>
        </>
      )}

      {subTab === 'suppliers' && (
        <>
          {canMaster && (
            <form
              className="card"
              style={{ padding: 16, marginBottom: 16 }}
              onSubmit={async e => {
                e.preventDefault();
                setBusy(true);
                setNotice(null);
                try {
                  if (editingSupId) {
                    await updateStoreSupplier(editingSupId, supForm);
                    setNotice({ type: 'success', text: `Updated Central Store supplier ${supForm.name}.` });
                  } else {
                    await createStoreSupplier(supForm);
                    setNotice({ type: 'success', text: `Added Central Store supplier ${supForm.name}.` });
                  }
                  setEditingSupId(null);
                  setSupForm({ supplierCode: '', name: '', contactPerson: '', phone: '', email: '', gstin: '', address: '', paymentTerms: '30 Days Credit' });
                  loadSuppliers();
                } catch (err) {
                  setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to save supplier.') });
                } finally {
                  setBusy(false);
                }
              }}
            >
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
                <h4 style={{ margin: 0 }}>{editingSupId ? 'Edit Central Store Supplier' : 'Add Central Store Supplier'}</h4>
                {editingSupId && (
                  <button
                    type="button"
                    className="btn light btn-sm"
                    onClick={() => {
                      setEditingSupId(null);
                      setSupForm({ supplierCode: '', name: '', contactPerson: '', phone: '', email: '', gstin: '', address: '', paymentTerms: '30 Days Credit' });
                    }}
                  >
                    <RotateCcw size={14} /> Cancel Edit
                  </button>
                )}
              </div>
              <div className="form-grid" style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(175px, 1fr))', gap: 10 }}>
                <div className="field"><label>Supplier Code *</label><input required value={supForm.supplierCode} onChange={e => setSupForm(f => ({ ...f, supplierCode: e.target.value }))} placeholder="CSUP-..." /></div>
                <div className="field"><label>Supplier Name *</label><input required value={supForm.name} onChange={e => setSupForm(f => ({ ...f, name: e.target.value }))} /></div>
                <div className="field"><label>Contact Person</label><input value={supForm.contactPerson} onChange={e => setSupForm(f => ({ ...f, contactPerson: e.target.value }))} /></div>
                <div className="field"><label>Phone</label><input value={supForm.phone} onChange={e => setSupForm(f => ({ ...f, phone: e.target.value }))} /></div>
                <div className="field"><label>Email</label><input type="email" value={supForm.email} onChange={e => setSupForm(f => ({ ...f, email: e.target.value }))} /></div>
                <div className="field"><label>GSTIN</label><input value={supForm.gstin} onChange={e => setSupForm(f => ({ ...f, gstin: e.target.value }))} /></div>
                <div className="field"><label>Payment Terms</label><input value={supForm.paymentTerms} onChange={e => setSupForm(f => ({ ...f, paymentTerms: e.target.value }))} /></div>
                <div className="field"><label>Address</label><input value={supForm.address} onChange={e => setSupForm(f => ({ ...f, address: e.target.value }))} /></div>
              </div>
              <div className="form-actions" style={{ marginTop: 12 }}>
                <button type="submit" className="btn primary" disabled={busy}>
                  {busy ? 'Saving...' : editingSupId ? 'Update Supplier' : 'Save Supplier'}
                </button>
              </div>
            </form>
          )}

          <div className="card" style={{ padding: 14 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10, gap: 10, flexWrap: 'wrap' }}>
              <h4 style={{ margin: 0 }}>Central Store Suppliers ({suppliers.length})</h4>
              <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                <input value={supQuery} onChange={e => setSupQuery(e.target.value)} placeholder="Search supplier code or name..." />
                <button type="button" className="btn light btn-sm" onClick={() => loadSuppliers(supQuery)}>Search</button>
              </div>
            </div>
            <div className="table-wrap">
              <table className="store-fit-table">
                <thead>
                  <tr>
                    <th>Code</th>
                    <th>Supplier Name</th>
                    <th>Contact</th>
                    <th>GSTIN</th>
                    <th>Terms</th>
                    <th>Status</th>
                    {canMaster && <th>Actions</th>}
                  </tr>
                </thead>
                <tbody>
                  {suppliers.map(s => (
                    <tr key={s.id}>
                      <td><b>{s.supplierCode}</b></td>
                      <td><b>{s.name}</b><div><small style={{ color: '#64748b' }}>{s.address || '—'}</small></div></td>
                      <td>{s.contactPerson || '—'}<div><small style={{ color: '#64748b' }}>{s.phone || '—'}</small></div></td>
                      <td>{s.gstin || '—'}</td>
                      <td>{s.paymentTerms || '—'}</td>
                      <td><span className={`badge ${s.active ? 'source-actual' : ''}`}>{s.active ? 'ACTIVE' : 'INACTIVE'}</span></td>
                      {canMaster && (
                        <td>
                          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                            <button
                              type="button"
                              className="btn light btn-sm"
                              onClick={() => {
                                setEditingSupId(s.id);
                                setSupForm({
                                  supplierCode: s.supplierCode || '',
                                  name: s.name || '',
                                  contactPerson: s.contactPerson || '',
                                  phone: s.phone || '',
                                  email: s.email || '',
                                  gstin: s.gstin || '',
                                  address: s.address || '',
                                  paymentTerms: s.paymentTerms || ''
                                });
                              }}
                            >
                              <Edit3 size={13} /> Edit
                            </button>
                            <button
                              type="button"
                              className="btn light btn-sm"
                              onClick={async () => { await toggleStoreSupplierStatus(s.id); loadSuppliers(); }}
                            >
                              {s.active ? 'Disable' : 'Enable'}
                            </button>
                          </div>
                        </td>
                      )}
                    </tr>
                  ))}
                  {suppliers.length === 0 && (
                    <tr><td colSpan={canMaster ? 7 : 6} className="empty">No Central Store suppliers configured yet.</td></tr>
                  )}
                </tbody>
              </table>
            </div>
          </div>
        </>
      )}

      {subTab === 'stores' && (
        <>
          {canMaster && (
            <form className="card" style={{ padding: 16, marginBottom: 16 }} onSubmit={handleCreateStore}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10, gap: 10, flexWrap: 'wrap' }}>
                <h4 style={{ margin: 0 }}>Create Store / Sub-Store Location</h4>
                <button type="button" className="btn light btn-sm" onClick={handleSyncWards} disabled={busy}>
                  <RefreshCw size={14} /> Auto-Sync All Active IP Wards
                </button>
              </div>
              <div className="form-grid" style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(175px, 1fr))', gap: 10 }}>
                <div className="field"><label>Store Code *</label><input required value={locForm.storeCode} onChange={e => setLocForm(f => ({ ...f, storeCode: e.target.value }))} placeholder="STR-ICU" /></div>
                <div className="field"><label>Store Name *</label><input required value={locForm.storeName} onChange={e => setLocForm(f => ({ ...f, storeName: e.target.value }))} placeholder="ICU Sub-Store" /></div>
                <div className="field">
                  <label>Store Type</label>
                  <select value={locForm.storeType} onChange={e => setLocForm(f => ({ ...f, storeType: e.target.value }))}>
                    <option value="WARD">WARD</option>
                    <option value="OT">OT</option>
                    <option value="LAB">LAB</option>
                    <option value="RADIOLOGY">RADIOLOGY</option>
                    <option value="MRD">MRD</option>
                    <option value="CSSD">CSSD</option>
                    <option value="GENERAL">GENERAL</option>
                  </select>
                </div>
                <div className="field"><label>Department</label><input value={locForm.departmentName} onChange={e => setLocForm(f => ({ ...f, departmentName: e.target.value }))} /></div>
              </div>
              <div className="form-actions" style={{ marginTop: 12 }}>
                <button type="submit" className="btn primary" disabled={busy}>Save Store Location</button>
              </div>
            </form>
          )}

          <div className="card" style={{ padding: 14 }}>
            <h4 style={{ marginTop: 0 }}>Configured Hospital Stores &amp; Ward Sub-Stores</h4>
            <div className="table-wrap">
              <table className="store-fit-table">
                <thead>
                  <tr>
                    <th>Code</th>
                    <th>Store Name</th>
                    <th>Type</th>
                    <th>Linked IP Ward</th>
                    <th>Direct GRN</th>
                    <th>Status</th>
                    {canMaster && <th>Action</th>}
                  </tr>
                </thead>
                <tbody>
                  {stores.map(s => (
                    <tr key={s.id}>
                      <td><b>{s.storeCode}</b></td>
                      <td>{s.storeName}</td>
                      <td><span className="badge">{s.storeType}</span></td>
                      <td>{s.wardName || '—'}</td>
                      <td>{s.allowDirectGrn ? 'Allowed' : 'Via Central'}</td>
                      <td><span className={`badge ${s.active ? 'source-actual' : ''}`}>{s.active ? 'ACTIVE' : 'INACTIVE'}</span></td>
                      {canMaster && (
                        <td>
                          {s.storeType !== 'CENTRAL' && (
                            <button type="button" className="btn light btn-sm" onClick={async () => { await toggleStoreLocationStatus(s.id); loadStores(); }}>
                              {s.active ? 'Disable' : 'Enable'}
                            </button>
                          )}
                        </td>
                      )}
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </>
      )}
    </div>
  );
}

export function CentralStoreReportsScreen() {
  const [reportTab, setReportTab] = useState('ward'); // ward | expiry | abc | purchase
  const [fromDate, setFromDate] = useState(getTodayIso().slice(0, 8) + '01');
  const [toDate, setToDate] = useState(getTodayIso());
  const [expiryDays, setExpiryDays] = useState(90);
  const [rows, setRows] = useState([]);
  const [busy, setBusy] = useState(false);

  const load = async () => {
    setBusy(true);
    try {
      if (reportTab === 'ward') {
        const { data } = await getStoreWardConsumptionReport({ fromDate, toDate });
        setRows(data || []);
      } else if (reportTab === 'expiry') {
        const { data } = await getStoreExpiryReport({ days: expiryDays });
        setRows(data || []);
      } else if (reportTab === 'abc') {
        const { data } = await getStoreAbcReport({ fromDate, toDate });
        setRows(data || []);
      } else if (reportTab === 'purchase') {
        const { data } = await getStorePurchaseRegister({ fromDate, toDate });
        setRows(data || []);
      }
    } catch {
      setRows([]);
    } finally {
      setBusy(false);
    }
  };

  useEffect(() => {
    load();
  }, [reportTab]);

  const handlePrintPdf = () => {
    if (!rows.length) return;
    if (reportTab === 'ward') {
      exportTablePdf({
        title: 'Ward-Wise Store Consumption Cost Report',
        subtitle: `Period: ${formatIsoToDdMmYyyy(fromDate)} to ${formatIsoToDdMmYyyy(toDate)}`,
        headers: ['Store', 'Type', 'Entries', 'Qty', 'Floor Cost', 'Billable Cost', 'Total Cost'],
        rows: rows.map(r => [r.storeName, r.storeType, r.entryCount, r.totalQty, formatMoney(r.floorStockCost), formatMoney(r.billableCost), formatMoney(r.totalCost)])
      });
    } else if (reportTab === 'expiry') {
      exportTablePdf({
        title: `Central Store & Ward Expiry Report (Next ${expiryDays} Days)`,
        headers: ['Store', 'Item', 'Batch', 'Expiry', 'Available Qty', 'Value'],
        rows: rows.map(r => [r.storeName, r.itemName, r.batchNo, formatIsoToDdMmYyyy(r.expiryDate), r.availableQty, formatMoney(Number(r.availableQty) * Number(r.purchaseRate))])
      });
    }
  };

  return (
    <div>
      <div className="tabs" style={{ marginBottom: 12, flexWrap: 'wrap' }}>
        <button type="button" className={reportTab === 'ward' ? 'selected' : ''} onClick={() => setReportTab('ward')}>
          <BarChart3 size={15} /> Ward-Wise Consumption Cost
        </button>
        <button type="button" className={reportTab === 'expiry' ? 'selected' : ''} onClick={() => setReportTab('expiry')}>
          Near-Expiry &amp; Expired Stock
        </button>
        <button type="button" className={reportTab === 'abc' ? 'selected' : ''} onClick={() => setReportTab('abc')}>
          ABC Consumption Analysis
        </button>
        <button type="button" className={reportTab === 'purchase' ? 'selected' : ''} onClick={() => setReportTab('purchase')}>
          Purchase &amp; GST Register
        </button>
      </div>

      <div className="card" style={{ padding: 14, marginBottom: 14, display: 'flex', gap: 12, alignItems: 'flex-end', flexWrap: 'wrap' }}>
        {reportTab !== 'expiry' ? (
          <>
            <div className="field"><label>From Date</label><DateInput value={fromDate} onChange={setFromDate} /></div>
            <div className="field"><label>To Date</label><DateInput value={toDate} onChange={setToDate} /></div>
          </>
        ) : (
          <div className="field">
            <label>Expiring Within (Days)</label>
            <input type="number" min={0} max={730} value={expiryDays} onChange={e => setExpiryDays(Number(e.target.value || 90))} style={{ width: 120 }} />
          </div>
        )}
        <button type="button" className="btn primary btn-sm" onClick={load} disabled={busy}>{busy ? 'Running...' : 'Run Report'}</button>
        {(reportTab === 'ward' || reportTab === 'expiry') && rows.length > 0 && (
          <button type="button" className="btn light btn-sm" onClick={handlePrintPdf}><Download size={14} /> Export PDF</button>
        )}
      </div>

      <div className="card" style={{ padding: 14 }}>
        {reportTab === 'ward' && (
          <div className="table-wrap">
            <table className="store-fit-table">
              <thead>
                <tr>
                  <th>Store / Ward</th>
                  <th>Type</th>
                  <th style={{ textAlign: 'right' }}>Entries</th>
                  <th style={{ textAlign: 'right' }}>Total Qty</th>
                  <th style={{ textAlign: 'right' }}>Floor Stock Cost (₹)</th>
                  <th style={{ textAlign: 'right' }}>Patient Billable (₹)</th>
                  <th style={{ textAlign: 'right' }}>Total Cost (₹)</th>
                </tr>
              </thead>
              <tbody>
                {rows.map(r => (
                  <tr key={r.storeLocationId}>
                    <td><b>{r.storeName}</b></td>
                    <td>{r.storeType}</td>
                    <td style={{ textAlign: 'right' }}>{r.entryCount}</td>
                    <td style={{ textAlign: 'right' }}>{r.totalQty}</td>
                    <td style={{ textAlign: 'right' }}>₹ {formatMoney(r.floorStockCost)}</td>
                    <td style={{ textAlign: 'right' }}>₹ {formatMoney(r.billableCost)}</td>
                    <td style={{ textAlign: 'right', fontWeight: 700 }}>₹ {formatMoney(r.totalCost)}</td>
                  </tr>
                ))}
                {rows.length === 0 && <tr><td colSpan={7} className="empty">No consumption data in selected period.</td></tr>}
              </tbody>
            </table>
          </div>
        )}

        {reportTab === 'expiry' && (
          <div className="table-wrap">
            <table className="store-fit-table">
              <thead>
                <tr>
                  <th>Store / Ward</th>
                  <th>Item</th>
                  <th>Batch</th>
                  <th>Expiry Date</th>
                  <th style={{ textAlign: 'right' }}>Available Qty</th>
                  <th style={{ textAlign: 'right' }}>Value (₹)</th>
                </tr>
              </thead>
              <tbody>
                {rows.map(b => (
                  <tr key={b.id}>
                    <td><b>{b.storeName}</b></td>
                    <td>{b.itemName}</td>
                    <td>{b.batchNo}</td>
                    <td style={{ color: b.expired ? '#dc2626' : '#d97706', fontWeight: 600 }}>
                      {formatIsoToDdMmYyyy(b.expiryDate)} {b.expired ? '(EXPIRED)' : ''}
                    </td>
                    <td style={{ textAlign: 'right' }}>{b.availableQty} {b.uom}</td>
                    <td style={{ textAlign: 'right' }}>₹ {formatMoney(Number(b.availableQty) * Number(b.purchaseRate))}</td>
                  </tr>
                ))}
                {rows.length === 0 && <tr><td colSpan={6} className="empty">No batches expiring within {expiryDays} days.</td></tr>}
              </tbody>
            </table>
          </div>
        )}

        {reportTab === 'abc' && (
          <div className="table-wrap">
            <table className="store-fit-table">
              <thead>
                <tr>
                  <th>Class</th>
                  <th>Code</th>
                  <th>Item Name</th>
                  <th>Group</th>
                  <th style={{ textAlign: 'right' }}>Consumed Qty</th>
                  <th style={{ textAlign: 'right' }}>Total Cost (₹)</th>
                  <th style={{ textAlign: 'right' }}>Share %</th>
                  <th style={{ textAlign: 'right' }}>Cumulative %</th>
                </tr>
              </thead>
              <tbody>
                {rows.map(r => (
                  <tr key={r.itemId}>
                    <td><span className="badge">{r.abcClass}</span></td>
                    <td><b>{r.itemCode}</b></td>
                    <td>{r.itemName}</td>
                    <td><small>{r.itemGroup}</small></td>
                    <td style={{ textAlign: 'right' }}>{r.totalQty} {r.uom}</td>
                    <td style={{ textAlign: 'right', fontWeight: 700 }}>₹ {formatMoney(r.totalCost)}</td>
                    <td style={{ textAlign: 'right' }}>{r.valueSharePct}%</td>
                    <td style={{ textAlign: 'right' }}>{r.cumulativePct}%</td>
                  </tr>
                ))}
                {rows.length === 0 && <tr><td colSpan={8} className="empty">No consumption data for ABC analysis.</td></tr>}
              </tbody>
            </table>
          </div>
        )}

        {reportTab === 'purchase' && (
          <div className="table-wrap">
            <table className="store-fit-table">
              <thead>
                <tr>
                  <th>GRN No</th>
                  <th>Date</th>
                  <th>Store</th>
                  <th>Supplier</th>
                  <th>Invoice</th>
                  <th style={{ textAlign: 'right' }}>GST (₹)</th>
                  <th style={{ textAlign: 'right' }}>Total (₹)</th>
                </tr>
              </thead>
              <tbody>
                {rows.map(g => (
                  <tr key={g.id}>
                    <td><b>{g.grnNo}</b></td>
                    <td>{formatIsoToDdMmYyyy(g.receivedDate)}</td>
                    <td>{g.storeName}</td>
                    <td>{g.supplierName || '—'}</td>
                    <td>{g.invoiceNo || '—'}</td>
                    <td style={{ textAlign: 'right' }}>₹ {formatMoney(g.gstAmount)}</td>
                    <td style={{ textAlign: 'right', fontWeight: 700 }}>₹ {formatMoney(g.totalAmount)}</td>
                  </tr>
                ))}
                {rows.length === 0 && <tr><td colSpan={7} className="empty">No GRN records in selected period.</td></tr>}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
