import React, { useEffect, useRef, useState } from 'react';
import { Edit3, PlusCircle, RefreshCw, RotateCcw, Scissors, Settings, Wrench } from 'lucide-react';
import {
  createOtEquipment,
  createOtProcedure,
  createOtRoom,
  getOtEquipment,
  getOtProcedures,
  getOtRooms,
  syncOtProceduresToServices,
  toggleOtEquipmentActive,
  toggleOtProcedureActive,
  toggleOtRoomActive,
  updateOtEquipment,
  updateOtProcedure,
  updateOtRoom
} from './api';
import { extractErrorMessage, formatMoney, getTodayIso, scrollElementIntoView } from './opUtils';
import PaginationBar, { usePagination } from './PaginationBar';

const ROOM_TYPES = ['MAJOR', 'MINOR', 'EMERGENCY', 'SEPTIC', 'DAYCARE'];
const COMPLEXITIES = ['MINOR', 'INTERMEDIATE', 'MAJOR', 'SUPER_SPECIALTY'];
const ANESTH_TYPES = ['GA', 'SPINAL', 'EPIDURAL', 'CSE', 'REGIONAL', 'SEDATION', 'LOCAL'];

export default function OtMastersScreen() {
  const [subTab, setSubTab] = useState('procedures');
  const [notice, setNotice] = useState(null);
  const [busy, setBusy] = useState(false);

  const topRef = useRef(null);
  const noticeRef = useRef(null);
  const procFormRef = useRef(null);
  const roomFormRef = useRef(null);
  const eqFormRef = useRef(null);

  const selectSubTab = next => {
    setSubTab(next);
    setTimeout(() => scrollElementIntoView(topRef.current, 'start'), 30);
  };

  useEffect(() => {
    if (notice) scrollElementIntoView(noticeRef.current, 'center');
  }, [notice]);

  const [rooms, setRooms] = useState([]);
  const [procedures, setProcedures] = useState([]);
  const [equipment, setEquipment] = useState([]);

  const roomsPag = usePagination(rooms, 10);
  const procsPag = usePagination(procedures, 10);
  const equipPag = usePagination(equipment, 10);

  const [editRoomId, setEditRoomId] = useState(null);
  const [roomForm, setRoomForm] = useState({
    roomCode: '',
    roomName: '',
    roomType: 'MAJOR',
    floor: '2nd Floor',
    specialty: 'General Surgery',
    status: 'AVAILABLE',
    hourlyRate: '2500',
    turnoverMinutes: '30',
    hepaCertified: true
  });

  const [editProcId, setEditProcId] = useState(null);
  const [procForm, setProcForm] = useState({
    procedureCode: '',
    name: '',
    specialty: 'General Surgery',
    icdPcsCode: '',
    complexity: 'MAJOR',
    defaultDurationMinutes: '90',
    defaultAnesthesiaType: 'GA',
    billingMode: 'PACKAGE',
    opRate: '0',
    ipGeneralRate: '25000',
    ipSpecialRate: '32000',
    ipIcuRate: '40000',
    surgeonFeePercent: '45',
    anesthetistFeePercent: '20',
    otRoomFeePercent: '35',
    requiresBlood: false,
    defaultBloodUnits: '0',
    prepInstructions: ''
  });

  const [editEqId, setEditEqId] = useState(null);
  const [eqForm, setEqForm] = useState({
    equipmentCode: '',
    name: '',
    category: 'EQUIPMENT',
    totalQuantity: '1',
    sterilizationBatch: '',
    loadNumber: '',
    sterilizationDate: '',
    sterilizationExpiry: '',
    status: 'AVAILABLE',
    notes: ''
  });

  const loadAll = async () => {
    try {
      const [rRes, pRes, eRes] = await Promise.all([
        getOtRooms(),
        getOtProcedures(),
        getOtEquipment()
      ]);
      setRooms(rRes.data || []);
      setProcedures(pRes.data || []);
      setEquipment(eRes.data || []);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load OT masters.') });
    }
  };

  useEffect(() => {
    loadAll();
  }, []);

  const submitRoom = async e => {
    e.preventDefault();
    setBusy(true);
    setNotice(null);
    try {
      const payload = {
        ...roomForm,
        hourlyRate: Number(roomForm.hourlyRate || 0),
        turnoverMinutes: Number(roomForm.turnoverMinutes || 30)
      };
      if (editRoomId) {
        await updateOtRoom(editRoomId, payload);
        setNotice({ type: 'success', text: 'OT room updated.' });
      } else {
        await createOtRoom(payload);
        setNotice({ type: 'success', text: 'OT room created.' });
      }
      setEditRoomId(null);
      setRoomForm({
        roomCode: '', roomName: '', roomType: 'MAJOR', floor: '2nd Floor',
        specialty: 'General Surgery', status: 'AVAILABLE', hourlyRate: '2500', turnoverMinutes: '30', hepaCertified: true
      });
      await loadAll();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to save OT room.') });
    } finally {
      setBusy(false);
    }
  };

  const submitProcedure = async e => {
    e.preventDefault();
    setBusy(true);
    setNotice(null);
    try {
      const payload = {
        ...procForm,
        defaultDurationMinutes: Number(procForm.defaultDurationMinutes || 60),
        opRate: Number(procForm.opRate || 0),
        ipGeneralRate: Number(procForm.ipGeneralRate || 0),
        ipSpecialRate: Number(procForm.ipSpecialRate || 0),
        ipIcuRate: Number(procForm.ipIcuRate || 0),
        surgeonFeePercent: Number(procForm.surgeonFeePercent || 45),
        anesthetistFeePercent: Number(procForm.anesthetistFeePercent || 20),
        otRoomFeePercent: Number(procForm.otRoomFeePercent || 35),
        defaultBloodUnits: Number(procForm.defaultBloodUnits || 0)
      };
      if (editProcId) {
        await updateOtProcedure(editProcId, payload);
        setNotice({ type: 'success', text: 'Surgery procedure updated and synced to Service Tariff Master.' });
      } else {
        await createOtProcedure(payload);
        setNotice({ type: 'success', text: 'Surgery procedure created and synced to Service Tariff Master.' });
      }
      setEditProcId(null);
      setProcForm({
        procedureCode: '', name: '', specialty: 'General Surgery', icdPcsCode: '', complexity: 'MAJOR',
        defaultDurationMinutes: '90', defaultAnesthesiaType: 'GA', billingMode: 'PACKAGE',
        opRate: '0', ipGeneralRate: '25000', ipSpecialRate: '32000', ipIcuRate: '40000',
        surgeonFeePercent: '45', anesthetistFeePercent: '20', otRoomFeePercent: '35',
        requiresBlood: false, defaultBloodUnits: '0', prepInstructions: ''
      });
      await loadAll();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to save surgery procedure.') });
    } finally {
      setBusy(false);
    }
  };

  const submitEquipment = async e => {
    e.preventDefault();
    const today = getTodayIso();
    if (!editEqId && eqForm.sterilizationDate && eqForm.sterilizationDate < today) {
      setNotice({ type: 'error', text: 'Sterilized Date cannot be a backdate.' });
      return;
    }
    if (eqForm.sterilizationExpiry && eqForm.sterilizationExpiry < today) {
      setNotice({ type: 'error', text: 'Sterility Expiry cannot be a backdate.' });
      return;
    }
    setBusy(true);
    setNotice(null);
    try {
      const payload = {
        ...eqForm,
        totalQuantity: Number(eqForm.totalQuantity || 1),
        sterilizationDate: eqForm.sterilizationDate || null,
        sterilizationExpiry: eqForm.sterilizationExpiry || null
      };
      if (editEqId) {
        await updateOtEquipment(editEqId, payload);
        setNotice({ type: 'success', text: 'OT equipment / CSSD tray updated.' });
      } else {
        await createOtEquipment(payload);
        setNotice({ type: 'success', text: 'OT equipment / CSSD tray created.' });
      }
      setEditEqId(null);
      setEqForm({
        equipmentCode: '', name: '', category: 'EQUIPMENT', totalQuantity: '1',
        sterilizationBatch: '', loadNumber: '', sterilizationDate: '', sterilizationExpiry: '', status: 'AVAILABLE', notes: ''
      });
      await loadAll();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to save equipment/CSSD tray.') });
    } finally {
      setBusy(false);
    }
  };

  const handleSyncServices = async () => {
    setBusy(true);
    try {
      const { data } = await syncOtProceduresToServices();
      setNotice({ type: 'success', text: `Synced ${data?.syncedCount || 0} surgical procedures to Service Tariff Master.` });
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to sync surgical tariffs.') });
    } finally {
      setBusy(false);
    }
  };

  return (
    <div ref={topRef} className="old-reg-stack">
      <div className="tabs">
        <button type="button" className={subTab === 'procedures' ? 'selected' : ''} onClick={() => selectSubTab('procedures')}>
          <Scissors size={15} /> Surgery &amp; Package Master ({procedures.length})
        </button>
        <button type="button" className={subTab === 'rooms' ? 'selected' : ''} onClick={() => selectSubTab('rooms')}>
          <Settings size={15} /> OT Suites / Rooms ({rooms.length})
        </button>
        <button type="button" className={subTab === 'equipment' ? 'selected' : ''} onClick={() => selectSubTab('equipment')}>
          <Wrench size={15} /> Equipment &amp; CSSD Trays ({equipment.length})
        </button>
      </div>

      {notice && (
        <div ref={noticeRef} className={`notice ${notice.type === 'error' ? 'error' : 'success'}`}>
          <span>{notice.text}</span>
          <button type="button" className="notice-close" onClick={() => setNotice(null)}>×</button>
        </div>
      )}

      {subTab === 'procedures' && (
        <>
          <form ref={procFormRef} className="card form-card" onSubmit={submitProcedure}>
            <div className="section-title" style={{ marginTop: 0 }}>
              <div className="section-icon"><Scissors size={18} /></div>
              <div className="section-heading-row" style={{ flex: 1 }}>
                <div>
                  <h2>{editProcId ? 'Edit Surgery Procedure' : 'Add Surgery Procedure / Package'}</h2>
                  <p>Configure surgical duration, anesthesia, billing mode (Package vs Itemized), and IP/OP tariffs.</p>
                </div>
                <button type="button" className="btn outline btn-sm" onClick={handleSyncServices} disabled={busy}>
                  <RefreshCw size={14} /> Sync to Service Tariffs
                </button>
              </div>
            </div>

            <div className="four-col-grid">
              <div className="field">
                <label>Procedure Code *</label>
                <input required value={procForm.procedureCode} onChange={e => setProcForm(f => ({ ...f, procedureCode: e.target.value }))} placeholder="OT-LAP-CHOL" />
              </div>
              <div className="field">
                <label>Procedure Name *</label>
                <input required value={procForm.name} onChange={e => setProcForm(f => ({ ...f, name: e.target.value }))} placeholder="Laparoscopic Cholecystectomy" />
              </div>
              <div className="field">
                <label>Specialty *</label>
                <input required value={procForm.specialty} onChange={e => setProcForm(f => ({ ...f, specialty: e.target.value }))} placeholder="General Surgery" />
              </div>
              <div className="field">
                <label>ICD-10-PCS / CPT Code</label>
                <input value={procForm.icdPcsCode} onChange={e => setProcForm(f => ({ ...f, icdPcsCode: e.target.value }))} placeholder="0FT44ZZ" />
              </div>
              <div className="field">
                <label>Complexity</label>
                <select value={procForm.complexity} onChange={e => setProcForm(f => ({ ...f, complexity: e.target.value }))}>
                  {COMPLEXITIES.map(c => <option key={c} value={c}>{c}</option>)}
                </select>
              </div>
              <div className="field">
                <label>Est. Duration (min)</label>
                <input type="number" min="10" required value={procForm.defaultDurationMinutes} onChange={e => setProcForm(f => ({ ...f, defaultDurationMinutes: e.target.value }))} />
              </div>
              <div className="field">
                <label>Default Anesthesia</label>
                <select value={procForm.defaultAnesthesiaType} onChange={e => setProcForm(f => ({ ...f, defaultAnesthesiaType: e.target.value }))}>
                  {ANESTH_TYPES.map(a => <option key={a} value={a}>{a}</option>)}
                </select>
              </div>
              <div className="field">
                <label>Billing Mode</label>
                <select value={procForm.billingMode} onChange={e => setProcForm(f => ({ ...f, billingMode: e.target.value }))}>
                  <option value="PACKAGE">PACKAGE (Bundled)</option>
                  <option value="ITEMIZED">ITEMIZED (Fee Split + Room)</option>
                  <option value="AAROGYASRI">Aarogyasri</option>
                  <option value="EHS">EHS</option>
                  <option value="INSURANCE">Insurance</option>
                </select>
              </div>
              <div className="field">
                <label>OP / Day-Care Rate (₹)</label>
                <input type="number" min="0" step="0.01" required value={procForm.opRate} onChange={e => setProcForm(f => ({ ...f, opRate: e.target.value }))} />
              </div>
              <div className="field">
                <label>IP General Rate (₹)</label>
                <input type="number" min="0" step="0.01" required value={procForm.ipGeneralRate} onChange={e => setProcForm(f => ({ ...f, ipGeneralRate: e.target.value }))} />
              </div>
              <div className="field">
                <label>IP Special/Pvt Rate (₹)</label>
                <input type="number" min="0" step="0.01" required value={procForm.ipSpecialRate} onChange={e => setProcForm(f => ({ ...f, ipSpecialRate: e.target.value }))} />
              </div>
              <div className="field">
                <label>IP ICU Rate (₹)</label>
                <input type="number" min="0" step="0.01" required value={procForm.ipIcuRate} onChange={e => setProcForm(f => ({ ...f, ipIcuRate: e.target.value }))} />
              </div>
            </div>

            <div className="four-col-grid">
              <div className="field">
                <label>Surgeon % / Anesth % / OT %</label>
                <div style={{ display: 'flex', gap: 6 }}>
                  <input type="number" min="0" max="100" value={procForm.surgeonFeePercent} onChange={e => setProcForm(f => ({ ...f, surgeonFeePercent: e.target.value }))} title="Surgeon %" />
                  <input type="number" min="0" max="100" value={procForm.anesthetistFeePercent} onChange={e => setProcForm(f => ({ ...f, anesthetistFeePercent: e.target.value }))} title="Anesthetist %" />
                  <input type="number" min="0" max="100" value={procForm.otRoomFeePercent} onChange={e => setProcForm(f => ({ ...f, otRoomFeePercent: e.target.value }))} title="OT Room %" />
                </div>
              </div>
              <div className="field">
                <label>Blood Crossmatch Needed?</label>
                <select value={procForm.requiresBlood ? 'YES' : 'NO'} onChange={e => setProcForm(f => ({ ...f, requiresBlood: e.target.value === 'YES' }))}>
                  <option value="NO">No</option>
                  <option value="YES">Yes (PRBC Reserve)</option>
                </select>
              </div>
              <div className="field">
                <label>Default Blood Units</label>
                <input type="number" min="0" value={procForm.defaultBloodUnits} onChange={e => setProcForm(f => ({ ...f, defaultBloodUnits: e.target.value }))} />
              </div>
              <div className="field">
                <label>Pre-Op Prep Instructions</label>
                <input value={procForm.prepInstructions} onChange={e => setProcForm(f => ({ ...f, prepInstructions: e.target.value }))} placeholder="8 hrs NPO, labs..." />
              </div>
            </div>

            <div className="form-actions">
              <button type="submit" className="btn primary" disabled={busy}>
                <PlusCircle size={15} /> {editProcId ? 'Update Procedure' : 'Save Procedure'}
              </button>
              {editProcId && (
                <button type="button" className="btn light" onClick={() => setEditProcId(null)}>
                  <RotateCcw size={15} /> Cancel Edit
                </button>
              )}
            </div>
          </form>

          <div className="card search-card">
            <h2 style={{ marginTop: 0 }}>Configured Surgical Procedures ({procedures.length})</h2>
            <div className="table-wrap">
              <table className="data-table fit-page-table">
                <thead>
                  <tr>
                    <th style={{ width: '16%' }}>Code</th>
                    <th style={{ width: '24%' }}>Procedure &amp; Specialty</th>
                    <th style={{ width: '16%' }}>Duration / Anesth</th>
                    <th style={{ width: '12%' }}>Mode</th>
                    <th style={{ width: '18%' }}>OP / IP Gen / IP Spl</th>
                    <th style={{ width: '14%' }}>Action</th>
                  </tr>
                </thead>
                <tbody>
                  {procsPag.pagedItems.map(p => (
                    <tr key={p.id}>
                      <td><b>{p.procedureCode}</b><small>{p.icdPcsCode || '-'}</small></td>
                      <td><b>{p.name}</b><small>{p.specialty} · {p.complexity}</small></td>
                      <td>{p.defaultDurationMinutes} min<small>{p.defaultAnesthesiaType}</small></td>
                      <td><span className="pill blue">{p.billingMode}</span></td>
                      <td>{formatMoney(p.opRate)} / {formatMoney(p.ipGeneralRate)} / {formatMoney(p.ipSpecialRate)}</td>
                      <td>
                        <button type="button" className="btn outline btn-sm" onClick={() => { setEditProcId(p.id); setProcForm({ ...p, icdPcsCode: p.icdPcsCode || '', prepInstructions: p.prepInstructions || '', defaultDurationMinutes: String(p.defaultDurationMinutes), opRate: String(p.opRate), ipGeneralRate: String(p.ipGeneralRate), ipSpecialRate: String(p.ipSpecialRate), ipIcuRate: String(p.ipIcuRate), surgeonFeePercent: String(p.surgeonFeePercent), anesthetistFeePercent: String(p.anesthetistFeePercent), otRoomFeePercent: String(p.otRoomFeePercent), defaultBloodUnits: String(p.defaultBloodUnits) }); scrollElementIntoView(procFormRef.current, 'start'); }}>
                          <Edit3 size={12} />
                        </button>{' '}
                        <button type="button" className="btn light btn-sm" onClick={async () => { await toggleOtProcedureActive(p.id); loadAll(); }}>
                          {p.active ? 'Active' : 'Inactive'}
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <PaginationBar {...procsPag.paginationProps} />
          </div>
        </>
      )}

      {subTab === 'rooms' && (
        <>
          <form ref={roomFormRef} className="card form-card" onSubmit={submitRoom}>
            <h2 style={{ marginTop: 0 }}>{editRoomId ? 'Edit OT Suite' : 'Add OT Suite / Room'}</h2>
            <div className="four-col-grid">
              <div className="field">
                <label>Room Code *</label>
                <input required value={roomForm.roomCode} onChange={e => setRoomForm(f => ({ ...f, roomCode: e.target.value }))} placeholder="OT-1" />
              </div>
              <div className="field">
                <label>Room Name *</label>
                <input required value={roomForm.roomName} onChange={e => setRoomForm(f => ({ ...f, roomName: e.target.value }))} placeholder="Modular OT-1" />
              </div>
              <div className="field">
                <label>Type</label>
                <select value={roomForm.roomType} onChange={e => setRoomForm(f => ({ ...f, roomType: e.target.value }))}>
                  {ROOM_TYPES.map(t => <option key={t} value={t}>{t}</option>)}
                </select>
              </div>
              <div className="field">
                <label>Floor</label>
                <input value={roomForm.floor} onChange={e => setRoomForm(f => ({ ...f, floor: e.target.value }))} />
              </div>
              <div className="field">
                <label>Primary Specialty</label>
                <input value={roomForm.specialty} onChange={e => setRoomForm(f => ({ ...f, specialty: e.target.value }))} />
              </div>
              <div className="field">
                <label>Hourly Rate (₹)</label>
                <input type="number" min="0" step="0.01" required value={roomForm.hourlyRate} onChange={e => setRoomForm(f => ({ ...f, hourlyRate: e.target.value }))} />
              </div>
              <div className="field">
                <label>Turnover Buffer (min)</label>
                <input type="number" min="0" value={roomForm.turnoverMinutes} onChange={e => setRoomForm(f => ({ ...f, turnoverMinutes: e.target.value }))} />
              </div>
              <div className="field">
                <label>HEPA / Laminar Certified</label>
                <select value={roomForm.hepaCertified ? 'YES' : 'NO'} onChange={e => setRoomForm(f => ({ ...f, hepaCertified: e.target.value === 'YES' }))}>
                  <option value="YES">Yes</option>
                  <option value="NO">No</option>
                </select>
              </div>
            </div>
            <div className="form-actions">
              <button type="submit" className="btn primary" disabled={busy}>
                <PlusCircle size={15} /> {editRoomId ? 'Update OT Suite' : 'Save OT Suite'}
              </button>
              {editRoomId && (
                <button type="button" className="btn light" onClick={() => setEditRoomId(null)}>Cancel</button>
              )}
            </div>
          </form>

          <div className="card search-card">
            <h2 style={{ marginTop: 0 }}>OT Suites ({rooms.length})</h2>
            <div className="table-wrap">
              <table className="data-table fit-page-table">
                <thead>
                  <tr>
                    <th>Code</th>
                    <th>Name</th>
                    <th>Type / Floor</th>
                    <th>Hourly Rate</th>
                    <th>Turnover</th>
                    <th>Status</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {roomsPag.pagedItems.map(r => (
                    <tr key={r.id}>
                      <td><b>{r.roomCode}</b></td>
                      <td>{r.roomName}<small>{r.specialty || '-'}</small></td>
                      <td>{r.roomType} · {r.floor || '-'}</td>
                      <td>{formatMoney(r.hourlyRate)}/hr</td>
                      <td>{r.turnoverMinutes} min</td>
                      <td><span className="pill">{r.status}</span></td>
                      <td>
                        <button type="button" className="btn outline btn-sm" onClick={() => { setEditRoomId(r.id); setRoomForm({ ...r, floor: r.floor || '', specialty: r.specialty || '', hourlyRate: String(r.hourlyRate), turnoverMinutes: String(r.turnoverMinutes) }); scrollElementIntoView(roomFormRef.current, 'start'); }}>
                          <Edit3 size={12} />
                        </button>{' '}
                        <button type="button" className="btn light btn-sm" onClick={async () => { await toggleOtRoomActive(r.id); loadAll(); }}>
                          {r.active ? 'Active' : 'Inactive'}
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <PaginationBar {...roomsPag.paginationProps} />
          </div>
        </>
      )}

      {subTab === 'equipment' && (
        <>
          <form ref={eqFormRef} className="card form-card" onSubmit={submitEquipment}>
            <h2 style={{ marginTop: 0 }}>{editEqId ? 'Edit Equipment / CSSD Tray' : 'Add OT Equipment or CSSD Sterile Tray'}</h2>
            <div className="four-col-grid">
              <div className="field">
                <label>Code *</label>
                <input required value={eqForm.equipmentCode} onChange={e => setEqForm(f => ({ ...f, equipmentCode: e.target.value }))} placeholder="CSSD-LAP-01" />
              </div>
              <div className="field">
                <label>Name *</label>
                <input required value={eqForm.name} onChange={e => setEqForm(f => ({ ...f, name: e.target.value }))} placeholder="Laparoscopy Instrument Tray" />
              </div>
              <div className="field">
                <label>Category</label>
                <select value={eqForm.category} onChange={e => setEqForm(f => ({ ...f, category: e.target.value }))}>
                  <option value="EQUIPMENT">Capital Equipment</option>
                  <option value="CSSD_TRAY">CSSD Sterile Tray</option>
                </select>
              </div>
              <div className="field">
                <label>Quantity</label>
                <input type="number" min="1" required value={eqForm.totalQuantity} onChange={e => setEqForm(f => ({ ...f, totalQuantity: e.target.value }))} />
              </div>
              <div className="field">
                <label>Autoclave / Sterilization Batch</label>
                <input value={eqForm.sterilizationBatch} onChange={e => setEqForm(f => ({ ...f, sterilizationBatch: e.target.value }))} />
              </div>
              <div className="field">
                <label>Load Number</label>
                <input value={eqForm.loadNumber} onChange={e => setEqForm(f => ({ ...f, loadNumber: e.target.value }))} placeholder="e.g. LOAD-04" />
              </div>
              <div className="field">
                <label>Sterilized Date (YYYY-MM-DD)</label>
                <input type="date" min={!editEqId ? getTodayIso() : undefined} value={eqForm.sterilizationDate} onChange={e => setEqForm(f => ({ ...f, sterilizationDate: e.target.value }))} />
              </div>
              <div className="field">
                <label>Sterility Expiry (YYYY-MM-DD)</label>
                <input type="date" min={eqForm.sterilizationDate || getTodayIso()} value={eqForm.sterilizationExpiry} onChange={e => setEqForm(f => ({ ...f, sterilizationExpiry: e.target.value }))} />
              </div>
              <div className="field span-2">
                <label>Notes</label>
                <input value={eqForm.notes} onChange={e => setEqForm(f => ({ ...f, notes: e.target.value }))} />
              </div>
            </div>
            <div className="form-actions">
              <button type="submit" className="btn primary" disabled={busy}>
                <PlusCircle size={15} /> {editEqId ? 'Update Item' : 'Save Item'}
              </button>
              {editEqId && (
                <button type="button" className="btn light" onClick={() => setEditEqId(null)}>Cancel</button>
              )}
            </div>
          </form>

          <div className="card search-card">
            <h2 style={{ marginTop: 0 }}>Equipment &amp; CSSD Trays ({equipment.length})</h2>
            <div className="table-wrap">
              <table className="data-table fit-page-table">
                <thead>
                  <tr>
                    <th>Code</th>
                    <th>Name</th>
                    <th>Category</th>
                    <th>Qty</th>
                    <th>Load #</th>
                    <th>Sterilization Batch / Expiry</th>
                    <th>Status</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {equipPag.pagedItems.map(eq => (
                    <tr key={eq.id}>
                      <td><b>{eq.equipmentCode}</b></td>
                      <td>{eq.name}<small>{eq.notes || '-'}</small></td>
                      <td><span className="pill blue">{eq.category}</span></td>
                      <td>{eq.totalQuantity}</td>
                      <td>{eq.loadNumber || '-'}</td>
                      <td>{eq.sterilizationBatch || '-'}<small>Exp: {eq.sterilizationExpiry || '-'}</small></td>
                      <td><span className="pill">{eq.status}</span></td>
                      <td>
                        <button type="button" className="btn outline btn-sm" onClick={() => { setEditEqId(eq.id); setEqForm({ ...eq, sterilizationBatch: eq.sterilizationBatch || '', loadNumber: eq.loadNumber || '', sterilizationDate: eq.sterilizationDate || '', sterilizationExpiry: eq.sterilizationExpiry || '', notes: eq.notes || '', totalQuantity: String(eq.totalQuantity) }); scrollElementIntoView(eqFormRef.current, 'start'); }}>
                          <Edit3 size={12} />
                        </button>{' '}
                        <button type="button" className="btn light btn-sm" onClick={async () => { await toggleOtEquipmentActive(eq.id); loadAll(); }}>
                          {eq.active ? 'Active' : 'Inactive'}
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <PaginationBar {...equipPag.paginationProps} />
          </div>
        </>
      )}
    </div>
  );
}
