import React, { useEffect, useRef, useState } from 'react';
import { Archive, CheckSquare, Plus, RefreshCw, Save, Settings, Tag } from 'lucide-react';
import {
  createMrdDeficiencyTemplate,
  createMrdIcdCode,
  createMrdRack,
  getMrdDeficiencyTemplates,
  getMrdRacks,
  searchMrdIcdCodes,
  toggleMrdDeficiencyTemplateStatus,
  toggleMrdIcdCodeStatus,
  toggleMrdRackStatus,
  updateMrdDeficiencyTemplate,
  updateMrdIcdCode,
  updateMrdRack
} from './api';
import { extractErrorMessage, scrollElementIntoView } from './opUtils';

const blankRack = {
  rackCode: '',
  roomName: 'Active MRD Vault',
  rackLabel: '',
  shelfRange: 'S1 - S5',
  capacity: 250,
  notes: '',
  active: true
};

const blankTpl = {
  itemCode: '',
  itemName: '',
  category: 'CLINICAL',
  mandatory: true,
  defaultDueDays: 3,
  displayOrder: 10,
  active: true
};

const blankIcd = {
  icdCode: '',
  title: '',
  chapter: '',
  category: 'DIAGNOSIS',
  active: true
};

export default function MrdMastersScreen() {
  const [subTab, setSubTab] = useState('racks');
  const [notice, setNotice] = useState('');
  const [isError, setIsError] = useState(false);

  // Racks
  const [racks, setRacks] = useState([]);
  const [rackForm, setRackForm] = useState(blankRack);
  const [editingRackId, setEditingRackId] = useState(null);

  // Templates
  const [templates, setTemplates] = useState([]);
  const [tplForm, setTplForm] = useState(blankTpl);
  const [editingTplId, setEditingTplId] = useState(null);

  // ICD-10
  const [icdList, setIcdList] = useState([]);
  const [icdQuery, setIcdQuery] = useState('');
  const [icdForm, setIcdForm] = useState(blankIcd);
  const [editingIcdId, setEditingIcdId] = useState(null);

  const [busy, setBusy] = useState(false);
  const sectionRef = useRef(null);
  const noticeRef = useRef(null);

  const showMsg = (msg, err = false) => {
    setNotice(msg);
    setIsError(err);
    requestAnimationFrame(() => {
      if (noticeRef.current) scrollElementIntoView(noticeRef.current, 'center');
    });
  };

  const switchSubTab = nextTab => {
    setSubTab(nextTab);
    setTimeout(() => {
      if (sectionRef.current) scrollElementIntoView(sectionRef.current, 'start');
    }, 40);
  };

  const loadRacks = async () => {
    try {
      const res = await getMrdRacks();
      setRacks(res.data || []);
    } catch (err) {
      showMsg(extractErrorMessage(err, 'Failed to load MRD racks.'), true);
    }
  };

  const loadTemplates = async () => {
    try {
      const res = await getMrdDeficiencyTemplates();
      setTemplates(res.data || []);
    } catch (err) {
      showMsg(extractErrorMessage(err, 'Failed to load deficiency templates.'), true);
    }
  };

  const loadIcd = async (q = icdQuery) => {
    try {
      const res = await searchMrdIcdCodes({ q, activeOnly: false, limit: 100 });
      setIcdList(res.data || []);
    } catch (err) {
      showMsg(extractErrorMessage(err, 'Failed to load ICD-10 codes.'), true);
    }
  };

  useEffect(() => {
    loadRacks();
    loadTemplates();
    loadIcd('');
  }, []);

  const saveRack = async e => {
    e.preventDefault();
    setBusy(true);
    try {
      const payload = { ...rackForm, capacity: Number(rackForm.capacity || 250) };
      if (editingRackId) {
        await updateMrdRack(editingRackId, payload);
        showMsg('Rack location updated.');
      } else {
        await createMrdRack(payload);
        showMsg('Rack location created.');
      }
      setRackForm(blankRack);
      setEditingRackId(null);
      await loadRacks();
    } catch (err) {
      showMsg(extractErrorMessage(err, 'Failed to save rack location.'), true);
    } finally {
      setBusy(false);
    }
  };

  const saveTemplate = async e => {
    e.preventDefault();
    setBusy(true);
    try {
      const payload = {
        ...tplForm,
        defaultDueDays: Number(tplForm.defaultDueDays || 3),
        displayOrder: Number(tplForm.displayOrder || 10)
      };
      if (editingTplId) {
        await updateMrdDeficiencyTemplate(editingTplId, payload);
        showMsg('Checklist item updated.');
      } else {
        await createMrdDeficiencyTemplate(payload);
        showMsg('Checklist item added.');
      }
      setTplForm(blankTpl);
      setEditingTplId(null);
      await loadTemplates();
    } catch (err) {
      showMsg(extractErrorMessage(err, 'Failed to save checklist item.'), true);
    } finally {
      setBusy(false);
    }
  };

  const saveIcd = async e => {
    e.preventDefault();
    setBusy(true);
    try {
      if (editingIcdId) {
        await updateMrdIcdCode(editingIcdId, icdForm);
        showMsg('ICD-10 code updated.');
      } else {
        await createMrdIcdCode(icdForm);
        showMsg('ICD-10 code added.');
      }
      setIcdForm(blankIcd);
      setEditingIcdId(null);
      await loadIcd();
    } catch (err) {
      showMsg(extractErrorMessage(err, 'Failed to save ICD-10 code.'), true);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="old-reg-stack">
      <div className="tabs" style={{ marginBottom: 12 }}>
        <button type="button" className={subTab === 'racks' ? 'selected' : ''} onClick={() => switchSubTab('racks')}>
          <Archive size={15} /> Rack &amp; Shelf Vaults ({racks.length})
        </button>
        <button type="button" className={subTab === 'checklist' ? 'selected' : ''} onClick={() => switchSubTab('checklist')}>
          <CheckSquare size={15} /> NABH Checklist Templates ({templates.length})
        </button>
        <button type="button" className={subTab === 'icd' ? 'selected' : ''} onClick={() => switchSubTab('icd')}>
          <Tag size={15} /> ICD-10 Code Master ({icdList.length})
        </button>
      </div>

      {notice && (
        <div ref={noticeRef} className={`notice ${isError ? 'error' : 'success'}`}>
          <span>{notice}</span>
          <button type="button" className="notice-close" onClick={() => setNotice('')}>×</button>
        </div>
      )}

      {subTab === 'racks' && (
        <div ref={sectionRef} className="card form-card">
          <div className="section-title" style={{ marginTop: 0 }}>
            <div className="section-icon"><Settings size={18} /></div>
            <div>
              <h2>Storage Rack &amp; Shelf Master</h2>
              <p>Define physical vaults, racks, shelf ranges, and file capacities for case-sheet archival.</p>
            </div>
          </div>

          <form onSubmit={saveRack} className="four-col-grid" style={{ marginBottom: 16 }}>
            <div className="field">
              <label>Rack Code <b>*</b></label>
              <input value={rackForm.rackCode} onChange={e => setRackForm({ ...rackForm, rackCode: e.target.value })} required placeholder="e.g. RACK-D1" />
            </div>
            <div className="field">
              <label>Room / Vault Name <b>*</b></label>
              <input value={rackForm.roomName} onChange={e => setRackForm({ ...rackForm, roomName: e.target.value })} required />
            </div>
            <div className="field">
              <label>Rack Label <b>*</b></label>
              <input value={rackForm.rackLabel} onChange={e => setRackForm({ ...rackForm, rackLabel: e.target.value })} required placeholder="e.g. Rack D-01 (Ortho)" />
            </div>
            <div className="field">
              <label>Shelf Range</label>
              <input value={rackForm.shelfRange} onChange={e => setRackForm({ ...rackForm, shelfRange: e.target.value })} placeholder="S1 - S5" />
            </div>
            <div className="field">
              <label>Capacity</label>
              <input type="number" min="1" value={rackForm.capacity} onChange={e => setRackForm({ ...rackForm, capacity: e.target.value })} />
            </div>
            <div className="field span-2">
              <label>Notes</label>
              <input value={rackForm.notes} onChange={e => setRackForm({ ...rackForm, notes: e.target.value })} placeholder="Optional archival notes" />
            </div>
            <div className="field wide form-actions">
              <button type="submit" className="btn primary btn-sm" disabled={busy}>
                <Save size={14} /> {editingRackId ? 'Update Rack' : 'Add Rack'}
              </button>
              {editingRackId && (
                <button type="button" className="btn light btn-sm" onClick={() => { setEditingRackId(null); setRackForm(blankRack); }}>
                  Cancel
                </button>
              )}
            </div>
          </form>

          <div className="table-wrap">
            <table className="data-table fit-page-table">
              <thead>
                <tr>
                  <th style={{ width: '12%' }}>Code</th>
                  <th style={{ width: '18%' }}>Room / Vault</th>
                  <th style={{ width: '22%' }}>Rack Label</th>
                  <th style={{ width: '11%' }}>Shelves</th>
                  <th style={{ width: '11%' }}>Files Stored</th>
                  <th style={{ width: '10%' }}>Status</th>
                  <th style={{ width: '16%' }}>Actions</th>
                </tr>
              </thead>
              <tbody>
                {racks.map(r => (
                  <tr key={r.id}>
                    <td><strong>{r.rackCode}</strong></td>
                    <td>{r.roomName}</td>
                    <td>{r.rackLabel}</td>
                    <td>{r.shelfRange || '-'}</td>
                    <td>{r.fileCount} / {r.capacity}</td>
                    <td><span className={`badge ${r.active ? 'active' : 'inactive'}`}>{r.active ? 'Active' : 'Inactive'}</span></td>
                    <td>
                      <div className="actions" style={{ gap: 6 }}>
                        <button type="button" className="btn light btn-sm" onClick={() => {
                          setEditingRackId(r.id);
                          setRackForm({
                            rackCode: r.rackCode,
                            roomName: r.roomName,
                            rackLabel: r.rackLabel,
                            shelfRange: r.shelfRange || '',
                            capacity: r.capacity || 250,
                            notes: r.notes || '',
                            active: r.active
                          });
                          if (sectionRef.current) scrollElementIntoView(sectionRef.current, 'start');
                        }}>Edit</button>
                        <button type="button" className="btn outline btn-sm" onClick={async () => {
                          await toggleMrdRackStatus(r.id);
                          loadRacks();
                        }}>{r.active ? 'Disable' : 'Enable'}</button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {subTab === 'checklist' && (
        <div ref={sectionRef} className="card form-card">
          <div className="section-title" style={{ marginTop: 0 }}>
            <div className="section-icon"><CheckSquare size={18} /></div>
            <div>
              <h2>NABH Case Sheet Deficiency Checklist Master</h2>
              <p>Configure standard forms verified during post-discharge MRD chart assembly.</p>
            </div>
          </div>

          <form onSubmit={saveTemplate} className="four-col-grid" style={{ marginBottom: 16 }}>
            <div className="field">
              <label>Item Code <b>*</b></label>
              <input value={tplForm.itemCode} onChange={e => setTplForm({ ...tplForm, itemCode: e.target.value })} required placeholder="e.g. DEF-ANES" />
            </div>
            <div className="field span-2">
              <label>Checklist Item Name <b>*</b></label>
              <input value={tplForm.itemName} onChange={e => setTplForm({ ...tplForm, itemName: e.target.value })} required />
            </div>
            <div className="field">
              <label>Category</label>
              <select value={tplForm.category} onChange={e => setTplForm({ ...tplForm, category: e.target.value })}>
                <option value="CLINICAL">CLINICAL</option>
                <option value="CONSENT">CONSENT</option>
                <option value="NURSING">NURSING</option>
                <option value="DIAGNOSTIC">DIAGNOSTIC</option>
                <option value="DISCHARGE">DISCHARGE</option>
                <option value="BILLING">BILLING</option>
              </select>
            </div>
            <div className="field">
              <label>Due Days</label>
              <input type="number" min="1" value={tplForm.defaultDueDays} onChange={e => setTplForm({ ...tplForm, defaultDueDays: e.target.value })} />
            </div>
            <div className="field">
              <label>Order</label>
              <input type="number" min="1" value={tplForm.displayOrder} onChange={e => setTplForm({ ...tplForm, displayOrder: e.target.value })} />
            </div>
            <div className="field">
              <label>Mandatory on Auto-Check</label>
              <select value={tplForm.mandatory ? 'YES' : 'NO'} onChange={e => setTplForm({ ...tplForm, mandatory: e.target.value === 'YES' })}>
                <option value="YES">Mandatory</option>
                <option value="NO">Optional</option>
              </select>
            </div>
            <div className="field wide form-actions">
              <button type="submit" className="btn primary btn-sm" disabled={busy}>
                <Save size={14} /> {editingTplId ? 'Update Item' : 'Add Item'}
              </button>
              {editingTplId && (
                <button type="button" className="btn light btn-sm" onClick={() => { setEditingTplId(null); setTplForm(blankTpl); }}>
                  Cancel
                </button>
              )}
            </div>
          </form>

          <div className="table-wrap">
            <table className="data-table fit-page-table">
              <thead>
                <tr>
                  <th style={{ width: '13%' }}>Code</th>
                  <th style={{ width: '31%' }}>Checklist Item</th>
                  <th style={{ width: '12%' }}>Category</th>
                  <th style={{ width: '11%' }}>Mandatory</th>
                  <th style={{ width: '8%' }}>Due Days</th>
                  <th style={{ width: '9%' }}>Status</th>
                  <th style={{ width: '16%' }}>Actions</th>
                </tr>
              </thead>
              <tbody>
                {templates.map(t => (
                  <tr key={t.id}>
                    <td><strong>{t.itemCode}</strong></td>
                    <td>{t.itemName}</td>
                    <td>{t.category}</td>
                    <td>{t.mandatory ? 'Mandatory' : 'Optional'}</td>
                    <td>{t.defaultDueDays}d</td>
                    <td><span className={`badge ${t.active ? 'active' : 'inactive'}`}>{t.active ? 'Active' : 'Inactive'}</span></td>
                    <td>
                      <div className="actions" style={{ gap: 6 }}>
                        <button type="button" className="btn light btn-sm" onClick={() => {
                          setEditingTplId(t.id);
                          setTplForm({
                            itemCode: t.itemCode,
                            itemName: t.itemName,
                            category: t.category,
                            mandatory: t.mandatory,
                            defaultDueDays: t.defaultDueDays,
                            displayOrder: t.displayOrder,
                            active: t.active
                          });
                          if (sectionRef.current) scrollElementIntoView(sectionRef.current, 'start');
                        }}>Edit</button>
                        <button type="button" className="btn outline btn-sm" onClick={async () => {
                          await toggleMrdDeficiencyTemplateStatus(t.id);
                          loadTemplates();
                        }}>{t.active ? 'Disable' : 'Enable'}</button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {subTab === 'icd' && (
        <div ref={sectionRef} className="card form-card">
          <div className="section-title" style={{ marginTop: 0 }}>
            <div className="section-icon"><Tag size={18} /></div>
            <div>
              <h2>ICD-10 / Procedure Code Master</h2>
              <p>Maintain searchable diagnosis, external cause, and procedure codes for MRD coding.</p>
            </div>
          </div>

          <div className="searchbar" style={{ margin: '0 0 18px' }}>
            <input
              value={icdQuery}
              onChange={e => setIcdQuery(e.target.value)}
              placeholder="Search ICD-10 code, disease title, or chapter..."
            />
            <button type="button" className="btn light" onClick={() => loadIcd(icdQuery)}>
              <RefreshCw size={14} /> Search
            </button>
          </div>

          <form onSubmit={saveIcd} className="four-col-grid" style={{ marginBottom: 16 }}>
            <div className="field">
              <label>ICD Code <b>*</b></label>
              <input value={icdForm.icdCode} onChange={e => setIcdForm({ ...icdForm, icdCode: e.target.value })} required placeholder="e.g. K35.8" />
            </div>
            <div className="field span-2">
              <label>Title / Description <b>*</b></label>
              <input value={icdForm.title} onChange={e => setIcdForm({ ...icdForm, title: e.target.value })} required />
            </div>
            <div className="field">
              <label>Category</label>
              <select value={icdForm.category} onChange={e => setIcdForm({ ...icdForm, category: e.target.value })}>
                <option value="DIAGNOSIS">DIAGNOSIS</option>
                <option value="EXTERNAL_CAUSE">EXTERNAL_CAUSE</option>
                <option value="PROCEDURE">PROCEDURE</option>
              </select>
            </div>
            <div className="field wide">
              <label>Chapter / Group</label>
              <input value={icdForm.chapter} onChange={e => setIcdForm({ ...icdForm, chapter: e.target.value })} placeholder="e.g. XI - Digestive System" />
            </div>
            <div className="field wide form-actions">
              <button type="submit" className="btn primary btn-sm" disabled={busy}>
                <Plus size={14} /> {editingIcdId ? 'Update ICD Code' : 'Add ICD Code'}
              </button>
              {editingIcdId && (
                <button type="button" className="btn light btn-sm" onClick={() => { setEditingIcdId(null); setIcdForm(blankIcd); }}>
                  Cancel
                </button>
              )}
            </div>
          </form>

          <div className="table-wrap">
            <table className="data-table fit-page-table">
              <thead>
                <tr>
                  <th style={{ width: '11%' }}>ICD Code</th>
                  <th style={{ width: '34%' }}>Title</th>
                  <th style={{ width: '14%' }}>Category</th>
                  <th style={{ width: '16%' }}>Chapter</th>
                  <th style={{ width: '9%' }}>Status</th>
                  <th style={{ width: '16%' }}>Actions</th>
                </tr>
              </thead>
              <tbody>
                {icdList.map(c => (
                  <tr key={c.id}>
                    <td><strong>{c.icdCode}</strong></td>
                    <td>{c.title}</td>
                    <td>{c.category}</td>
                    <td>{c.chapter || '-'}</td>
                    <td><span className={`badge ${c.active ? 'active' : 'inactive'}`}>{c.active ? 'Active' : 'Inactive'}</span></td>
                    <td>
                      <div className="actions" style={{ gap: 6 }}>
                        <button type="button" className="btn light btn-sm" onClick={() => {
                          setEditingIcdId(c.id);
                          setIcdForm({
                            icdCode: c.icdCode,
                            title: c.title,
                            chapter: c.chapter || '',
                            category: c.category,
                            active: c.active
                          });
                          if (sectionRef.current) scrollElementIntoView(sectionRef.current, 'start');
                        }}>Edit</button>
                        <button type="button" className="btn outline btn-sm" onClick={async () => {
                          await toggleMrdIcdCodeStatus(c.id);
                          loadIcd();
                        }}>{c.active ? 'Disable' : 'Enable'}</button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </div>
  );
}
