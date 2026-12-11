import React, { useEffect, useState } from 'react';
import {
  AlertTriangle,
  ArrowRightLeft,
  Building2,
  Package,
  RefreshCw,
  TrendingUp,
  Warehouse
} from 'lucide-react';
import { getCentralStoreDashboard } from './api';
import { extractErrorMessage, formatMoney } from './opUtils';

export default function CentralStoreDashboardScreen({ onNavigateTab }) {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = async () => {
    setLoading(true);
    setError('');
    try {
      const res = await getCentralStoreDashboard();
      setData(res.data || null);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load Central Store dashboard.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  if (loading && !data) {
    return <div className="card" style={{ padding: 24 }}>Loading Central Store dashboard...</div>;
  }

  return (
    <div>
      {error && <div className="notice error" style={{ marginBottom: 12 }}>{error}</div>}

      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12, gap: 12, flexWrap: 'wrap' }}>
        <div>
          <h3 style={{ margin: 0 }}>Central Store — General &amp; Dept Stock Overview</h3>
          <small style={{ color: '#64748b' }}>
            Real-time general inventory across Central Store, Wards, OT, Lab, Radiology, MRD &amp; CSSD
          </small>
        </div>
        <button type="button" className="btn light btn-sm" onClick={load} disabled={loading}>
          <RefreshCw size={14} /> {loading ? 'Refreshing...' : 'Refresh'}
        </button>
      </div>

      {data && (
        <>
          <div className="kpi-grid" style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(195px, 1fr))', gap: 12, marginBottom: 16 }}>
            <div className="card" style={{ padding: 14, borderLeft: '4px solid #0f766e' }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', color: '#64748b', fontSize: 12 }}>
                <span>Total Hospital Stock Value</span>
                <Warehouse size={16} />
              </div>
              <div style={{ fontSize: 22, fontWeight: 700, marginTop: 4 }}>₹ {formatMoney(data.totalHospitalStockValue)}</div>
              <small style={{ color: '#475569' }}>{data.totalUnitsOnHand} units · {data.totalActiveItems} active items</small>
            </div>

            <div className="card" style={{ padding: 14, borderLeft: '4px solid #0284c7' }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', color: '#64748b', fontSize: 12 }}>
                <span>Central Store vs Sub-Stores</span>
                <Building2 size={16} />
              </div>
              <div style={{ fontSize: 18, fontWeight: 700, marginTop: 4 }}>₹ {formatMoney(data.centralStoreStockValue)}</div>
              <small style={{ color: '#475569' }}>Sub-Stores / Wards: ₹ {formatMoney(data.subStoresStockValue)}</small>
            </div>

            <div
              className="card"
              style={{ padding: 14, borderLeft: '4px solid #7c3aed', cursor: onNavigateTab ? 'pointer' : 'default' }}
              onClick={() => onNavigateTab?.('indents')}
            >
              <div style={{ display: 'flex', justifyContent: 'space-between', color: '#64748b', fontSize: 12 }}>
                <span>Pending Indents / In-Transit</span>
                <ArrowRightLeft size={16} />
              </div>
              <div style={{ fontSize: 22, fontWeight: 700, marginTop: 4 }}>
                {data.pendingIndentsCount} <span style={{ fontSize: 13, fontWeight: 500, color: '#64748b' }}>indents</span>
              </div>
              <small style={{ color: '#7c3aed' }}>{data.inTransitIssuesCount} dispatches awaiting ward receipt</small>
            </div>

            <div
              className="card"
              style={{ padding: 14, borderLeft: '4px solid #d97706', cursor: onNavigateTab ? 'pointer' : 'default' }}
              onClick={() => onNavigateTab?.('par')}
            >
              <div style={{ display: 'flex', justifyContent: 'space-between', color: '#64748b', fontSize: 12 }}>
                <span>Below-Par &amp; Low Stock</span>
                <TrendingUp size={16} />
              </div>
              <div style={{ fontSize: 22, fontWeight: 700, marginTop: 4 }}>{data.belowParCount}</div>
              <small style={{ color: '#b45309' }}>Central low stock items: {data.centralLowStockCount}</small>
            </div>

            <div
              className="card"
              style={{ padding: 14, borderLeft: '4px solid #dc2626', cursor: onNavigateTab ? 'pointer' : 'default' }}
              onClick={() => onNavigateTab?.('reports')}
            >
              <div style={{ display: 'flex', justifyContent: 'space-between', color: '#64748b', fontSize: 12 }}>
                <span>Expiry Alerts (60d / Expired)</span>
                <AlertTriangle size={16} />
              </div>
              <div style={{ fontSize: 22, fontWeight: 700, marginTop: 4, color: data.expiredBatchCount > 0 ? '#dc2626' : '#0f172a' }}>
                {data.nearExpiryBatchCount} / {data.expiredBatchCount}
              </div>
              <small style={{ color: '#64748b' }}>Active stores: {data.totalActiveStores}</small>
            </div>
          </div>

          <div className="card" style={{ padding: 16 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
              <h4 style={{ margin: 0 }}>Store &amp; Ward-Wise Inventory Valuation</h4>
              {onNavigateTab && (
                <button type="button" className="btn primary btn-sm" onClick={() => onNavigateTab('stock')}>
                  <Package size={14} /> Open Total &amp; Ward Stock View
                </button>
              )}
            </div>
            <div className="table-wrap">
              <table className="store-fit-table">
                <thead>
                  <tr>
                    <th>Store Code</th>
                    <th>Store / Ward Name</th>
                    <th>Type</th>
                    <th style={{ textAlign: 'right' }}>Active SKUs</th>
                    <th style={{ textAlign: 'right' }}>Units On Hand</th>
                    <th style={{ textAlign: 'right' }}>Purchase Value (₹)</th>
                  </tr>
                </thead>
                <tbody>
                  {(data.storeValueBreakdown || []).map(row => (
                    <tr key={row.storeLocationId}>
                      <td><b>{row.storeCode}</b></td>
                      <td>{row.storeName}</td>
                      <td><span className="badge">{row.storeType}</span></td>
                      <td style={{ textAlign: 'right' }}>{row.itemCount}</td>
                      <td style={{ textAlign: 'right' }}>{row.totalQty}</td>
                      <td style={{ textAlign: 'right', fontWeight: 600 }}>₹ {formatMoney(row.stockValue)}</td>
                    </tr>
                  ))}
                  {(!data.storeValueBreakdown || data.storeValueBreakdown.length === 0) && (
                    <tr><td colSpan={6} className="empty">No active stores configured.</td></tr>
                  )}
                </tbody>
              </table>
            </div>
          </div>
        </>
      )}
    </div>
  );
}
