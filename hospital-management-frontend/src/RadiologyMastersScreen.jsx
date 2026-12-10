import React, { useEffect, useState } from 'react';
import { Edit3, FileText, PlusCircle, RefreshCw, RotateCcw, Scan, Settings } from 'lucide-react';
import {
  createRadiologyModality,
  createRadiologyStudy,
  createRadiologyTemplate,
  getRadiologyModalities,
  getRadiologyStudies,
  getRadiologyTemplates,
  syncRadiologyStudiesToServices,
  toggleRadiologyModalityStatus,
  toggleRadiologyStudyStatus,
  toggleRadiologyTemplateStatus,
  updateRadiologyModality,
  updateRadiologyStudy,
  updateRadiologyTemplate
} from './api';
import { extractErrorMessage, formatMoney } from './opUtils';
import PaginationBar, { usePagination } from './PaginationBar';

const MODALITY_TYPES = ['XRAY', 'USG', 'CT', 'MRI', 'ECG', 'ECHO', 'MAMMO', 'FLUORO'];

export default function RadiologyMastersScreen() {
  const [subTab, setSubTab] = useState('studies');
  const [notice, setNotice] = useState(null);
  const [busy, setBusy] = useState(false);

  const [modalities, setModalities] = useState([]);
  const [studies, setStudies] = useState([]);
  const [templates, setTemplates] = useState([]);
  const modalitiesPag = usePagination(modalities, 10);
  const studiesPag = usePagination(studies, 10);
  const templatesPag = usePagination(templates, 10);

  const [editModId, setEditModId] = useState(null);
  const [modForm, setModForm] = useState({
    modalityCode: '',
    modalityName: '',
    modalityType: 'XRAY',
    roomLocation: '',
    defaultTatHours: '4'
  });

  const [editStudyId, setEditStudyId] = useState(null);
  const [studyForm, setStudyForm] = useState({
    studyCode: '',
    studyName: '',
    modalityId: '',
    bodyPart: '',
    contrastApplicable: false,
    consentRequired: false,
    prepInstructions: '',
    tatHours: '4',
    opRate: '0',
    ipGeneralRate: '0',
    ipSpecialRate: '0',
    ipIcuRate: '0'
  });

  const [editTplId, setEditTplId] = useState(null);
  const [tplForm, setTplForm] = useState({
    templateCode: '',
    templateName: '',
    modalityType: 'XRAY',
    studyId: '',
    defaultTechnique: '',
    defaultFindings: '',
    defaultImpression: ''
  });

  const loadAll = async () => {
    try {
      const [mRes, sRes, tRes] = await Promise.all([
        getRadiologyModalities(),
        getRadiologyStudies(),
        getRadiologyTemplates()
      ]);
      setModalities(mRes.data || []);
      setStudies(sRes.data || []);
      setTemplates(tRes.data || []);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load radiology masters.') });
    }
  };

  useEffect(() => {
    loadAll();
  }, []);

  const submitModality = async e => {
    e.preventDefault();
    setBusy(true);
    setNotice(null);
    try {
      const payload = {
        ...modForm,
        defaultTatHours: Number(modForm.defaultTatHours || 4)
      };
      if (editModId) {
        await updateRadiologyModality(editModId, payload);
        setNotice({ type: 'success', text: 'Investigation updated.' });
      } else {
        await createRadiologyModality(payload);
        setNotice({ type: 'success', text: 'Investigation created.' });
      }
      setEditModId(null);
      setModForm({ modalityCode: '', modalityName: '', modalityType: 'XRAY', roomLocation: '', defaultTatHours: '4' });
      await loadAll();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to save investigation.') });
    } finally {
      setBusy(false);
    }
  };

  const submitStudy = async e => {
    e.preventDefault();
    setBusy(true);
    setNotice(null);
    try {
      const payload = {
        ...studyForm,
        modalityId: Number(studyForm.modalityId),
        tatHours: Number(studyForm.tatHours || 4),
        opRate: Number(studyForm.opRate || 0),
        ipGeneralRate: Number(studyForm.ipGeneralRate || 0),
        ipSpecialRate: Number(studyForm.ipSpecialRate || 0),
        ipIcuRate: Number(studyForm.ipIcuRate || 0)
      };
      if (editStudyId) {
        await updateRadiologyStudy(editStudyId, payload);
        setNotice({ type: 'success', text: 'Study & linked billing tariff updated.' });
      } else {
        await createRadiologyStudy(payload);
        setNotice({ type: 'success', text: 'Study created and synced to Billing Services.' });
      }
      setEditStudyId(null);
      setStudyForm({
        studyCode: '',
        studyName: '',
        modalityId: '',
        bodyPart: '',
        contrastApplicable: false,
        consentRequired: false,
        prepInstructions: '',
        tatHours: '4',
        opRate: '0',
        ipGeneralRate: '0',
        ipSpecialRate: '0',
        ipIcuRate: '0'
      });
      await loadAll();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to save study.') });
    } finally {
      setBusy(false);
    }
  };

  const submitTemplate = async e => {
    e.preventDefault();
    setBusy(true);
    setNotice(null);
    try {
      const payload = {
        ...tplForm,
        studyId: tplForm.studyId ? Number(tplForm.studyId) : null
      };
      if (editTplId) {
        await updateRadiologyTemplate(editTplId, payload);
        setNotice({ type: 'success', text: 'Report template updated.' });
      } else {
        await createRadiologyTemplate(payload);
        setNotice({ type: 'success', text: 'Report template created.' });
      }
      setEditTplId(null);
      setTplForm({
        templateCode: '',
        templateName: '',
        modalityType: 'XRAY',
        studyId: '',
        defaultTechnique: '',
        defaultFindings: '',
        defaultImpression: ''
      });
      await loadAll();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to save template.') });
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="old-reg-stack">
      <div className="tabs" style={{ marginBottom: 12 }}>
        <button type="button" className={subTab === 'studies' ? 'selected' : ''} onClick={() => setSubTab('studies')}>
          <Scan size={15} /> Study &amp; Tariff Master ({studies.length})
        </button>
        <button type="button" className={subTab === 'modalities' ? 'selected' : ''} onClick={() => setSubTab('modalities')}>
          <Settings size={15} /> Investigation Master ({modalities.length})
        </button>
        <button type="button" className={subTab === 'templates' ? 'selected' : ''} onClick={() => setSubTab('templates')}>
          <FileText size={15} /> Report Template Master ({templates.length})
        </button>
      </div>

      {notice && <div className={`notice ${notice.type}`}>{notice.text}</div>}

      {subTab === 'modalities' && (
        <>
          <form className="card form-card" onSubmit={submitModality}>
            <div className="section-title" style={{ marginTop: 0 }}>
              <div className="section-icon"><Settings size={18} /></div>
              <div>
                <h2>{editModId ? 'Edit Imaging Investigation' : 'Add Imaging Investigation'}</h2>
                <p>Configure imaging equipment rooms and default turnaround time (TAT) SLAs.</p>
              </div>
            </div>
            <div className="five-col-grid">
              <div className="field">
                <label>Investigation Code <b>*</b></label>
                <input required value={modForm.modalityCode} onChange={e => setModForm(f => ({ ...f, modalityCode: e.target.value }))} placeholder="MOD-CT" />
              </div>
              <div className="field">
                <label>Investigation Name <b>*</b></label>
                <input required value={modForm.modalityName} onChange={e => setModForm(f => ({ ...f, modalityName: e.target.value }))} placeholder="64-Slice CT" />
              </div>
              <div className="field">
                <label>Investigation Type <b>*</b></label>
                <select value={modForm.modalityType} onChange={e => setModForm(f => ({ ...f, modalityType: e.target.value }))}>
                  {MODALITY_TYPES.map(t => <option key={t} value={t}>{t}</option>)}
                </select>
              </div>
              <div className="field">
                <label>Room Location</label>
                <input value={modForm.roomLocation} onChange={e => setModForm(f => ({ ...f, roomLocation: e.target.value }))} placeholder="Basement CT Suite" />
              </div>
              <div className="field">
                <label>Default TAT (Hours) <b>*</b></label>
                <input type="number" min="1" required value={modForm.defaultTatHours} onChange={e => setModForm(f => ({ ...f, defaultTatHours: e.target.value }))} />
              </div>
            </div>
            <div className="form-actions">
              {editModId && (
                <button type="button" className="btn light" onClick={() => { setEditModId(null); setModForm({ modalityCode: '', modalityName: '', modalityType: 'XRAY', roomLocation: '', defaultTatHours: '4' }); }}>
                  <RotateCcw size={15} /> Cancel
                </button>
              )}
              <button type="submit" className="btn primary" disabled={busy}>
                <PlusCircle size={15} /> {editModId ? 'Update Investigation' : 'Save Investigation'}
              </button>
            </div>
          </form>

          <div className="card search-card">
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Code</th>
                    <th>Investigation Name</th>
                    <th>Type</th>
                    <th>Room</th>
                    <th>TAT (Hrs)</th>
                    <th>Status</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {modalitiesPag.pagedItems.map(m => (
                    <tr key={m.id}>
                      <td><b>{m.modalityCode}</b></td>
                      <td>{m.modalityName}</td>
                      <td><span className="badge locked-badge">{m.modalityType}</span></td>
                      <td>{m.roomLocation || '-'}</td>
                      <td>{m.defaultTatHours}h</td>
                      <td><span className={`badge ${m.active ? 'reg-new' : 'locked-badge'}`}>{m.active ? 'Active' : 'Inactive'}</span></td>
                      <td>
                        <div className="row-actions">
                          <button type="button" className="icon-btn" onClick={() => {
                            setEditModId(m.id);
                            setModForm({
                              modalityCode: m.modalityCode,
                              modalityName: m.modalityName,
                              modalityType: m.modalityType,
                              roomLocation: m.roomLocation || '',
                              defaultTatHours: String(m.defaultTatHours)
                            });
                          }}><Edit3 size={15} /></button>
                          <button type="button" className="badge-btn" onClick={async () => { await toggleRadiologyModalityStatus(m.id); await loadAll(); }}>
                            {m.active ? 'Deactivate' : 'Activate'}
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <PaginationBar {...modalitiesPag.paginationProps} />
          </div>
        </>
      )}

      {subTab === 'studies' && (
        <>
          <form className="card form-card" onSubmit={submitStudy}>
            <div className="section-title" style={{ marginTop: 0 }}>
              <div className="section-icon"><Scan size={18} /></div>
              <div className="section-heading-row" style={{ flex: 1 }}>
                <div>
                  <h2>{editStudyId ? 'Edit Radiology Study' : 'Add Radiology Study / Procedure'}</h2>
                  <p>Defines contrast/consent safety requirements and syncs automatically to Hospital Billing Tariffs (RAD category).</p>
                </div>
                <button
                  type="button"
                  className="btn outline btn-sm"
                  onClick={async () => {
                    const res = await syncRadiologyStudiesToServices();
                    setNotice({ type: 'success', text: `Synced ${res.data.syncedCount} study(ies) to Service Tariff Master.` });
                  }}
                >
                  <RefreshCw size={14} /> Sync to Billing Tariffs
                </button>
              </div>
            </div>
            <div className="four-col-grid">
              <div className="field">
                <label>Study Code <b>*</b></label>
                <input required value={studyForm.studyCode} onChange={e => setStudyForm(f => ({ ...f, studyCode: e.target.value }))} placeholder="RAD-CT-BRAIN" />
              </div>
              <div className="field span-2">
                <label>Study / Procedure Name <b>*</b></label>
                <input required value={studyForm.studyName} onChange={e => setStudyForm(f => ({ ...f, studyName: e.target.value }))} placeholder="CT Brain Plain" />
              </div>
              <div className="field">
                <label>Investigation <b>*</b></label>
                <select required value={studyForm.modalityId} onChange={e => setStudyForm(f => ({ ...f, modalityId: e.target.value }))}>
                  <option value="">Select investigation</option>
                  {modalities.filter(m => m.active).map(m => (
                    <option key={m.id} value={m.id}>{m.modalityName} ({m.modalityType})</option>
                  ))}
                </select>
              </div>
              <div className="field">
                <label>Body Part</label>
                <input value={studyForm.bodyPart} onChange={e => setStudyForm(f => ({ ...f, bodyPart: e.target.value }))} placeholder="Brain / Chest / Abdomen" />
              </div>
              <div className="field">
                <label>TAT (Hours) <b>*</b></label>
                <input type="number" min="1" required value={studyForm.tatHours} onChange={e => setStudyForm(f => ({ ...f, tatHours: e.target.value }))} />
              </div>
              <div className="field span-2">
                <label>Patient Preparation Instructions</label>
                <input value={studyForm.prepInstructions} onChange={e => setStudyForm(f => ({ ...f, prepInstructions: e.target.value }))} placeholder="e.g. 4 hrs fasting, serum creatinine required" />
              </div>
              <div className="field">
                <label>OP Rate (₹) <b>*</b></label>
                <input type="number" step="0.01" min="0" required value={studyForm.opRate} onChange={e => setStudyForm(f => ({ ...f, opRate: e.target.value }))} />
              </div>
              <div className="field">
                <label>IP General Rate (₹) <b>*</b></label>
                <input type="number" step="0.01" min="0" required value={studyForm.ipGeneralRate} onChange={e => setStudyForm(f => ({ ...f, ipGeneralRate: e.target.value }))} />
              </div>
              <div className="field">
                <label>IP Special Rate (₹) <b>*</b></label>
                <input type="number" step="0.01" min="0" required value={studyForm.ipSpecialRate} onChange={e => setStudyForm(f => ({ ...f, ipSpecialRate: e.target.value }))} />
              </div>
              <div className="field">
                <label>IP ICU Rate (₹) <b>*</b></label>
                <input type="number" step="0.01" min="0" required value={studyForm.ipIcuRate} onChange={e => setStudyForm(f => ({ ...f, ipIcuRate: e.target.value }))} />
              </div>
              <div className="field span-2" style={{ display: 'flex', gap: 18, alignItems: 'center' }}>
                <label style={{ display: 'flex', alignItems: 'center', gap: 6, margin: 0 }}>
                  <input type="checkbox" checked={studyForm.contrastApplicable} onChange={e => setStudyForm(f => ({ ...f, contrastApplicable: e.target.checked }))} />
                  Contrast Applicable (Allergy / Renal Check)
                </label>
                <label style={{ display: 'flex', alignItems: 'center', gap: 6, margin: 0 }}>
                  <input type="checkbox" checked={studyForm.consentRequired} onChange={e => setStudyForm(f => ({ ...f, consentRequired: e.target.checked }))} />
                  Signed Consent Required
                </label>
              </div>
            </div>
            <div className="form-actions">
              {editStudyId && (
                <button type="button" className="btn light" onClick={() => setEditStudyId(null)}>
                  <RotateCcw size={15} /> Cancel
                </button>
              )}
              <button type="submit" className="btn primary" disabled={busy}>
                <PlusCircle size={15} /> {editStudyId ? 'Update Study' : 'Save Study'}
              </button>
            </div>
          </form>

          <div className="card search-card">
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Code</th>
                    <th>Study Name</th>
                    <th>Investigation</th>
                    <th>Safety Flags</th>
                    <th>OP / IP Gen / ICU</th>
                    <th>Status</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {studiesPag.pagedItems.map(s => (
                    <tr key={s.id}>
                      <td><b>{s.studyCode}</b></td>
                      <td>
                        <b>{s.studyName}</b>
                        {s.bodyPart && <small>{s.bodyPart} · TAT {s.tatHours}h</small>}
                      </td>
                      <td>{s.modalityName} ({s.modalityType})</td>
                      <td>
                        {s.contrastApplicable && <span className="badge source-system">Contrast</span>}{' '}
                        {s.consentRequired && <span className="badge locked-badge">Consent</span>}
                        {!s.contrastApplicable && !s.consentRequired && 'Standard'}
                      </td>
                      <td>₹{formatMoney(s.opRate)} / ₹{formatMoney(s.ipGeneralRate)} / ₹{formatMoney(s.ipIcuRate)}</td>
                      <td><span className={`badge ${s.active ? 'reg-new' : 'locked-badge'}`}>{s.active ? 'Active' : 'Inactive'}</span></td>
                      <td>
                        <div className="row-actions">
                          <button type="button" className="icon-btn" onClick={() => {
                            setEditStudyId(s.id);
                            setStudyForm({
                              studyCode: s.studyCode,
                              studyName: s.studyName,
                              modalityId: String(s.modalityId),
                              bodyPart: s.bodyPart || '',
                              contrastApplicable: s.contrastApplicable,
                              consentRequired: s.consentRequired,
                              prepInstructions: s.prepInstructions || '',
                              tatHours: String(s.tatHours),
                              opRate: String(s.opRate),
                              ipGeneralRate: String(s.ipGeneralRate),
                              ipSpecialRate: String(s.ipSpecialRate),
                              ipIcuRate: String(s.ipIcuRate)
                            });
                          }}><Edit3 size={15} /></button>
                          <button type="button" className="badge-btn" onClick={async () => { await toggleRadiologyStudyStatus(s.id); await loadAll(); }}>
                            {s.active ? 'Deactivate' : 'Activate'}
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <PaginationBar {...studiesPag.paginationProps} />
          </div>
        </>
      )}

      {subTab === 'templates' && (
        <>
          <form className="card form-card" onSubmit={submitTemplate}>
            <div className="section-title" style={{ marginTop: 0 }}>
              <div className="section-icon"><FileText size={18} /></div>
              <div>
                <h2>{editTplId ? 'Edit Report Template' : 'Add Radiology Report Template'}</h2>
                <p>Reusable normal/structured findings &amp; impression templates for fast radiologist reporting.</p>
              </div>
            </div>
            <div className="four-col-grid">
              <div className="field">
                <label>Template Code <b>*</b></label>
                <input required value={tplForm.templateCode} onChange={e => setTplForm(f => ({ ...f, templateCode: e.target.value }))} placeholder="TPL-CXR-NORM" />
              </div>
              <div className="field">
                <label>Template Name <b>*</b></label>
                <input required value={tplForm.templateName} onChange={e => setTplForm(f => ({ ...f, templateName: e.target.value }))} placeholder="Normal Chest X-Ray PA" />
              </div>
              <div className="field">
                <label>Investigation Type <b>*</b></label>
                <select value={tplForm.modalityType} onChange={e => setTplForm(f => ({ ...f, modalityType: e.target.value }))}>
                  {MODALITY_TYPES.map(t => <option key={t} value={t}>{t}</option>)}
                </select>
              </div>
              <div className="field">
                <label>Linked Study (Optional)</label>
                <select value={tplForm.studyId} onChange={e => setTplForm(f => ({ ...f, studyId: e.target.value }))}>
                  <option value="">Any {tplForm.modalityType} study</option>
                  {studies.map(s => <option key={s.id} value={s.id}>{s.studyName}</option>)}
                </select>
              </div>
              <div className="field wide">
                <label>Default Technique</label>
                <input value={tplForm.defaultTechnique} onChange={e => setTplForm(f => ({ ...f, defaultTechnique: e.target.value }))} placeholder="Standard protocol / views..." />
              </div>
              <div className="field wide">
                <label>Default Findings <b>*</b></label>
                <textarea rows={3} required value={tplForm.defaultFindings} onChange={e => setTplForm(f => ({ ...f, defaultFindings: e.target.value }))} />
              </div>
              <div className="field wide">
                <label>Default Impression <b>*</b></label>
                <textarea rows={2} required value={tplForm.defaultImpression} onChange={e => setTplForm(f => ({ ...f, defaultImpression: e.target.value }))} />
              </div>
            </div>
            <div className="form-actions">
              {editTplId && (
                <button type="button" className="btn light" onClick={() => setEditTplId(null)}>
                  <RotateCcw size={15} /> Cancel
                </button>
              )}
              <button type="submit" className="btn primary" disabled={busy}>
                <PlusCircle size={15} /> {editTplId ? 'Update Template' : 'Save Template'}
              </button>
            </div>
          </form>

          <div className="card search-card">
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Code</th>
                    <th>Template Name</th>
                    <th>Investigation</th>
                    <th>Linked Study</th>
                    <th>Status</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {templatesPag.pagedItems.map(t => (
                    <tr key={t.id}>
                      <td><b>{t.templateCode}</b></td>
                      <td>{t.templateName}</td>
                      <td><span className="badge locked-badge">{t.modalityType}</span></td>
                      <td>{t.studyName || 'All'}</td>
                      <td><span className={`badge ${t.active ? 'reg-new' : 'locked-badge'}`}>{t.active ? 'Active' : 'Inactive'}</span></td>
                      <td>
                        <div className="row-actions">
                          <button type="button" className="icon-btn" onClick={() => {
                            setEditTplId(t.id);
                            setTplForm({
                              templateCode: t.templateCode,
                              templateName: t.templateName,
                              modalityType: t.modalityType,
                              studyId: t.studyId ? String(t.studyId) : '',
                              defaultTechnique: t.defaultTechnique || '',
                              defaultFindings: t.defaultFindings || '',
                              defaultImpression: t.defaultImpression || ''
                            });
                          }}><Edit3 size={15} /></button>
                          <button type="button" className="badge-btn" onClick={async () => { await toggleRadiologyTemplateStatus(t.id); await loadAll(); }}>
                            {t.active ? 'Deactivate' : 'Activate'}
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <PaginationBar {...templatesPag.paginationProps} />
          </div>
        </>
      )}
    </div>
  );
}
