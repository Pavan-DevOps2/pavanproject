import React, { useEffect, useRef, useState } from 'react';
import { Activity, CheckCircle2, Package, Pill, Plus, Send, Sparkles, Trash2 } from 'lucide-react';
import {
  createPharmacyStoreIndent,
  createStoreIndent,
  generateBelowParIndent,
  generatePharmacyBelowParIndent,
  getPharmacyStoreIndent,
  getPharmacyStoreIndents,
  getPharmacyStoreIssue,
  getPharmacyStoreIssues,
  getPharmacyStoreLocations,
  getPharmacyStoreMedicineOptions,
  getPharmacyStoreWiseStock,
  getStoreIndent,
  getStoreIndents,
  getStoreIssue,
  getStoreIssues,
  getStoreItemOptions,
  getStoreLocations,
  getStoreWiseStock,
  receivePharmacyStoreIssue,
  receiveStoreIssue,
  recordPharmacyStoreConsumption,
  recordWardConsumption
} from './api';
import SuggestionSelectInput from './SuggestionSelectInput';
import { extractErrorMessage, formatDateTime, formatIsoToDdMmYyyy, scrollElementIntoView } from './opUtils';

const createCustomIndentLine = () => ({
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

export default function DeptStoreIndentTab({
  departmentType = 'WARD',
  sourceModule = 'NURSING',
  allowPharmacy = true,
  allowCentral = true,
  wardName = ''
}) {
  const [storeDomain, setStoreDomain] = useState(allowPharmacy ? 'PHARMACY' : 'CENTRAL'); // PHARMACY | CENTRAL
  const [subTab, setSubTab] = useState('indents'); // stock | indents | receive | consume
  const [notice, setNotice] = useState(null);
  const [busy, setBusy] = useState(false);

  const [locations, setLocations] = useState([]);
  const [selectedStoreId, setSelectedStoreId] = useState('');
  const [catalogOptions, setCatalogOptions] = useState([]);

  const [stockRows, setStockRows] = useState([]);
  const [indents, setIndents] = useState([]);
  const [issues, setIssues] = useState([]);

  // Raise Indent Form
  const [priority, setPriority] = useState('ROUTINE');
  const [ipid, setIpid] = useState('');
  const [indentRemarks, setIndentRemarks] = useState('');
  const [indentSearch, setIndentSearch] = useState('');
  const [indentRows, setIndentRows] = useState([]);

  // Consumption Form
  const [consForm, setConsForm] = useState({
    itemId: '',
    itemLabel: '',
    qty: 1,
    consumptionMode: 'FLOOR_STOCK',
    ipid: '',
    postToIpBilling: false,
    remarks: ''
  });

  // Modals (Department View & Receive Only - NEVER Issue FEFO)
  const [viewingIndent, setViewingIndent] = useState(null);
  const [receivingIssue, setReceivingIssue] = useState(null);
  const [receiveQtyMap, setReceiveQtyMap] = useState({});

  const topRef = useRef(null);
  const noticeRef = useRef(null);
  const contentRef = useRef(null);
  const indentTableRef = useRef(null);

  const isPharmacy = storeDomain === 'PHARMACY';

  useEffect(() => {
    if (notice && noticeRef.current) {
      scrollElementIntoView(noticeRef.current, 'center');
    }
  }, [notice]);

  const selectDomain = nextDomain => {
    setStoreDomain(nextDomain);
    scrollElementIntoView(topRef.current || contentRef.current, 'start');
  };

  const selectSubTab = nextTab => {
    setSubTab(nextTab);
    scrollElementIntoView(contentRef.current, 'start');
  };

  const focusNewestIndentRow = () => {
    requestAnimationFrame(() => {
      const inputs = indentTableRef.current?.querySelectorAll('tbody tr:last-child input[type="number"], tbody tr:last-child input[placeholder*="custom"]');
      const target = inputs?.[0];
      if (target) {
        scrollElementIntoView(target, 'center');
        target.focus();
      }
    });
  };

  useEffect(() => {
    if (!allowPharmacy && storeDomain === 'PHARMACY') setStoreDomain('CENTRAL');
    if (!allowCentral && storeDomain === 'CENTRAL') setStoreDomain('PHARMACY');
  }, [allowPharmacy, allowCentral]);

  const loadLocationsAndOptions = async () => {
    setNotice(null);
    setSelectedStoreId('');
    setIndentSearch('');
    setIndentRows([]);
    setConsForm(f => ({ ...f, itemId: '', itemLabel: '' }));
    try {
      const [locRes, optRes] = isPharmacy
        ? await Promise.all([
            getPharmacyStoreLocations({ activeOnly: true }),
            getPharmacyStoreMedicineOptions({})
          ])
        : await Promise.all([
            getStoreLocations({ activeOnly: true }),
            getStoreItemOptions({})
          ]);

      const allLocs = locRes.data || [];
      const matching = allLocs.filter(l => {
        if (departmentType === 'WARD') {
          return l.storeType === 'WARD';
        }
        return l.storeType === departmentType;
      });
      setLocations(matching);
      setCatalogOptions(optRes.data || []);

      if (matching.length) {
        if (wardName && departmentType === 'WARD') {
          const match = matching.find(s =>
            (s.wardName && s.wardName.toLowerCase() === wardName.toLowerCase()) ||
            s.storeName.toLowerCase().includes(wardName.toLowerCase())
          );
          setSelectedStoreId(String(match ? match.id : matching[0].id));
        } else {
          setSelectedStoreId(String(matching[0].id));
        }
      }
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load sub-store details.') });
    }
  };

  const loadDeptData = async () => {
    if (!selectedStoreId) {
      setStockRows([]);
      setIndents([]);
      setIssues([]);
      return;
    }
    const sid = Number(selectedStoreId);
    try {
      const [stRes, indRes, issRes] = isPharmacy
        ? await Promise.all([
            getPharmacyStoreWiseStock({ storeId: sid, page: 0, size: 60 }),
            getPharmacyStoreIndents({ requestingStoreId: sid, page: 0, size: 20 }),
            getPharmacyStoreIssues({ toStoreId: sid, page: 0, size: 20 })
          ])
        : await Promise.all([
            getStoreWiseStock({ storeId: sid, page: 0, size: 60 }),
            getStoreIndents({ requestingStoreId: sid, page: 0, size: 20 }),
            getStoreIssues({ toStoreId: sid, page: 0, size: 20 })
          ]);
      setStockRows(stRes.data?.content || []);
      setIndents(indRes.data?.content || []);
      setIssues(issRes.data?.content || []);
    } catch {}
  };

  useEffect(() => {
    loadLocationsAndOptions();
  }, [storeDomain, departmentType, wardName]);

  useEffect(() => {
    loadDeptData();
  }, [selectedStoreId, storeDomain, subTab]);

  const handleSubmitIndent = async e => {
    e.preventDefault();
    if (!selectedStoreId) {
      setNotice({ type: 'error', text: 'Select a department sub-store location first.' });
      return;
    }
    const valid = indentRows.filter(
      r => (r.isCustom ? r.customItemName?.trim() : r.itemId) && Number(r.requestedQty) > 0
    );
    if (!valid.length) {
      setNotice({ type: 'error', text: 'Add at least one item and valid quantity.' });
      return;
    }
    setBusy(true);
    setNotice(null);
    try {
      if (isPharmacy) {
        const { data } = await createPharmacyStoreIndent({
          requestingStoreId: Number(selectedStoreId),
          priority,
          indentType: ipid.trim() ? 'PATIENT_EMERGENCY' : 'REPLENISHMENT',
          ipid: ipid.trim() || null,
          remarks: indentRemarks,
          items: valid.map(r => ({
            medicineId: Number(r.itemId),
            requestedQty: Number(r.requestedQty),
            remarks: r.remarks
          }))
        });
        setNotice({ type: 'success', text: `Pharmacy indent ${data.indentNo} raised to ${data.supplyingStoreName}.` });
      } else {
        const { data } = await createStoreIndent({
          requestingStoreId: Number(selectedStoreId),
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
        setNotice({ type: 'success', text: `Central Store indent ${data.indentNo} raised to ${data.supplyingStoreName}.` });
      }
      setIndentSearch('');
      setIndentRows([]);
      setIpid('');
      setIndentRemarks('');
      await loadDeptData();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to submit indent request.') });
    } finally {
      setBusy(false);
    }
  };

  const handleAutoBelowPar = async () => {
    if (!selectedStoreId) return;
    setBusy(true);
    setNotice(null);
    try {
      const { data } = isPharmacy
        ? await generatePharmacyBelowParIndent(Number(selectedStoreId), `${sourceModule} below-par replenishment`)
        : await generateBelowParIndent(Number(selectedStoreId), `${sourceModule} below-par replenishment`);
      setNotice({ type: 'success', text: `Below-par indent ${data.indentNo} submitted (${data.items?.length || 0} items).` });
      await loadDeptData();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'No below-par items configured or available.') });
    } finally {
      setBusy(false);
    }
  };

  const handleViewIndent = async indentId => {
    try {
      const { data } = isPharmacy ? await getPharmacyStoreIndent(indentId) : await getStoreIndent(indentId);
      setViewingIndent(data);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load indent details.') });
    }
  };

  const openReceiveModal = async issueId => {
    try {
      const { data } = isPharmacy ? await getPharmacyStoreIssue(issueId) : await getStoreIssue(issueId);
      const map = {};
      for (const it of data.items || []) map[it.id] = it.issuedQty;
      setReceiveQtyMap(map);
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
      const payload = {
        remarks: `Received at ${sourceModule}`,
        lines: (receivingIssue.items || []).map(it => ({
          issueItemId: it.id,
          receivedQty: Number(receiveQtyMap[it.id] ?? it.issuedQty)
        }))
      };
      const { data } = isPharmacy
        ? await receivePharmacyStoreIssue(receivingIssue.id, payload)
        : await receiveStoreIssue(receivingIssue.id, payload);
      setNotice({ type: 'success', text: `Confirmed receipt of ${data.issueNo} (${data.status}) into ${data.toStoreName}.` });
      setReceivingIssue(null);
      await loadDeptData();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to confirm receipt.') });
    } finally {
      setBusy(false);
    }
  };

  const handleRecordConsumption = async e => {
    e.preventDefault();
    if (!selectedStoreId || !consForm.itemId) {
      setNotice({ type: 'error', text: 'Select item and quantity to record consumption.' });
      return;
    }
    setBusy(true);
    setNotice(null);
    try {
      if (isPharmacy) {
        await recordPharmacyStoreConsumption({
          storeLocationId: Number(selectedStoreId),
          medicineId: Number(consForm.itemId),
          qty: Number(consForm.qty),
          consumptionMode: consForm.consumptionMode,
          ipid: consForm.ipid.trim() || null,
          sourceModule,
          postToIpBilling: consForm.consumptionMode === 'PATIENT_BILLABLE' && consForm.postToIpBilling,
          remarks: consForm.remarks
        });
      } else {
        await recordWardConsumption({
          storeLocationId: Number(selectedStoreId),
          itemId: Number(consForm.itemId),
          qty: Number(consForm.qty),
          consumptionMode: consForm.consumptionMode,
          ipid: consForm.ipid.trim() || null,
          sourceModule,
          postToIpBilling: consForm.consumptionMode === 'PATIENT_BILLABLE' && consForm.postToIpBilling,
          remarks: consForm.remarks
        });
      }
      setNotice({ type: 'success', text: 'Usage recorded and sub-store stock updated.' });
      setConsForm(f => ({ ...f, itemId: '', itemLabel: '', qty: 1, remarks: '' }));
      await loadDeptData();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to record consumption.') });
    } finally {
      setBusy(false);
    }
  };

  const handleAddIndentCatalogItem = item => {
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
          itemMeta: isPharmacy
            ? `${item.category || 'MEDICINE'} · ${item.unitName || 'NOS'} (Main Avail: ${item.mainPharmacyAvailableQty ?? 0})`
            : `${item.itemGroup || 'GENERAL'} · ${item.uom || 'NOS'}`,
          requestedQty: '',
          remarks: ''
        }
      ];
    });
    focusNewestIndentRow();
  };

  const inTransitCount = issues.filter(i => i.status === 'IN_TRANSIT').length;

  return (
    <div ref={topRef}>
      {notice && <div ref={noticeRef} className={`notice ${notice.type}`} style={{ marginBottom: 12 }}>{notice.text}</div>}

      <div className="card" style={{ padding: 14, marginBottom: 12, display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12 }}>
        {allowPharmacy && allowCentral && (
          <div className="tabs" style={{ margin: 0 }}>
            <button
              type="button"
              className={isPharmacy ? 'selected' : ''}
              onClick={() => selectDomain('PHARMACY')}
            >
              <Pill size={15} /> Pharmacy Store (Medicines)
            </button>
            <button
              type="button"
              className={!isPharmacy ? 'selected' : ''}
              onClick={() => selectDomain('CENTRAL')}
            >
              <Package size={15} /> Central Store (General Items)
            </button>
          </div>
        )}

        {!allowPharmacy && (
          <div style={{ fontWeight: 700, color: '#0f172a', display: 'flex', alignItems: 'center', gap: 8 }}>
            <Package size={17} /> Central Store — General &amp; Stationery Indents
          </div>
        )}

        <div className="field" style={{ minWidth: 250, margin: 0 }}>
          <label>{isPharmacy ? 'Pharmacy Sub-Store Location' : 'General Sub-Store Location'}</label>
          <select value={selectedStoreId} onChange={e => setSelectedStoreId(e.target.value)}>
            {locations.length === 0 && <option value="">No sub-store configured</option>}
            {locations.map(s => (
              <option key={s.id} value={s.id}>{s.storeName} ({s.storeCode})</option>
            ))}
          </select>
        </div>
      </div>

      <div ref={contentRef} className="tabs" style={{ marginBottom: 12, flexWrap: 'wrap' }}>
        <button type="button" className={subTab === 'indents' ? 'selected' : ''} onClick={() => selectSubTab('indents')}>
          <Send size={15} /> Raise Indent &amp; Requests
        </button>
        <button type="button" className={subTab === 'receive' ? 'selected' : ''} onClick={() => selectSubTab('receive')}>
          <CheckCircle2 size={15} /> Receive Dispatches {inTransitCount > 0 ? `(${inTransitCount})` : ''}
        </button>
        <button type="button" className={subTab === 'stock' ? 'selected' : ''} onClick={() => selectSubTab('stock')}>
          <Package size={15} /> Dept On-Hand Stock
        </button>
        <button type="button" className={subTab === 'consume' ? 'selected' : ''} onClick={() => selectSubTab('consume')}>
          <Activity size={15} /> Record Usage
        </button>
      </div>

      {!selectedStoreId && (
        <div className="card empty" style={{ padding: 24 }}>
          No active {isPharmacy ? 'Pharmacy' : 'Central Store'} sub-store found for {departmentType}.
        </div>
      )}

      {selectedStoreId && subTab === 'indents' && (
        <>
          <form className="card" style={{ padding: 16, marginBottom: 16 }} onSubmit={handleSubmitIndent}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10, gap: 10, flexWrap: 'wrap' }}>
              <h4 style={{ margin: 0 }}>
                {isPharmacy
                  ? 'Raise Medicine Indent Request to Main Pharmacy'
                  : 'Raise General Indent Request to Central Store'}
              </h4>
              <button type="button" className="btn light btn-sm" onClick={handleAutoBelowPar} disabled={busy}>
                <Sparkles size={14} /> Auto-Generate Below-Par Indent
              </button>
            </div>

            <div className="form-grid" style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(185px, 1fr))', gap: 10, marginBottom: 10 }}>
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
                <input value={indentRemarks} onChange={e => setIndentRemarks(e.target.value)} placeholder={`${sourceModule} stock requirement`} />
              </div>
            </div>

            <div className="searchbar" style={{ marginBottom: 12 }}>
              <SuggestionSelectInput
                options={catalogOptions}
                value={indentSearch}
                onChange={setIndentSearch}
                onSelect={handleAddIndentCatalogItem}
                getOptionKey={it => it.id}
                getSearchText={it => isPharmacy
                  ? `${it.itemCode || ''} ${it.name || ''} ${it.genericName || ''} ${it.category || ''}`
                  : `${it.itemCode || ''} ${it.name || ''} ${it.genericOrSpec || ''} ${it.itemGroup || ''} ${it.category || ''}`}
                renderPrimary={it => `${it.name} (${it.itemCode})`}
                renderSecondary={it => isPharmacy
                  ? `${it.genericName || it.category || 'Medicine'} · Main Stock: ${it.mainPharmacyAvailableQty ?? 0} ${it.unitName || ''}`
                  : `${it.itemGroup} · ${it.uom}${it.genericOrSpec ? ` · ${it.genericOrSpec}` : ''}`}
                placeholder={isPharmacy
                  ? 'Search medicine by name, generic, or code & press Enter to add...'
                  : 'Search general store item by name, code, or spec & press Enter to add...'}
                emptyText={isPharmacy ? 'No matching medicines found.' : 'No matching general items found.'}
                minChars={1}
                clearOnSelect
              />
              {!isPharmacy && (
                <button
                  type="button"
                  className="btn light btn-sm"
                  style={{ whiteSpace: 'nowrap' }}
                  onClick={() => {
                    setIndentRows(rs => [...rs, createCustomIndentLine()]);
                    focusNewestIndentRow();
                  }}
                >
                  <Plus size={14} /> Add Custom Item Request
                </button>
              )}
            </div>

            {indentRows.length === 0 ? (
              <div className="empty" style={{ marginBottom: 12 }}>
                {isPharmacy
                  ? 'Search and select medicines above to add them to this indent request.'
                  : 'Search and select general items above (or click "+ Add Custom Item Request") to build your indent.'}
              </div>
            ) : (
              <div ref={indentTableRef} className="table-wrap" style={{ marginBottom: 10 }}>
                <table>
                  <thead>
                    <tr>
                      <th style={{ minWidth: 250 }}>{isPharmacy ? 'Medicine' : 'General Item / Custom Item'}</th>
                      <th style={{ width: 120 }}>Requested Qty</th>
                      <th>Remarks</th>
                      <th style={{ width: 50 }}></th>
                    </tr>
                  </thead>
                  <tbody>
                    {indentRows.map((row, idx) => (
                      <tr key={row.isCustom ? `custom-${idx}` : `item-${row.itemId}-${idx}`}>
                        <td>
                          {!isPharmacy && row.isCustom ? (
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
                                  placeholder="UOM (NOS / BOX)"
                                />
                                <input
                                  className="id-entry-input"
                                  style={{ flex: 1, marginTop: 0, minHeight: 36 }}
                                  value={row.customSpec}
                                  onChange={e => setIndentRows(rs => rs.map((r, i) => i === idx ? { ...r, customSpec: e.target.value } : r))}
                                  placeholder="Specification / Brand (optional)"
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
                        <td>
                          <input
                            type="number"
                            min={1}
                            required
                            placeholder="Qty"
                            className="count-input"
                            style={{ width: 88 }}
                            value={row.requestedQty}
                            onChange={e => setIndentRows(rs => rs.map((r, i) => i === idx ? { ...r, requestedQty: e.target.value } : r))}
                          />
                        </td>
                        <td>
                          <input
                            className="id-entry-input"
                            style={{ marginTop: 0, minHeight: 36, minWidth: 160 }}
                            value={row.remarks}
                            onChange={e => setIndentRows(rs => rs.map((r, i) => i === idx ? { ...r, remarks: e.target.value } : r))}
                            placeholder="Optional note"
                          />
                        </td>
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
                {busy ? 'Submitting...' : 'Submit Indent Request'}
              </button>
            </div>
          </form>

          <div className="card" style={{ padding: 14 }}>
            <h4 style={{ marginTop: 0 }}>Submitted Indents ({isPharmacy ? 'Pharmacy Store' : 'Central Store'})</h4>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Indent No</th>
                    <th>Requested At</th>
                    <th>Supplying Store</th>
                    <th>Priority</th>
                    <th>Status</th>
                    <th>Action</th>
                  </tr>
                </thead>
                <tbody>
                  {indents.map(ind => (
                    <tr key={ind.id}>
                      <td><b>{ind.indentNo}</b></td>
                      <td>{formatDateTime(null, ind.requestedAt)}</td>
                      <td>{ind.supplyingStoreName}</td>
                      <td><span className="badge">{ind.priority}</span></td>
                      <td><span className={`badge ${ind.status === 'RECEIVED' ? 'source-actual' : ''}`}>{ind.status}</span></td>
                      <td>
                        <button type="button" className="btn light btn-sm" onClick={() => handleViewIndent(ind.id)}>
                          View Status
                        </button>
                      </td>
                    </tr>
                  ))}
                  {indents.length === 0 && (
                    <tr><td colSpan={6} className="empty">No indents submitted from this location yet.</td></tr>
                  )}
                </tbody>
              </table>
            </div>
          </div>
        </>
      )}

      {selectedStoreId && subTab === 'receive' && (
        <div className="card" style={{ padding: 14 }}>
          <h4 style={{ marginTop: 0 }}>
            Dispatches to Receive ({isPharmacy ? 'From Main Pharmacy' : 'From Central Store'})
          </h4>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Issue No</th>
                  <th>Dispatched At</th>
                  <th>From</th>
                  <th>Indent</th>
                  <th>Status</th>
                  <th>Action</th>
                </tr>
              </thead>
              <tbody>
                {issues.map(iss => (
                  <tr key={iss.id}>
                    <td><b>{iss.issueNo}</b></td>
                    <td>{formatDateTime(null, iss.dispatchedAt)}</td>
                    <td>{iss.fromStoreName}</td>
                    <td>{iss.indentNo || 'Direct'}</td>
                    <td><span className={`badge ${iss.status === 'RECEIVED' ? 'source-actual' : ''}`}>{iss.status}</span></td>
                    <td>
                      {iss.status === 'IN_TRANSIT' ? (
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
                {issues.length === 0 && (
                  <tr><td colSpan={6} className="empty">No incoming dispatches for this sub-store.</td></tr>
                )}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {selectedStoreId && subTab === 'stock' && (
        <div className="card" style={{ padding: 14 }}>
          <h4 style={{ marginTop: 0 }}>
            On-Hand {isPharmacy ? 'Pharmacy' : 'General'} Stock &amp; Par Status
          </h4>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Code</th>
                  <th>{isPharmacy ? 'Medicine' : 'Item Name'}</th>
                  <th>Unit</th>
                  <th style={{ textAlign: 'right' }}>On Hand</th>
                  <th style={{ textAlign: 'right' }}>In-Transit</th>
                  <th style={{ textAlign: 'right' }}>Par (Min / Reorder / Max)</th>
                  <th>Status</th>
                  <th>Nearest Expiry</th>
                </tr>
              </thead>
              <tbody>
                {stockRows.map(r => (
                  <tr key={`${r.storeLocationId}-${r.itemId || r.medicineId}`}>
                    <td><b>{r.itemCode}</b></td>
                    <td>{r.itemName || r.medicineName}</td>
                    <td>{r.uom || r.unitName}</td>
                    <td style={{ textAlign: 'right', fontWeight: 700 }}>{r.onHandQty}</td>
                    <td style={{ textAlign: 'right', color: '#7c3aed' }}>{r.inTransitQty}</td>
                    <td style={{ textAlign: 'right' }}>{r.minQty != null ? `${r.minQty} / ${r.reorderQty} / ${r.maxQty}` : '—'}</td>
                    <td><span className={`badge ${r.parStatus === 'OK' ? 'source-actual' : ''}`}>{r.parStatus}</span></td>
                    <td>{r.nearestExpiry ? formatIsoToDdMmYyyy(r.nearestExpiry) : '—'}</td>
                  </tr>
                ))}
                {stockRows.length === 0 && (
                  <tr><td colSpan={8} className="empty">No stock on hand yet. Raise an indent and confirm receipt once dispatched.</td></tr>
                )}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {selectedStoreId && subTab === 'consume' && (
        <form className="card" style={{ padding: 16 }} onSubmit={handleRecordConsumption}>
          <h4 style={{ marginTop: 0 }}>
            Record {sourceModule} {isPharmacy ? 'Medicine' : 'General Item'} Usage
          </h4>
          <div className="form-grid" style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(185px, 1fr))', gap: 10, marginBottom: 12 }}>
            <div className="field" style={{ gridColumn: 'span 2' }}>
              <label>{isPharmacy ? 'Medicine *' : 'Item *'}</label>
              <SuggestionSelectInput
                options={catalogOptions}
                value={consForm.itemLabel}
                onChange={val => setConsForm(f => ({ ...f, itemLabel: val, itemId: '' }))}
                onSelect={it => setConsForm(f => ({ ...f, itemId: it.id, itemLabel: `${it.itemCode} - ${it.name}` }))}
                getOptionKey={it => it.id}
                getSearchText={it => `${it.itemCode || ''} ${it.name || ''} ${it.genericName || it.genericOrSpec || ''}`}
                renderPrimary={it => `${it.name} (${it.itemCode})`}
                renderSecondary={it => it.uom || it.unitName || ''}
                placeholder="Search item to deduct..."
                minChars={1}
                clearOnSelect={false}
              />
            </div>
            <div className="field">
              <label>Qty *</label>
              <input type="number" min={1} required value={consForm.qty} onChange={e => setConsForm(f => ({ ...f, qty: e.target.value }))} />
            </div>
            <div className="field">
              <label>Mode</label>
              <select value={consForm.consumptionMode} onChange={e => setConsForm(f => ({ ...f, consumptionMode: e.target.value }))}>
                <option value="FLOOR_STOCK">FLOOR_STOCK (Dept Overhead)</option>
                <option value="PATIENT_BILLABLE">PATIENT_BILLABLE (Against IPID)</option>
              </select>
            </div>
            {consForm.consumptionMode === 'PATIENT_BILLABLE' && (
              <>
                <div className="field">
                  <label>IPID *</label>
                  <input required value={consForm.ipid} onChange={e => setConsForm(f => ({ ...f, ipid: e.target.value }))} placeholder="IP-..." />
                </div>
                <div className="field" style={{ flexDirection: 'row', alignItems: 'center', gap: 8, paddingTop: 22 }}>
                  <input id="deptPostIpBill" type="checkbox" checked={consForm.postToIpBilling} onChange={e => setConsForm(f => ({ ...f, postToIpBilling: e.target.checked }))} style={{ width: 'auto' }} />
                  <label htmlFor="deptPostIpBill" style={{ margin: 0 }}>Post to IP Bill</label>
                </div>
              </>
            )}
            <div className="field">
              <label>Remarks</label>
              <input value={consForm.remarks} onChange={e => setConsForm(f => ({ ...f, remarks: e.target.value }))} placeholder="Procedure / patient note" />
            </div>
          </div>
          <div className="form-actions">
            <button type="submit" className="btn primary" disabled={busy}>{busy ? 'Saving...' : 'Record Usage'}</button>
          </div>
        </form>
      )}

      {viewingIndent && (
        <div style={{ position: 'fixed', inset: 0, background: 'rgba(15,23,42,0.55)', display: 'grid', placeItems: 'center', zIndex: 9999, padding: 16 }}>
          <div className="card" style={{ width: '100%', maxWidth: 660, padding: 20, maxHeight: '88vh', overflowY: 'auto' }}>
            <h3 style={{ marginTop: 0 }}>Indent Details — {viewingIndent.indentNo}</h3>
            <p style={{ fontSize: 13, color: '#475569' }}>
              From <b>{viewingIndent.requestingStoreName}</b> → To <b>{viewingIndent.supplyingStoreName}</b> · Status: <span className="badge">{viewingIndent.status}</span>
            </p>
            <div className="table-wrap" style={{ marginBottom: 14 }}>
              <table>
                <thead>
                  <tr>
                    <th>{isPharmacy ? 'Medicine' : 'Item'}</th>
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
                        <b>{it.itemName || it.medicineName}</b> <small>({it.uom || it.unitName})</small>
                        {it.customItem && <span className="badge" style={{ marginLeft: 6 }}>CUSTOM</span>}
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
              <table>
                <thead>
                  <tr>
                    <th>{isPharmacy ? 'Medicine' : 'Item'}</th>
                    <th>Batch</th>
                    <th>Expiry</th>
                    <th style={{ textAlign: 'right' }}>Dispatched</th>
                    <th>Received Qty *</th>
                  </tr>
                </thead>
                <tbody>
                  {(receivingIssue.items || []).map(it => (
                    <tr key={it.id}>
                      <td><b>{it.itemName || it.medicineName}</b></td>
                      <td>{it.batchNo}</td>
                      <td>{it.expiryDate ? formatIsoToDdMmYyyy(it.expiryDate) : '—'}</td>
                      <td style={{ textAlign: 'right' }}>{it.issuedQty} {it.uom || it.unitName}</td>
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
                {busy ? 'Confirming...' : `Confirm & Credit ${receivingIssue.toStoreName}`}
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
}
