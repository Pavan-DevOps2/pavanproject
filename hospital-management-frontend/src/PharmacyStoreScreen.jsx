import React, { useEffect, useRef, useState } from 'react';
import {
  Activity,
  ArrowRightLeft,
  BarChart3,
  Building2,
  CheckCircle2,
  Download,
  Grid3X3,
  Layers,
  LayoutDashboard,
  Package,
  RefreshCw,
  Send,
  SlidersHorizontal,
  Trash2
} from 'lucide-react';
import {
  adjustPharmacyStoreBatchStock,
  createPharmacyStoreLocation,
  decidePharmacyStoreIndent,
  getPharmacyStoreAbcReport,
  getPharmacyStoreBatches,
  getPharmacyStoreConsumptionReport,
  getPharmacyStoreDashboard,
  getPharmacyStoreExpiryReport,
  getPharmacyStoreIndent,
  getPharmacyStoreIndents,
  getPharmacyStoreIssue,
  getPharmacyStoreIssues,
  getPharmacyStoreLocations,
  getPharmacyStoreMatrix,
  getPharmacyStoreMedicineOptions,
  getPharmacyStoreParLevels,
  getPharmacyStoreTotalStock,
  getPharmacyStoreWiseStock,
  issuePharmacyStoreStock,
  receivePharmacyStoreIssue,
  syncPharmacyWardLocations,
  togglePharmacyStoreLocationStatus,
  upsertPharmacyStoreParLevel
} from './api';
import { useAuth } from './AuthContext';
import DateInput from './DateInput';
import PaginationBar from './PaginationBar';
import SuggestionSelectInput from './SuggestionSelectInput';
import { exportTablePdf } from './pdfReportUtils';
import { extractErrorMessage, formatDateTime, formatIsoToDdMmYyyy, formatMoney, getTodayIso, scrollElementIntoView } from './opUtils';

export default function PharmacyStoreScreen() {
  const { hasAnyPermission, hasPermission } = useAuth();
  const canManage = hasAnyPermission('PHARMACY_STOCK', 'PHARMACY_MASTER');
  const canMaster = hasPermission('PHARMACY_MASTER') || hasPermission('PHARMACY_STOCK');

  const [tab, setTab] = useState('overview'); // overview | stock | indents | par | reports
  const [notice, setNotice] = useState(null);
  const [busy, setBusy] = useState(false);

  const [dashboard, setDashboard] = useState(null);
  const [locations, setLocations] = useState([]);
  const [medOptions, setMedOptions] = useState([]);

  // Stock View
  const [stockMode, setStockMode] = useState('total'); // total | main | substore | matrix | batches
  const [storeFilter, setStoreFilter] = useState('');
  const [stockQuery, setStockQuery] = useState('');
  const [totalPage, setTotalPage] = useState({ content: [], page: 0, size: 20, totalElements: 0, totalPages: 0 });
  const [storeWisePage, setStoreWisePage] = useState({ content: [], page: 0, size: 20, totalElements: 0, totalPages: 0 });
  const [matrixData, setMatrixData] = useState({ stores: [], page: { content: [], page: 0, size: 20, totalElements: 0, totalPages: 0 } });
  const [batchesPage, setBatchesPage] = useState({ content: [], page: 0, size: 20, totalElements: 0, totalPages: 0 });
  const [adjustingBatch, setAdjustingBatch] = useState(null);
  const [adjustForm, setAdjustForm] = useState({ movementType: 'DAMAGE', qty: 1, remarks: '' });

  // Indents & Issues
  const [indentMode, setIndentMode] = useState('indents'); // indents | issues | direct
  const [indentStatus, setIndentStatus] = useState('');
  const [indentsPage, setIndentsPage] = useState({ content: [], page: 0, size: 15, totalElements: 0, totalPages: 0 });
  const [issuesPage, setIssuesPage] = useState({ content: [], page: 0, size: 15, totalElements: 0, totalPages: 0 });
  const [issuingIndent, setIssuingIndent] = useState(null);
  const [issueQtyMap, setIssueQtyMap] = useState({});
  const [receivingIssue, setReceivingIssue] = useState(null);
  const [receiveQtyMap, setReceiveQtyMap] = useState({});

  const [transferFromId, setTransferFromId] = useState('');
  const [transferToId, setTransferToId] = useState('');
  const [transferType, setTransferType] = useState('DIRECT_TRANSFER');
  const [transferRemarks, setTransferRemarks] = useState('');
  const [transferSearch, setTransferSearch] = useState('');
  const [transferRows, setTransferRows] = useState([]);

  // Par & Locations
  const [parStoreFilter, setParStoreFilter] = useState('');
  const [belowParOnly, setBelowParOnly] = useState(false);
  const [parRows, setParRows] = useState([]);
  const [parForm, setParForm] = useState({ storeLocationId: '', medicineId: '', medLabel: '', minQty: 5, reorderQty: 10, maxQty: 30 });
  const [locForm, setLocForm] = useState({ storeCode: '', storeName: '', storeType: 'WARD', departmentName: '' });

  // Reports
  const [reportType, setReportType] = useState('expiry');
  const [expiryDays, setExpiryDays] = useState(90);
  const [fromDate, setFromDate] = useState('');
  const [toDate, setToDate] = useState(getTodayIso());
  const [reportRows, setReportRows] = useState([]);

  const topRef = useRef(null);
  const noticeRef = useRef(null);
  const transferTableRef = useRef(null);

  useEffect(() => {
    if (notice && noticeRef.current) {
      scrollElementIntoView(noticeRef.current, 'center');
    }
  }, [notice]);

  const selectTab = nextTab => {
    setTab(nextTab);
    scrollElementIntoView(topRef.current, 'start');
  };

  const loadLookups = async () => {
    try {
      const [locRes, medRes] = await Promise.all([
        getPharmacyStoreLocations({ activeOnly: false }),
        getPharmacyStoreMedicineOptions({})
      ]);
      const locs = locRes.data || [];
      setLocations(locs);
      setMedOptions(medRes.data || []);
      const main = locs.find(l => l.storeType === 'MAIN_PHARMACY');
      const sub = locs.find(l => l.storeType !== 'MAIN_PHARMACY' && l.active);
      if (main && !transferFromId) setTransferFromId(String(main.id));
      if (sub && !transferToId) setTransferToId(String(sub.id));
      if (sub && !parForm.storeLocationId) setParForm(f => ({ ...f, storeLocationId: String(sub.id) }));
    } catch {}
  };

  const loadOverview = async () => {
    try {
      const { data } = await getPharmacyStoreDashboard();
      setDashboard(data);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load Pharmacy Store dashboard.') });
    }
  };

  const loadStockView = async (page = 0, size = 20) => {
    setBusy(true);
    try {
      const main = locations.find(l => l.storeType === 'MAIN_PHARMACY');
      if (stockMode === 'total') {
        const { data } = await getPharmacyStoreTotalStock({ q: stockQuery, page, size });
        setTotalPage(data);
      } else if (stockMode === 'main') {
        const { data } = await getPharmacyStoreWiseStock({ storeId: main?.id || '', q: stockQuery, page, size });
        setStoreWisePage(data);
      } else if (stockMode === 'substore') {
        const { data } = await getPharmacyStoreWiseStock({ storeId: storeFilter || undefined, q: stockQuery, page, size });
        setStoreWisePage(data);
      } else if (stockMode === 'matrix') {
        const { data } = await getPharmacyStoreMatrix({ q: stockQuery, page, size });
        setMatrixData(data);
      } else if (stockMode === 'batches') {
        const { data } = await getPharmacyStoreBatches({ storeId: storeFilter || undefined, q: stockQuery, inStockOnly: true, page, size });
        setBatchesPage(data);
      }
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load pharmacy store stock.') });
    } finally {
      setBusy(false);
    }
  };

  const loadIndentsAndIssues = async () => {
    try {
      const [indRes, issRes] = await Promise.all([
        getPharmacyStoreIndents({ status: indentStatus || undefined, page: 0, size: 15 }),
        getPharmacyStoreIssues({ status: indentStatus || undefined, page: 0, size: 15 })
      ]);
      setIndentsPage(indRes.data);
      setIssuesPage(issRes.data);
    } catch {}
  };

  const loadParLevels = async () => {
    try {
      const { data } = await getPharmacyStoreParLevels({ storeId: parStoreFilter || undefined, belowParOnly });
      setParRows(data || []);
    } catch {}
  };

  const loadReport = async () => {
    setBusy(true);
    try {
      if (reportType === 'expiry') {
        const { data } = await getPharmacyStoreExpiryReport({ days: expiryDays, storeId: storeFilter || undefined });
        setReportRows(data || []);
      } else if (reportType === 'consumption') {
        const { data } = await getPharmacyStoreConsumptionReport({ fromDate: fromDate || undefined, toDate: toDate || undefined });
        setReportRows(data || []);
      } else if (reportType === 'abc') {
        const { data } = await getPharmacyStoreAbcReport({ fromDate: fromDate || undefined, toDate: toDate || undefined });
        setReportRows(data || []);
      }
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to generate pharmacy store report.') });
    } finally {
      setBusy(false);
    }
  };

  useEffect(() => {
    loadLookups();
    loadOverview();
  }, []);

  useEffect(() => {
    if (tab === 'overview') loadOverview();
    if (tab === 'stock') loadStockView(0, 20);
    if (tab === 'indents') loadIndentsAndIssues();
    if (tab === 'par') loadParLevels();
    if (tab === 'reports') loadReport();
  }, [tab, stockMode, storeFilter, indentStatus, parStoreFilter, belowParOnly, reportType]);

  const openIssueModal = async indentId => {
    try {
      const { data } = await getPharmacyStoreIndent(indentId);
      const qMap = {};
      for (const it of data.items || []) {
        const pending = Math.max(0, (it.approvedQty || it.requestedQty) - it.issuedQty);
        qMap[it.id] = Math.min(pending, Number(it.supplyingStoreAvailableQty || pending));
      }
      setIssueQtyMap(qMap);
      setIssuingIndent(data);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load indent details.') });
    }
  };

  const handleConfirmIssue = async e => {
    e.preventDefault();
    if (!issuingIndent) return;
    const lines = (issuingIndent.items || [])
      .map(it => ({ indentItemId: it.id, medicineId: it.medicineId, qty: Number(issueQtyMap[it.id] || 0) }))
      .filter(l => l.qty > 0);
    if (!lines.length) {
      setNotice({ type: 'error', text: 'Enter at least one quantity > 0 to dispatch.' });
      return;
    }
    setBusy(true);
    try {
      const { data } = await issuePharmacyStoreStock({
        indentId: issuingIndent.id,
        fromStoreId: issuingIndent.supplyingStoreId,
        toStoreId: issuingIndent.requestingStoreId,
        issueType: 'INDENT_ISSUE',
        remarks: `Pharmacy FEFO issue against ${issuingIndent.indentNo}`,
        items: lines
      });
      setNotice({ type: 'success', text: `Dispatched ${data.issueNo} (IN_TRANSIT) to ${data.toStoreName}.` });
      setIssuingIndent(null);
      loadIndentsAndIssues();
      loadOverview();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to dispatch medicine batches.') });
    } finally {
      setBusy(false);
    }
  };

  const openReceiveModal = async issueId => {
    try {
      const { data } = await getPharmacyStoreIssue(issueId);
      const rMap = {};
      for (const it of data.items || []) rMap[it.id] = it.issuedQty;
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
      const { data } = await receivePharmacyStoreIssue(receivingIssue.id, {
        remarks: 'Confirmed receipt in Pharmacy Store',
        lines: (receivingIssue.items || []).map(it => ({
          issueItemId: it.id,
          receivedQty: Number(receiveQtyMap[it.id] ?? it.issuedQty)
        }))
      });
      setNotice({ type: 'success', text: `Receipt confirmed for ${data.issueNo} (${data.status}).` });
      setReceivingIssue(null);
      loadIndentsAndIssues();
      loadOverview();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to confirm receipt.') });
    } finally {
      setBusy(false);
    }
  };

  const handleDirectTransfer = async e => {
    e.preventDefault();
    const valid = transferRows.filter(r => r.medicineId && Number(r.qty) > 0);
    if (!transferFromId || !transferToId || !valid.length) {
      setNotice({ type: 'error', text: 'Select From Store, To Store, and at least one medicine.' });
      return;
    }
    setBusy(true);
    try {
      const { data } = await issuePharmacyStoreStock({
        fromStoreId: Number(transferFromId),
        toStoreId: Number(transferToId),
        issueType: transferType,
        remarks: transferRemarks,
        items: valid.map(r => ({ medicineId: Number(r.medicineId), qty: Number(r.qty), remarks: r.remarks }))
      });
      setNotice({ type: 'success', text: `Transfer ${data.issueNo} dispatched (IN_TRANSIT) to ${data.toStoreName}.` });
      setTransferSearch('');
      setTransferRows([]);
      setTransferRemarks('');
      setIndentMode('issues');
      loadIndentsAndIssues();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Transfer dispatch failed.') });
    } finally {
      setBusy(false);
    }
  };

  const handleAdjustSubmit = async e => {
    e.preventDefault();
    if (!adjustingBatch) return;
    try {
      await adjustPharmacyStoreBatchStock({
        batchId: adjustingBatch.id,
        movementType: adjustForm.movementType,
        qty: Number(adjustForm.qty),
        remarks: adjustForm.remarks
      });
      setNotice({ type: 'success', text: `Updated batch ${adjustingBatch.batchNo} in ${adjustingBatch.storeName}.` });
      setAdjustingBatch(null);
      loadStockView(batchesPage.page, batchesPage.size);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Batch adjustment failed.') });
    }
  };

  const handleSavePar = async e => {
    e.preventDefault();
    if (!parForm.storeLocationId || !parForm.medicineId) {
      setNotice({ type: 'error', text: 'Select sub-store and medicine.' });
      return;
    }
    try {
      await upsertPharmacyStoreParLevel({
        storeLocationId: Number(parForm.storeLocationId),
        medicineId: Number(parForm.medicineId),
        minQty: Number(parForm.minQty),
        reorderQty: Number(parForm.reorderQty),
        maxQty: Number(parForm.maxQty)
      });
      setNotice({ type: 'success', text: 'Pharmacy sub-store par level saved.' });
      setParForm(f => ({ ...f, medicineId: '', medLabel: '' }));
      loadParLevels();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to save par level.') });
    }
  };

  const handlePrintReport = () => {
    if (!reportRows.length) return;
    if (reportType === 'expiry') {
      exportTablePdf({
        title: `Pharmacy Store Expiry Watchlist (${expiryDays} Days)`,
        headers: ['Store', 'Medicine', 'Batch', 'Expiry Date', 'Avail Qty', 'Value (₹)'],
        rows: reportRows.map(r => [r.storeName, `${r.medicineName} (${r.itemCode})`, r.batchNo, formatIsoToDdMmYyyy(r.expiryDate), String(r.availableQty), formatMoney(Number(r.availableQty) * Number(r.purchaseRate || 0))])
      });
    } else if (reportType === 'consumption') {
      exportTablePdf({
        title: 'Pharmacy Sub-Store Consumption Summary',
        headers: ['Store', 'Type', 'Entries', 'Units', 'Patient Billable (₹)', 'Floor Stock (₹)', 'Total Cost (₹)'],
        rows: reportRows.map(r => [r.storeName, r.storeType, String(r.entryCount), String(r.totalQty), formatMoney(r.billableCost), formatMoney(r.floorStockCost), formatMoney(r.totalCost)])
      });
    } else {
      exportTablePdf({
        title: 'Pharmacy Store ABC Consumption Analysis',
        headers: ['Class', 'Medicine', 'Qty Used', 'Cost (₹)', 'Share %', 'Cum %'],
        rows: reportRows.map(r => [r.abcClass, `${r.medicineName} (${r.itemCode})`, String(r.totalQty), formatMoney(r.totalCost), `${r.valueSharePct}%`, `${r.cumulativePct}%`])
      });
    }
  };

  const mainLoc = locations.find(l => l.storeType === 'MAIN_PHARMACY');

  return (
    <div ref={topRef}>
      {notice && <div ref={noticeRef} className={`notice ${notice.type}`} style={{ marginBottom: 12 }}>{notice.text}</div>}

      <div className="tabs" style={{ marginBottom: 12, flexWrap: 'wrap' }}>
        <button type="button" className={tab === 'overview' ? 'selected' : ''} onClick={() => selectTab('overview')}>
          <LayoutDashboard size={15} /> Pharmacy Store Overview
        </button>
        <button type="button" className={tab === 'stock' ? 'selected' : ''} onClick={() => selectTab('stock')}>
          <Package size={15} /> Total &amp; Sub-Store Stock
        </button>
        <button type="button" className={tab === 'indents' ? 'selected' : ''} onClick={() => selectTab('indents')}>
          <ArrowRightLeft size={15} /> Dept Indents &amp; FEFO Issues
        </button>
        <button type="button" className={tab === 'par' ? 'selected' : ''} onClick={() => selectTab('par')}>
          <Activity size={15} /> Par Levels &amp; Locations
        </button>
        <button type="button" className={tab === 'reports' ? 'selected' : ''} onClick={() => selectTab('reports')}>
          <BarChart3 size={15} /> Pharmacy Store Reports
        </button>
      </div>

      {tab === 'overview' && dashboard && (
        <div>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(195px, 1fr))', gap: 12, marginBottom: 16 }}>
            <div className="card" style={{ padding: 14 }}>
              <small style={{ color: '#64748b' }}>Total Pharmacy Valuation</small>
              <div style={{ fontSize: 22, fontWeight: 700, color: '#0f172a' }}>₹ {formatMoney(dashboard.totalHospitalPharmacyValue)}</div>
              <small style={{ color: '#0284c7' }}>{dashboard.totalUnitsOnHand} units across {dashboard.totalActiveStores} locations</small>
            </div>
            <div className="card" style={{ padding: 14 }}>
              <small style={{ color: '#64748b' }}>Main Pharmacy vs Sub-Stores</small>
              <div style={{ fontSize: 16, fontWeight: 700 }}>Main: ₹ {formatMoney(dashboard.mainPharmacyStockValue)}</div>
              <small style={{ color: '#475569' }}>Wards/OT/Lab/Rad: ₹ {formatMoney(dashboard.subStoresStockValue)}</small>
            </div>
            <div className="card" style={{ padding: 14 }}>
              <small style={{ color: '#64748b' }}>Pending Dept Indents</small>
              <div style={{ fontSize: 22, fontWeight: 700, color: '#d97706' }}>{dashboard.pendingIndentsCount}</div>
              <button type="button" className="btn light btn-sm" style={{ marginTop: 4 }} onClick={() => selectTab('indents')}>Review &amp; Issue (FEFO)</button>
            </div>
            <div className="card" style={{ padding: 14 }}>
              <small style={{ color: '#64748b' }}>In-Transit Dispatches</small>
              <div style={{ fontSize: 22, fontWeight: 700, color: '#7c3aed' }}>{dashboard.inTransitIssuesCount}</div>
              <small style={{ color: '#64748b' }}>Awaiting dept receipt confirmation</small>
            </div>
            <div className="card" style={{ padding: 14 }}>
              <small style={{ color: '#64748b' }}>Expiry &amp; Par Alerts</small>
              <div style={{ fontSize: 16, fontWeight: 700, color: '#b91c1c' }}>
                {dashboard.nearExpiryBatchCount} Near-Exp / {dashboard.expiredBatchCount} Exp
              </div>
              <small style={{ color: '#d97706' }}>{dashboard.belowParCount} sub-store items below par</small>
            </div>
          </div>

          <div className="card" style={{ padding: 14 }}>
            <h4 style={{ marginTop: 0 }}>Pharmacy Location-Wise Stock Value Breakdown</h4>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Code</th>
                    <th>Pharmacy Location</th>
                    <th>Type</th>
                    <th style={{ textAlign: 'right' }}>Distinct Medicines</th>
                    <th style={{ textAlign: 'right' }}>Total Units</th>
                    <th style={{ textAlign: 'right' }}>Stock Value (₹)</th>
                  </tr>
                </thead>
                <tbody>
                  {(dashboard.storeValueBreakdown || []).map(r => (
                    <tr key={r.storeLocationId}>
                      <td><b>{r.storeCode}</b></td>
                      <td>{r.storeName}</td>
                      <td><span className="badge">{r.storeType}</span></td>
                      <td style={{ textAlign: 'right' }}>{r.itemCount}</td>
                      <td style={{ textAlign: 'right' }}>{r.totalQty}</td>
                      <td style={{ textAlign: 'right', fontWeight: 700 }}>₹ {formatMoney(r.stockValue)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      )}

      {tab === 'stock' && (
        <div>
          <div className="tabs" style={{ marginBottom: 12, flexWrap: 'wrap' }}>
            <button type="button" className={stockMode === 'total' ? 'selected' : ''} onClick={() => setStockMode('total')}><Layers size={15} /> Total Hospital Pharmacy Stock</button>
            <button type="button" className={stockMode === 'main' ? 'selected' : ''} onClick={() => setStockMode('main')}><Package size={15} /> Main Pharmacy Stock</button>
            <button type="button" className={stockMode === 'substore' ? 'selected' : ''} onClick={() => setStockMode('substore')}><Building2 size={15} /> Ward / OT / Lab / Rad Stock</button>
            <button type="button" className={stockMode === 'matrix' ? 'selected' : ''} onClick={() => setStockMode('matrix')}><Grid3X3 size={15} /> Medicine × Location Matrix</button>
            <button type="button" className={stockMode === 'batches' ? 'selected' : ''} onClick={() => setStockMode('batches')}><SlidersHorizontal size={15} /> Sub-Store Batches</button>
          </div>

          <form className="card" style={{ padding: 12, marginBottom: 12, display: 'flex', gap: 10, flexWrap: 'wrap', alignItems: 'center' }} onSubmit={e => { e.preventDefault(); loadStockView(0, 20); }}>
            <input className="id-entry-input" style={{ marginTop: 0, minHeight: 38, minWidth: 240, maxWidth: 340 }} value={stockQuery} onChange={e => setStockQuery(e.target.value)} placeholder="Search medicine name, code, batch..." />
            {(stockMode === 'substore' || stockMode === 'batches') && (
              <select className="id-entry-input" style={{ marginTop: 0, minHeight: 38, width: 240 }} value={storeFilter} onChange={e => setStoreFilter(e.target.value)}>
                <option value="">All Pharmacy Locations</option>
                {locations.map(l => <option key={l.id} value={l.id}>{l.storeName} ({l.storeType})</option>)}
              </select>
            )}
            <button type="submit" className="btn primary btn-sm" disabled={busy}>Search</button>
          </form>

          {stockMode === 'total' && (
            <div className="card" style={{ padding: 14 }}>
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Code</th>
                      <th>Medicine</th>
                      <th>Category</th>
                      <th style={{ textAlign: 'right' }}>Main Pharmacy</th>
                      <th style={{ textAlign: 'right' }}>Wards</th>
                      <th style={{ textAlign: 'right' }}>OT / Lab / Rad</th>
                      <th style={{ textAlign: 'right' }}>Total Stock</th>
                      <th style={{ textAlign: 'right' }}>In-Transit</th>
                      <th style={{ textAlign: 'right' }}>Value (₹)</th>
                      <th>Status</th>
                    </tr>
                  </thead>
                  <tbody>
                    {(totalPage.content || []).map(r => (
                      <tr key={r.medicineId}>
                        <td><b>{r.itemCode}</b></td>
                        <td>{r.medicineName}</td>
                        <td><small>{r.category}</small></td>
                        <td style={{ textAlign: 'right' }}>{r.mainPharmacyQty}</td>
                        <td style={{ textAlign: 'right' }}>{r.wardQty}</td>
                        <td style={{ textAlign: 'right' }}>{r.deptSubStoreQty}</td>
                        <td style={{ textAlign: 'right', fontWeight: 700 }}>{r.totalOnHandQty}</td>
                        <td style={{ textAlign: 'right', color: '#7c3aed' }}>{r.inTransitQty}</td>
                        <td style={{ textAlign: 'right' }}>₹ {formatMoney(r.totalPurchaseValue)}</td>
                        <td><span className={`badge ${r.stockStatus === 'OK' ? 'source-actual' : ''}`}>{r.stockStatus}</span></td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              <PaginationBar page={(totalPage.page || 0) + 1} totalPages={Math.max(1, totalPage.totalPages || 1)} totalItems={totalPage.totalElements || 0} pageSize={totalPage.size || 20} onPageChange={p => loadStockView(p - 1, 20)} />
            </div>
          )}

          {(stockMode === 'main' || stockMode === 'substore') && (
            <div className="card" style={{ padding: 14 }}>
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Location</th>
                      <th>Code</th>
                      <th>Medicine</th>
                      <th style={{ textAlign: 'right' }}>On Hand</th>
                      <th style={{ textAlign: 'right' }}>In-Transit</th>
                      <th style={{ textAlign: 'right' }}>Par (Min / Reorder / Max)</th>
                      <th>Par Status</th>
                      <th>Nearest Expiry</th>
                    </tr>
                  </thead>
                  <tbody>
                    {(storeWisePage.content || []).map(r => (
                      <tr key={`${r.storeLocationId}-${r.medicineId}`}>
                        <td><b>{r.storeName}</b></td>
                        <td>{r.itemCode}</td>
                        <td>{r.medicineName}</td>
                        <td style={{ textAlign: 'right', fontWeight: 700 }}>{r.onHandQty} {r.unitName}</td>
                        <td style={{ textAlign: 'right', color: '#7c3aed' }}>{r.inTransitQty}</td>
                        <td style={{ textAlign: 'right' }}>{r.minQty != null ? `${r.minQty} / ${r.reorderQty} / ${r.maxQty}` : '—'}</td>
                        <td><span className={`badge ${r.parStatus === 'OK' ? 'source-actual' : ''}`}>{r.parStatus}</span></td>
                        <td>{r.nearestExpiry ? formatIsoToDdMmYyyy(r.nearestExpiry) : '—'}</td>
                      </tr>
                    ))}
                    {(!storeWisePage.content || storeWisePage.content.length === 0) && (
                      <tr><td colSpan={8} className="empty">No medicine stock in selected view. {mainLoc ? '' : 'Main pharmacy empty.'}</td></tr>
                    )}
                  </tbody>
                </table>
              </div>
              <PaginationBar page={(storeWisePage.page || 0) + 1} totalPages={Math.max(1, storeWisePage.totalPages || 1)} totalItems={storeWisePage.totalElements || 0} pageSize={storeWisePage.size || 20} onPageChange={p => loadStockView(p - 1, 20)} />
            </div>
          )}

          {stockMode === 'matrix' && (
            <div className="card" style={{ padding: 14 }}>
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Medicine</th>
                      {(matrixData.stores || []).map(s => <th key={s.id} style={{ textAlign: 'right' }}>{s.storeName}</th>)}
                      <th style={{ textAlign: 'right' }}>Total</th>
                      <th style={{ textAlign: 'right' }}>In-Transit</th>
                    </tr>
                  </thead>
                  <tbody>
                    {(matrixData.page?.content || []).map(row => (
                      <tr key={row.medicineId}>
                        <td><b>{row.medicineName}</b> <small>({row.itemCode})</small></td>
                        {(matrixData.stores || []).map(s => (
                          <td key={s.id} style={{ textAlign: 'right', fontWeight: (row.storeQuantities?.[s.storeCode] || 0) > 0 ? 600 : 400 }}>
                            {row.storeQuantities?.[s.storeCode] || 0}
                          </td>
                        ))}
                        <td style={{ textAlign: 'right', fontWeight: 700 }}>{row.totalQty}</td>
                        <td style={{ textAlign: 'right', color: '#7c3aed' }}>{row.inTransitQty}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              <PaginationBar page={(matrixData.page?.page || 0) + 1} totalPages={Math.max(1, matrixData.page?.totalPages || 1)} totalItems={matrixData.page?.totalElements || 0} pageSize={matrixData.page?.size || 20} onPageChange={p => loadStockView(p - 1, 20)} />
            </div>
          )}

          {stockMode === 'batches' && (
            <div className="card" style={{ padding: 14 }}>
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Location</th>
                      <th>Medicine</th>
                      <th>Batch No</th>
                      <th>Expiry</th>
                      <th style={{ textAlign: 'right' }}>Avail Qty</th>
                      <th style={{ textAlign: 'right' }}>MRP (₹)</th>
                      {canManage && <th>Adjust</th>}
                    </tr>
                  </thead>
                  <tbody>
                    {(batchesPage.content || []).map(b => (
                      <tr key={b.id}>
                        <td><b>{b.storeName}</b></td>
                        <td>{b.medicineName} <small>({b.itemCode})</small></td>
                        <td>{b.batchNo}</td>
                        <td>{b.expiryDate ? formatIsoToDdMmYyyy(b.expiryDate) : '—'} {b.expired && <span className="badge">EXPIRED</span>}</td>
                        <td style={{ textAlign: 'right', fontWeight: 700 }}>{b.availableQty}</td>
                        <td style={{ textAlign: 'right' }}>₹ {formatMoney(b.mrp)}</td>
                        {canManage && (
                          <td>
                            <button type="button" className="btn light btn-sm" onClick={() => { setAdjustingBatch(b); setAdjustForm({ movementType: 'DAMAGE', qty: 1, remarks: '' }); }}>
                              Adjust
                            </button>
                          </td>
                        )}
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              <PaginationBar page={(batchesPage.page || 0) + 1} totalPages={Math.max(1, batchesPage.totalPages || 1)} totalItems={batchesPage.totalElements || 0} pageSize={batchesPage.size || 20} onPageChange={p => loadStockView(p - 1, 20)} />
            </div>
          )}
        </div>
      )}

      {tab === 'indents' && (
        <div>
          <div className="tabs" style={{ marginBottom: 12, flexWrap: 'wrap' }}>
            <button type="button" className={indentMode === 'indents' ? 'selected' : ''} onClick={() => setIndentMode('indents')}>
              <Send size={15} /> Incoming Dept Indents (Ward / OT / Lab / Rad)
            </button>
            <button type="button" className={indentMode === 'issues' ? 'selected' : ''} onClick={() => setIndentMode('issues')}>
              <CheckCircle2 size={15} /> Dispatches &amp; In-Transit
            </button>
            {canManage && (
              <button type="button" className={indentMode === 'direct' ? 'selected' : ''} onClick={() => setIndentMode('direct')}>
                <ArrowRightLeft size={15} /> Direct Transfer / Return
              </button>
            )}
          </div>

          {indentMode === 'indents' && (
            <div className="card" style={{ padding: 14 }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
                <h4 style={{ margin: 0 }}>Department Medicine Indents Queue</h4>
                <select className="id-entry-input" style={{ width: 190, marginTop: 0, minHeight: 36 }} value={indentStatus} onChange={e => setIndentStatus(e.target.value)}>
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
                <table>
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
                          {canManage && (ind.status === 'SUBMITTED' || ind.status === 'APPROVED' || ind.status === 'PARTIAL_ISSUED') && (
                            <button type="button" className="btn primary btn-sm" onClick={() => openIssueModal(ind.id)}>
                              Issue (FEFO)
                            </button>
                          )}
                          {canManage && ind.status === 'SUBMITTED' && (
                            <button
                              type="button"
                              className="btn light btn-sm"
                              onClick={async () => {
                                await decidePharmacyStoreIndent(ind.id, { action: 'REJECT', remarks: 'Rejected by Pharmacy Store' });
                                loadIndentsAndIssues();
                              }}
                            >
                              Reject
                            </button>
                          )}
                        </td>
                      </tr>
                    ))}
                    {(!indentsPage.content || indentsPage.content.length === 0) && (
                      <tr><td colSpan={7} className="empty">No pharmacy indents found.</td></tr>
                    )}
                  </tbody>
                </table>
              </div>
            </div>
          )}

          {indentMode === 'issues' && (
            <div className="card" style={{ padding: 14 }}>
              <h4 style={{ marginTop: 0 }}>Pharmacy Dispatches &amp; In-Transit Tracking</h4>
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Issue No</th>
                      <th>Dispatched At</th>
                      <th>From</th>
                      <th>To Ward / Dept</th>
                      <th>Indent</th>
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
                        <td><span className={`badge ${iss.status === 'RECEIVED' ? 'source-actual' : ''}`}>{iss.status}</span></td>
                        <td>
                          {iss.status === 'IN_TRANSIT' && canManage ? (
                            <button type="button" className="btn light btn-sm" onClick={() => openReceiveModal(iss.id)}>
                              Confirm Receipt
                            </button>
                          ) : (
                            <small style={{ color: '#64748b' }}>{iss.receivedBy ? `Recvd by ${iss.receivedBy}` : '—'}</small>
                          )}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          )}

          {indentMode === 'direct' && canManage && (
            <form className="card" style={{ padding: 16 }} onSubmit={handleDirectTransfer}>
              <h4 style={{ marginTop: 0 }}>Direct Pharmacy Push / Inter-Store Transfer</h4>
              <div className="form-grid" style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(190px, 1fr))', gap: 10, marginBottom: 12 }}>
                <div className="field">
                  <label>Type</label>
                  <select value={transferType} onChange={e => setTransferType(e.target.value)}>
                    <option value="DIRECT_TRANSFER">Direct Push to Ward / Dept</option>
                    <option value="RETURN_TO_PHARMACY">Return to Main Pharmacy</option>
                  </select>
                </div>
                <div className="field">
                  <label>From Store</label>
                  <select value={transferFromId} onChange={e => setTransferFromId(e.target.value)} required>
                    {locations.map(l => <option key={l.id} value={l.id}>{l.storeName}</option>)}
                  </select>
                </div>
                <div className="field">
                  <label>To Store</label>
                  <select value={transferToId} onChange={e => setTransferToId(e.target.value)} required>
                    {locations.map(l => <option key={l.id} value={l.id}>{l.storeName}</option>)}
                  </select>
                </div>
                <div className="field">
                  <label>Remarks</label>
                  <input value={transferRemarks} onChange={e => setTransferRemarks(e.target.value)} />
                </div>
              </div>
              <div className="searchbar" style={{ marginBottom: 12 }}>
                <SuggestionSelectInput
                  options={medOptions}
                  value={transferSearch}
                  onChange={setTransferSearch}
                  onSelect={med => {
                    setTransferRows(prev => {
                      if (prev.some(r => Number(r.medicineId) === Number(med.id))) {
                        return prev;
                      }
                      return [...prev, { medicineId: med.id, label: `${med.itemCode} - ${med.name} (${med.unitName})`, qty: '', remarks: '' }];
                    });
                    requestAnimationFrame(() => {
                      const target = transferTableRef.current?.querySelector('tbody tr:last-child input[type="number"]');
                      if (target) {
                        scrollElementIntoView(target, 'center');
                        target.focus();
                      }
                    });
                  }}
                  getOptionKey={m => m.id}
                  getSearchText={m => `${m.itemCode || ''} ${m.name || ''} ${m.genericName || ''} ${m.category || ''}`}
                  renderPrimary={m => `${m.name} (${m.itemCode})`}
                  renderSecondary={m => `Main Avail: ${m.mainPharmacyAvailableQty} ${m.unitName}`}
                  placeholder="Search medicine by name, generic, or code & press Enter to add..."
                  emptyText="No matching medicines found."
                  minChars={1}
                  clearOnSelect
                />
              </div>

              {transferRows.length === 0 ? (
                <div className="empty" style={{ marginBottom: 12 }}>
                  Search and select medicines above to add to this pharmacy transfer.
                </div>
              ) : (
                <div ref={transferTableRef} className="table-wrap" style={{ marginBottom: 10 }}>
                  <table>
                    <thead>
                      <tr>
                        <th style={{ minWidth: 230 }}>Medicine</th>
                        <th>Qty (FEFO Auto-Pick)</th>
                        <th>Remarks</th>
                        <th></th>
                      </tr>
                    </thead>
                    <tbody>
                      {transferRows.map((row, idx) => (
                        <tr key={`${row.medicineId}-${idx}`}>
                          <td><b>{row.label}</b></td>
                          <td><input type="number" min={1} required placeholder="Qty" className="count-input" style={{ width: 88 }} value={row.qty} onChange={e => setTransferRows(rs => rs.map((r, i) => i === idx ? { ...r, qty: e.target.value } : r))} /></td>
                          <td><input className="id-entry-input" style={{ marginTop: 0, minHeight: 36, minWidth: 160 }} value={row.remarks} onChange={e => setTransferRows(rs => rs.map((r, i) => i === idx ? { ...r, remarks: e.target.value } : r))} placeholder="Optional note" /></td>
                          <td>
                            <button type="button" className="icon-btn" onClick={() => setTransferRows(rs => rs.filter((_, i) => i !== idx))}><Trash2 size={15} /></button>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}

              <div className="form-actions" style={{ justifyContent: 'flex-end' }}>
                <button type="submit" className="btn primary" disabled={busy || transferRows.length === 0}>Dispatch Stock</button>
              </div>
            </form>
          )}
        </div>
      )}

      {tab === 'par' && (
        <div>
          {canMaster && (
            <form className="card" style={{ padding: 14, marginBottom: 14 }} onSubmit={handleSavePar}>
              <h4 style={{ marginTop: 0 }}>Configure Ward / Dept Pharmacy Par Levels</h4>
              <div className="form-grid" style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(170px, 1fr))', gap: 10, marginBottom: 10 }}>
                <div className="field">
                  <label>Sub-Store</label>
                  <select value={parForm.storeLocationId} onChange={e => setParForm(f => ({ ...f, storeLocationId: e.target.value }))} required>
                    <option value="">Select Store</option>
                    {locations.filter(l => l.storeType !== 'MAIN_PHARMACY').map(l => <option key={l.id} value={l.id}>{l.storeName}</option>)}
                  </select>
                </div>
                <div className="field" style={{ gridColumn: 'span 2' }}>
                  <label>Medicine</label>
                  <SuggestionSelectInput
                    options={medOptions}
                    value={parForm.medLabel}
                    onChange={val => setParForm(f => ({ ...f, medLabel: val, medicineId: '' }))}
                    onSelect={m => setParForm(f => ({ ...f, medicineId: m.id, medLabel: `${m.itemCode} - ${m.name}` }))}
                    getOptionKey={m => m.id}
                    getSearchText={m => `${m.itemCode || ''} ${m.name || ''} ${m.genericName || ''} ${m.category || ''}`}
                    renderPrimary={m => `${m.name} (${m.itemCode})`}
                    renderSecondary={m => `${m.category} · ${m.unitName}`}
                    placeholder="Search medicine..."
                    minChars={1}
                    clearOnSelect={false}
                  />
                </div>
                <div className="field"><label>Min</label><input type="number" min={0} value={parForm.minQty} onChange={e => setParForm(f => ({ ...f, minQty: e.target.value }))} /></div>
                <div className="field"><label>Reorder</label><input type="number" min={1} value={parForm.reorderQty} onChange={e => setParForm(f => ({ ...f, reorderQty: e.target.value }))} /></div>
                <div className="field"><label>Max</label><input type="number" min={1} value={parForm.maxQty} onChange={e => setParForm(f => ({ ...f, maxQty: e.target.value }))} /></div>
              </div>
              <button type="submit" className="btn primary btn-sm">Save Par Level</button>
            </form>
          )}

          <div className="card" style={{ padding: 14, marginBottom: 14 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10, gap: 10, flexWrap: 'wrap' }}>
              <h4 style={{ margin: 0 }}>Configured Par Levels</h4>
              <div style={{ display: 'flex', gap: 10, alignItems: 'center' }}>
                <select className="id-entry-input" style={{ marginTop: 0, minHeight: 36, width: 220 }} value={parStoreFilter} onChange={e => setParStoreFilter(e.target.value)}>
                  <option value="">All Locations</option>
                  {locations.filter(l => l.storeType !== 'MAIN_PHARMACY').map(l => <option key={l.id} value={l.id}>{l.storeName}</option>)}
                </select>
                <label style={{ display: 'flex', gap: 6, alignItems: 'center', margin: 0 }}>
                  <input type="checkbox" checked={belowParOnly} onChange={e => setBelowParOnly(e.target.checked)} style={{ width: 'auto' }} /> Below Par Only
                </label>
              </div>
            </div>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Location</th>
                    <th>Medicine</th>
                    <th style={{ textAlign: 'right' }}>Current</th>
                    <th style={{ textAlign: 'right' }}>Min / Reorder / Max</th>
                    <th style={{ textAlign: 'right' }}>Suggested Indent</th>
                    <th>Status</th>
                  </tr>
                </thead>
                <tbody>
                  {parRows.map(p => (
                    <tr key={p.id}>
                      <td><b>{p.storeName}</b></td>
                      <td>{p.medicineName} <small>({p.itemCode})</small></td>
                      <td style={{ textAlign: 'right', fontWeight: 700 }}>{p.currentQty}</td>
                      <td style={{ textAlign: 'right' }}>{p.minQty} / {p.reorderQty} / {p.maxQty}</td>
                      <td style={{ textAlign: 'right', color: '#0284c7', fontWeight: 600 }}>{p.suggestedIndentQty}</td>
                      <td><span className={`badge ${p.parStatus === 'OK' ? 'source-actual' : ''}`}>{p.parStatus}</span></td>
                    </tr>
                  ))}
                  {parRows.length === 0 && <tr><td colSpan={6} className="empty">No par levels configured yet.</td></tr>}
                </tbody>
              </table>
            </div>
          </div>

          <div className="card" style={{ padding: 14 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10, gap: 10, flexWrap: 'wrap' }}>
              <h4 style={{ margin: 0 }}>Pharmacy Sub-Store Locations (Wards, OT, Lab, Radiology)</h4>
              {canMaster && (
                <button type="button" className="btn light btn-sm" onClick={async () => { await syncPharmacyWardLocations(); loadLookups(); }}>
                  <RefreshCw size={14} /> Auto-Sync Active IP Wards
                </button>
              )}
            </div>
            {canMaster && (
              <form
                onSubmit={async e => {
                  e.preventDefault();
                  await createPharmacyStoreLocation({ ...locForm, allowDirectGrn: false, allowIndent: true });
                  setLocForm({ storeCode: '', storeName: '', storeType: 'WARD', departmentName: '' });
                  loadLookups();
                }}
                style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(150px, 1fr))', gap: 8, marginBottom: 12 }}
              >
                <input className="id-entry-input" style={{ marginTop: 0, minHeight: 36 }} required placeholder="Code (PHARM-...)" value={locForm.storeCode} onChange={e => setLocForm(f => ({ ...f, storeCode: e.target.value }))} />
                <input className="id-entry-input" style={{ marginTop: 0, minHeight: 36 }} required placeholder="Sub-Store Name" value={locForm.storeName} onChange={e => setLocForm(f => ({ ...f, storeName: e.target.value }))} />
                <select className="id-entry-input" style={{ marginTop: 0, minHeight: 36 }} value={locForm.storeType} onChange={e => setLocForm(f => ({ ...f, storeType: e.target.value }))}>
                  <option value="WARD">WARD</option>
                  <option value="OT">OT</option>
                  <option value="LAB">LAB</option>
                  <option value="RADIOLOGY">RADIOLOGY</option>
                </select>
                <input className="id-entry-input" style={{ marginTop: 0, minHeight: 36 }} placeholder="Department" value={locForm.departmentName} onChange={e => setLocForm(f => ({ ...f, departmentName: e.target.value }))} />
                <button type="submit" className="btn primary btn-sm">Add Sub-Store</button>
              </form>
            )}
            <div className="table-wrap">
              <table>
                <thead>
                  <tr><th>Code</th><th>Name</th><th>Type</th><th>Status</th>{canMaster && <th>Action</th>}</tr>
                </thead>
                <tbody>
                  {locations.map(l => (
                    <tr key={l.id}>
                      <td><b>{l.storeCode}</b></td>
                      <td>{l.storeName}</td>
                      <td><span className="badge">{l.storeType}</span></td>
                      <td><span className={`badge ${l.active ? 'source-actual' : ''}`}>{l.active ? 'ACTIVE' : 'INACTIVE'}</span></td>
                      {canMaster && (
                        <td>
                          {l.storeType !== 'MAIN_PHARMACY' && (
                            <button type="button" className="btn light btn-sm" onClick={async () => { await togglePharmacyStoreLocationStatus(l.id); loadLookups(); }}>
                              {l.active ? 'Disable' : 'Enable'}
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
        </div>
      )}

      {tab === 'reports' && (
        <div className="card" style={{ padding: 14 }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12, gap: 10, flexWrap: 'wrap' }}>
            <div className="tabs" style={{ margin: 0 }}>
              <button type="button" className={reportType === 'expiry' ? 'selected' : ''} onClick={() => setReportType('expiry')}>Expiry Watchlist</button>
              <button type="button" className={reportType === 'consumption' ? 'selected' : ''} onClick={() => setReportType('consumption')}>Sub-Store Consumption</button>
              <button type="button" className={reportType === 'abc' ? 'selected' : ''} onClick={() => setReportType('abc')}>ABC Consumption Analysis</button>
            </div>
            <div style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap' }}>
              {reportType === 'expiry' ? (
                <select className="id-entry-input" style={{ marginTop: 0, minHeight: 36, width: 160 }} value={expiryDays} onChange={e => setExpiryDays(Number(e.target.value))}>
                  <option value={30}>Next 30 Days</option>
                  <option value={60}>Next 60 Days</option>
                  <option value={90}>Next 90 Days</option>
                  <option value={180}>Next 180 Days</option>
                </select>
              ) : (
                <>
                  <DateInput value={fromDate} onChange={setFromDate} />
                  <DateInput value={toDate} onChange={setToDate} />
                </>
              )}
              <button type="button" className="btn primary btn-sm" onClick={loadReport} disabled={busy}>Run Report</button>
              <button type="button" className="btn light btn-sm" onClick={handlePrintReport} disabled={!reportRows.length}><Download size={14} /> PDF</button>
            </div>
          </div>

          <div className="table-wrap">
            {reportType === 'expiry' && (
              <table>
                <thead><tr><th>Store</th><th>Medicine</th><th>Batch</th><th>Expiry</th><th style={{ textAlign: 'right' }}>Avail Qty</th><th>Status</th></tr></thead>
                <tbody>
                  {reportRows.map(r => (
                    <tr key={r.id}>
                      <td>{r.storeName}</td><td><b>{r.medicineName}</b> <small>({r.itemCode})</small></td><td>{r.batchNo}</td>
                      <td>{formatIsoToDdMmYyyy(r.expiryDate)}</td><td style={{ textAlign: 'right' }}>{r.availableQty}</td>
                      <td><span className="badge">{r.expired ? 'EXPIRED' : 'NEAR_EXPIRY'}</span></td>
                    </tr>
                  ))}
                  {reportRows.length === 0 && <tr><td colSpan={6} className="empty">No near-expiry or expired pharmacy batches in this window.</td></tr>}
                </tbody>
              </table>
            )}
            {reportType === 'consumption' && (
              <table>
                <thead><tr><th>Location</th><th>Type</th><th style={{ textAlign: 'right' }}>Entries</th><th style={{ textAlign: 'right' }}>Qty Used</th><th style={{ textAlign: 'right' }}>Billable (₹)</th><th style={{ textAlign: 'right' }}>Floor (₹)</th><th style={{ textAlign: 'right' }}>Total Cost (₹)</th></tr></thead>
                <tbody>
                  {reportRows.map(r => (
                    <tr key={r.storeLocationId}>
                      <td><b>{r.storeName}</b></td><td>{r.storeType}</td><td style={{ textAlign: 'right' }}>{r.entryCount}</td><td style={{ textAlign: 'right' }}>{r.totalQty}</td>
                      <td style={{ textAlign: 'right' }}>₹ {formatMoney(r.billableCost)}</td><td style={{ textAlign: 'right' }}>₹ {formatMoney(r.floorStockCost)}</td>
                      <td style={{ textAlign: 'right', fontWeight: 700 }}>₹ {formatMoney(r.totalCost)}</td>
                    </tr>
                  ))}
                  {reportRows.length === 0 && <tr><td colSpan={7} className="empty">No consumption data found.</td></tr>}
                </tbody>
              </table>
            )}
            {reportType === 'abc' && (
              <table>
                <thead><tr><th>Class</th><th>Medicine</th><th style={{ textAlign: 'right' }}>Qty</th><th style={{ textAlign: 'right' }}>Cost (₹)</th><th style={{ textAlign: 'right' }}>Share %</th><th style={{ textAlign: 'right' }}>Cumulative %</th></tr></thead>
                <tbody>
                  {reportRows.map(r => (
                    <tr key={r.medicineId}>
                      <td><span className="badge">{r.abcClass}</span></td><td><b>{r.medicineName}</b> <small>({r.itemCode})</small></td>
                      <td style={{ textAlign: 'right' }}>{r.totalQty}</td><td style={{ textAlign: 'right', fontWeight: 700 }}>₹ {formatMoney(r.totalCost)}</td>
                      <td style={{ textAlign: 'right' }}>{r.valueSharePct}%</td><td style={{ textAlign: 'right' }}>{r.cumulativePct}%</td>
                    </tr>
                  ))}
                  {reportRows.length === 0 && <tr><td colSpan={6} className="empty">No consumption data for ABC analysis.</td></tr>}
                </tbody>
              </table>
            )}
          </div>
        </div>
      )}

      {issuingIndent && (
        <div style={{ position: 'fixed', inset: 0, background: 'rgba(15,23,42,0.55)', display: 'grid', placeItems: 'center', zIndex: 9999, padding: 16 }}>
          <form className="card" style={{ width: '100%', maxWidth: 680, padding: 20, maxHeight: '88vh', overflowY: 'auto' }} onSubmit={handleConfirmIssue}>
            <h3 style={{ marginTop: 0 }}>Issue Medicines (FEFO) — {issuingIndent.indentNo}</h3>
            <p style={{ fontSize: 13, color: '#475569' }}>From <b>{issuingIndent.supplyingStoreName}</b> → To <b>{issuingIndent.requestingStoreName}</b></p>
            <div className="table-wrap" style={{ marginBottom: 14 }}>
              <table>
                <thead><tr><th>Medicine</th><th style={{ textAlign: 'right' }}>Requested</th><th style={{ textAlign: 'right' }}>Issued</th><th style={{ textAlign: 'right' }}>Main Avail</th><th>Dispatch Qty *</th></tr></thead>
                <tbody>
                  {(issuingIndent.items || []).map(it => (
                    <tr key={it.id}>
                      <td><b>{it.medicineName}</b> <small>({it.unitName})</small></td>
                      <td style={{ textAlign: 'right' }}>{it.requestedQty}</td>
                      <td style={{ textAlign: 'right' }}>{it.issuedQty}</td>
                      <td style={{ textAlign: 'right', fontWeight: 600 }}>{it.supplyingStoreAvailableQty}</td>
                      <td>
                        <input type="number" min={0} max={it.supplyingStoreAvailableQty} className="count-input" style={{ width: 85 }} value={issueQtyMap[it.id] ?? 0} onChange={e => setIssueQtyMap(m => ({ ...m, [it.id]: e.target.value }))} />
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <div className="form-actions">
              <button type="button" className="btn light" onClick={() => setIssuingIndent(null)}>Cancel</button>
              <button type="submit" className="btn primary" disabled={busy}>{busy ? 'Dispatching...' : 'Dispatch Medicines (FEFO)'}</button>
            </div>
          </form>
        </div>
      )}

      {receivingIssue && (
        <div style={{ position: 'fixed', inset: 0, background: 'rgba(15,23,42,0.55)', display: 'grid', placeItems: 'center', zIndex: 9999, padding: 16 }}>
          <form className="card" style={{ width: '100%', maxWidth: 660, padding: 20 }} onSubmit={handleConfirmReceive}>
            <h3 style={{ marginTop: 0 }}>Confirm Receipt — {receivingIssue.issueNo}</h3>
            <div className="table-wrap" style={{ marginBottom: 14 }}>
              <table>
                <thead><tr><th>Medicine</th><th>Batch</th><th>Expiry</th><th style={{ textAlign: 'right' }}>Issued</th><th>Received *</th></tr></thead>
                <tbody>
                  {(receivingIssue.items || []).map(it => (
                    <tr key={it.id}>
                      <td><b>{it.medicineName}</b></td><td>{it.batchNo}</td><td>{formatIsoToDdMmYyyy(it.expiryDate)}</td>
                      <td style={{ textAlign: 'right' }}>{it.issuedQty} {it.unitName}</td>
                      <td><input type="number" min={0} max={it.issuedQty} className="count-input" style={{ width: 85 }} value={receiveQtyMap[it.id] ?? it.issuedQty} onChange={e => setReceiveQtyMap(m => ({ ...m, [it.id]: e.target.value }))} /></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <div className="form-actions">
              <button type="button" className="btn light" onClick={() => setReceivingIssue(null)}>Cancel</button>
              <button type="submit" className="btn primary" disabled={busy}>Confirm Receipt</button>
            </div>
          </form>
        </div>
      )}

      {adjustingBatch && (
        <div style={{ position: 'fixed', inset: 0, background: 'rgba(15,23,42,0.55)', display: 'grid', placeItems: 'center', zIndex: 9999, padding: 16 }}>
          <form className="card" style={{ width: '100%', maxWidth: 440, padding: 20 }} onSubmit={handleAdjustSubmit}>
            <h3 style={{ marginTop: 0 }}>Adjust Batch — {adjustingBatch.batchNo}</h3>
            <p style={{ fontSize: 13, color: '#475569' }}>{adjustingBatch.medicineName} at <b>{adjustingBatch.storeName}</b> (Avail: {adjustingBatch.availableQty})</p>
            <div className="field" style={{ marginBottom: 10 }}>
              <label>Adjustment Type</label>
              <select value={adjustForm.movementType} onChange={e => setAdjustForm(f => ({ ...f, movementType: e.target.value }))}>
                <option value="DAMAGE">DAMAGE</option>
                <option value="EXPIRED_WRITE_OFF">EXPIRED_WRITE_OFF</option>
                <option value="ADJUSTMENT_OUT">ADJUSTMENT_OUT</option>
                <option value="ADJUSTMENT_IN">ADJUSTMENT_IN</option>
              </select>
            </div>
            <div className="field" style={{ marginBottom: 10 }}><label>Qty</label><input type="number" min={1} required value={adjustForm.qty} onChange={e => setAdjustForm(f => ({ ...f, qty: e.target.value }))} /></div>
            <div className="field" style={{ marginBottom: 14 }}><label>Remarks</label><input value={adjustForm.remarks} onChange={e => setAdjustForm(f => ({ ...f, remarks: e.target.value }))} /></div>
            <div className="form-actions">
              <button type="button" className="btn light" onClick={() => setAdjustingBatch(null)}>Cancel</button>
              <button type="submit" className="btn primary">Save Adjustment</button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
}
