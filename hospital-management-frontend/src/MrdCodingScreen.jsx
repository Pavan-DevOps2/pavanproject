import React, { useEffect, useRef, useState } from 'react';
import { CheckCircle2, Plus, RefreshCw, Search, Tag, Trash2 } from 'lucide-react';
import {
  addMrdEncounterDiagnosis,
  deleteMrdEncounterDiagnosis,
  getMrdFileDetail,
  getMrdFiles,
  markMrdFileCoded,
  searchMrdIcdCodes,
  verifyMrdEncounterDiagnosis
} from './api';
import { useAuth } from './AuthContext';
import PaginationBar from './PaginationBar';
import { extractErrorMessage, scrollElementIntoView } from './opUtils';

const STOP_WORDS = new Set([
  'with', 'without', 'unspecified', 'other', 'and', 'the', 'for', 'due', 'from',
  'post', 'mild', 'moderate', 'severe', 'suspected', 'probable', 'history', 'status',
  'acute', 'chronic', 'disease', 'disorder', 'syndrome', 'infection', 'system',
  'type', 'stage', 'grade', 'right', 'left', 'bilateral', 'upper', 'lower',
  'primary', 'secondary', 'general', 'normal', 'single', 'site', 'not', 'specified',
  'means', 'body', 'region', 'degree', 'person', 'injured', 'area', 'part'
]);

function normalizeText(text) {
  return String(text || '')
    .toLowerCase()
    .replace(/\[[^\]]*\]/g, ' ')
    .replace(/\([^)]*\)/g, ' ')
    .replace(/[^a-z0-9.\s]/g, ' ')
    .replace(/\s+/g, ' ')
    .trim();
}

function getCoreTitle(title) {
  const beforeComma = String(title || '').split(',')[0];
  return normalizeText(beforeComma);
}

function extractSearchTokens(text) {
  return normalizeText(text)
    .split(' ')
    .map(t => t.trim())
    .filter(t => t.length >= 3 && !STOP_WORDS.has(t));
}

function scoreIcdMatch(item, diagText, explicitCode) {
  const code = (item.icdCode || '').trim().toLowerCase();
  const normDiag = normalizeText(diagText);
  const titleCore = getCoreTitle(item.title);
  const titleFull = normalizeText(item.title);
  const normExplicit = String(explicitCode || '').trim().toLowerCase();

  if (normExplicit && code === normExplicit) return 1000;
  if (normDiag && code === normDiag) return 950;
  if (normDiag && code && normDiag.split(' ').includes(code)) return 900;

  if (!normDiag || !titleCore) return 0;

  // Exact match on core disease title (e.g. "fever" === "fever", "acute appendicitis" === "acute appendicitis")
  if (normDiag === titleCore || normDiag === titleFull) {
    return 800;
  }

  // Whole-phrase containment of the core ICD title inside Final Diagnosis
  // e.g. titleCore "pneumonia" inside "community acquired pneumonia"
  if (titleCore.length >= 5 && normDiag.includes(titleCore)) {
    return 600 + titleCore.length;
  }

  // Require ALL specific (non-modifier) tokens of the ICD core title to be present in Final Diagnosis
  // (prevents "Fever" from matching "Dengue fever", and "Acute Pancreatitis" from matching "Acute Appendicitis")
  const diagTokens = extractSearchTokens(normDiag);
  const titleTokens = extractSearchTokens(titleCore);
  if (diagTokens.length === 0 || titleTokens.length === 0) return 0;

  const diagSet = new Set(diagTokens);
  const allTitleSpecificMatched = titleTokens.every(tok => diagSet.has(tok));
  if (allTitleSpecificMatched) {
    return 300 + titleTokens.length * 40 - titleCore.length * 0.05;
  }

  return 0;
}

async function findBestIcdForDiagnosis(detailData) {
  if (!detailData) return null;
  const isOp = detailData.file?.encounterType === 'OP';
  const explicitCode = isOp ? (detailData.opClinicalIcdCode || '').trim() : '';
  const diagText = isOp
    ? (detailData.opProvisionalDiagnosis || '').trim()
    : (detailData.dischargeFinalDiagnosis || '').trim();

  if (!explicitCode && !diagText) return null;

  const candidateMap = new Map();
  const collect = items => {
    for (const it of items || []) {
      if (it && it.id && !candidateMap.has(it.id)) {
        candidateMap.set(it.id, it);
      }
    }
  };

  if (explicitCode) {
    try {
      const res = await searchMrdIcdCodes({ q: explicitCode, activeOnly: true, limit: 10 });
      collect(res.data);
    } catch {
      // ignore
    }
  }

  if (diagText) {
    try {
      const res = await searchMrdIcdCodes({ q: diagText, activeOnly: true, limit: 15 });
      collect(res.data);
    } catch {
      // ignore
    }

    if (candidateMap.size === 0) {
      const tokens = extractSearchTokens(diagText).slice(0, 4);
      const tokenResults = await Promise.all(
        tokens.map(tok =>
          searchMrdIcdCodes({ q: tok, activeOnly: true, limit: 15 })
            .then(r => r.data || [])
            .catch(() => [])
        )
      );
      tokenResults.forEach(collect);
    }
  }

  let best = null;
  let bestScore = 0;
  for (const item of candidateMap.values()) {
    const score = scoreIcdMatch(item, diagText, explicitCode);
    if (score > bestScore) {
      bestScore = score;
      best = item;
    }
  }
  return bestScore > 0 ? best : null;
}

const blankDiagForm = (type = 'PRIMARY') => ({
  icdCodeId: '',
  icdCode: '',
  icdTitle: '',
  diagnosisType: type,
  notes: ''
});

export default function MrdCodingScreen() {
  const { hasPermission } = useAuth();
  const canCode = hasPermission('MRD_CODING');

  const [files, setFiles] = useState([]);
  const [page, setPage] = useState(1);
  const [size, setSize] = useState(12);
  const [totalElements, setTotalElements] = useState(0);
  const [q, setQ] = useState('');
  const [statusFilter, setStatusFilter] = useState('');

  const [detail, setDetail] = useState(null);
  const [icdQuery, setIcdQuery] = useState('');
  const [icdResults, setIcdResults] = useState([]);
  const [autoMatchHint, setAutoMatchHint] = useState('');
  const [diagForm, setDiagForm] = useState(() => blankDiagForm('PRIMARY'));
  const lookupSeqRef = useRef(0);
  const codingDetailRef = useRef(null);
  const noticeRef = useRef(null);

  const [notice, setNotice] = useState('');
  const [isError, setIsError] = useState(false);

  const showMsg = (msg, err = false) => {
    setNotice(msg);
    setIsError(err);
    requestAnimationFrame(() => {
      if (noticeRef.current) scrollElementIntoView(noticeRef.current, 'center');
    });
  };

  const loadFiles = async (targetPage = page, targetSize = size) => {
    try {
      const res = await getMrdFiles({
        q: q || undefined,
        status: statusFilter || undefined,
        page: targetPage - 1,
        size: targetSize
      });
      setFiles(res.data?.content || []);
      setTotalElements(res.data?.totalElements || 0);
    } catch (err) {
      showMsg(extractErrorMessage(err, 'Failed to load files for coding.'), true);
    }
  };

  const loadIcdLookup = async (needle = '') => {
    const trimmed = String(needle || '').trim();
    const seq = ++lookupSeqRef.current;
    if (trimmed.length < 2) {
      setIcdResults([]);
      return;
    }
    try {
      const res = await searchMrdIcdCodes({ q: trimmed, activeOnly: true, limit: 15 });
      if (seq === lookupSeqRef.current) {
        setIcdResults(res.data || []);
      }
    } catch {
      if (seq === lookupSeqRef.current) {
        setIcdResults([]);
      }
    }
  };

  const openFile = async (id, { autoSuggest = true } = {}) => {
    try {
      const res = await getMrdFileDetail(id);
      const data = res.data;
      setDetail(data);
      setIcdQuery('');
      setIcdResults([]);
      setAutoMatchHint('');

      const hasExisting = (data?.diagnoses || []).length > 0;
      if (autoSuggest && !hasExisting) {
        const match = await findBestIcdForDiagnosis(data);
        if (match) {
          setDiagForm({
            icdCodeId: String(match.id),
            icdCode: match.icdCode,
            icdTitle: match.title,
            diagnosisType:
              match.category === 'PROCEDURE'
                ? 'PROCEDURE'
                : match.category === 'EXTERNAL_CAUSE'
                  ? 'EXTERNAL_CAUSE'
                  : 'PRIMARY',
            notes: ''
          });
          setAutoMatchHint(`Auto-filled from diagnosis: ${match.icdCode} · ${match.title}`);
          setTimeout(() => {
            if (codingDetailRef.current) scrollElementIntoView(codingDetailRef.current, 'start');
          }, 50);
          return;
        }
      }
      setDiagForm(blankDiagForm(hasExisting ? 'SECONDARY' : 'PRIMARY'));
      if (autoSuggest) {
        setTimeout(() => {
          if (codingDetailRef.current) scrollElementIntoView(codingDetailRef.current, 'start');
        }, 50);
      }
    } catch (err) {
      showMsg(extractErrorMessage(err, 'Failed to load file detail.'), true);
    }
  };

  useEffect(() => {
    loadFiles(1, size);
  }, []);

  const selectIcdMaster = item => {
    setAutoMatchHint('');
    setDiagForm(f => ({
      ...f,
      icdCodeId: String(item.id),
      icdCode: item.icdCode,
      icdTitle: item.title,
      diagnosisType:
        item.category === 'PROCEDURE'
          ? 'PROCEDURE'
          : item.category === 'EXTERNAL_CAUSE'
            ? 'EXTERNAL_CAUSE'
            : f.diagnosisType
    }));
    setIcdQuery('');
    setIcdResults([]);
  };

  const handleAddDiagnosis = async e => {
    e.preventDefault();
    if (!detail) return;
    try {
      await addMrdEncounterDiagnosis(detail.file.id, {
        icdCodeId: diagForm.icdCodeId ? Number(diagForm.icdCodeId) : null,
        icdCode: diagForm.icdCode,
        icdTitle: diagForm.icdTitle,
        diagnosisType: diagForm.diagnosisType,
        notes: diagForm.notes
      });
      setDiagForm(blankDiagForm('SECONDARY'));
      setAutoMatchHint('');
      showMsg('ICD-10 code added to encounter.');
      await Promise.all([openFile(detail.file.id, { autoSuggest: false }), loadFiles(page, size)]);
    } catch (err) {
      showMsg(extractErrorMessage(err, 'Failed to assign ICD-10 code.'), true);
    }
  };

  return (
    <div className="old-reg-stack">
      {notice && (
        <div ref={noticeRef} className={`notice ${isError ? 'error' : 'success'}`}>
          <span>{notice}</span>
          <button type="button" className="notice-close" onClick={() => setNotice('')}>×</button>
        </div>
      )}

      <div className="card form-card">
        <div className="section-title" style={{ marginTop: 0 }}>
          <div className="section-icon"><Tag size={18} /></div>
          <div>
            <h2>ICD-10 Clinical Coding &amp; Morbidity Indexing</h2>
            <p>Review discharge summaries and assign Primary, Secondary, External Cause, and Procedure ICD codes.</p>
          </div>
        </div>

        <div className="searchbar" style={{ margin: '0 0 16px' }}>
          <input value={q} onChange={e => setQ(e.target.value)} placeholder="Search MRD File #, UHID, IPID, Patient..." />
          <select value={statusFilter} onChange={e => setStatusFilter(e.target.value)}>
            <option value="">All Statuses</option>
            <option value="READY_FOR_CODING">READY_FOR_CODING</option>
            <option value="DEFICIENT">DEFICIENT</option>
            <option value="CODED">CODED</option>
            <option value="ARCHIVED">ARCHIVED</option>
          </select>
          <button type="button" className="btn primary" onClick={() => { setPage(1); loadFiles(1, size); }}>
            <RefreshCw size={14} /> Filter Queue
          </button>
        </div>

        <div className="table-wrap">
          <table className="data-table fit-page-table">
            <thead>
              <tr>
                <th style={{ width: '15%' }}>MRD File #</th>
                <th style={{ width: '21%' }}>Patient / UHID</th>
                <th style={{ width: '13%' }}>IPID / OPID</th>
                <th style={{ width: '19%' }}>Department / Doctor</th>
                <th style={{ width: '12%' }}>Status</th>
                <th style={{ width: '9%' }}>Coded By</th>
                <th style={{ width: '11%' }}>Action</th>
              </tr>
            </thead>
            <tbody>
              {files.map(f => (
                <tr key={f.id} className={detail?.file?.id === f.id ? 'row-selected' : ''}>
                  <td><strong>{f.mrdFileNumber}</strong></td>
                  <td>{f.patientName} ({f.pmrn})</td>
                  <td>{f.ipid || f.opid || '-'}</td>
                  <td>{f.department || '-'} / {f.doctorName || '-'}</td>
                  <td><span className={`badge ${f.status === 'CODED' || f.status === 'ARCHIVED' ? 'active' : 'inactive'}`}>{f.status}</span></td>
                  <td>{f.codedBy || '-'}</td>
                  <td>
                    <button type="button" className="btn primary btn-sm" onClick={() => openFile(f.id)}>
                      Open Coding
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        <PaginationBar
          totalItems={totalElements}
          currentPage={page}
          pageSize={size}
          onPageChange={p => { setPage(p); loadFiles(p, size); }}
          onPageSizeChange={s => { setSize(s); setPage(1); loadFiles(1, s); }}
        />
      </div>

      {detail && (
        <div ref={codingDetailRef} className="card search-card">
          <div className="section-heading-row" style={{ marginBottom: 12 }}>
            <div>
              <h2 style={{ margin: 0 }}>Coding Workbench: {detail.file.mrdFileNumber} — {detail.file.patientName}</h2>
              <p style={{ margin: '4px 0 0', color: '#475569', fontSize: 13 }}>
                UHID: {detail.file.pmrn} · {detail.file.encounterType}: {detail.file.ipid || detail.file.opid} · Status: {detail.file.status}
              </p>
            </div>
            <div className="actions">
              {canCode && (
                <button
                  type="button"
                  className="btn primary btn-sm"
                  onClick={async () => {
                    try {
                      await markMrdFileCoded(detail.file.id);
                      showMsg('Encounter marked CODED.');
                      await Promise.all([openFile(detail.file.id, { autoSuggest: false }), loadFiles(page, size)]);
                    } catch (err) {
                      showMsg(extractErrorMessage(err, 'Failed to mark coded.'), true);
                    }
                  }}
                >
                  <CheckCircle2 size={14} /> Mark File Coded
                </button>
              )}
              <button type="button" className="btn light btn-sm" onClick={() => setDetail(null)}>Close</button>
            </div>
          </div>

          <div className="form-grid" style={{ marginBottom: 16, padding: 12, background: '#f8fafc', borderRadius: 8 }}>
            <div>
              <small style={{ color: '#64748b' }}>Admission / OP Diagnosis</small>
              <div><strong>{detail.dischargeAdmissionDiagnosis || detail.opProvisionalDiagnosis || '-'}</strong></div>
              {detail.opClinicalIcdCode && <small>OP Doctor ICD: {detail.opClinicalIcdCode}</small>}
            </div>
            <div>
              <small style={{ color: '#64748b' }}>Final Diagnosis (Discharge Summary)</small>
              <div><strong>{detail.dischargeFinalDiagnosis || 'Not entered'}</strong></div>
            </div>
            <div>
              <small style={{ color: '#64748b' }}>Procedures &amp; Outcome</small>
              <div>{detail.dischargeProcedures || '-'}</div>
              <small>{detail.conditionOnDischarge || ''} {detail.dischargeType ? `(${detail.dischargeType})` : ''}</small>
            </div>
          </div>

          {canCode && (
            <div style={{ marginBottom: 16 }}>
              <div className="searchbar" style={{ margin: '0 0 10px' }}>
                <input
                  value={icdQuery}
                  onChange={e => {
                    const next = e.target.value;
                    setIcdQuery(next);
                    loadIcdLookup(next);
                  }}
                  placeholder="Type at least 2 characters of ICD-10 code or disease name (e.g. Dengue, J18.9)..."
                />
                <button
                  type="button"
                  className="btn light"
                  onClick={() => loadIcdLookup(icdQuery)}
                  disabled={icdQuery.trim().length < 2}
                >
                  <Search size={14} /> Lookup ICD-10
                </button>
              </div>
              {icdQuery.trim().length >= 2 && icdResults.length === 0 && (
                <div style={{ fontSize: 12, color: '#64748b', marginBottom: 10 }}>
                  No matching ICD-10 codes found for "{icdQuery.trim()}". You can enter a code manually below.
                </div>
              )}
              {icdResults.length > 0 && (
                <div style={{ display: 'flex', flexWrap: 'wrap', gap: 6, marginBottom: 12, maxHeight: 110, overflowY: 'auto' }}>
                  {icdResults.slice(0, 14).map(item => (
                    <button
                      key={item.id}
                      type="button"
                      className="btn light btn-sm"
                      onClick={() => selectIcdMaster(item)}
                      title={item.chapter || item.category}
                    >
                      <strong>{item.icdCode}</strong> · {item.title}
                    </button>
                  ))}
                </div>
              )}
              {autoMatchHint && (
                <div style={{ fontSize: 12, color: '#0f766e', fontWeight: 600, marginBottom: 10 }}>
                  {autoMatchHint}
                </div>
              )}

              <form onSubmit={handleAddDiagnosis} className="four-col-grid">
                <div className="field">
                  <label>ICD-10 Code <b>*</b></label>
                  <input value={diagForm.icdCode} onChange={e => setDiagForm({ ...diagForm, icdCode: e.target.value })} required placeholder="e.g. A90" />
                </div>
                <div className="field span-2">
                  <label>Diagnosis / Procedure Title <b>*</b></label>
                  <input value={diagForm.icdTitle} onChange={e => setDiagForm({ ...diagForm, icdTitle: e.target.value })} required />
                </div>
                <div className="field">
                  <label>Code Type</label>
                  <select value={diagForm.diagnosisType} onChange={e => setDiagForm({ ...diagForm, diagnosisType: e.target.value })}>
                    <option value="PRIMARY">PRIMARY</option>
                    <option value="SECONDARY">SECONDARY</option>
                    <option value="COMPLICATION">COMPLICATION</option>
                    <option value="EXTERNAL_CAUSE">EXTERNAL_CAUSE</option>
                    <option value="PROCEDURE">PROCEDURE</option>
                  </select>
                </div>
                <div className="field wide">
                  <label>Coder Notes</label>
                  <input value={diagForm.notes} onChange={e => setDiagForm({ ...diagForm, notes: e.target.value })} />
                </div>
                <div className="field wide form-actions">
                  <button type="submit" className="btn primary btn-sm"><Plus size={14} /> Add ICD Code</button>
                </div>
              </form>
            </div>
          )}

          <div className="table-wrap">
            <table className="data-table fit-page-table">
              <thead>
                <tr>
                  <th style={{ width: '13%' }}>Type</th>
                  <th style={{ width: '12%' }}>ICD Code</th>
                  <th style={{ width: '34%' }}>Title</th>
                  <th style={{ width: '12%' }}>Coded By</th>
                  <th style={{ width: '15%' }}>Verification</th>
                  <th style={{ width: '14%' }}>Actions</th>
                </tr>
              </thead>
              <tbody>
                {detail.diagnoses.length === 0 ? (
                  <tr><td colSpan={6} style={{ textAlign: 'center', color: '#64748b' }}>No ICD codes assigned yet.</td></tr>
                ) : detail.diagnoses.map(d => (
                  <tr key={d.id}>
                    <td><span className="badge active">{d.diagnosisType}</span></td>
                    <td><strong>{d.icdCode}</strong></td>
                    <td>{d.icdTitle}</td>
                    <td>{d.codedBy || '-'}</td>
                    <td>{d.verified ? <span className="badge active">Verified ({d.verifiedBy})</span> : <span className="badge inactive">Pending</span>}</td>
                    <td>
                      <div className="actions" style={{ gap: 6 }}>
                        {canCode && !d.verified && (
                          <button type="button" className="btn light btn-sm" onClick={async () => {
                            await verifyMrdEncounterDiagnosis(d.id);
                            openFile(detail.file.id, { autoSuggest: false });
                          }}>Verify</button>
                        )}
                        {canCode && (
                          <button type="button" className="btn outline btn-sm" onClick={async () => {
                            await deleteMrdEncounterDiagnosis(d.id);
                            await Promise.all([openFile(detail.file.id, { autoSuggest: false }), loadFiles(page, size)]);
                          }}><Trash2 size={12} /></button>
                        )}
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
