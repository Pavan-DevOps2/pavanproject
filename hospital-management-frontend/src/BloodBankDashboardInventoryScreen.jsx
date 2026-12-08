import React, { useEffect, useState } from 'react';
import {
  Activity,
  AlertTriangle,
  Archive,
  CheckCircle2,
  Droplets,
  PackageCheck,
  RefreshCw,
  ShieldAlert,
  Timer,
  Trash2
} from 'lucide-react';
import {
  getBloodBankDashboard,
  getBloodBankInventory,
  updateBloodBankInventoryStatus
} from './api';
import { extractErrorMessage } from './opUtils';

const COMPONENT_COLUMNS = [
  { key: 'WHOLE_BLOOD', label: 'Whole Blood' },
  { key: 'PRBC', label: 'PRBC' },
  { key: 'WASHED_RBC', label: 'Washed RBC' },
  { key: 'FFP', label: 'FFP' },
  { key: 'PRP', label: 'PRP' },
  { key: 'PLATELET_RDP', label: 'Platelet Concentrate' },
  { key: 'PLATELET_SDP', label: 'Single Donor Platelet' },
  { key: 'SINGLE_DONOR_PLASMA', label: 'Single Donor Plasma' },
  { key: 'CRYOPRECIPITATE', label: 'Cryo Precipitate' },
  { key: 'CRYO_POOR_PLASMA', label: 'Cryo Poor Plasma' },
  { key: 'OTHERS', label: 'Others' }
];

const BLOOD_GROUPS = ['A+', 'A-', 'B+', 'B-', 'AB+', 'AB-', 'O+', 'O-', 'Other'];

const STOCK_BADGE_STYLE = {
  AVAILABLE: { background: '#dcfce7', color: '#166534' },
  RESERVED: { background: '#dbeafe', color: '#1d4ed8' },
  ISSUED: { background: '#f3e8ff', color: '#6b21a8' },
  QUARANTINE: { background: '#fef3c7', color: '#92400e' },
  EXPIRED: { background: '#fee2e2', color: '#991b1b' },
  DISCARDED: { background: '#e2e8f0', color: '#334155' }
};

function fmtDateTime(val) {
  if (!val) return '—';
  return String(val).replace('T', ' ').slice(0, 16);
}

export default function BloodBankDashboardInventoryScreen({
  mode = 'dashboard',
  canManageInventory = false,
  onJumpTab
}) {
  const [dashboard, setDashboard] = useState(null);
  const [inventory, setInventory] = useState([]);
  const [loading, setLoading] = useState(false);
  const [notice, setNotice] = useState({ type: '', text: '' });

  const [query, setQuery] = useState('');
  const [bloodGroupFilter, setBloodGroupFilter] = useState('');
  const [componentFilter, setComponentFilter] = useState('ALL');
  const [statusFilter, setStatusFilter] = useState('ALL');

  const [statusEditUnit, setStatusEditUnit] = useState(null);
  const [nextStatus, setNextStatus] = useState('QUARANTINE');
  const [discardReason, setDiscardReason] = useState('');
  const [savingStatus, setSavingStatus] = useState(false);

  const loadData = async () => {
    setLoading(true);
    setNotice({ type: '', text: '' });
    try {
      if (mode === 'dashboard') {
        const res = await getBloodBankDashboard();
        setDashboard(res.data);
      } else {
        const res = await getBloodBankInventory({
          query: query.trim() || undefined,
          bloodGroup: bloodGroupFilter || undefined,
          componentType: componentFilter,
          stockStatus: statusFilter
        });
        setInventory(res.data || []);
      }
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load Blood Centre data.') });
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, [mode, bloodGroupFilter, componentFilter, statusFilter]);

  const handleStatusSave = async e => {
    e.preventDefault();
    if (!statusEditUnit) return;
    setSavingStatus(true);
    setNotice({ type: '', text: '' });
    try {
      await updateBloodBankInventoryStatus(statusEditUnit.id, {
        status: nextStatus,
        discardReason: discardReason.trim() || null
      });
      setNotice({
        type: 'success',
        text: `Bag ${statusEditUnit.componentBagNumber} updated to ${nextStatus}.`
      });
      setStatusEditUnit(null);
      setDiscardReason('');
      await loadData();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to update unit status.') });
    } finally {
      setSavingStatus(false);
    }
  };

  if (mode === 'dashboard') {
    const d = dashboard || {};
    const matrix = d.stockMatrix || [];

    return (
      <div className="old-reg-stack">
        <div className="card form-card" style={{ paddingBottom: 18 }}>
          <div
            style={{
              display: 'flex',
              justifyContent: 'space-between',
              alignItems: 'center',
              gap: 12,
              flexWrap: 'wrap',
              marginBottom: 16
            }}
          >
            <div className="section-title" style={{ margin: 0 }}>
              <div className="section-icon" style={{ background: '#fee2e2', color: '#b91c1c' }}>
                <Droplets size={18} />
              </div>
              <div>
                <h2>Blood Centre Dashboard</h2>
                <p>Overview of blood stock, daily collections &amp; issues, pending requests, and expiry alerts.</p>
              </div>
            </div>

            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
              {onJumpTab && (
                <button
                  type="button"
                  className="btn outline btn-sm"
                  onClick={() => onJumpTab('donor')}
                >
                  + Register Donor
                </button>
              )}
              <button
                type="button"
                className="btn outline btn-sm"
                onClick={loadData}
                disabled={loading}
              >
                <RefreshCw size={14} /> Refresh
              </button>
            </div>
          </div>

          <div className="four-col-grid" style={{ marginBottom: 12 }}>
            <div className="stat">
              <div className="stat-icon blue">
                <Droplets />
              </div>
              <div>
                <small>TOTAL UNITS</small>
                <strong>{d.totalUnits ?? 0}</strong>
              </div>
            </div>

            <div className="stat">
              <div className="stat-icon" style={{ background: '#dcfce7', color: '#15803d' }}>
                <CheckCircle2 />
              </div>
              <div>
                <small>AVAILABLE UNITS</small>
                <strong>{d.availableUnits ?? 0}</strong>
              </div>
            </div>

            <div className="stat">
              <div className="stat-icon" style={{ background: '#e6f6f3', color: '#0f766e' }}>
                <Activity />
              </div>
              <div>
                <small>TODAY&apos;S COLLECTION</small>
                <strong>{d.todaysCollection ?? 0}</strong>
              </div>
            </div>

            <div className="stat">
              <div className="stat-icon purple">
                <PackageCheck />
              </div>
              <div>
                <small>TODAY&apos;S ISSUE</small>
                <strong>{d.todaysIssue ?? 0}</strong>
              </div>
            </div>
          </div>

          <div className="four-col-grid" style={{ marginBottom: 0 }}>
            <div className="stat">
              <div className="stat-icon" style={{ background: '#fef3c7', color: '#b45309' }}>
                <AlertTriangle />
              </div>
              <div>
                <small>PENDING REQUESTS</small>
                <strong>{d.pendingRequests ?? 0}</strong>
              </div>
            </div>

            <div className="stat">
              <div className="stat-icon" style={{ background: '#fef9c3', color: '#a16207' }}>
                <Timer />
              </div>
              <div>
                <small>NEAR EXPIRY (&le;5 DAYS)</small>
                <strong>{d.nearExpiryUnits ?? 0}</strong>
              </div>
            </div>

            <div className="stat">
              <div className="stat-icon" style={{ background: '#f1f5f9', color: '#334155' }}>
                <Trash2 />
              </div>
              <div>
                <small>DISCARD UNITS</small>
                <strong>{d.discardUnits ?? 0}</strong>
              </div>
            </div>

            <div className="stat">
              <div className="stat-icon" style={{ background: '#fee2e2', color: '#b91c1c' }}>
                <ShieldAlert />
              </div>
              <div>
                <small>QUARANTINE UNITS</small>
                <strong>{d.quarantineUnits ?? 0}</strong>
              </div>
            </div>
          </div>
        </div>

        {notice.text && (
          <div className={`notice ${notice.type === 'error' ? 'error' : 'success'}`}>
            {notice.text}
          </div>
        )}

        <div className="card search-card">
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
            <h2 style={{ margin: 0 }}>Blood Group &times; Component Availability Matrix</h2>
            {onJumpTab && (
              <button
                type="button"
                className="btn outline btn-sm"
                onClick={() => onJumpTab('inventory')}
              >
                Open Full Inventory
              </button>
            )}
          </div>

          <div className="table-wrap" style={{ overflowX: 'visible' }}>
            <table style={{ width: '100%', tableLayout: 'fixed' }}>
              <thead>
                <tr>
                  <th style={{ width: '7.5%', padding: '8px 4px', whiteSpace: 'normal', lineHeight: 1.2 }}>
                    Blood Group
                  </th>
                  {COMPONENT_COLUMNS.map(col => (
                    <th
                      key={col.key}
                      style={{
                        textAlign: 'center',
                        padding: '8px 3px',
                        fontSize: 9.5,
                        whiteSpace: 'normal',
                        lineHeight: 1.2,
                        wordBreak: 'break-word'
                      }}
                    >
                      {col.label}
                    </th>
                  ))}
                  <th
                    style={{
                      width: '8%',
                      textAlign: 'center',
                      padding: '8px 4px',
                      fontSize: 9.5,
                      whiteSpace: 'normal',
                      lineHeight: 1.2
                    }}
                  >
                    Total Available
                  </th>
                </tr>
              </thead>
              <tbody>
                {matrix.length === 0 ? (
                  <tr>
                    <td colSpan={COMPONENT_COLUMNS.length + 2} style={{ textAlign: 'center', color: '#64748b' }}>
                      No blood inventory units recorded yet.
                    </td>
                  </tr>
                ) : (
                  matrix.map(row => (
                    <tr key={row.bloodGroup}>
                      <td style={{ padding: '8px 4px' }}>
                        <span
                          className="pill"
                          style={{ background: '#fee2e2', color: '#991b1b', fontWeight: 700 }}
                        >
                          {row.bloodGroup}
                        </span>
                      </td>
                      {COMPONENT_COLUMNS.map(col => {
                        const count = row.byComponent?.[col.key] ?? 0;
                        const style =
                          count === 0
                            ? { color: '#94a3b8', fontWeight: 500 }
                            : count <= 2
                              ? { color: '#b45309', fontWeight: 700, background: '#fffbeb' }
                              : { color: '#166534', fontWeight: 700, background: '#f0fdf4' };
                        return (
                          <td key={col.key} style={{ textAlign: 'center', padding: '8px 3px', ...style }}>
                            {count}
                          </td>
                        );
                      })}
                      <td style={{ textAlign: 'center', padding: '8px 4px', fontWeight: 700 }}>
                        {row.totalAvailable ?? 0}
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="old-reg-stack">
      <div className="card search-card">
        <div
          style={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            gap: 12,
            flexWrap: 'wrap',
            marginBottom: 14
          }}
        >
          <div className="section-title" style={{ margin: 0 }}>
            <div className="section-icon" style={{ background: '#fee2e2', color: '#b91c1c' }}>
              <Archive size={18} />
            </div>
            <div>
              <h2>5. Blood Inventory</h2>
              <p>Search component bags by barcode, storage equipment, expiry window, and reservation details.</p>
            </div>
          </div>

          <button type="button" className="btn outline btn-sm" onClick={loadData} disabled={loading}>
            <RefreshCw size={14} /> Refresh
          </button>
        </div>

        <form
          onSubmit={e => {
            e.preventDefault();
            loadData();
          }}
          className="form-grid"
          style={{ marginBottom: 14 }}
        >
          <div className="field">
            <label>Component Bag Barcode / Centre</label>
            <input
              value={query}
              onChange={e => setQuery(e.target.value)}
              placeholder="Scan or type Bag No, Donation ID..."
            />
          </div>
          <div className="field">
            <label>Blood Group</label>
            <select value={bloodGroupFilter} onChange={e => setBloodGroupFilter(e.target.value)}>
              <option value="">All Blood Groups</option>
              {BLOOD_GROUPS.map(bg => (
                <option key={bg} value={bg}>
                  {bg}
                </option>
              ))}
            </select>
          </div>
          <div className="field">
            <label>Component Type</label>
            <select value={componentFilter} onChange={e => setComponentFilter(e.target.value)}>
              <option value="ALL">All Components</option>
              {COMPONENT_COLUMNS.map(col => (
                <option key={col.key} value={col.key}>
                  {col.label}
                </option>
              ))}
            </select>
          </div>
          <div className="field">
            <label>Stock Status</label>
            <select value={statusFilter} onChange={e => setStatusFilter(e.target.value)}>
              <option value="ALL">All Statuses</option>
              <option value="AVAILABLE">AVAILABLE</option>
              <option value="RESERVED">RESERVED</option>
              <option value="ISSUED">ISSUED</option>
              <option value="QUARANTINE">QUARANTINE</option>
              <option value="EXPIRED">EXPIRED</option>
              <option value="DISCARDED">DISCARDED</option>
            </select>
          </div>
          <div className="field" style={{ display: 'flex', alignItems: 'flex-end' }}>
            <button type="submit" className="btn primary" disabled={loading}>
              Search Inventory
            </button>
          </div>
        </form>

        {notice.text && (
          <div className={`notice ${notice.type === 'error' ? 'error' : 'success'}`} style={{ marginBottom: 12 }}>
            {notice.text}
          </div>
        )}

        {statusEditUnit && (
          <form
            onSubmit={handleStatusSave}
            className="card"
            style={{ background: '#f8fafc', border: '1px solid #cbd5e1', padding: 14, marginBottom: 14 }}
          >
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
              <strong>
                Update Stock Status: {statusEditUnit.componentBagNumber} ({statusEditUnit.bloodGroup}{' '}
                {statusEditUnit.componentType})
              </strong>
              <button
                type="button"
                className="btn outline btn-sm"
                onClick={() => setStatusEditUnit(null)}
              >
                Cancel
              </button>
            </div>
            <div className="form-grid">
              <div className="field">
                <label>New Stock Status</label>
                <select value={nextStatus} onChange={e => setNextStatus(e.target.value)}>
                  <option value="QUARANTINE">QUARANTINE</option>
                  <option value="DISCARDED">DISCARDED</option>
                  <option value="EXPIRED">EXPIRED</option>
                  <option value="AVAILABLE">AVAILABLE (Release from Quarantine)</option>
                </select>
              </div>
              <div className="field" style={{ gridColumn: 'span 2' }}>
                <label>Reason / Remarks</label>
                <input
                  value={discardReason}
                  onChange={e => setDiscardReason(e.target.value)}
                  placeholder="Expiry, temperature excursion, clotted bag, authorized release..."
                />
              </div>
              <div className="field" style={{ display: 'flex', alignItems: 'flex-end' }}>
                <button type="submit" className="btn primary" disabled={savingStatus}>
                  {savingStatus ? 'Saving...' : 'Update Unit'}
                </button>
              </div>
            </div>
          </form>
        )}

        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Component Bag No</th>
                <th>Donation ID</th>
                <th>Group</th>
                <th>Component</th>
                <th>Vol (mL)</th>
                <th>Collection</th>
                <th>Expiry</th>
                <th>Storage Location</th>
                <th>Status / Reservation</th>
                {canManageInventory && <th>Actions</th>}
              </tr>
            </thead>
            <tbody>
              {inventory.length === 0 ? (
                <tr>
                  <td colSpan={canManageInventory ? 10 : 9} style={{ textAlign: 'center', color: '#64748b' }}>
                    No inventory units match the selected filters.
                  </td>
                </tr>
              ) : (
                inventory.map(u => {
                  const badge = STOCK_BADGE_STYLE[u.stockStatus] || { background: '#f1f5f9', color: '#334155' };
                  return (
                    <tr key={u.id}>
                      <td>
                        <strong>{u.componentBagNumber}</strong>
                        <div style={{ fontSize: 12, color: '#64748b' }}>Parent: {u.parentBagNumber || '—'}</div>
                      </td>
                      <td>{u.donationCode || '—'}</td>
                      <td>
                        <span className="pill" style={{ background: '#fee2e2', color: '#991b1b', fontWeight: 700 }}>
                          {u.bloodGroup}
                        </span>
                      </td>
                      <td>{u.componentType}</td>
                      <td>{u.volumeMl ?? '—'}</td>
                      <td>{fmtDateTime(u.collectionDateTime)}</td>
                      <td>
                        <div>{fmtDateTime(u.expiryDateTime)}</div>
                        {u.nearExpiry && (
                          <span className="pill" style={{ background: '#fef9c3', color: '#a16207', fontSize: 11 }}>
                            Near Expiry
                          </span>
                        )}
                      </td>
                      <td>
                        <div>{u.storageCentre || 'Main Hospital'}</div>
                        <div style={{ fontSize: 12, color: '#64748b' }}>
                          {u.storageEquipment || '—'} {u.shelfPosition ? `(${u.shelfPosition})` : ''}
                        </div>
                      </td>
                      <td>
                        <span className="pill" style={badge}>
                          {u.stockStatus}
                        </span>
                        {u.reservedRequestCode && (
                          <div style={{ fontSize: 12, color: '#1d4ed8', marginTop: 2 }}>
                            Req: {u.reservedRequestCode}
                          </div>
                        )}
                        {u.discardReason && (
                          <div style={{ fontSize: 11, color: '#64748b', marginTop: 2 }}>{u.discardReason}</div>
                        )}
                      </td>
                      {canManageInventory && (
                        <td>
                          {u.stockStatus !== 'ISSUED' && u.stockStatus !== 'DISCARDED' ? (
                            <button
                              type="button"
                              className="btn outline btn-sm"
                              onClick={() => {
                                setStatusEditUnit(u);
                                setNextStatus(u.stockStatus === 'QUARANTINE' ? 'AVAILABLE' : 'QUARANTINE');
                                setDiscardReason(u.discardReason || '');
                              }}
                            >
                              Update
                            </button>
                          ) : (
                            <span style={{ color: '#94a3b8', fontSize: 12 }}>—</span>
                          )}
                        </td>
                      )}
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
