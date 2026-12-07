import React, { useEffect, useState } from 'react';
import {
  AlertTriangle,
  BedDouble,
  Clock,
  IndianRupee,
  LayoutDashboard,
  Package,
  Pill,
  Receipt,
  RefreshCw
} from 'lucide-react';
import { getPharmacyDashboard } from './api';
import { extractErrorMessage, formatMoney } from './opUtils';

export default function PharmacyDashboardScreen({ onNavigateTab }) {
  const [data, setData] = useState(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  const load = async () => {
    setBusy(true);
    setError('');
    try {
      const res = await getPharmacyDashboard();
      setData(res.data);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load pharmacy dashboard.'));
    } finally {
      setBusy(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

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
              <p>Live stock health, near-expiry alerts, today&apos;s OP collections, and IP ward issues.</p>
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
                    onClick={() => onNavigateTab('stock')}
                  >
                    <Package size={14} /> Receive GRN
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

        {error && <div className="notice error">{error}</div>}

        {data && (
          <div className="report-stats">
            <div className="stat">
              <div className="stat-icon blue"><Pill /></div>
              <div>
                <small>ACTIVE MEDICINES ({data.activeSuppliersCount} SUPPLIERS)</small>
                <strong>{data.activeMedicinesCount}</strong>
              </div>
            </div>
            <div className="stat">
              <div className="stat-icon green"><Package /></div>
              <div>
                <small>TOTAL USABLE UNITS</small>
                <strong>{data.totalStockUnits}</strong>
              </div>
            </div>
            <div className="stat">
              <div className="stat-icon" style={{ background: '#fef3c7', color: '#b45309' }}>
                <AlertTriangle />
              </div>
              <div>
                <small>LOW STOCK ITEMS</small>
                <strong>{data.lowStockCount}</strong>
              </div>
            </div>
            <div className="stat">
              <div className="stat-icon" style={{ background: '#fee2e2', color: '#b91c1c' }}>
                <Clock />
              </div>
              <div>
                <small>EXPIRING (90D) / EXPIRED</small>
                <strong>{data.expiringSoonCount} / {data.expiredWithStockCount}</strong>
              </div>
            </div>
            <div className="stat">
              <div className="stat-icon teal"><Receipt /></div>
              <div>
                <small>TODAY&apos;S BILLS &amp; ISSUES</small>
                <strong>{data.todayBillsCount}</strong>
              </div>
            </div>
            <div className="stat">
              <div className="stat-icon green"><IndianRupee /></div>
              <div>
                <small>TODAY&apos;S SALES NET</small>
                <strong>₹{formatMoney(data.todaySalesNet)}</strong>
              </div>
            </div>
            <div className="stat">
              <div className="stat-icon green"><IndianRupee /></div>
              <div>
                <small>TODAY&apos;S COLLECTED</small>
                <strong>₹{formatMoney(data.todayCollectedAmount)}</strong>
              </div>
            </div>
            <div className="stat">
              <div className="stat-icon purple"><BedDouble /></div>
              <div>
                <small>TODAY&apos;S IP ISSUES</small>
                <strong>{data.todayIpIssuesCount}</strong>
              </div>
            </div>
          </div>
        )}
      </div>

      {data && (
        <>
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
                    onClick={() => onNavigateTab('stock')}
                  >
                    Restock via GRN
                  </button>
                )}
              </div>
            </div>

            {!data.lowStockMedicines || data.lowStockMedicines.length === 0 ? (
              <div className="empty">All active medicines are stocked above reorder level.</div>
            ) : (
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
                    {data.lowStockMedicines.map(m => (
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
            )}
          </div>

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

            {!data.expiringBatches || data.expiringBatches.length === 0 ? (
              <div className="empty">No batches expiring within the next 90 days.</div>
            ) : (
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
                    {data.expiringBatches.map(b => (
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
            )}
          </div>
        </>
      )}
    </div>
  );
}
