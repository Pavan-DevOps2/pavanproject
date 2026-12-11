import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  AlertTriangle,
  BedDouble,
  Clock,
  Download,
  IndianRupee,
  LayoutDashboard,
  Package,
  Pill,
  Printer,
  Receipt,
  RefreshCw,
  X
} from 'lucide-react';
import {
  getPharmacyBatches,
  getPharmacyDashboard,
  getPharmacyMedicines,
  getPharmacySales,
  getPharmacyStoreDashboard,
  getPharmacySuppliers
} from './api';
import PaginationBar, { usePagination } from './PaginationBar';
import { exportPharmacyBillPdf } from './pdfReportUtils';
import { extractErrorMessage, formatMoney, getTodayIso, scrollElementIntoView } from './opUtils';

export default function PharmacyDashboardScreen({ onNavigateTab }) {
  const [data, setData] = useState(null);
  const [storeDash, setStoreDash] = useState(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  const [activeKpi, setActiveKpi] = useState(null);
  const [detailBusy, setDetailBusy] = useState(false);
  const [detailError, setDetailError] = useState('');
  const [medicinesViewTab, setMedicinesViewTab] = useState('medicines');
  const [expiringFilter, setExpiringFilter] = useState('expiring90');
  const [activeMedicines, setActiveMedicines] = useState([]);
  const [activeSuppliers, setActiveSuppliers] = useState([]);
  const [usableBatches, setUsableBatches] = useState([]);
  const [todaySales, setTodaySales] = useState([]);
  const detailRef = useRef(null);

  const loadDetailForKpi = async kpiKey => {
    if (!kpiKey || kpiKey === 'lowStock' || kpiKey === 'expiring') {
      setDetailError('');
      return;
    }
    setDetailBusy(true);
    setDetailError('');
    try {
      if (kpiKey === 'medicines') {
        const [medRes, supRes] = await Promise.all([
          getPharmacyMedicines({ activeOnly: true }),
          getPharmacySuppliers({ activeOnly: true })
        ]);
        setActiveMedicines(medRes.data || []);
        setActiveSuppliers(supRes.data || []);
      } else if (kpiKey === 'stockUnits') {
        const batchRes = await getPharmacyBatches({ inStockOnly: true, page: 0, size: 500 });
        const list = (batchRes.data?.content || []).filter(b => !b.expired && b.active);
        setUsableBatches(list);
      } else if (
        kpiKey === 'todayBills' ||
        kpiKey === 'todaySalesNet' ||
        kpiKey === 'todayCollected' ||
        kpiKey === 'todayIpIssues'
      ) {
        const today = getTodayIso();
        const salesRes = await getPharmacySales({
          encounterType: kpiKey === 'todayIpIssues' ? 'IP' : undefined,
          fromDate: today,
          toDate: today,
          page: 0,
          size: 500
        });
        const activeSales = (salesRes.data?.content || []).filter(
          s =>
            s.status?.toUpperCase() !== 'CANCELLED' &&
            s.status?.toUpperCase() !== 'RETURNED'
        );
        setTodaySales(activeSales);
      }
    } catch (err) {
      setDetailError(extractErrorMessage(err, 'Unable to load details for this metric.'));
    } finally {
      setDetailBusy(false);
    }
  };

  const load = async () => {
    setBusy(true);
    setError('');
    try {
      const [res, storeRes] = await Promise.all([
        getPharmacyDashboard(),
        getPharmacyStoreDashboard().catch(() => ({ data: null }))
      ]);
      setData(res.data);
      setStoreDash(storeRes?.data || null);
      if (activeKpi) {
        await loadDetailForKpi(activeKpi);
      }
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load pharmacy dashboard.'));
    } finally {
      setBusy(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  const handleSelectKpi = kpiKey => {
    if (activeKpi === kpiKey) {
      setActiveKpi(null);
      setDetailError('');
      return;
    }
    if (kpiKey === 'expiring' && data) {
      if (data.expiringSoonCount > 0) setExpiringFilter('expiring90');
      else if (data.expiredWithStockCount > 0) setExpiringFilter('expired');
      else setExpiringFilter('all');
    }
    if (kpiKey === 'medicines') {
      setMedicinesViewTab('medicines');
    }
    setActiveKpi(kpiKey);
    loadDetailForKpi(kpiKey);
    requestAnimationFrame(() => {
      if (detailRef.current) scrollElementIntoView(detailRef.current, 'start');
    });
  };

  const filteredExpiringBatches = useMemo(() => {
    const list = data?.expiringBatches || [];
    if (expiringFilter === 'expiring90') return list.filter(b => !b.expired && b.expiringSoon);
    if (expiringFilter === 'expired') return list.filter(b => b.expired);
    return list;
  }, [data?.expiringBatches, expiringFilter]);

  const displayedTodaySales = useMemo(() => {
    if (activeKpi === 'todayCollected') {
      return todaySales.filter(s => Number(s.paidAmount || 0) > 0);
    }
    return todaySales;
  }, [todaySales, activeKpi]);

  const activeMedsPag = usePagination(activeMedicines, 10);
  const activeSupsPag = usePagination(activeSuppliers, 10);
  const usableBatchesPag = usePagination(usableBatches, 10);
  const lowStockPag = usePagination(data?.lowStockMedicines || [], 10);
  const filteredExpiringPag = usePagination(filteredExpiringBatches, 10);
  const allExpiringPag = usePagination(data?.expiringBatches || [], 10);
  const todaySalesPag = usePagination(displayedTodaySales, 10);

  const kpiMeta = {
    medicines: {
      title: `Active Medicines (${activeMedicines.length}) & Suppliers (${activeSuppliers.length})`,
      subtitle: 'All active medicines in catalogue and approved active suppliers.',
      targetTab: 'masters',
      targetLabel: 'Open Masters'
    },
    stockUnits: {
      title: `Usable Stock Batches (${data?.totalStockUnits ?? 0} units)`,
      subtitle: 'Active, non-expired batches currently available for FEFO dispensing.',
      targetTab: 'stock',
      targetLabel: 'Manage Batch Stock'
    },
    lowStock: {
      title: `Low Stock Medicines (${data?.lowStockCount ?? 0})`,
      subtitle: 'Active catalogue items at or below reorder alert level.',
      targetTab: 'procurement',
      targetLabel: 'Restock via Purchase & GRN'
    },
    expiring: {
      title: `Expiring (90d) / Expired Batches`,
      subtitle: 'Filter between batches expiring within 90 days and already expired stock.',
      targetTab: 'stock',
      targetLabel: 'Manage Batches'
    },
    todayBills: {
      title: `Today's Bills & Issues (${todaySales.length})`,
      subtitle: 'All active OP bills and IP pharmacy issues generated today.',
      targetTab: 'dispense',
      targetLabel: 'OP Pharmacy Billing'
    },
    todaySalesNet: {
      title: `Today's Sales Net (₹${formatMoney(data?.todaySalesNet)})`,
      subtitle: 'Bill-wise gross, GST tax, discount, and net payable breakdown for today.',
      targetTab: 'reports',
      targetLabel: 'Open Pharmacy Reports'
    },
    todayCollected: {
      title: `Today's Collected Payments (₹${formatMoney(data?.todayCollectedAmount)})`,
      subtitle: 'Bills with payments collected today across Cash, UPI, and Card.',
      targetTab: 'reports',
      targetLabel: 'Open Pharmacy Reports'
    },
    todayIpIssues: {
      title: `Today's IP Pharmacy Issues (${todaySales.length})`,
      subtitle: 'Inpatient pharmacy issues and bills generated today.',
      targetTab: 'ip',
      targetLabel: 'IP Pharmacy Billing'
    }
  };

  const renderLowStockTable = pag =>
    pag.totalItems === 0 ? (
      <div className="empty">All active medicines are stocked above reorder level.</div>
    ) : (
      <>
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Item Code</th>
                <th>Medicine &amp; Generic</th>
                <th>Category</th>
                <th>Available Qty</th>
                <th>Reorder Level</th>
              </tr>
            </thead>
            <tbody>
              {pag.pagedItems.map(m => (
                <tr key={m.id}>
                  <td><b>{m.itemCode}</b></td>
                  <td>
                    <b>{m.name}</b>
                    <small>{m.genericName || '-'}</small>
                  </td>
                  <td>{m.category}</td>
                  <td>
                    <span className="badge" style={{ background: '#fee2e2', color: '#b91c1c' }}>
                      {m.totalAvailableQty} {m.unitName}
                    </span>
                  </td>
                  <td>{m.reorderLevel} {m.unitName}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        <PaginationBar {...pag.paginationProps} />
      </>
    );

  const renderExpiringBatchesTable = (pag, emptyText) =>
    pag.totalItems === 0 ? (
      <div className="empty">{emptyText}</div>
    ) : (
      <>
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Medicine</th>
                <th>Batch No</th>
                <th>Expiry Date</th>
                <th>Supplier / Invoice</th>
                <th>Available Qty</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              {pag.pagedItems.map(b => (
                <tr key={b.id}>
                  <td>
                    <b>{b.medicineName}</b>
                    <small>{b.itemCode}</small>
                  </td>
                  <td><b>{b.batchNo}</b></td>
                  <td>{b.expiryDate}</td>
                  <td>
                    {b.supplierName || 'Direct'}
                    <small>{b.invoiceNo || '-'}</small>
                  </td>
                  <td><b>{b.availableQty} {b.unitName}</b></td>
                  <td>
                    {b.expired ? (
                      <span className="badge" style={{ background: '#fee2e2', color: '#b91c1c' }}>
                        EXPIRED
                      </span>
                    ) : (
                      <span className="badge source-system">EXPIRING SOON</span>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        <PaginationBar {...pag.paginationProps} />
      </>
    );

  return (
    <div className="old-reg-stack">
      <div className="card form-card">
        <div className="section-title" style={{ marginTop: 0 }}>
          <div className="section-icon">
            <LayoutDashboard size={18} />
          </div>
          <div className="section-heading-row">
            <div>
              <h2>Pharmacy Overview &amp; Quick Actions</h2>
              <p>Click any metric card below to inspect its detailed list.</p>
            </div>
            <div className="actions">
              <button type="button" className="btn light btn-sm" onClick={load} disabled={busy}>
                <RefreshCw size={14} /> {busy ? 'Refreshing...' : 'Refresh'}
              </button>
              {onNavigateTab && (
                <>
                  <button
                    type="button"
                    className="btn outline btn-sm"
                    onClick={() => onNavigateTab('procurement')}
                  >
                    <Package size={14} /> Purchase &amp; GRN
                  </button>
                  <button
                    type="button"
                    className="btn outline btn-sm"
                    onClick={() => onNavigateTab('ip')}
                  >
                    <BedDouble size={14} /> IP Issue &amp; MAR
                  </button>
                  <button
                    type="button"
                    className="btn primary btn-sm"
                    onClick={() => onNavigateTab('dispense')}
                  >
                    <Receipt size={14} /> OP Pharmacy Bill
                  </button>
                </>
              )}
            </div>
          </div>
        </div>

        {error && (
          <div className="notice error">
            <span>{error}</span>
            <button type="button" className="notice-close" onClick={() => setError('')} aria-label="Dismiss message">
              ×
            </button>
          </div>
        )}

        {data && (
          <div className="report-stats">
            <button
              type="button"
              className={`stat stat-clickable ${activeKpi === 'medicines' ? 'active' : ''}`}
              onClick={() => handleSelectKpi('medicines')}
            >
              <div className="stat-icon blue"><Pill /></div>
              <div>
                <small>Active Medicines ({data.activeSuppliersCount} Suppliers)</small>
                <strong>{data.activeMedicinesCount}</strong>
              </div>
            </button>
            <button
              type="button"
              className={`stat stat-clickable ${activeKpi === 'stockUnits' ? 'active' : ''}`}
              onClick={() => handleSelectKpi('stockUnits')}
            >
              <div className="stat-icon green"><Package /></div>
              <div>
                <small>Total Usable Units</small>
                <strong>{data.totalStockUnits}</strong>
              </div>
            </button>
            <button
              type="button"
              className={`stat stat-clickable ${activeKpi === 'lowStock' ? 'active' : ''}`}
              onClick={() => handleSelectKpi('lowStock')}
            >
              <div className="stat-icon" style={{ background: '#fef3c7', color: '#b45309' }}>
                <AlertTriangle />
              </div>
              <div>
                <small>Low Stock Items</small>
                <strong>{data.lowStockCount}</strong>
              </div>
            </button>
            <button
              type="button"
              className={`stat stat-clickable ${activeKpi === 'expiring' ? 'active' : ''}`}
              onClick={() => handleSelectKpi('expiring')}
            >
              <div className="stat-icon" style={{ background: '#fee2e2', color: '#b91c1c' }}>
                <Clock />
              </div>
              <div>
                <small>Expiring (90d) / Expired</small>
                <strong>{data.expiringSoonCount} / {data.expiredWithStockCount}</strong>
              </div>
            </button>
            <button
              type="button"
              className={`stat stat-clickable ${activeKpi === 'todayBills' ? 'active' : ''}`}
              onClick={() => handleSelectKpi('todayBills')}
            >
              <div className="stat-icon teal"><Receipt /></div>
              <div>
                <small>Today&apos;s Bills &amp; Issues</small>
                <strong>{data.todayBillsCount}</strong>
              </div>
            </button>
            <button
              type="button"
              className={`stat stat-clickable ${activeKpi === 'todaySalesNet' ? 'active' : ''}`}
              onClick={() => handleSelectKpi('todaySalesNet')}
            >
              <div className="stat-icon green"><IndianRupee /></div>
              <div>
                <small>Today&apos;s Sales Net</small>
                <strong>₹{formatMoney(data.todaySalesNet)}</strong>
              </div>
            </button>
            <button
              type="button"
              className={`stat stat-clickable ${activeKpi === 'todayCollected' ? 'active' : ''}`}
              onClick={() => handleSelectKpi('todayCollected')}
            >
              <div className="stat-icon green"><IndianRupee /></div>
              <div>
                <small>Today&apos;s Collected</small>
                <strong>₹{formatMoney(data.todayCollectedAmount)}</strong>
              </div>
            </button>
            <button
              type="button"
              className={`stat stat-clickable ${activeKpi === 'todayIpIssues' ? 'active' : ''}`}
              onClick={() => handleSelectKpi('todayIpIssues')}
            >
              <div className="stat-icon purple"><BedDouble /></div>
              <div>
                <small>Today&apos;s IP Issues</small>
                <strong>{data.todayIpIssuesCount}</strong>
              </div>
            </button>
          </div>
        )}
      </div>

      {data && activeKpi && (
        <div ref={detailRef} className="card search-card">
          <div className="section-title" style={{ marginTop: 0 }}>
            <div className="section-icon">
              <LayoutDashboard size={18} />
            </div>
            <div className="section-heading-row">
              <div>
                <h2>{kpiMeta[activeKpi]?.title}</h2>
                <p>{kpiMeta[activeKpi]?.subtitle}</p>
              </div>
              <div className="actions">
                {onNavigateTab && kpiMeta[activeKpi]?.targetTab && (
                  <button
                    type="button"
                    className="btn outline btn-sm"
                    onClick={() => onNavigateTab(kpiMeta[activeKpi].targetTab)}
                  >
                    {kpiMeta[activeKpi].targetLabel}
                  </button>
                )}
                <button
                  type="button"
                  className="btn light btn-sm"
                  onClick={() => setActiveKpi(null)}
                >
                  <X size={14} /> Close
                </button>
              </div>
            </div>
          </div>

          {detailError && (
            <div className="notice error">
              <span>{detailError}</span>
              <button type="button" className="notice-close" onClick={() => setDetailError('')} aria-label="Dismiss message">
                ×
              </button>
            </div>
          )}

          {detailBusy ? (
            <div className="empty">Loading list...</div>
          ) : (
            <>
              {activeKpi === 'medicines' && (
                <>
                  <div className="actions" style={{ marginBottom: 14 }}>
                    <button
                      type="button"
                      className={`btn btn-sm ${medicinesViewTab === 'medicines' ? 'primary' : 'outline'}`}
                      onClick={() => setMedicinesViewTab('medicines')}
                    >
                      Active Medicines ({activeMedicines.length})
                    </button>
                    <button
                      type="button"
                      className={`btn btn-sm ${medicinesViewTab === 'suppliers' ? 'primary' : 'outline'}`}
                      onClick={() => setMedicinesViewTab('suppliers')}
                    >
                      Active Suppliers ({activeSuppliers.length})
                    </button>
                  </div>

                  {medicinesViewTab === 'medicines' ? (
                    activeMedicines.length === 0 ? (
                      <div className="empty">No active medicines found.</div>
                    ) : (
                      <>
                      <div className="table-wrap">
                        <table>
                          <thead>
                            <tr>
                              <th>Item Code</th>
                              <th>Medicine &amp; Generic</th>
                              <th>Category</th>
                              <th>Usable Stock</th>
                              <th>Reorder Level</th>
                              <th>Sale Rate</th>
                            </tr>
                          </thead>
                          <tbody>
                            {activeMedsPag.pagedItems.map(m => (
                              <tr key={m.id}>
                                <td><b>{m.itemCode}</b></td>
                                <td>
                                  <b>{m.name}</b>
                                  <small>{m.genericName || '-'}</small>
                                </td>
                                <td>{m.category || '-'}</td>
                                <td>
                                  <span
                                    className="badge"
                                    style={
                                      m.lowStock
                                        ? { background: '#fee2e2', color: '#b91c1c' }
                                        : undefined
                                    }
                                  >
                                    {m.totalAvailableQty} {m.unitName}
                                  </span>
                                </td>
                                <td>{m.reorderLevel} {m.unitName}</td>
                                <td>₹{formatMoney(m.defaultSaleRate ?? m.mrp)}</td>
                              </tr>
                            ))}
                          </tbody>
                        </table>
                      </div>
                      <PaginationBar {...activeMedsPag.paginationProps} />
                      </>
                    )
                  ) : activeSuppliers.length === 0 ? (
                    <div className="empty">No active suppliers found.</div>
                  ) : (
                    <>
                    <div className="table-wrap">
                      <table>
                        <thead>
                          <tr>
                            <th>Code</th>
                            <th>Supplier Name</th>
                            <th>Contact Person</th>
                            <th>Phone / Email</th>
                            <th>GSTIN / License</th>
                          </tr>
                        </thead>
                        <tbody>
                          {activeSupsPag.pagedItems.map(s => (
                            <tr key={s.id}>
                              <td><b>{s.supplierCode}</b></td>
                              <td><b>{s.name}</b></td>
                              <td>{s.contactPerson || '-'}</td>
                              <td>
                                {s.phone || '-'}
                                <small>{s.email || '-'}</small>
                              </td>
                              <td>
                                {s.gstin || '-'}
                                <small>{s.drugLicenseNo || '-'}</small>
                              </td>
                            </tr>
                          ))}
                        </tbody>
                      </table>
                    </div>
                    <PaginationBar {...activeSupsPag.paginationProps} />
                    </>
                  )}
                </>
              )}

              {activeKpi === 'stockUnits' && (
                usableBatches.length === 0 ? (
                  <div className="empty">No usable in-stock batches found.</div>
                ) : (
                  <>
                  <div className="table-wrap">
                    <table>
                      <thead>
                        <tr>
                          <th>Medicine</th>
                          <th>Batch No</th>
                          <th>Expiry Date</th>
                          <th>Supplier / Invoice</th>
                          <th>Available Qty</th>
                          <th>Sale Rate</th>
                        </tr>
                      </thead>
                      <tbody>
                        {usableBatchesPag.pagedItems.map(b => (
                          <tr key={b.id}>
                            <td>
                              <b>{b.medicineName}</b>
                              <small>{b.itemCode}</small>
                            </td>
                            <td><b>{b.batchNo}</b></td>
                            <td>{b.expiryDate}</td>
                            <td>
                              {b.supplierName || 'Direct'}
                              <small>{b.invoiceNo || '-'}</small>
                            </td>
                            <td><b>{b.availableQty} {b.unitName}</b></td>
                            <td>₹{formatMoney(b.saleRate)}</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                  <PaginationBar {...usableBatchesPag.paginationProps} />
                  </>
                )
              )}

              {activeKpi === 'lowStock' && renderLowStockTable(lowStockPag)}

              {activeKpi === 'expiring' && (
                <>
                  <div className="actions" style={{ marginBottom: 14 }}>
                    <button
                      type="button"
                      className={`btn btn-sm ${expiringFilter === 'expiring90' ? 'primary' : 'outline'}`}
                      onClick={() => setExpiringFilter('expiring90')}
                    >
                      Expiring (90d) ({data.expiringSoonCount})
                    </button>
                    <button
                      type="button"
                      className={`btn btn-sm ${expiringFilter === 'expired' ? 'primary' : 'outline'}`}
                      onClick={() => setExpiringFilter('expired')}
                    >
                      Expired ({data.expiredWithStockCount})
                    </button>
                    <button
                      type="button"
                      className={`btn btn-sm ${expiringFilter === 'all' ? 'primary' : 'outline'}`}
                      onClick={() => setExpiringFilter('all')}
                    >
                      All ({(data.expiringBatches || []).length})
                    </button>
                  </div>

                  {renderExpiringBatchesTable(filteredExpiringPag, 'No batches match this expiry filter.')}
                </>
              )}

              {(activeKpi === 'todayBills' ||
                activeKpi === 'todaySalesNet' ||
                activeKpi === 'todayCollected' ||
                activeKpi === 'todayIpIssues') && (
                displayedTodaySales.length === 0 ? (
                  <div className="empty">No matching pharmacy bills or issues recorded today.</div>
                ) : (
                  <>
                  <div className="table-wrap">
                    <table>
                      <thead>
                        <tr>
                          <th>Bill No / Type</th>
                          <th>Patient / ID</th>
                          <th>Gross / Tax / Disc</th>
                          <th>Net Amount</th>
                          <th>Paid / Adv / Due</th>
                          <th>Status</th>
                          <th>Actions</th>
                        </tr>
                      </thead>
                      <tbody>
                        {todaySalesPag.pagedItems.map(s => (
                          <tr key={s.id}>
                            <td>
                              <b>{s.billNo}</b>
                              <small>{s.encounterType} · {s.billDate}</small>
                            </td>
                            <td>
                              <b>{s.customerName || '-'}</b>
                              <small>{s.ipid || s.opid || s.pmrn || s.customerMobile || '-'}</small>
                            </td>
                            <td>
                              ₹{formatMoney(s.grossAmount)} + ₹{formatMoney(s.taxAmount)}
                              <small>Disc: ₹{formatMoney(s.discountAmount)}</small>
                            </td>
                            <td><b>₹{formatMoney(s.netAmount)}</b></td>
                            <td>
                              Paid: ₹{formatMoney(s.paidAmount)} ({s.paymentMode || '-'})
                              <small>
                                {Number(s.advanceAdjusted || 0) > 0 ? `Adv: ₹${formatMoney(s.advanceAdjusted)} · ` : ''}
                                Due: ₹{formatMoney(s.dueAmount)}
                              </small>
                            </td>
                            <td>
                              <span className={`badge ${s.status === 'PAID' ? 'reg-new' : 'source-system'}`}>
                                {s.status}
                              </span>
                            </td>
                            <td>
                              <div className="row-actions">
                                <button
                                  type="button"
                                  className="badge-btn"
                                  onClick={() => exportPharmacyBillPdf({ sale: s, action: 'print' })}
                                >
                                  <Printer size={12} /> Print
                                </button>
                                <button
                                  type="button"
                                  className="badge-btn"
                                  onClick={() => exportPharmacyBillPdf({ sale: s, action: 'download' })}
                                >
                                  <Download size={12} /> PDF
                                </button>
                              </div>
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                  <PaginationBar {...todaySalesPag.paginationProps} />
                  </>
                )
              )}
            </>
          )}
        </div>
      )}

      {data && (
        <>
          {activeKpi !== 'lowStock' && (
            <div className="card search-card">
              <div className="section-title" style={{ marginTop: 0 }}>
                <div className="section-icon" style={{ background: '#fef3c7', color: '#b45309' }}>
                  <AlertTriangle size={18} />
                </div>
                <div className="section-heading-row">
                  <div>
                    <h2>Low Stock Medicines ({data.lowStockCount})</h2>
                    <p>Active catalogue items at or below reorder alert level.</p>
                  </div>
                  {onNavigateTab && (
                    <button
                      type="button"
                      className="btn outline btn-sm"
                      onClick={() => onNavigateTab('procurement')}
                    >
                      Restock via GRN
                    </button>
                  )}
                </div>
              </div>

              {renderLowStockTable(lowStockPag)}
            </div>
          )}

          {activeKpi !== 'expiring' && (
            <div className="card search-card">
              <div className="section-title" style={{ marginTop: 0 }}>
                <div className="section-icon" style={{ background: '#fee2e2', color: '#b91c1c' }}>
                  <Clock size={18} />
                </div>
                <div className="section-heading-row">
                  <div>
                    <h2>Expiring Within 90 Days / Expired Batches</h2>
                    <p>Batches prioritized for FEFO dispensing or expired stock write-off.</p>
                  </div>
                  {onNavigateTab && (
                    <button
                      type="button"
                      className="btn outline btn-sm"
                      onClick={() => onNavigateTab('stock')}
                    >
                      Manage Batches
                    </button>
                  )}
                </div>
              </div>

              {renderExpiringBatchesTable(allExpiringPag, 'No batches expiring within the next 90 days.')}
            </div>
          )}
        </>
      )}

      {storeDash && (
        <div className="card search-card">
          <div className="section-title" style={{ marginTop: 0 }}>
            <div className="section-icon"><Package size={18} /></div>
            <div className="section-heading-row">
              <div>
                <h2>Pharmacy Store &amp; Sub-Store Valuation Summary</h2>
                <p>
                  Total: <b>₹{formatMoney(storeDash.totalHospitalPharmacyValue)}</b> ({storeDash.totalUnitsOnHand} units across {storeDash.totalActiveStores} locations) ·
                  Main: <b>₹{formatMoney(storeDash.mainPharmacyStockValue)}</b> ·
                  Sub-Stores: <b>₹{formatMoney(storeDash.subStoresStockValue)}</b> ·
                  Pending Indents: <b>{storeDash.pendingIndentsCount}</b> ·
                  In-Transit: <b>{storeDash.inTransitIssuesCount}</b> ·
                  Below Par: <b>{storeDash.belowParCount}</b>
                </p>
              </div>
              {onNavigateTab && (
                <div className="actions">
                  <button type="button" className="btn light btn-sm" onClick={() => onNavigateTab('indents')}>
                    Dept Indents ({storeDash.pendingIndentsCount})
                  </button>
                  <button type="button" className="btn outline btn-sm" onClick={() => onNavigateTab('stock')}>
                    Total &amp; Sub-Store Stock
                  </button>
                </div>
              )}
            </div>
          </div>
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
                {(storeDash.storeValueBreakdown || []).map(r => (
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
      )}
    </div>
  );
}
