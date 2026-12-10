import React, { useEffect, useState } from 'react';
import { FlaskConical, Layers, RefreshCw } from 'lucide-react';
import {
  getBloodBankCollections,
  getBloodBankInventory,
  getBloodBankLabTests,
  prepareBloodComponents,
  saveBloodBankLabTest
} from './api';
import { extractErrorMessage, formatDateTimePayload, getCurrentDateTimeLocal } from './opUtils';
import PaginationBar, { usePagination } from './PaginationBar';

const COMPONENT_DEFAULTS = {
  WHOLE_BLOOD: { vol: 450, equip: 'Blood Centre Fridge #1 (2-6°C)', days: 35 },
  PRBC: { vol: 280, equip: 'Blood Centre Fridge #1 (2-6°C)', days: 42 },
  WASHED_RBC: { vol: 200, equip: 'Blood Centre Fridge #1 (2-6°C)', days: 1 },
  FFP: { vol: 220, equip: 'Deep Freezer (-30°C)', days: 365 },
  PRP: { vol: 220, equip: 'Platelet Incubator & Agitator (20-24°C)', days: 5 },
  PLATELET_RDP: { vol: 60, equip: 'Platelet Incubator & Agitator (20-24°C)', days: 5 },
  PLATELET_SDP: { vol: 250, equip: 'Platelet Incubator & Agitator (20-24°C)', days: 5 },
  SINGLE_DONOR_PLASMA: { vol: 250, equip: 'Deep Freezer (-30°C)', days: 365 },
  CRYOPRECIPITATE: { vol: 25, equip: 'Deep Freezer (-30°C)', days: 365 },
  CRYO_POOR_PLASMA: { vol: 200, equip: 'Deep Freezer (-30°C)', days: 365 },
  OTHERS: { vol: 250, equip: 'Blood Centre Fridge #1 (2-6°C)', days: 35 }
};

const EMPTY_LAB_FORM = {
  collectionId: '',
  sampleBarcode: '',
  aboGroup: '',
  rhTyping: '',
  hivStatus: '',
  hbsagStatus: '',
  hcvStatus: '',
  syphilisStatus: '',
  malariaStatus: '',
  testMethod: '',
  kitLotNumber: '',
  technician: '',
  verifiedBy: '',
  finalStatus: ''
};

function formatTtiDisplay(val) {
  const map = {
    NON_REACTIVE: 'Non-Reactive',
    REACTIVE: 'Reactive',
    POSITIVE: 'Positive',
    NEGATIVE: 'Negative',
    NOT_FOUND: 'Not-Found',
    FOUND: 'Found'
  };
  return map[val] || val || '—';
}

function calcExpiryLocal(prepLocal, days) {
  const base = prepLocal ? new Date(prepLocal) : new Date();
  if (Number.isNaN(base.getTime())) return '';
  base.setDate(base.getDate() + days);
  const pad = n => String(n).padStart(2, '0');
  return `${base.getFullYear()}-${pad(base.getMonth() + 1)}-${pad(base.getDate())}T${pad(base.getHours())}:${pad(base.getMinutes())}`;
}

export default function BloodBankLabComponentScreen({ canEdit = false, user }) {
  const [collections, setCollections] = useState([]);
  const [labTests, setLabTests] = useState([]);
  const [components, setComponents] = useState([]);
  const [loading, setLoading] = useState(false);
  const [notice, setNotice] = useState({ type: '', text: '' });

  const [labForm, setLabForm] = useState(EMPTY_LAB_FORM);
  const [savingLab, setSavingLab] = useState(false);
  const labTestsPag = usePagination(labTests, 10);
  const componentsPag = usePagination(components, 10);

  const nowLocal = getCurrentDateTimeLocal();
  const [compForm, setCompForm] = useState({
    collectionId: '',
    componentType: '',
    componentBagNumber: '',
    volumeMl: '',
    preparationDateTime: nowLocal,
    expiryDateTime: '',
    storageCentre: '',
    storageEquipment: '',
    shelfPosition: '',
    preparedBy: '',
    verifiedBy: ''
  });
  const [savingComp, setSavingComp] = useState(false);

  const loadAll = async () => {
    setLoading(true);
    try {
      const [cRes, lRes, iRes] = await Promise.all([
        getBloodBankCollections({}),
        getBloodBankLabTests({}),
        getBloodBankInventory({})
      ]);
      setCollections(cRes.data || []);
      setLabTests(lRes.data || []);
      setComponents(iRes.data || []);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load Lab & Component data.') });
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadAll();
  }, []);

  const handleCollectionSelectForLab = collectionId => {
    const col = collections.find(c => String(c.id) === String(collectionId));
    let abo = '';
    let rh = '';
    if (col?.bloodGroup) {
      if (col.bloodGroup.toLowerCase() === 'other' || col.bloodGroup.toLowerCase() === 'others') {
        abo = 'OTHER';
        rh = 'POSITIVE';
      } else {
        rh = col.bloodGroup.endsWith('-') ? 'NEGATIVE' : 'POSITIVE';
        abo = col.bloodGroup.replace(/[+-]/g, '') || '';
      }
    }
    setLabForm(prev => ({
      ...prev,
      collectionId,
      sampleBarcode: col ? `SMP-${col.collectionBagNumber}` : '',
      aboGroup: abo,
      rhTyping: rh
    }));
  };

  const handleMarkerChange = (field, val) => {
    setLabForm(prev => {
      const next = { ...prev, [field]: val };
      const anyReactive =
        next.hivStatus === 'REACTIVE' ||
        next.hbsagStatus === 'REACTIVE' ||
        next.hcvStatus === 'REACTIVE' ||
        next.syphilisStatus === 'POSITIVE' ||
        next.malariaStatus === 'FOUND';
      const allClear =
        next.hivStatus === 'NON_REACTIVE' &&
        next.hbsagStatus === 'NON_REACTIVE' &&
        next.hcvStatus === 'NON_REACTIVE' &&
        next.syphilisStatus === 'NEGATIVE' &&
        next.malariaStatus === 'NOT_FOUND';
      return {
        ...next,
        finalStatus: anyReactive ? 'REACTIVE' : allClear ? 'SUITABLE' : next.finalStatus
      };
    });
  };

  const handleSaveLab = async e => {
    e.preventDefault();
    setSavingLab(true);
    setNotice({ type: '', text: '' });
    try {
      const res = await saveBloodBankLabTest({
        ...labForm,
        collectionId: Number(labForm.collectionId)
      });
      setNotice({
        type: 'success',
        text: `Lab screening for ${res.data.donationCode} recorded as ${res.data.finalStatus}.`
      });
      setLabForm(EMPTY_LAB_FORM);
      await loadAll();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to save lab screening.') });
    } finally {
      setSavingLab(false);
    }
  };

  const handleComponentTypeChange = componentType => {
    if (!componentType) {
      setCompForm(prev => ({
        ...prev,
        componentType: '',
        volumeMl: '',
        storageEquipment: '',
        expiryDateTime: ''
      }));
      return;
    }
    const cfg = COMPONENT_DEFAULTS[componentType] || COMPONENT_DEFAULTS.OTHERS;
    setCompForm(prev => ({
      ...prev,
      componentType,
      volumeMl: String(cfg.vol),
      storageEquipment: cfg.equip,
      expiryDateTime: calcExpiryLocal(prev.preparationDateTime, cfg.days)
    }));
  };

  const handlePrepareComponent = async e => {
    e.preventDefault();
    setSavingComp(true);
    setNotice({ type: '', text: '' });
    try {
      const res = await prepareBloodComponents({
        ...compForm,
        collectionId: Number(compForm.collectionId),
        volumeMl: compForm.volumeMl ? Number(compForm.volumeMl) : null,
        preparationDateTime: formatDateTimePayload(compForm.preparationDateTime),
        expiryDateTime: formatDateTimePayload(compForm.expiryDateTime)
      });
      setNotice({
        type: 'success',
        text: `Component ${res.data.componentType} (${res.data.componentBagNumber}) added to inventory.`
      });
      setCompForm({
        collectionId: '',
        componentType: '',
        componentBagNumber: '',
        volumeMl: '',
        preparationDateTime: getCurrentDateTimeLocal(),
        expiryDateTime: '',
        storageCentre: '',
        storageEquipment: '',
        shelfPosition: '',
        preparedBy: '',
        verifiedBy: ''
      });
      await loadAll();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to prepare component.') });
    } finally {
      setSavingComp(false);
    }
  };

  const pendingOrAllCollections = collections.filter(c => c.collectionStatus !== 'FAILED');
  const suitableCollections = collections.filter(c => c.labStatus === 'SUITABLE');

  return (
    <div className="old-reg-stack">
      {notice.text && (
        <div className={`notice ${notice.type === 'error' ? 'error' : 'success'}`}>{notice.text}</div>
      )}

      {canEdit && (
        <div className="card form-card">
          <div className="section-title">
            <div className="section-icon" style={{ background: '#e0e7ff', color: '#3730a3' }}>
              <FlaskConical size={18} />
            </div>
            <div>
              <h2>3. Laboratory Testing (ABO/Rh &amp; TTI Screening)</h2>
              <p>Perform infectious disease screening and blood group confirmation before component release.</p>
            </div>
          </div>

          <form onSubmit={handleSaveLab} className="form-grid">
            <div className="field" style={{ gridColumn: 'span 2' }}>
              <label>Donation ID *</label>
              <select
                required
                value={labForm.collectionId}
                onChange={e => handleCollectionSelectForLab(e.target.value)}
              >
                <option value="">-- Select Blood Collection --</option>
                {pendingOrAllCollections.map(c => (
                  <option key={c.id} value={c.id}>
                    {c.donationCode} · {c.donorName} · Bag {c.collectionBagNumber} · {c.bloodGroup} · Status: {c.labStatus}
                  </option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Sample Barcode *</label>
              <input
                required
                value={labForm.sampleBarcode}
                onChange={e => setLabForm({ ...labForm, sampleBarcode: e.target.value })}
                placeholder="Sample barcode"
              />
            </div>
            <div className="field">
              <label>ABO Grouping *</label>
              <select
                required
                value={labForm.aboGroup}
                onChange={e => setLabForm({ ...labForm, aboGroup: e.target.value })}
              >
                <option value="">-- Select ABO Group --</option>
                <option value="A">A</option>
                <option value="B">B</option>
                <option value="AB">AB</option>
                <option value="O">O</option>
                <option value="OTHER">Other</option>
              </select>
            </div>
            <div className="field">
              <label>Rh Typing *</label>
              <select
                required
                value={labForm.rhTyping}
                onChange={e => setLabForm({ ...labForm, rhTyping: e.target.value })}
              >
                <option value="">-- Select Rh Typing --</option>
                <option value="POSITIVE">Positive</option>
                <option value="NEGATIVE">Negative</option>
              </select>
            </div>
            <div className="field">
              <label>HIV 1 &amp; 2 *</label>
              <select
                required
                value={labForm.hivStatus}
                onChange={e => handleMarkerChange('hivStatus', e.target.value)}
              >
                <option value="">-- Select HIV Result --</option>
                <option value="NON_REACTIVE">Non-Reactive</option>
                <option value="REACTIVE">Reactive</option>
              </select>
            </div>
            <div className="field">
              <label>HBsAg *</label>
              <select
                required
                value={labForm.hbsagStatus}
                onChange={e => handleMarkerChange('hbsagStatus', e.target.value)}
              >
                <option value="">-- Select HBsAg Result --</option>
                <option value="NON_REACTIVE">Non-Reactive</option>
                <option value="REACTIVE">Reactive</option>
              </select>
            </div>
            <div className="field">
              <label>HCV *</label>
              <select
                required
                value={labForm.hcvStatus}
                onChange={e => handleMarkerChange('hcvStatus', e.target.value)}
              >
                <option value="">-- Select HCV Result --</option>
                <option value="NON_REACTIVE">Non-Reactive</option>
                <option value="REACTIVE">Reactive</option>
              </select>
            </div>
            <div className="field">
              <label>Syphilis (RPR / VDRL) *</label>
              <select
                required
                value={labForm.syphilisStatus}
                onChange={e => handleMarkerChange('syphilisStatus', e.target.value)}
              >
                <option value="">-- Select Syphilis Result --</option>
                <option value="POSITIVE">Positive</option>
                <option value="NEGATIVE">Negative</option>
              </select>
            </div>
            <div className="field">
              <label>Malaria *</label>
              <select
                required
                value={labForm.malariaStatus}
                onChange={e => handleMarkerChange('malariaStatus', e.target.value)}
              >
                <option value="">-- Select Malaria Result --</option>
                <option value="NOT_FOUND">Not-Found</option>
                <option value="FOUND">Found</option>
              </select>
            </div>
            <div className="field">
              <label>Test Method</label>
              <select
                value={labForm.testMethod}
                onChange={e => setLabForm({ ...labForm, testMethod: e.target.value })}
              >
                <option value="">-- Select Test Method --</option>
                <option value="ELISA">ELISA</option>
                <option value="CLIA">CLIA</option>
                <option value="NAT">NAT</option>
                <option value="RAPID">Rapid Card</option>
              </select>
            </div>
            <div className="field">
              <label>Test Kit / Lot Number</label>
              <input
                value={labForm.kitLotNumber}
                onChange={e => setLabForm({ ...labForm, kitLotNumber: e.target.value })}
                placeholder="Kit lot details"
              />
            </div>
            <div className="field">
              <label>Technician</label>
              <input
                value={labForm.technician}
                onChange={e => setLabForm({ ...labForm, technician: e.target.value })}
                placeholder="Technician name"
              />
            </div>
            <div className="field">
              <label>Verified By</label>
              <input
                value={labForm.verifiedBy}
                onChange={e => setLabForm({ ...labForm, verifiedBy: e.target.value })}
                placeholder="Authorized reviewer"
              />
            </div>
            <div className="field">
              <label>Final Status *</label>
              <select
                required
                value={labForm.finalStatus}
                onChange={e => setLabForm({ ...labForm, finalStatus: e.target.value })}
              >
                <option value="">-- Select Final Status --</option>
                <option value="SUITABLE">SUITABLE</option>
                <option value="QUARANTINE">QUARANTINE</option>
                <option value="REACTIVE">REACTIVE</option>
              </select>
            </div>
            <div className="field" style={{ display: 'flex', alignItems: 'flex-end' }}>
              <button type="submit" className="btn primary" disabled={savingLab}>
                {savingLab ? 'Saving...' : 'Save Lab Result'}
              </button>
            </div>
          </form>
        </div>
      )}

      {canEdit && (
        <div className="card form-card">
          <div className="section-title">
            <div className="section-icon" style={{ background: '#dcfce7', color: '#166534' }}>
              <Layers size={18} />
            </div>
            <div>
              <h2>4. Component Preparation &amp; Release</h2>
              <p>Split SUITABLE donations into PRBC, FFP, Platelets, Cryoprecipitate, or Whole Blood with expiry.</p>
            </div>
          </div>

          <form onSubmit={handlePrepareComponent} className="form-grid">
            <div className="field" style={{ gridColumn: 'span 2' }}>
              <label>SUITABLE Donation *</label>
              <select
                required
                value={compForm.collectionId}
                onChange={e => setCompForm({ ...compForm, collectionId: e.target.value })}
              >
                <option value="">-- Select TTI-Cleared SUITABLE Donation --</option>
                {suitableCollections.map(c => (
                  <option key={c.id} value={c.id}>
                    {c.donationCode} · {c.donorName} · Parent Bag {c.collectionBagNumber} ({c.bagType}) · {c.bloodGroup}
                  </option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Component Type *</label>
              <select
                required
                value={compForm.componentType}
                onChange={e => handleComponentTypeChange(e.target.value)}
              >
                <option value="">-- Select Component Type --</option>
                <option value="WHOLE_BLOOD">Whole Blood (35d)</option>
                <option value="PRBC">PRBC (42d)</option>
                <option value="WASHED_RBC">Washed RBC (24h)</option>
                <option value="FFP">FFP (365d)</option>
                <option value="PRP">PRP (5d)</option>
                <option value="PLATELET_RDP">Platelet Concentrate (5d)</option>
                <option value="PLATELET_SDP">Single Donor Platelet (5d)</option>
                <option value="SINGLE_DONOR_PLASMA">Single Donor Plasma (365d)</option>
                <option value="CRYOPRECIPITATE">Cryo Precipitate (365d)</option>
                <option value="CRYO_POOR_PLASMA">Cryo Poor Plasma (365d)</option>
                <option value="OTHERS">Others (35d)</option>
              </select>
            </div>
            <div className="field">
              <label>Component Bag Number (Auto if blank)</label>
              <input
                value={compForm.componentBagNumber}
                onChange={e => setCompForm({ ...compForm, componentBagNumber: e.target.value })}
                placeholder="Auto-generated unique ID"
              />
            </div>
            <div className="field">
              <label>Volume (mL)</label>
              <input
                type="number"
                value={compForm.volumeMl}
                onChange={e => setCompForm({ ...compForm, volumeMl: e.target.value })}
                placeholder="Volume in mL"
              />
            </div>
            <div className="field">
              <label>Preparation Date &amp; Time</label>
              <input
                type="datetime-local"
                value={compForm.preparationDateTime}
                onChange={e => {
                  const cfg = compForm.componentType ? (COMPONENT_DEFAULTS[compForm.componentType] || COMPONENT_DEFAULTS.OTHERS) : null;
                  setCompForm({
                    ...compForm,
                    preparationDateTime: e.target.value,
                    expiryDateTime: cfg ? calcExpiryLocal(e.target.value, cfg.days) : compForm.expiryDateTime
                  });
                }}
              />
            </div>
            <div className="field">
              <label>Expiry Date &amp; Time</label>
              <input
                type="datetime-local"
                value={compForm.expiryDateTime}
                onChange={e => setCompForm({ ...compForm, expiryDateTime: e.target.value })}
              />
            </div>
            <div className="field">
              <label>Storage Centre</label>
              <input
                value={compForm.storageCentre}
                onChange={e => setCompForm({ ...compForm, storageCentre: e.target.value })}
                placeholder="e.g. Main Hospital Blood Centre"
              />
            </div>
            <div className="field">
              <label>Storage Equipment</label>
              <input
                value={compForm.storageEquipment}
                onChange={e => setCompForm({ ...compForm, storageEquipment: e.target.value })}
                placeholder="e.g. Blood Centre Fridge / Deep Freezer"
              />
            </div>
            <div className="field">
              <label>Shelf / Rack Position</label>
              <input
                value={compForm.shelfPosition}
                onChange={e => setCompForm({ ...compForm, shelfPosition: e.target.value })}
                placeholder="e.g. Rack-A1"
              />
            </div>
            <div className="field">
              <label>Prepared By</label>
              <input
                value={compForm.preparedBy}
                onChange={e => setCompForm({ ...compForm, preparedBy: e.target.value })}
                placeholder="Staff name"
              />
            </div>
            <div className="field">
              <label>Verified By</label>
              <input
                value={compForm.verifiedBy}
                onChange={e => setCompForm({ ...compForm, verifiedBy: e.target.value })}
                placeholder="Verifier name"
              />
            </div>
            <div className="field" style={{ display: 'flex', alignItems: 'flex-end' }}>
              <button type="submit" className="btn primary" disabled={savingComp}>
                {savingComp ? 'Preparing...' : 'Prepare & Release Component'}
              </button>
            </div>
          </form>
        </div>
      )}

      <div className="card search-card">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
          <h2 style={{ margin: 0 }}>Laboratory TTI Screening Register ({labTests.length})</h2>
          <button type="button" className="btn outline btn-sm" onClick={loadAll} disabled={loading}>
            <RefreshCw size={14} /> Refresh
          </button>
        </div>
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Donation ID</th>
                <th>Sample Barcode</th>
                <th>ABO / Rh</th>
                <th>HIV</th>
                <th>HBsAg</th>
                <th>HCV</th>
                <th>Syphilis / Malaria</th>
                <th>Method / Staff</th>
                <th>Final Status</th>
              </tr>
            </thead>
            <tbody>
              {labTests.length === 0 ? (
                <tr>
                  <td colSpan={9} style={{ textAlign: 'center', color: '#64748b' }}>
                    No lab screening entries recorded yet.
                  </td>
                </tr>
              ) : (
                labTestsPag.pagedItems.map(t => (
                  <tr key={t.id}>
                    <td>
                      <strong>{t.donationCode}</strong>
                      <div style={{ fontSize: 12, color: '#64748b' }}>{t.donorName}</div>
                    </td>
                    <td>{t.sampleBarcode}</td>
                    <td>
                      <strong>
                        {t.aboGroup === 'OTHER'
                          ? 'Other'
                          : `${t.aboGroup} ${t.rhTyping === 'NEGATIVE' ? '-' : '+'}`}
                      </strong>
                    </td>
                    <td>{formatTtiDisplay(t.hivStatus)}</td>
                    <td>{formatTtiDisplay(t.hbsagStatus)}</td>
                    <td>{formatTtiDisplay(t.hcvStatus)}</td>
                    <td>
                      {formatTtiDisplay(t.syphilisStatus)} / {formatTtiDisplay(t.malariaStatus)}
                    </td>
                    <td style={{ fontSize: 12 }}>
                      {t.testMethod} · {t.technician || '—'}
                    </td>
                    <td>
                      <span
                        className="pill"
                        style={
                          t.finalStatus === 'SUITABLE'
                            ? { background: '#dcfce7', color: '#166534' }
                            : t.finalStatus === 'REACTIVE'
                              ? { background: '#fee2e2', color: '#991b1b' }
                              : { background: '#fef3c7', color: '#92400e' }
                        }
                      >
                        {t.finalStatus}
                      </span>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
        <PaginationBar {...labTestsPag.paginationProps} />
      </div>

      <div className="card search-card">
        <h2 style={{ marginBottom: 12 }}>Prepared Component Bags ({components.length})</h2>
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Component Bag No</th>
                <th>Donation ID</th>
                <th>Group</th>
                <th>Component</th>
                <th>Vol</th>
                <th>Expiry</th>
                <th>Storage</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              {components.length === 0 ? (
                <tr>
                  <td colSpan={8} style={{ textAlign: 'center', color: '#64748b' }}>
                    No components prepared yet.
                  </td>
                </tr>
              ) : (
                componentsPag.pagedItems.map(u => (
                  <tr key={u.id}>
                    <td><strong>{u.componentBagNumber}</strong></td>
                    <td>{u.donationCode}</td>
                    <td>{u.bloodGroup}</td>
                    <td>{u.componentType}</td>
                    <td>{u.volumeMl} mL</td>
                    <td>{String(u.expiryDateTime || '').replace('T', ' ').slice(0, 16)}</td>
                    <td style={{ fontSize: 12 }}>
                      {u.storageEquipment} ({u.shelfPosition})
                    </td>
                    <td>{u.stockStatus}</td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
        <PaginationBar {...componentsPag.paginationProps} />
      </div>
    </div>
  );
}
