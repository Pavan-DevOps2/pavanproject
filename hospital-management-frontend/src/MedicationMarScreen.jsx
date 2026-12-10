import React, { useEffect, useState } from 'react';
import { CheckCircle2, PauseCircle, Pill, PlusCircle } from 'lucide-react';
import { useAuth } from './AuthContext';
import {
  createMedicationOrder,
  getMarSchedule,
  getMedicationOrders,
  recordMarAction,
  recordPrnDose,
  searchIpAdmissions,
  updateMedicationOrderStatus
} from './api';
import IpPatientPicker from './IpPatientPicker';
import PaginationBar, { usePagination } from './PaginationBar';
import PatientSafetyBanner from './PatientSafetyBanner';
import {
  MEDICATION_FREQUENCIES,
  MEDICATION_ROUTES,
  normalizeFrequencyOption,
  normalizeRouteOption
} from './clinicalOptions';
import { extractErrorMessage } from './opUtils';

export default function MedicationMarScreen({ wardName, preselectedIpid = '', embedded = false }) {
  const { hasPermission } = useAuth();
  const canMar = hasPermission('NURSING_MAR');

  const [admitted, setAdmitted] = useState([]);
  const [filterIpid, setFilterIpid] = useState(preselectedIpid || '');
  const [marDate, setMarDate] = useState(() => new Date().toISOString().slice(0, 10));
  const [marSlots, setMarSlots] = useState([]);
  const [orders, setOrders] = useState([]);
  const marSlotsPag = usePagination(marSlots, 10);
  const ordersPag = usePagination(orders, 10);
  const [notice, setNotice] = useState('');
  const [isError, setIsError] = useState(false);
  const [busy, setBusy] = useState(false);

  const [form, setForm] = useState({
    ipid: preselectedIpid || '',
    drugName: '',
    dose: '',
    route: 'ORAL',
    frequency: 'BD',
    scheduleTimes: '',
    instructions: ''
  });

  useEffect(() => {
    if (preselectedIpid) {
      setFilterIpid(preselectedIpid);
      setForm(f => ({ ...f, ipid: preselectedIpid }));
    }
  }, [preselectedIpid]);

  const loadData = async () => {
    try {
      const [admRes, marRes, ordRes] = await Promise.all([
        searchIpAdmissions('', 'ADMITTED'),
        getMarSchedule({
          date: marDate,
          ipid: filterIpid || undefined,
          wardName: wardName || undefined
        }),
        getMedicationOrders({
          ipid: filterIpid || undefined,
          wardName: wardName || undefined,
          status: 'ALL'
        })
      ]);
      const admList = (admRes.data || []).filter(a => !wardName || a.wardName === wardName);
      setAdmitted(admList);
      setMarSlots(marRes.data || []);
      setOrders(ordRes.data || []);
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to load Medication MAR data.'));
    }
  };

  useEffect(() => {
    loadData();
  }, [wardName, filterIpid, marDate]);

  const handleCreateOrder = async e => {
    e.preventDefault();
    setBusy(true);
    setNotice('');
    setIsError(false);
    try {
      const { data } = await createMedicationOrder({
        ...form,
        scheduleTimes: form.scheduleTimes || null
      });
      setNotice(`Added medication order ${data.orderCode}: ${data.drugName} ${data.dose}.`);
      setForm(f => ({ ...f, drugName: '', dose: '', scheduleTimes: '', instructions: '' }));
      loadData();
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to add medication order.'));
    } finally {
      setBusy(false);
    }
  };

  const handleMarAction = async (slotId, actionStatus) => {
    setNotice('');
    setIsError(false);
    try {
      await recordMarAction(slotId, actionStatus);
      setNotice(`MAR slot updated to ${actionStatus}.`);
      loadData();
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to record MAR dose.'));
    }
  };

  const handlePrn = async order => {
    setNotice('');
    setIsError(false);
    try {
      await recordPrnDose(order.id, order.dose, 'SOS dose administered');
      setNotice(`Recorded SOS dose for ${order.drugName}.`);
      loadData();
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to record SOS dose.'));
    }
  };

  const activeAdmission = admitted.find(a => a.ipid === (form.ipid || filterIpid)) || null;

  return (
    <div className="old-reg-stack">
      {notice && <div className={`notice ${isError ? 'error' : 'success'}`}>{notice}</div>}
      {!embedded && activeAdmission && <PatientSafetyBanner admission={activeAdmission} />}

      {canMar && (
        <form className="card form-card" onSubmit={handleCreateOrder}>
          <div className="section-title" style={{ marginTop: 0 }}>
            <div className="section-icon">
              <Pill size={18} />
            </div>
            <div>
              <h2>Add Inpatient Medication Order (MAR)</h2>
              <p>Schedule regular doses (OD/BD/TID/QID/HS/STAT) or SOS medications.</p>
            </div>
          </div>

          {!embedded && (
            <div className="field" style={{ marginBottom: 14 }}>
              <label>Admitted Patient * (Department Filter + Search by Name / IPID / Bed)</label>
              <IpPatientPicker
                patients={admitted}
                selectedIpid={form.ipid}
                onSelect={p => setForm(f => ({ ...f, ipid: p ? p.ipid : '' }))}
              />
            </div>
          )}

          <div className="four-col-grid">
            <div className="field">
              <label>Drug Name *</label>
              <input
                required
                value={form.drugName}
                onChange={e => setForm(f => ({ ...f, drugName: e.target.value }))}
                placeholder="e.g., Inj. Ceftriaxone"
              />
            </div>
            <div className="field">
              <label>Dose *</label>
              <input
                required
                value={form.dose}
                onChange={e => setForm(f => ({ ...f, dose: e.target.value }))}
                placeholder="e.g., 1 g / 500 mg"
              />
            </div>
            <div className="field">
              <label>Route &amp; Frequency</label>
              <div style={{ display: 'flex', gap: 6 }}>
                <select
                  value={normalizeRouteOption(form.route)}
                  onChange={e => setForm(f => ({ ...f, route: e.target.value }))}
                >
                  {MEDICATION_ROUTES.map(r => (
                    <option key={r.value} value={r.value}>
                      {r.label}
                    </option>
                  ))}
                </select>
                <select
                  value={normalizeFrequencyOption(form.frequency)}
                  onChange={e => setForm(f => ({ ...f, frequency: e.target.value }))}
                >
                  {MEDICATION_FREQUENCIES.map(fr => (
                    <option key={fr.value} value={fr.value}>
                      {fr.value}
                    </option>
                  ))}
                </select>
              </div>
            </div>
          </div>

          <div className="form-grid" style={{ marginBottom: 14 }}>
            <div className="field">
              <label>Custom Schedule Times (comma-separated, optional)</label>
              <input
                value={form.scheduleTimes}
                onChange={e => setForm(f => ({ ...f, scheduleTimes: e.target.value }))}
                placeholder="Leave blank for defaults (e.g., BD = 08:00,20:00)"
              />
            </div>
            <div className="field">
              <label>Administration Instructions</label>
              <input
                value={form.instructions}
                onChange={e => setForm(f => ({ ...f, instructions: e.target.value }))}
                placeholder="After food / slow IV over 20 mins..."
              />
            </div>
          </div>

          <div className="actions">
            <button type="submit" className="btn primary" disabled={busy || !form.ipid}>
              <PlusCircle size={15} /> Add Medication Order
            </button>
          </div>
        </form>
      )}

      <div className="card search-card">
        <div
          style={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            gap: 10,
            flexWrap: 'wrap',
            marginBottom: 12
          }}
        >
          <h2 style={{ margin: 0 }}>Daily MAR Schedule ({marSlots.length})</h2>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'center', flex: '0 1 560px' }}>
            <div className="field" style={{ minWidth: 155 }}>
              <input
                type="date"
                value={marDate}
                onChange={e => setMarDate(e.target.value)}
              />
            </div>
            {!embedded && (
              <div style={{ flex: 1, minWidth: 280 }}>
                <IpPatientPicker
                  patients={admitted}
                  selectedIpid={filterIpid}
                  onSelect={p => setFilterIpid(p ? p.ipid : '')}
                  placeholder="Click to browse or filter schedule by Name, IPID, or Bed..."
                />
              </div>
            )}
          </div>
        </div>

        <div className="table-wrap">
          <table className="data-table fit-page-table">
            <thead>
              <tr>
                <th style={{ width: '11%' }}>Time Slot</th>
                <th style={{ width: '18%' }}>Bed / Patient</th>
                <th style={{ width: '25%' }}>Medication</th>
                <th style={{ width: '11%' }}>Status</th>
                <th style={{ width: '15%' }}>Administered By</th>
                <th style={{ width: '20%' }}>Actions</th>
              </tr>
            </thead>
            <tbody>
              {marSlots.length === 0 ? (
                <tr>
                  <td colSpan={6} className="empty">
                    No scheduled MAR slots for {marDate}.
                  </td>
                </tr>
              ) : (
                marSlotsPag.pagedItems.map(s => (
                  <tr key={s.id}>
                    <td>
                      <b>{s.scheduledTimeLabel}</b>
                      {s.prn && <span className="pill" style={{ marginLeft: 4 }}>SOS</span>}
                    </td>
                    <td>
                      <b>{s.bedNumber}</b> · {s.patientName}
                      <small style={{ display: 'block' }}>{s.ipid}</small>
                    </td>
                    <td>
                      <b>
                        {s.drugName} ({s.dose})
                      </b>
                      <small style={{ display: 'block', color: '#64748b' }}>
                        {s.route} · {normalizeFrequencyOption(s.frequency)}
                        {s.instructions ? ` · ${s.instructions}` : ''}
                      </small>
                    </td>
                    <td>
                      <span
                        className={`pill ${
                          s.actionStatus === 'GIVEN'
                            ? 'green'
                            : s.actionStatus === 'HELD' || s.actionStatus === 'REFUSED'
                              ? 'amber'
                              : ''
                        }`}
                      >
                        {s.actionStatus}
                      </span>
                    </td>
                    <td>
                      {s.administeredBy ? (
                        <>
                          {s.administeredBy}
                          <small style={{ display: 'block', color: '#64748b' }}>
                            {new Date(s.administeredAt).toLocaleTimeString('en-IN')}
                          </small>
                        </>
                      ) : (
                        '-'
                      )}
                    </td>
                    <td>
                      {canMar && s.actionStatus === 'DUE' && (
                        <div className="row-actions">
                          <button
                            type="button"
                            className="btn primary btn-sm"
                            onClick={() => handleMarAction(s.id, 'GIVEN')}
                          >
                            <CheckCircle2 size={13} /> Give
                          </button>
                          <button
                            type="button"
                            className="btn outline btn-sm"
                            onClick={() => handleMarAction(s.id, 'HELD')}
                          >
                            <PauseCircle size={13} /> Hold
                          </button>
                          <button
                            type="button"
                            className="btn outline btn-sm"
                            onClick={() => handleMarAction(s.id, 'REFUSED')}
                          >
                            Refused
                          </button>
                        </div>
                      )}
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
        <PaginationBar {...marSlotsPag.paginationProps} />

        {orders.length > 0 && (
          <div style={{ marginTop: 18 }}>
            <strong style={{ fontSize: 13 }}>Medication Orders ({orders.length})</strong>
            <div className="table-wrap" style={{ marginTop: 6 }}>
              <table className="data-table fit-page-table">
                <thead>
                  <tr>
                    <th style={{ width: '15%' }}>Order #</th>
                    <th style={{ width: '21%' }}>Patient</th>
                    <th style={{ width: '35%' }}>Drug &amp; Schedule</th>
                    <th style={{ width: '11%' }}>Status</th>
                    <th style={{ width: '18%' }}>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {ordersPag.pagedItems.map(o => (
                    <tr key={o.id}>
                      <td>{o.orderCode}</td>
                      <td>
                        {o.patientName} ({o.bedNumber})
                      </td>
                      <td>
                        <b>{o.drugName}</b> · {o.dose} · {o.route} · {normalizeFrequencyOption(o.frequency)} ({o.scheduleTimes})
                      </td>
                      <td>{o.status}</td>
                      <td>
                        {canMar && o.status === 'ACTIVE' && (
                          <div className="row-actions">
                            {(o.frequency === 'PRN' || o.frequency === 'SOS') && (
                              <button
                                type="button"
                                className="btn primary btn-sm"
                                onClick={() => handlePrn(o)}
                              >
                                Give SOS Dose
                              </button>
                            )}
                            <button
                              type="button"
                              className="btn outline btn-sm"
                              onClick={() =>
                                updateMedicationOrderStatus(o.id, 'DISCONTINUED').then(loadData)
                              }
                            >
                              Discontinue
                            </button>
                          </div>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <PaginationBar {...ordersPag.paginationProps} />
          </div>
        )}
      </div>
    </div>
  );
}
