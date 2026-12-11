import React, { useEffect, useState } from 'react';
import { BarChart3, Download, Printer, Search } from 'lucide-react';
import {
  fetchPharmacyReport,
  getPharmacyStoreAbcReport,
  getPharmacyStoreConsumptionReport,
  getPharmacyStoreExpiryReport,
  getPharmacyStoreLocations,
  getPharmacyStorePurchaseRegister
} from './api';
import DateInput from './DateInput';
import PaginationBar, { usePagination } from './PaginationBar';
import { exportPharmacyBillPdf, exportTablePdf } from './pdfReportUtils';
import { extractErrorMessage, formatIsoToDdMmYyyy, formatMoney, getTodayIso } from './opUtils';

export default function PharmacyReportsScreen() {
  const today = getTodayIso();
  const monthStart = today.slice(0, 8) + '01';

  const [reportTab, setReportTab] = useState('sales'); // sales | purchase | expiry | consumption | abc
  const [fromDate, setFromDate] = useState(today);
  const [toDate, setToDate] = useState(today);
  const [expiryDays, setExpiryDays] = useState(90);
  const [storeFilter, setStoreFilter] = useState('');
  const [locations, setLocations] = useState([]);

  const [report, setReport] = useState(null);
  const [storeRows, setStoreRows] = useState([]);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  const auditRows = [
    ...(report?.lowStockMedicines || []).map(m => ({ kind: 'LOW_STOCK', item: m })),
    ...(report?.expiringBatches || []).map(b => ({ kind: 'EXPIRING', item: b }))
  ];
  const auditPag = usePagination(auditRows, 10);
  const salesPag = usePagination(report?.sales || [], 10);

  useEffect(() => {
    getPharmacyStoreLocations({ activeOnly: true })
      .then(({ data }) => setLocations(data || []))
      .catch(() => setLocations([]));
  }, []);

  const load = async (tab = reportTab, f = fromDate, t = toDate) => {
    setBusy(true);
    setError('');
    try {
      if (tab === 'sales') {
        const res = await fetchPharmacyReport({ fromDate: f || undefined, toDate: t || undefined });
        setReport(res.data);
      } else if (tab === 'purchase') {
        const { data } = await getPharmacyStorePurchaseRegister({ fromDate: f || undefined, toDate: t || undefined });
        setStoreRows(data || []);
      } else if (tab === 'expiry') {
        const { data } = await getPharmacyStoreExpiryReport({ days: expiryDays, storeId: storeFilter || undefined });
        setStoreRows(data || []);
      } else if (tab === 'consumption') {
        const { data } = await getPharmacyStoreConsumptionReport({
          storeId: storeFilter || undefined,
          fromDate: f || undefined,
          toDate: t || undefined
        });
        setStoreRows(data || []);
      } else if (tab === 'abc') {
        const { data } = await getPharmacyStoreAbcReport({
          storeId: storeFilter || undefined,
          fromDate: f || undefined,
          toDate: t || undefined
        });
        setStoreRows(data || []);
      }
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load pharmacy report.'));
    } finally {
      setBusy(false);
    }
  };

  useEffect(() => {
    if (reportTab === 'purchase' && fromDate === today) {
      setFromDate(monthStart);
      load(reportTab, monthStart, toDate);
      return;
    }
    load(reportTab, fromDate, toDate);
  }, [reportTab]);

  const exportSalesPdf = action => {
    if (!report) return;
    exportTablePdf({
      action,
      filename: `pharmacy-sales-report-${report.fromDate}-to-${report.toDate}.pdf`,
      title: 'Pharmacy Sales & Revenue Register',
      subtitle: `Period: ${report.fromDate} to ${report.toDate}`,
      summaryLine: `Bills: ${report.totalBills} (OP: ${report.opBills}, IP: ${report.ipIssues}) | Net: Rs. ${Number(report.netTotal || 0).toFixed(2)} | Tax: Rs. ${Number(report.taxTotal || 0).toFixed(2)}`,
      head: [['Bill No', 'Date', 'Type', 'Customer / Patient', 'Gross', 'Tax', 'Disc', 'Net', 'Paid', 'Due', 'Status']],
      body: (report.sales || []).map(s => [
        s.billNo,
        s.billDate,
        s.encounterType,
        `${s.customerName || '-'}${s.ipid ? ` (${s.ipid})` : s.pmrn ? ` (${s.pmrn})` : ''}`,
        Number(s.grossAmount || 0).toFixed(2),
        Number(s.taxAmount || 0).toFixed(2),
        Number(s.discountAmount || 0).toFixed(2),
        Number(s.netAmount || 0).toFixed(2),
        Number(s.paidAmount || 0).toFixed(2),
        Number(s.dueAmount || 0).toFixed(2),
        s.status
      ])
    });
  };

  const exportStoreReportPdf = action => {
    if (!storeRows.length) return;
    if (reportTab === 'purchase') {
      exportTablePdf({
        action,
        filename: `pharmacy-purchase-register-${fromDate}-to-${toDate}.pdf`,
        title: 'Pharmacy Store Purchase & Input GST Register',
        subtitle: `Period: ${formatIsoToDdMmYyyy(fromDate)} to ${formatIsoToDdMmYyyy(toDate)}`,
        head: [['GRN No', 'Date', 'Store', 'Supplier', 'PO Ref', 'Invoice No', 'GST (Rs.)', 'Total (Rs.)']],
        body: storeRows.map(g => [
          g.grnNo,
          formatIsoToDdMmYyyy(g.receivedDate),
          g.storeName,
          g.supplierName || 'Direct',
          g.poNo || 'Direct',
          g.invoiceNo || '-',
          formatMoney(g.gstAmount),
          formatMoney(g.totalAmount)
        ])
      });
    } else if (reportTab === 'expiry') {
      exportTablePdf({
        action,
        filename: `pharmacy-expiry-watchlist-${expiryDays}d.pdf`,
        title: `Pharmacy Store Expiry Watchlist (${expiryDays} Days)`,
        head: [['Store', 'Medicine', 'Batch', 'Expiry Date', 'Avail Qty', 'Value (Rs.)']],
        body: storeRows.map(r => [
          r.storeName,
          `${r.medicineName} (${r.itemCode})`,
          r.batchNo,
          formatIsoToDdMmYyyy(r.expiryDate),
          String(r.availableQty),
          formatMoney(Number(r.availableQty) * Number(r.purchaseRate || 0))
        ])
      });
    } else if (reportTab === 'consumption') {
      exportTablePdf({
        action,
        filename: `pharmacy-substore-consumption.pdf`,
        title: 'Pharmacy Sub-Store Consumption Summary',
        subtitle: `Period: ${formatIsoToDdMmYyyy(fromDate)} to ${formatIsoToDdMmYyyy(toDate)}`,
        head: [['Location', 'Type', 'Entries', 'Units', 'Billable (Rs.)', 'Floor Stock (Rs.)', 'Total Cost (Rs.)']],
        body: storeRows.map(r => [
          r.storeName,
          r.storeType,
          String(r.entryCount),
          String(r.totalQty),
          formatMoney(r.billableCost),
          formatMoney(r.floorStockCost),
          formatMoney(r.totalCost)
        ])
      });
    } else if (reportTab === 'abc') {
      exportTablePdf({
        action,
        filename: `pharmacy-abc-analysis.pdf`,
        title: 'Pharmacy Store ABC Consumption Analysis',
        subtitle: `Period: ${formatIsoToDdMmYyyy(fromDate)} to ${formatIsoToDdMmYyyy(toDate)}`,
        head: [['Class', 'Medicine', 'Qty Used', 'Cost (Rs.)', 'Share %', 'Cum %']],
        body: storeRows.map(r => [
          r.abcClass,
          `${r.medicineName} (${r.itemCode})`,
          String(r.totalQty),
          formatMoney(r.totalCost),
          `${r.valueSharePct}%`,
          `${r.cumulativePct}%`
        ])
      });
    }
  };

  return (
    <div className="old-reg-stack">
      <div className="tabs" style={{ marginBottom: 0, flexWrap: 'wrap' }}>
        <button type="button" className={reportTab === 'sales' ? 'selected' : ''} onClick={() => setReportTab('sales')}>
          <BarChart3 size={15} /> Sales &amp; Output GST
        </button>
        <button type="button" className={reportTab === 'purchase' ? 'selected' : ''} onClick={() => setReportTab('purchase')}>
          Purchase &amp; Input GST Register
        </button>
        <button type="button" className={reportTab === 'expiry' ? 'selected' : ''} onClick={() => setReportTab('expiry')}>
          Expiry Watchlist (All Stores)
        </button>
        <button type="button" className={reportTab === 'consumption' ? 'selected' : ''} onClick={() => setReportTab('consumption')}>
          Sub-Store Consumption
        </button>
        <button type="button" className={reportTab === 'abc' ? 'selected' : ''} onClick={() => setReportTab('abc')}>
          ABC Consumption Analysis
        </button>
      </div>

      <div className="card form-card">
        <div className="section-title" style={{ marginTop: 0 }}>
          <div className="section-icon"><BarChart3 size={18} /></div>
          <div className="section-heading-row">
            <div>
              <h2>
                {reportTab === 'sales' && 'Pharmacy Sales, GST & Main Stock Audit'}
                {reportTab === 'purchase' && 'Pharmacy Purchase & Input GST Register'}
                {reportTab === 'expiry' && 'Pharmacy Store & Sub-Store Expiry Watchlist'}
                {reportTab === 'consumption' && 'Ward / OT / Lab / Rad Pharmacy Consumption'}
                {reportTab === 'abc' && 'Pharmacy ABC Consumption Analysis'}
              </h2>
              <p>
                {reportTab === 'sales' && 'Consolidated sales across OP billing & IP issues, GST slab breakup, and low-stock/expiry audit.'}
                {reportTab === 'purchase' && 'Vendor GRN inward register with supplier invoices and input GST totals.'}
                {reportTab === 'expiry' && 'Near-expiry and expired medicine batches across Main Pharmacy and all sub-stores.'}
                {reportTab === 'consumption' && 'Location-wise floor stock vs. patient-billable consumption summary.'}
                {reportTab === 'abc' && 'Pareto ABC value classification of medicine consumption.'}
              </p>
            </div>
            <div className="actions">
              {reportTab === 'sales' ? (
                <>
                  <button type="button" className="btn outline btn-sm" onClick={() => exportSalesPdf('print')} disabled={!report}>
                    <Printer size={14} /> Print Register
                  </button>
                  <button type="button" className="btn light btn-sm" onClick={() => exportSalesPdf('download')} disabled={!report}>
                    <Download size={14} /> Export PDF
                  </button>
                </>
              ) : (
                <>
                  <button type="button" className="btn outline btn-sm" onClick={() => exportStoreReportPdf('print')} disabled={!storeRows.length}>
                    <Printer size={14} /> Print
                  </button>
                  <button type="button" className="btn light btn-sm" onClick={() => exportStoreReportPdf('download')} disabled={!storeRows.length}>
                    <Download size={14} /> Export PDF
                  </button>
                </>
              )}
            </div>
          </div>
        </div>

        <div className="four-col-grid" style={{ marginBottom: 18 }}>
          {reportTab !== 'expiry' ? (
            <>
              <div className="field">
                <label>From Date</label>
                <DateInput value={fromDate} onChange={setFromDate} />
              </div>
              <div className="field">
                <label>To Date</label>
                <DateInput value={toDate} onChange={setToDate} />
              </div>
            </>
          ) : (
            <div className="field">
              <label>Expiring Within</label>
              <select value={expiryDays} onChange={e => setExpiryDays(Number(e.target.value))}>
                <option value={30}>Next 30 Days</option>
                <option value={60}>Next 60 Days</option>
                <option value={90}>Next 90 Days</option>
                <option value={180}>Next 180 Days</option>
              </select>
            </div>
          )}
          {(reportTab === 'expiry' || reportTab === 'consumption' || reportTab === 'abc') && (
            <div className="field">
              <label>Pharmacy Location</label>
              <select value={storeFilter} onChange={e => setStoreFilter(e.target.value)}>
                <option value="">All Pharmacy Locations</option>
                {locations.map(l => (
                  <option key={l.id} value={l.id}>{l.storeName}</option>
                ))}
              </select>
            </div>
          )}
          <div className="field" style={{ display: 'flex', alignItems: 'flex-end' }}>
            <button type="button" className="btn primary" onClick={() => load(reportTab, fromDate, toDate)} disabled={busy}>
              <Search size={14} /> {busy ? 'Loading...' : 'Generate Report'}
            </button>
          </div>
        </div>

        {error && <div className="notice error">{error}</div>}

        {reportTab === 'sales' && report && (
          <div className="report-stats">
            <div className="stat">
              <div>
                <small>TOTAL BILLS (OP / IP)</small>
                <strong>{report.totalBills} ({report.opBills} / {report.ipIssues})</strong>
              </div>
            </div>
            <div className="stat">
              <div>
                <small>GROSS + GST TAX</small>
                <strong>₹{formatMoney(report.grossTotal)} + ₹{formatMoney(report.taxTotal)}</strong>
              </div>
            </div>
            <div className="stat">
              <div>
                <small>NET SALES (AFTER DISC)</small>
                <strong>₹{formatMoney(report.netTotal)}</strong>
              </div>
            </div>
            <div className="stat">
              <div>
                <small>COLLECTED / OUTSTANDING</small>
                <strong>₹{formatMoney(report.paidTotal)} / ₹{formatMoney(report.dueTotal)}</strong>
              </div>
            </div>
          </div>
        )}
      </div>

      {reportTab === 'sales' && report && (
        <>
          <div className="card search-card">
            <div className="section-title" style={{ marginTop: 0 }}>
              <div className="section-icon"><BarChart3 size={18} /></div>
              <div>
                <h2>GST Slab Summary</h2>
                <p>Taxable value and GST breakdown across billed slabs.</p>
              </div>
            </div>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>GST %</th>
                    <th>Taxable Value</th>
                    <th>GST Amount</th>
                    <th>Total w/ Tax</th>
                  </tr>
                </thead>
                <tbody>
                  {!report.gstSummary || report.gstSummary.length === 0 ? (
                    <tr><td colSpan={4} className="empty">No taxable sales in selected date range.</td></tr>
                  ) : report.gstSummary.map(row => (
                    <tr key={String(row.gstPercent)}>
                      <td><b>{Number(row.gstPercent || 0).toFixed(2)}%</b></td>
                      <td>₹{formatMoney(row.taxableAmount)}</td>
                      <td>₹{formatMoney(row.taxAmount)}</td>
                      <td><b>₹{formatMoney(row.totalAmount)}</b></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>

          <div className="card search-card">
            <div className="section-title" style={{ marginTop: 0 }}>
              <div className="section-icon" style={{ background: '#fef3c7', color: '#b45309' }}>
                <BarChart3 size={18} />
              </div>
              <div>
                <h2>Near-Expiry &amp; Low-Stock Audit (Main Pharmacy)</h2>
                <p>
                  Low stock medicines: <b>{(report.lowStockMedicines || []).length}</b> ·
                  Expiring/Expired batches (90d): <b>{(report.expiringBatches || []).length}</b>
                </p>
              </div>
            </div>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Medicine</th>
                    <th>Batch / Reorder Level</th>
                    <th>Quantity</th>
                    <th>Audit Flag</th>
                  </tr>
                </thead>
                <tbody>
                  {auditRows.length === 0 ? (
                    <tr><td colSpan={4} className="empty">No low-stock or near-expiry alerts.</td></tr>
                  ) : (
                    auditPag.pagedItems.map(row =>
                      row.kind === 'LOW_STOCK' ? (
                        <tr key={`ls-${row.item.id}`}>
                          <td><b>{row.item.name}</b><small>{row.item.itemCode}</small></td>
                          <td>Min Level {row.item.reorderLevel}</td>
                          <td>{row.item.totalAvailableQty} {row.item.unitName}</td>
                          <td>
                            <span className="badge" style={{ background: '#fee2e2', color: '#b91c1c' }}>LOW STOCK</span>
                          </td>
                        </tr>
                      ) : (
                        <tr key={`exp-${row.item.id}`}>
                          <td><b>{row.item.medicineName}</b><small>{row.item.itemCode}</small></td>
                          <td><b>{row.item.batchNo}</b> · Exp {row.item.expiryDate}</td>
                          <td>{row.item.availableQty} {row.item.unitName}</td>
                          <td>
                            {row.item.expired ? (
                              <span className="badge" style={{ background: '#fee2e2', color: '#b91c1c' }}>EXPIRED</span>
                            ) : (
                              <span className="badge source-system">EXPIRING SOON</span>
                            )}
                          </td>
                        </tr>
                      )
                    )
                  )}
                </tbody>
              </table>
            </div>
            <PaginationBar {...auditPag.paginationProps} />
          </div>

          <div className="card search-card">
            <div className="section-title" style={{ marginTop: 0 }}>
              <div className="section-icon"><BarChart3 size={18} /></div>
              <div>
                <h2>Sales &amp; Issue Register ({(report.sales || []).length})</h2>
                <p>Detailed bill register for {report.fromDate} to {report.toDate}.</p>
              </div>
            </div>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Bill No</th>
                    <th>Date</th>
                    <th>Type</th>
                    <th>Patient / Customer</th>
                    <th>Gross</th>
                    <th>Tax</th>
                    <th>Net</th>
                    <th>Status</th>
                    <th>Receipt</th>
                  </tr>
                </thead>
                <tbody>
                  {!report.sales || report.sales.length === 0 ? (
                    <tr><td colSpan={9} className="empty">No bills in selected date range.</td></tr>
                  ) : salesPag.pagedItems.map(s => (
                    <tr key={s.id}>
                      <td><b>{s.billNo}</b></td>
                      <td>{s.billDate}</td>
                      <td><span className="badge locked-badge">{s.encounterType}</span></td>
                      <td>
                        <b>{s.customerName}</b>
                        <small>{s.ipid || s.pmrn || '-'}</small>
                      </td>
                      <td>₹{formatMoney(s.grossAmount)}</td>
                      <td>₹{formatMoney(s.taxAmount)}</td>
                      <td><b>₹{formatMoney(s.netAmount)}</b></td>
                      <td>
                        <span className={`badge ${s.status === 'RETURNED' ? 'locked-badge' : 'source-actual'}`}>
                          {s.status}
                        </span>
                      </td>
                      <td>
                        <button
                          type="button"
                          className="btn light btn-sm"
                          onClick={() => exportPharmacyBillPdf({ sale: s, action: 'print' })}
                        >
                          <Printer size={13} /> Print
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <PaginationBar {...salesPag.paginationProps} />
          </div>
        </>
      )}

      {reportTab !== 'sales' && (
        <div className="card search-card">
          <div className="table-wrap">
            {reportTab === 'purchase' && (
              <table>
                <thead>
                  <tr>
                    <th>GRN No</th>
                    <th>Date</th>
                    <th>Store</th>
                    <th>Supplier</th>
                    <th>PO Ref</th>
                    <th>Invoice No</th>
                    <th style={{ textAlign: 'right' }}>GST (₹)</th>
                    <th style={{ textAlign: 'right' }}>Total (₹)</th>
                  </tr>
                </thead>
                <tbody>
                  {storeRows.map(g => (
                    <tr key={g.id}>
                      <td><b>{g.grnNo}</b></td>
                      <td>{formatIsoToDdMmYyyy(g.receivedDate)}</td>
                      <td>{g.storeName}</td>
                      <td>{g.supplierName || 'Direct'}</td>
                      <td>{g.poNo || 'Direct'}</td>
                      <td>{g.invoiceNo || '—'}</td>
                      <td style={{ textAlign: 'right' }}>₹ {formatMoney(g.gstAmount)}</td>
                      <td style={{ textAlign: 'right', fontWeight: 700 }}>₹ {formatMoney(g.totalAmount)}</td>
                    </tr>
                  ))}
                  {storeRows.length === 0 && <tr><td colSpan={8} className="empty">No Pharmacy GRNs found in selected period.</td></tr>}
                </tbody>
              </table>
            )}
            {reportTab === 'expiry' && (
              <table>
                <thead>
                  <tr>
                    <th>Store</th>
                    <th>Medicine</th>
                    <th>Batch</th>
                    <th>Expiry</th>
                    <th style={{ textAlign: 'right' }}>Avail Qty</th>
                    <th style={{ textAlign: 'right' }}>Purchase Value (₹)</th>
                    <th>Status</th>
                  </tr>
                </thead>
                <tbody>
                  {storeRows.map(r => (
                    <tr key={r.id}>
                      <td>{r.storeName}</td>
                      <td><b>{r.medicineName}</b> <small>({r.itemCode})</small></td>
                      <td>{r.batchNo}</td>
                      <td>{formatIsoToDdMmYyyy(r.expiryDate)}</td>
                      <td style={{ textAlign: 'right' }}>{r.availableQty} {r.unitName}</td>
                      <td style={{ textAlign: 'right' }}>₹ {formatMoney(Number(r.availableQty) * Number(r.purchaseRate || 0))}</td>
                      <td><span className="badge">{r.expired ? 'EXPIRED' : 'NEAR_EXPIRY'}</span></td>
                    </tr>
                  ))}
                  {storeRows.length === 0 && <tr><td colSpan={7} className="empty">No near-expiry or expired pharmacy batches in this window.</td></tr>}
                </tbody>
              </table>
            )}
            {reportTab === 'consumption' && (
              <table>
                <thead>
                  <tr>
                    <th>Location</th>
                    <th>Type</th>
                    <th style={{ textAlign: 'right' }}>Entries</th>
                    <th style={{ textAlign: 'right' }}>Qty Used</th>
                    <th style={{ textAlign: 'right' }}>Billable (₹)</th>
                    <th style={{ textAlign: 'right' }}>Floor (₹)</th>
                    <th style={{ textAlign: 'right' }}>Total Cost (₹)</th>
                  </tr>
                </thead>
                <tbody>
                  {storeRows.map(r => (
                    <tr key={r.storeLocationId}>
                      <td><b>{r.storeName}</b></td>
                      <td>{r.storeType}</td>
                      <td style={{ textAlign: 'right' }}>{r.entryCount}</td>
                      <td style={{ textAlign: 'right' }}>{r.totalQty}</td>
                      <td style={{ textAlign: 'right' }}>₹ {formatMoney(r.billableCost)}</td>
                      <td style={{ textAlign: 'right' }}>₹ {formatMoney(r.floorStockCost)}</td>
                      <td style={{ textAlign: 'right', fontWeight: 700 }}>₹ {formatMoney(r.totalCost)}</td>
                    </tr>
                  ))}
                  {storeRows.length === 0 && <tr><td colSpan={7} className="empty">No consumption data found.</td></tr>}
                </tbody>
              </table>
            )}
            {reportTab === 'abc' && (
              <table>
                <thead>
                  <tr>
                    <th>Class</th>
                    <th>Medicine</th>
                    <th style={{ textAlign: 'right' }}>Qty</th>
                    <th style={{ textAlign: 'right' }}>Cost (₹)</th>
                    <th style={{ textAlign: 'right' }}>Share %</th>
                    <th style={{ textAlign: 'right' }}>Cumulative %</th>
                  </tr>
                </thead>
                <tbody>
                  {storeRows.map(r => (
                    <tr key={r.medicineId}>
                      <td><span className="badge">{r.abcClass}</span></td>
                      <td><b>{r.medicineName}</b> <small>({r.itemCode})</small></td>
                      <td style={{ textAlign: 'right' }}>{r.totalQty}</td>
                      <td style={{ textAlign: 'right', fontWeight: 700 }}>₹ {formatMoney(r.totalCost)}</td>
                      <td style={{ textAlign: 'right' }}>{r.valueSharePct}%</td>
                      <td style={{ textAlign: 'right' }}>{r.cumulativePct}%</td>
                    </tr>
                  ))}
                  {storeRows.length === 0 && <tr><td colSpan={6} className="empty">No consumption data for ABC analysis.</td></tr>}
                </tbody>
              </table>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
