import React, { useEffect, useState } from 'react';
import { BarChart3, Download, Printer, Search } from 'lucide-react';
import { fetchPharmacyReport } from './api';
import DateInput from './DateInput';
import PaginationBar, { usePagination } from './PaginationBar';
import { exportPharmacyBillPdf, exportTablePdf } from './pdfReportUtils';
import { extractErrorMessage, formatMoney, getTodayIso } from './opUtils';

export default function PharmacyReportsScreen() {
  const today = getTodayIso();
  const [fromDate, setFromDate] = useState(today);
  const [toDate, setToDate] = useState(today);
  const [report, setReport] = useState(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  const auditRows = [
    ...(report?.lowStockMedicines || []).map(m => ({ kind: 'LOW_STOCK', item: m })),
    ...(report?.expiringBatches || []).map(b => ({ kind: 'EXPIRING', item: b }))
  ];
  const auditPag = usePagination(auditRows, 10);
  const salesPag = usePagination(report?.sales || [], 10);

  const load = async (f = fromDate, t = toDate) => {
    setBusy(true);
    setError('');
    try {
      const res = await fetchPharmacyReport({
        fromDate: f || undefined,
        toDate: t || undefined
      });
      setReport(res.data);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load pharmacy report.'));
    } finally {
      setBusy(false);
    }
  };

  useEffect(() => {
    load(fromDate, toDate);
  }, []);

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

  return (
    <div className="old-reg-stack">
      <div className="card form-card">
        <div className="section-title" style={{ marginTop: 0 }}>
          <div className="section-icon"><BarChart3 size={18} /></div>
          <div className="section-heading-row">
            <div>
              <h2>Pharmacy Sales, GST &amp; Stock Reports</h2>
              <p>Consolidated sales summary across OP billing &amp; IP issues, GST slab breakup, low-stock and expiry audit.</p>
            </div>
            <div className="actions">
              <button type="button" className="btn outline btn-sm" onClick={() => exportSalesPdf('print')} disabled={!report}>
                <Printer size={14} /> Print Register
              </button>
              <button type="button" className="btn light btn-sm" onClick={() => exportSalesPdf('download')} disabled={!report}>
                <Download size={14} /> Export PDF
              </button>
            </div>
          </div>
        </div>

        <div className="four-col-grid" style={{ marginBottom: 18 }}>
          <div className="field">
            <label>From Date</label>
            <DateInput value={fromDate} onChange={setFromDate} />
          </div>
          <div className="field">
            <label>To Date</label>
            <DateInput value={toDate} onChange={setToDate} />
          </div>
          <div className="field" style={{ display: 'flex', alignItems: 'flex-end' }}>
            <button type="button" className="btn primary" onClick={() => load(fromDate, toDate)} disabled={busy}>
              <Search size={14} /> {busy ? 'Loading...' : 'Generate Report'}
            </button>
          </div>
        </div>

        {error && <div className="notice error">{error}</div>}

        {report && (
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

      {report && (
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
                <h2>Near-Expiry &amp; Low-Stock Audit</h2>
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
    </div>
  );
}
