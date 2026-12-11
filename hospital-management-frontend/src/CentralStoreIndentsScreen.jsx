import React, { useEffect, useRef, useState } from 'react';
import { ArrowRightLeft, CheckCircle2, Plus, Send, Sparkles, Trash2 } from 'lucide-react';
import {
  convertCustomIndentItem,
  createStoreIndent,
  decideStoreIndent,
  generateBelowParIndent,
  getStoreIndent,
  getStoreIndents,
  getStoreIssue,
  getStoreIssues,
  getStoreItemOptions,
  getStoreLocations,
  issueCentralStoreStock,
  receiveStoreIssue
} from './api';
import { useAuth } from './AuthContext';
import PaginationBar from './PaginationBar';
import SuggestionSelectInput from './SuggestionSelectInput';
import { extractErrorMessage, formatDateTime, formatIsoToDdMmYyyy, scrollElementIntoView } from './opUtils';

const createCustomIndRow = () => ({
  isCustom: true,
  itemId: '',
  itemCode: 'CUSTOM',
  itemName: '',
  itemMeta: '',
  customItemName: '',
  customUom: 'NOS',
  customSpec: '',
  requestedQty: '',
  remarks: ''
});

export default function CentralStoreIndentsScreen({ fixedStoreId = null, mode = 'central' }) {
  const { hasAnyPermission, hasPermission } = useAuth();
  const isCentralView = mode === 'central';
  const canIssue = isCentralView && hasPermission('STORE_ISSUE');
  const canIndent = hasAnyPermission(
    'STORE_INDENT', 'STORE_ISSUE', 'NURSING_CARE', 'OT_INTRAOP_NURSE',
    'LAB_WORKBENCH', 'RAD_WORKBENCH', 'MRD_FILES', 'MRD_MASTERS'
  );

  const [subTab, setSubTab] = useState('indents'); // indents | issues | direct
  const [notice, setNotice] = useState(null);
  const [busy, setBusy] = useState(false);

  const [stores, setStores] = useState([]);
  const [items, setItems] = useState([]);
  const [indentsPage, setIndentsPage] = useState({ content: [], page: 0, size: 15, totalElements: 0, totalPages: 0 });
  const [issuesPage, setIssuesPage] = useState({ content: [], page: 0, size: 15, totalElements: 0, totalPages: 0 });
  const [statusFilter, setStatusFilter] = useState('');

  // Create Indent Form
  const [reqStoreId, setReqStoreId] = useState(fixedStoreId ? String(fixedStoreId) : '');
  const [priority, setPriority] = useState('ROUTINE');
  const [ipid, setIpid] = useState('');
  const [indentRemarks, setIndentRemarks] = useState('');
  const [indentSearch, setIndentSearch] = useState('');
  const [indentRows, setIndentRows] = useState([]);

  // Direct Transfer Form
  const [transferFromId, setTransferFromId] = useState('');
  const [transferToId, setTransferToId] = useState('');
  const [transferRemarks, setTransferRemarks] = useState('');
  const [transferSearch, setTransferSearch] = useState('');
  const [transferRows, setTransferRows] = useState([]);

  // Modals for Issuing an Indent, Viewing an Indent, or Receiving an In-Transit Issue
  const [issuingIndent, setIssuingIndent] = useState(null);
  const [viewingIndent, setViewingIndent] = useState(null);
  const [issueQtyMap, setIssueQtyMap] = useState({});
  const [receivingIssue, setReceivingIssue] = useState(null);
  const [receiveQtyMap, setReceiveQtyMap] = useState({});

  const topRef = useRef(null);
  const noticeRef = useRef(null);
  const indentTableRef = useRef(null);
  const transferTableRef = useRef(null);

  useEffect(() => {
    if (notice && noticeRef.current) {
      scrollElementIntoView(noticeRef.current, 'center');
    }
  }, [notice]);

  const selectSubTab = nextTab => {
    setSubTab(nextTab);
    scrollElementIntoView(topRef.current, 'start');
  };

  const focusLastIndentRow = () => {
    requestAnimationFrame(() => {
      const target = indentTableRef.current?.querySelector('tbody tr:last-child input[type="number"], tbody tr:last-child input[placeholder*="custom"]');
      if (target) {
        scrollElementIntoView(target, 'center');
        target.focus();
      }
    });
  };

  useEffect(() => {
    if (fixedStoreId) setReqStoreId(String(fixedStoreId));
  }, [fixedStoreId]);

  useEffect(() => {
    Promise.all([
      getStoreLocations({ activeOnly: true }),
      getStoreItemOptions({})
    ])
      .then(([locRes, itemRes]) => {
        const locs = locRes.data || [];
        setStores(locs);
        setItems(itemRes.data || []);
        const central = locs.find(s => s.storeType === 'CENTRAL');
        const firstSub = locs.find(s => s.storeType !== 'CENTRAL');
        if (!fixedStoreId && firstSub && !reqStoreId) setReqStoreId(String(firstSub.id));
        if (central && !transferFromId) setTransferFromId(String(central.id));
        if (firstSub && !transferToId) setTransferToId(String(firstSub.id));
      })
      .catch(() => {});
  }, []);

  const loadIndents = async (page = 0, size = indentsPage.size) => {
    try {
      const { data } = await getStoreIndents({
        requestingStoreId: fixedStoreId || undefined,
        status: statusFilter || undefined,
        page,
        size
      });
      setIndentsPage(data);
    } catch {}
  };

  const loadIssues = async (page = 0, size = issuesPage.size) => {
    try {
      const { data } = await getStoreIssues({
        toStoreId: fixedStoreId || undefined,
        status: statusFilter || undefined,
        page,
        size
      });
      setIssuesPage(data);
    } catch {}
  };

  useEffect(() => {
    loadIndents(0, 15);
    loadIssues(0, 15);
  }, [fixedStoreId, statusFilter]);

  const handleCreateIndent = async e => {
    e.preventDefault();
    const targetStore = fixedStoreId || reqStoreId;
    if (!targetStore) {
      setNotice({ type: 'error', text: 'Select the requesting Ward/Department store.' });
      return;
    }
    const valid = indentRows.filter(
      r => (r.isCustom ? r.customItemName?.trim() : r.itemId) && Number(r.requestedQty) > 0
    );
    if (!valid.length) {
      setNotice({ type: 'error', text: 'Add at least one catalog or custom item with quantity.' });
      return;
    }
    setBusy(true);
    setNotice(null);
    try {
      const { data } = await createStoreIndent({
        requestingStoreId: Number(targetStore),
        priority,
        indentType: ipid.trim() ? 'PATIENT_SPECIFIC' : 'REPLENISHMENT',
        ipid: ipid.trim() || null,
        remarks: indentRemarks,
        items: valid.map(r => (
          r.isCustom
            ? {
                customItemName: r.customItemName.trim(),
                customUom: r.customUom?.trim() || 'NOS',
                customSpec: r.customSpec?.trim() || null,
                requestedQty: Number(r.requestedQty),
                remarks: r.remarks
              }
            : {
                itemId: Number(r.itemId),
                requestedQty: Number(r.requestedQty),
                remarks: r.remarks
              }
        ))
      });
      setNotice({ type: 'success', text: `Indent ${data.indentNo} submitted to ${data.supplyingStoreName}.` });
      setIndentSearch('');
      setIndentRows([]);
      setIpid('');
      setIndentRemarks('');
      loadIndents(0, indentsPage.size);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to submit indent.') });
    } finally {
      setBusy(false);
    }
  };

  const handleAutoBelowPar = async () => {
    const targetStore = fixedStoreId || reqStoreId;
    if (!targetStore) {
      setNotice({ type: 'error', text: 'Select a Ward/Department store first.' });
      return;
    }
    setBusy(true);
    setNotice(null);
    try {
      const { data } = await generateBelowParIndent(Number(targetStore), 'Auto-generated below-par replenishment');
      setNotice({ type: 'success', text: `Below-par indent ${data.indentNo} created (${data.items?.length || 0} items).` });
      loadIndents(0, indentsPage.size);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Could not generate below-par indent.') });
    } finally {
      setBusy(false);
    }
  };

  const openIssueModal = async indentId => {
    try {
      const { data } = await getStoreIndent(indentId);
      const qMap = {};
      for (const it of data.items || []) {
        const pending = Math.max(0, (it.approvedQty || it.requestedQty) - it.issuedQty);
        qMap[it.id] = Math.min(pending, Number(it.supplyingStoreAvailableQty || pending));
      }
      setIssueQtyMap(qMap);
      setIssuingIndent(data);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to open indent.') });
    }
  };

  const handleConfirmIssue = async e => {
    e.preventDefault();
    if (!issuingIndent) return;
    const lines = (issuingIndent.items || [])
      .map(it => ({
        indentItemId: it.id,
        itemId: it.itemId,
        qty: Number(issueQtyMap[it.id] || 0)
      }))
      .filter(l => l.qty > 0);
    if (!lines.length) {
      setNotice({ type: 'error', text: 'Enter at least one quantity > 0 to dispatch.' });
      return;
    }
    setBusy(true);
    try {
      const { data } = await issueCentralStoreStock({
        indentId: issuingIndent.id,
        fromStoreId: issuingIndent.supplyingStoreId,
        toStoreId: issuingIndent.requestingStoreId,
        issueType: 'INDENT_ISSUE',
        remarks: `Issued against ${issuingIndent.indentNo}`,
        items: lines
      });
      setNotice({ type: 'success', text: `Dispatched ${data.issueNo} (IN_TRANSIT) to ${data.toStoreName} using FEFO.` });
      setIssuingIndent(null);
      loadIndents(indentsPage.page, indentsPage.size);
      loadIssues(0, issuesPage.size);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to dispatch stock.') });
    } finally {
      setBusy(false);
    }
  };

  const handleConvertCustomLine = async indentItemId => {
    if (!issuingIndent) return;
    setBusy(true);
    try {
      const { data } = await convertCustomIndentItem(issuingIndent.id, indentItemId, {
        itemGroup: 'CUSTOM_GENERAL'
      });
      setIssuingIndent(data);
      const itemRes = await getStoreItemOptions({});
      setItems(itemRes.data || []);
      setNotice({ type: 'success', text: 'Custom indent item converted to General Store catalog item.' });
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to convert custom item.') });
    } finally {
      setBusy(false);
    }
  };

  const openViewModal = async indentId => {
    try {
      const { data } = await getStoreIndent(indentId);
      setViewingIndent(data);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load indent details.') });
    }
  };

  const handleAddIndentItem = item => {
    setIndentRows(prev => {
      if (prev.some(r => !r.isCustom && Number(r.itemId) === Number(item.id))) {
        return prev;
      }
      return [
        ...prev,
        {
          isCustom: false,
          itemId: item.id,
          itemCode: item.itemCode,
          itemName: item.name,
          itemMeta: `${item.itemGroup || 'GENERAL'} · ${item.uom || 'NOS'}`,
          requestedQty: '',
          remarks: ''
        }
      ];
    });
    focusLastIndentRow();
  };

  const handleAddTransferItem = item => {
    setTransferRows(prev => {
      if (prev.some(r => Number(r.itemId) === Number(item.id))) {
        return prev;
      }
      return [
        ...prev,
        {
          itemId: item.id,
          itemCode: item.itemCode,
          itemName: item.name,
          itemMeta: `${item.itemGroup || 'GENERAL'} · ${item.uom || 'NOS'}`,
          requestedQty: '',
          remarks: ''
        }
      ];
    });
    requestAnimationFrame(() => {
      const target = transferTableRef.current?.querySelector('tbody tr:last-child input[type="number"]');
      if (target) {
        scrollElementIntoView(target, 'center');
        target.focus();
      }
    });
  };

  const openReceiveModal = async issueId => {
    try {
      const { data } = await getStoreIssue(issueId);
      const rMap = {};
      for (const it of data.items || []) {
        rMap[it.id] = it.issuedQty;
      }
      setReceiveQtyMap(rMap);
      setReceivingIssue(data);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load dispatch details.') });
    }
  };

  const handleConfirmReceive = async e => {
    e.preventDefault();
    if (!receivingIssue) return;
    setBusy(true);
    try {
      const { data } = await receiveStoreIssue(receivingIssue.id, {
        remarks: 'Confirmed receipt',
        lines: (receivingIssue.items || []).map(it => ({
          issueItemId: it.id,
          receivedQty: Number(receiveQtyMap[it.id] ?? it.issuedQty)
        }))
      });
      setNotice({ type: 'success', text: `Receipt confirmed for ${data.issueNo} (${data.status}) into ${data.toStoreName}.` });
      setReceivingIssue(null);
      loadIndents(indentsPage.page, indentsPage.size);
      loadIssues(issuesPage.page, issuesPage.size);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to confirm receipt.') });
    } finally {
      setBusy(false);
    }
  };

  const handleDirectTransfer = async e => {
    e.preventDefault();
    const valid = transferRows.filter(r => r.itemId && Number(r.requestedQty) > 0);
    if (!transferFromId || !transferToId || !valid.length) {
      setNotice({ type: 'error', text: 'Select Source Store, Destination Store, and at least one item.' });
      return;
    }
    setBusy(true);
    try {
      const { data } = await issueCentralStoreStock({
        fromStoreId: Number(transferFromId),
        toStoreId: Number(transferToId),
        issueType: 'DIRECT_TRANSFER',
        remarks: transferRemarks,
        items: valid.map(r => ({
          itemId: Number(r.itemId),
          qty: Number(r.requestedQty),
          remarks: r.remarks
        }))
      });
      setNotice({ type: 'success', text: `Transfer ${data.issueNo} dispatched (IN_TRANSIT) to ${data.toStoreName}.` });
      setTransferSearch('');
      setTransferRows([]);
      setTransferRemarks('');
      setSubTab('issues');
      loadIssues(0, issuesPage.size);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Transfer dispatch failed.') });
    } finally {
      setBusy(false);
    }
  };

  return (
    <div ref={topRef}>
      {notice && <div ref={noticeRef} className={`notice ${notice.type}`} style={{ marginBottom: 12 }}>{notice.text}</div>}

      <div className="tabs" style={{ marginBottom: 12, flexWrap: 'wrap' }}>
        <button type="button" className={subTab === 'indents' ? 'selected' : ''} onClick={() => selectSubTab('indents')}>
          <Send size={15} /> Ward &amp; Dept Indents
        </button>
        <button type="button" className={subTab === 'issues' ? 'selected' : ''} onClick={() => selectSubTab('issues')}>
          <CheckCircle2 size={15} /> Dispatches &amp; In-Transit Receipts
        </button>
        {canIssue && mode === 'central' && (
          <button type="button" className={subTab === 'direct' ? 'selected' : ''} onClick={() => selectSubTab('direct')}>
            <ArrowRightLeft size={15} /> Direct Transfer
          </button>
        )}
      </div>

      {subTab === 'indents' && (
        <>
          {canIndent && (
            <form className="card" style={{ padding: 16, marginBottom: 16 }} onSubmit={handleCreateIndent}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10, gap: 10, flexWrap: 'wrap' }}>
                <h4 style={{ margin: 0 }}>Raise Stock Indent to Central Store</h4>
                <button type="button" className="btn light btn-sm" onClick={handleAutoBelowPar} disabled={busy}>
                  <Sparkles size={14} /> Auto-Generate Below-Par Indent
                </button>
              </div>

              <div className="form-grid" style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(185px, 1fr))', gap: 10, marginBottom: 10 }}>
                {!fixedStoreId && (
                  <div className="field">
                    <label>Requesting Ward / Dept *</label>
                    <select value={reqStoreId} onChange={e => setReqStoreId(e.target.value)} required>
                      <option value="">Select Store / Ward</option>
                      {stores.filter(s => s.storeType !== 'CENTRAL').map(s => (
                        <option key={s.id} value={s.id}>{s.storeName} ({s.storeType})</option>
                      ))}
                    </select>
                  </div>
                )}
                <div className="field">
                  <label>Priority</label>
                  <select value={priority} onChange={e => setPriority(e.target.value)}>
                    <option value="ROUTINE">ROUTINE</option>
                    <option value="URGENT">URGENT</option>
                    <option value="EMERGENCY">EMERGENCY</option>
                  </select>
                </div>
                <div className="field">
                  <label>Patient IPID (Optional)</label>
                  <input value={ipid} onChange={e => setIpid(e.target.value)} placeholder="For patient-specific indent" />
                </div>
                <div className="field">
                  <label>Remarks</label>
                  <input value={indentRemarks} onChange={e => setIndentRemarks(e.target.value)} placeholder="Shift / ward requirement" />
                </div>
              </div>

              <div className="searchbar" style={{ marginTop: 0, marginBottom: 12, alignItems: 'center', flexWrap: 'wrap', gap: 10 }}>
                <div style={{ flex: '1 1 280px', maxWidth: 440, minWidth: 0 }}>
                  <SuggestionSelectInput
                    options={items}
                    value={indentSearch}
                    onChange={setIndentSearch}
                    onSelect={handleAddIndentItem}
                    getOptionKey={it => it.id}
                    getSearchText={it => `${it.itemCode || ''} ${it.name || ''} ${it.genericOrSpec || ''} ${it.itemGroup || ''} ${it.category || ''}`}
                    renderPrimary={it => `${it.name} (${it.itemCode})`}
                    renderSecondary={it => `${it.itemGroup} · ${it.uom}${it.genericOrSpec ? ` · ${it.genericOrSpec}` : ''}`}
                    placeholder="Search general store item by name, code, or spec & press Enter..."
                    emptyText="No matching general items found."
                    minChars={1}
                    clearOnSelect
                  />
                </div>
                <button
                  type="button"
                  className="btn light"
                  style={{ minHeight: 40, border: '1px solid #cbd5e1', whiteSpace: 'nowrap', flexShrink: 0 }}
                  onClick={() => {
                    setIndentRows(rs => [...rs, createCustomIndRow()]);
                    focusLastIndentRow();
                  }}
                >
                  <Plus size={14} /> Add Custom Item Request
                </button>
              </div>

              {indentRows.length === 0 ? (
                <div className="empty" style={{ marginBottom: 12 }}>
                  Search and select general items above (or click &quot;+ Add Custom Item Request&quot;) to add lines.
                </div>
              ) : (
                <div ref={indentTableRef} className="table-wrap" style={{ marginBottom: 10 }}>
                  <table className="store-fit-table">
                    <thead>
                      <tr>
                        <th>Item</th>
                        <th style={{ width: 105 }}>Requested Qty</th>
                        <th style={{ width: '28%' }}>Remarks</th>
                        <th style={{ width: 42 }}></th>
                      </tr>
                    </thead>
                    <tbody>
                      {indentRows.map((row, idx) => (
                        <tr key={row.isCustom ? `custom-${idx}` : `item-${row.itemId}-${idx}`}>
                          <td>
                            {row.isCustom ? (
                              <div style={{ display: 'flex', flexDirection: 'column', gap: 4 }}>
                                <div style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                                  <span className="badge">CUSTOM ITEM</span>
                                  <input
                                    className="id-entry-input"
                                    style={{ flex: 1, marginTop: 0, minHeight: 36 }}
                                    value={row.customItemName}
                                    onChange={e => setIndentRows(rs => rs.map((r, i) => i === idx ? { ...r, customItemName: e.target.value } : r))}
                                    placeholder="Enter custom item name *"
                                  />
                                </div>
                                <div style={{ display: 'flex', gap: 6 }}>
                                  <input
                                    className="id-entry-input"
                                    style={{ width: 95, marginTop: 0, minHeight: 36 }}
                                    value={row.customUom}
                                    onChange={e => setIndentRows(rs => rs.map((r, i) => i === idx ? { ...r, customUom: e.target.value } : r))}
                                    placeholder="UOM (NOS)"
                                  />
                                  <input
                                    className="id-entry-input"
                                    style={{ flex: 1, marginTop: 0, minHeight: 36 }}
                                    value={row.customSpec}
                                    onChange={e => setIndentRows(rs => rs.map((r, i) => i === idx ? { ...r, customSpec: e.target.value } : r))}
                                    placeholder="Size / Spec (optional)"
                                  />
                                </div>
                              </div>
                            ) : (
                              <div>
                                <b>{row.itemName}</b>
                                <div><small style={{ color: '#64748b' }}>{row.itemCode} · {row.itemMeta}</small></div>
                              </div>
                            )}
                          </td>
                          <td><input type="number" min={1} required placeholder="Qty" className="count-input" style={{ width: '100%', height: 36, padding: '6px 8px' }} value={row.requestedQty} onChange={e => setIndentRows(rs => rs.map((r, i) => i === idx ? { ...r, requestedQty: e.target.value } : r))} /></td>
                          <td><input className="id-entry-input" style={{ marginTop: 0, height: 36, minHeight: 36, width: '100%' }} value={row.remarks} onChange={e => setIndentRows(rs => rs.map((r, i) => i === idx ? { ...r, remarks: e.target.value } : r))} placeholder="Optional note" /></td>
                          <td>
                            <button type="button" className="icon-btn" onClick={() => setIndentRows(rs => rs.filter((_, i) => i !== idx))}>
                              <Trash2 size={15} />
                            </button>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}

              <div className="form-actions" style={{ justifyContent: 'flex-end' }}>
                <button type="submit" className="btn primary" disabled={busy || indentRows.length === 0}>
                  {busy ? 'Submitting...' : 'Submit Indent'}
                </button>
              </div>
            </form>
          )}

          <div className="card" style={{ padding: 14 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10, gap: 10, flexWrap: 'wrap' }}>
              <h4 style={{ margin: 0 }}>Indents Queue</h4>
              <select className="id-entry-input" style={{ width: 190, marginTop: 0, minHeight: 36 }} value={statusFilter} onChange={e => setStatusFilter(e.target.value)}>
                <option value="">All Statuses</option>
                <option value="SUBMITTED">SUBMITTED</option>
                <option value="APPROVED">APPROVED</option>
                <option value="PARTIAL_ISSUED">PARTIAL_ISSUED</option>
                <option value="ISSUED">ISSUED</option>
                <option value="RECEIVED">RECEIVED</option>
                <option value="REJECTED">REJECTED</option>
              </select>
            </div>
            <div className="table-wrap">
              <table className="store-fit-table">
                <thead>
                  <tr>
                    <th>Indent No</th>
                    <th>Requested At</th>
                    <th>Requesting Ward / Dept</th>
                    <th>Priority</th>
                    <th>IPID</th>
                    <th>Status</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {(indentsPage.content || []).map(ind => (
                    <tr key={ind.id}>
                      <td><b>{ind.indentNo}</b></td>
                      <td>{formatDateTime(null, ind.requestedAt)}</td>
                      <td>{ind.requestingStoreName}</td>
                      <td><span className="badge">{ind.priority}</span></td>
                      <td>{ind.ipid || '—'}</td>
                      <td><span className="badge">{ind.status}</span></td>
                      <td style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                        <button type="button" className="btn light btn-sm" onClick={() => openViewModal(ind.id)}>
                          View
                        </button>
                        {canIssue && (ind.status === 'SUBMITTED' || ind.status === 'APPROVED' || ind.status === 'PARTIAL_ISSUED') && (
                          <button type="button" className="btn primary btn-sm" onClick={() => openIssueModal(ind.id)}>
                            Issue (FEFO)
                          </button>
                        )}
                        {canIssue && ind.status === 'SUBMITTED' && (
                          <button
                            type="button"
                            className="btn light btn-sm"
                            onClick={async () => {
                              await decideStoreIndent(ind.id, { action: 'REJECT', remarks: 'Rejected by Central Store' });
                              loadIndents(indentsPage.page, indentsPage.size);
                            }}
                          >
                            Reject
                          </button>
                        )}
                      </td>
                    </tr>
                  ))}
                  {(!indentsPage.content || indentsPage.content.length === 0) && (
                    <tr><td colSpan={7} className="empty">No indents found.</td></tr>
                  )}
                </tbody>
              </table>
            </div>
            <PaginationBar
              page={(indentsPage.page || 0) + 1}
              totalPages={Math.max(1, indentsPage.totalPages || 1)}
              totalItems={indentsPage.totalElements || 0}
              pageSize={indentsPage.size || 15}
              onPageChange={p => loadIndents(p - 1, indentsPage.size || 15)}
              onPageSizeChange={sz => loadIndents(0, sz)}
            />
          </div>
        </>
      )}

      {subTab === 'issues' && (
        <div className="card" style={{ padding: 14 }}>
          <h4 style={{ marginTop: 0 }}>Stock Dispatches &amp; In-Transit Confirmations</h4>
          <div className="table-wrap">
            <table className="store-fit-table">
              <thead>
                <tr>
                  <th>Issue No</th>
                  <th>Dispatched At</th>
                  <th>From</th>
                  <th>To Ward / Store</th>
                  <th>Indent</th>
                  <th>Type</th>
                  <th>Status</th>
                  <th>Action</th>
                </tr>
              </thead>
              <tbody>
                {(issuesPage.content || []).map(iss => (
                  <tr key={iss.id}>
                    <td><b>{iss.issueNo}</b></td>
                    <td>{formatDateTime(null, iss.dispatchedAt)}</td>
                    <td>{iss.fromStoreName}</td>
                    <td><b>{iss.toStoreName}</b></td>
                    <td>{iss.indentNo || 'Direct'}</td>
                    <td><small>{iss.issueType}</small></td>
                    <td><span className={`badge ${iss.status === 'RECEIVED' ? 'source-actual' : ''}`}>{iss.status}</span></td>
                    <td>
                      {iss.status === 'IN_TRANSIT' && canIndent ? (
                        <button type="button" className="btn primary btn-sm" onClick={() => openReceiveModal(iss.id)}>
                          Confirm Receipt
                        </button>
                      ) : (
                        <small style={{ color: '#64748b' }}>
                          {iss.receivedBy ? `Recvd by ${iss.receivedBy}` : '—'}
                        </small>
                      )}
                    </td>
                  </tr>
                ))}
                {(!issuesPage.content || issuesPage.content.length === 0) && (
                  <tr><td colSpan={8} className="empty">No dispatches found.</td></tr>
                )}
              </tbody>
            </table>
          </div>
          <PaginationBar
            page={(issuesPage.page || 0) + 1}
            totalPages={Math.max(1, issuesPage.totalPages || 1)}
            totalItems={issuesPage.totalElements || 0}
            pageSize={issuesPage.size || 15}
            onPageChange={p => loadIssues(p - 1, issuesPage.size || 15)}
            onPageSizeChange={sz => loadIssues(0, sz)}
          />
        </div>
      )}

      {subTab === 'direct' && canIssue && (
        <form className="card" style={{ padding: 16 }} onSubmit={handleDirectTransfer}>
          <h4 style={{ marginTop: 0 }}>Direct Transfer</h4>
          <div className="form-grid" style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(190px, 1fr))', gap: 10, marginBottom: 12 }}>
            <div className="field">
              <label>From Store *</label>
              <select value={transferFromId} onChange={e => setTransferFromId(e.target.value)} required>
                {stores.map(s => <option key={s.id} value={s.id}>{s.storeName}</option>)}
              </select>
            </div>
            <div className="field">
              <label>To Store *</label>
              <select value={transferToId} onChange={e => setTransferToId(e.target.value)} required>
                {stores.map(s => <option key={s.id} value={s.id}>{s.storeName}</option>)}
              </select>
            </div>
            <div className="field">
              <label>Remarks</label>
              <input value={transferRemarks} onChange={e => setTransferRemarks(e.target.value)} placeholder="Emergency kit / excess return" />
            </div>
          </div>

          <div className="searchbar" style={{ marginTop: 0, marginBottom: 12 }}>
            <div style={{ flex: '1 1 280px', maxWidth: 460, minWidth: 0 }}>
              <SuggestionSelectInput
                options={items}
                value={transferSearch}
                onChange={setTransferSearch}
                onSelect={handleAddTransferItem}
                getOptionKey={it => it.id}
                getSearchText={it => `${it.itemCode || ''} ${it.name || ''} ${it.genericOrSpec || ''} ${it.itemGroup || ''}`}
                renderPrimary={it => `${it.name} (${it.itemCode})`}
                renderSecondary={it => `${it.itemGroup} · ${it.uom}`}
                placeholder="Search general store item by name or code & press Enter..."
                emptyText="No matching items found."
                minChars={1}
                clearOnSelect
              />
            </div>
          </div>

          {transferRows.length === 0 ? (
            <div className="empty" style={{ marginBottom: 12 }}>
              Search and select items above to add to this transfer dispatch.
            </div>
          ) : (
            <div ref={transferTableRef} className="table-wrap" style={{ marginBottom: 10 }}>
              <table className="store-fit-table">
                <thead>
                  <tr>
                    <th>Item</th>
                    <th style={{ width: 120 }}>Qty (FEFO Auto-Pick)</th>
                    <th style={{ width: '28%' }}>Remarks</th>
                    <th style={{ width: 42 }}></th>
                  </tr>
                </thead>
                <tbody>
                  {transferRows.map((row, idx) => (
                    <tr key={`${row.itemId}-${idx}`}>
                      <td>
                        <div>
                          <b>{row.itemName}</b>
                          <div><small style={{ color: '#64748b' }}>{row.itemCode} · {row.itemMeta}</small></div>
                        </div>
                      </td>
                      <td><input type="number" min={1} required placeholder="Qty" className="count-input" style={{ width: '100%', height: 36, padding: '6px 8px' }} value={row.requestedQty} onChange={e => setTransferRows(rs => rs.map((r, i) => i === idx ? { ...r, requestedQty: e.target.value } : r))} /></td>
                      <td><input className="id-entry-input" style={{ marginTop: 0, height: 36, minHeight: 36, width: '100%' }} value={row.remarks} onChange={e => setTransferRows(rs => rs.map((r, i) => i === idx ? { ...r, remarks: e.target.value } : r))} placeholder="Optional note" /></td>
                      <td>
                        <button type="button" className="icon-btn" onClick={() => setTransferRows(rs => rs.filter((_, i) => i !== idx))}>
                          <Trash2 size={15} />
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}

          <div className="form-actions" style={{ justifyContent: 'flex-end' }}>
            <button type="submit" className="btn primary" disabled={busy || transferRows.length === 0}>
              {busy ? 'Dispatching...' : 'Dispatch Stock'}
            </button>
          </div>
        </form>
      )}

      {issuingIndent && (
        <div style={{ position: 'fixed', inset: 0, background: 'rgba(15,23,42,0.55)', display: 'grid', placeItems: 'center', zIndex: 9999, padding: 16 }}>
          <form className="card" style={{ width: '100%', maxWidth: 680, padding: 20, maxHeight: '88vh', overflowY: 'auto' }} onSubmit={handleConfirmIssue}>
            <h3 style={{ marginTop: 0 }}>Issue Stock (FEFO) — {issuingIndent.indentNo}</h3>
            <p style={{ fontSize: 13, color: '#475569' }}>
              From <b>{issuingIndent.supplyingStoreName}</b> → To <b>{issuingIndent.requestingStoreName}</b>
            </p>
            <div className="table-wrap" style={{ marginBottom: 14 }}>
              <table className="store-fit-table">
                <thead>
                  <tr>
                    <th>Item</th>
                    <th style={{ textAlign: 'right' }}>Requested</th>
                    <th style={{ textAlign: 'right' }}>Already Issued</th>
                    <th style={{ textAlign: 'right' }}>Central Avail</th>
                    <th>Dispatch Qty *</th>
                  </tr>
                </thead>
                <tbody>
                  {(issuingIndent.items || []).map(it => (
                    <tr key={it.id}>
                      <td>
                        <b>{it.itemName}</b> <small>({it.uom})</small>
                        {it.customItem && !it.itemId && (
                          <div style={{ marginTop: 4 }}>
                            <span className="badge" style={{ marginRight: 6 }}>CUSTOM REQUEST</span>
                            <button
                              type="button"
                              className="btn light btn-sm"
                              disabled={busy}
                              onClick={() => handleConvertCustomLine(it.id)}
                            >
                              Approve &amp; Add to Catalog
                            </button>
                          </div>
                        )}
                      </td>
                      <td style={{ textAlign: 'right' }}>{it.requestedQty}</td>
                      <td style={{ textAlign: 'right' }}>{it.issuedQty}</td>
                      <td style={{ textAlign: 'right', fontWeight: 600 }}>{it.supplyingStoreAvailableQty}</td>
                      <td>
                        <input
                          type="number"
                          min={0}
                          max={it.supplyingStoreAvailableQty}
                          disabled={!it.itemId}
                          className="count-input"
                          style={{ width: 85 }}
                          value={it.itemId ? (issueQtyMap[it.id] ?? 0) : 0}
                          onChange={e => setIssueQtyMap(m => ({ ...m, [it.id]: e.target.value }))}
                        />
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <div className="form-actions">
              <button type="button" className="btn light" onClick={() => setIssuingIndent(null)}>Cancel</button>
              <button type="submit" className="btn primary" disabled={busy}>
                {busy ? 'Dispatching...' : 'Dispatch (Set IN_TRANSIT)'}
              </button>
            </div>
          </form>
        </div>
      )}

      {viewingIndent && (
        <div style={{ position: 'fixed', inset: 0, background: 'rgba(15,23,42,0.55)', display: 'grid', placeItems: 'center', zIndex: 9999, padding: 16 }}>
          <div className="card" style={{ width: '100%', maxWidth: 660, padding: 20, maxHeight: '88vh', overflowY: 'auto' }}>
            <h3 style={{ marginTop: 0 }}>Indent Details — {viewingIndent.indentNo}</h3>
            <p style={{ fontSize: 13, color: '#475569' }}>
              From <b>{viewingIndent.requestingStoreName}</b> → To <b>{viewingIndent.supplyingStoreName}</b> · Status: <span className="badge">{viewingIndent.status}</span>
            </p>
            <div className="table-wrap" style={{ marginBottom: 14 }}>
              <table className="store-fit-table">
                <thead>
                  <tr>
                    <th>Item</th>
                    <th style={{ textAlign: 'right' }}>Requested</th>
                    <th style={{ textAlign: 'right' }}>Approved</th>
                    <th style={{ textAlign: 'right' }}>Issued</th>
                    <th style={{ textAlign: 'right' }}>Received</th>
                  </tr>
                </thead>
                <tbody>
                  {(viewingIndent.items || []).map(it => (
                    <tr key={it.id}>
                      <td>
                        <b>{it.itemName}</b> <small>({it.uom})</small>
                        {it.customItem && <span className="badge" style={{ marginLeft: 6 }}>CUSTOM</span>}
                        {it.customSpec && <div><small>{it.customSpec}</small></div>}
                      </td>
                      <td style={{ textAlign: 'right' }}>{it.requestedQty}</td>
                      <td style={{ textAlign: 'right' }}>{it.approvedQty}</td>
                      <td style={{ textAlign: 'right' }}>{it.issuedQty}</td>
                      <td style={{ textAlign: 'right' }}>{it.receivedQty}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <div className="form-actions">
              <button type="button" className="btn primary" onClick={() => setViewingIndent(null)}>Close</button>
            </div>
          </div>
        </div>
      )}

      {receivingIssue && (
        <div style={{ position: 'fixed', inset: 0, background: 'rgba(15,23,42,0.55)', display: 'grid', placeItems: 'center', zIndex: 9999, padding: 16 }}>
          <form className="card" style={{ width: '100%', maxWidth: 680, padding: 20, maxHeight: '88vh', overflowY: 'auto' }} onSubmit={handleConfirmReceive}>
            <h3 style={{ marginTop: 0 }}>Confirm Receipt — {receivingIssue.issueNo}</h3>
            <p style={{ fontSize: 13, color: '#475569' }}>
              From <b>{receivingIssue.fromStoreName}</b> → Destination <b>{receivingIssue.toStoreName}</b>
            </p>
            <div className="table-wrap" style={{ marginBottom: 14 }}>
              <table className="store-fit-table">
                <thead>
                  <tr>
                    <th>Item</th>
                    <th>Batch</th>
                    <th>Expiry</th>
                    <th style={{ textAlign: 'right' }}>Issued</th>
                    <th>Received Qty *</th>
                  </tr>
                </thead>
                <tbody>
                  {(receivingIssue.items || []).map(it => (
                    <tr key={it.id}>
                      <td><b>{it.itemName}</b></td>
                      <td>{it.batchNo}</td>
                      <td>{it.expiryDate ? formatIsoToDdMmYyyy(it.expiryDate) : '—'}</td>
                      <td style={{ textAlign: 'right' }}>{it.issuedQty} {it.uom}</td>
                      <td>
                        <input
                          type="number"
                          min={0}
                          max={it.issuedQty}
                          className="count-input"
                          style={{ width: 85 }}
                          value={receiveQtyMap[it.id] ?? it.issuedQty}
                          onChange={e => setReceiveQtyMap(m => ({ ...m, [it.id]: e.target.value }))}
                        />
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <div className="form-actions">
              <button type="button" className="btn light" onClick={() => setReceivingIssue(null)}>Cancel</button>
              <button type="submit" className="btn primary" disabled={busy}>
                {busy ? 'Confirming...' : 'Confirm & Add to Ward Stock'}
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
}
