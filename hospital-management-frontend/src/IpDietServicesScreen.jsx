import React, { useEffect, useState } from 'react';
import { CheckCircle2, ClipboardList, PlusCircle, Utensils } from 'lucide-react';
import { useAuth } from './AuthContext';
import {
  acknowledgeDietOrder,
  createIpDietOrder,
  createIpServiceOrder,
  getBillingServices,
  getIpDietOrders,
  getIpServiceOrders,
  getIpWardMeals,
  searchIpAdmissions,
  updateIpDietOrderStatus,
  updateIpMealStatus,
  updateIpServiceOrderStatus
} from './api';
import IpPatientPicker from './IpPatientPicker';
import PaginationBar, { usePagination } from './PaginationBar';
import PatientSafetyBanner from './PatientSafetyBanner';
import { extractErrorMessage } from './opUtils';

const DIET_TYPES = [
  'NORMAL',
  'SOFT',
  'LIQUID',
  'DIABETIC',
  'RENAL',
  'LOW_SALT',
  'HIGH_PROTEIN',
  'NPO',
  'RT_FEED'
];
const MEAL_SLOTS = ['BREAKFAST', 'LUNCH', 'EVENING_SNACK', 'DINNER'];

export default function IpDietServicesScreen({
  wardName = '',
  preselectedIpid = '',
  nursingMode = false,
  embedded = false,
  servicesOnly = false
} = {}) {
  const { hasAnyPermission, hasPermission } = useAuth();
  const canEditDietOrServices = hasAnyPermission('IP_DIET_SERVICES', 'NURSING_CARE', 'DOCTOR_ORDERS');
  const canCreateDiet = hasAnyPermission('IP_DIET_SERVICES', 'DOCTOR_ORDERS') && !nursingMode;
  const canAckDiet = hasPermission('NURSING_CARE');

  const [subTab, setSubTab] = useState(servicesOnly ? 'services' : 'diet');
  const [admitted, setAdmitted] = useState([]);
  const [dietOrders, setDietOrders] = useState([]);
  const [meals, setMeals] = useState([]);
  const [mealDate, setMealDate] = useState(() => new Date().toISOString().slice(0, 10));
  const [mealSlot, setMealSlot] = useState('LUNCH');
  const [wardFilter, setWardFilter] = useState(wardName || '');

  const [servicesMaster, setServicesMaster] = useState([]);
  const [serviceOrders, setServiceOrders] = useState([]);
  const [notice, setNotice] = useState('');
  const [isError, setIsError] = useState(false);
  const [busy, setBusy] = useState(false);
  const matchesPreselected = item => !embedded || !preselectedIpid || item.ipid === preselectedIpid;
  const activeDietOrders = dietOrders.filter(d => d.status === 'ACTIVE' && matchesPreselected(d));
  const filteredMeals = meals.filter(matchesPreselected);
  const filteredServiceOrders = serviceOrders.filter(matchesPreselected);
  const mealsPag = usePagination(filteredMeals, 10);
  const activeDietsPag = usePagination(activeDietOrders, 10);
  const serviceOrdersPag = usePagination(filteredServiceOrders, 10);

  const [dietForm, setDietForm] = useState({
    ipid: preselectedIpid || '',
    dietType: 'NORMAL',
    npo: false,
    allergiesAndRestrictions: '',
    caloriesTarget: '',
    instructions: ''
  });

  const [srvForm, setSrvForm] = useState({
    ipid: preselectedIpid || '',
    serviceId: '',
    serviceName: '',
    quantity: 1,
    priority: 'ROUTINE',
    postToBilling: true,
    notes: ''
  });

  useEffect(() => {
    setWardFilter(wardName || '');
  }, [wardName]);

  useEffect(() => {
    if (servicesOnly) {
      setSubTab('services');
    }
  }, [servicesOnly]);

  useEffect(() => {
    if (preselectedIpid) {
      setDietForm(f => ({ ...f, ipid: preselectedIpid }));
      setSrvForm(f => ({ ...f, ipid: preselectedIpid }));
    }
  }, [preselectedIpid]);

  const loadAll = async () => {
    const [admRes, dietRes, srvMasterRes, srvOrdRes, mealRes] = await Promise.allSettled([
      searchIpAdmissions('', 'ADMITTED'),
      getIpDietOrders({ wardName: wardFilter || undefined, status: 'ALL' }),
      getBillingServices({ active: true, size: 200 }),
      getIpServiceOrders({ wardName: wardFilter || undefined, status: 'ALL' }),
      getIpWardMeals({ mealDate, mealSlot, wardName: wardFilter || undefined })
    ]);

    if (admRes.status === 'fulfilled') {
      setAdmitted(admRes.value.data || []);
    }
    if (dietRes.status === 'fulfilled') {
      setDietOrders(dietRes.value.data || []);
    }
    if (srvMasterRes.status === 'fulfilled') {
      const srvData = srvMasterRes.value.data;
      setServicesMaster(
        srvData?.content || srvData?.items || (Array.isArray(srvData) ? srvData : [])
      );
    }
    if (srvOrdRes.status === 'fulfilled') {
      setServiceOrders(srvOrdRes.value.data || []);
    }
    if (mealRes.status === 'fulfilled') {
      setMeals(mealRes.value.data || []);
    } else if (mealRes.reason?.response?.status !== 403) {
      setMeals([]);
    }

    const coreFailure = [admRes, srvMasterRes, srvOrdRes].find(r => r.status === 'rejected');
    if (coreFailure) {
      setIsError(true);
      setNotice(extractErrorMessage(coreFailure.reason, 'Failed to load Diet & Services data.'));
    }
  };

  useEffect(() => {
    loadAll();
  }, [mealDate, mealSlot, wardFilter]);

  const handleSaveDiet = async e => {
    e.preventDefault();
    setBusy(true);
    setNotice('');
    setIsError(false);
    try {
      const { data } = await createIpDietOrder({
        ...dietForm,
        caloriesTarget: dietForm.caloriesTarget ? Number(dietForm.caloriesTarget) : null
      });
      setNotice(`Saved diet order ${data.dietCode} (${data.npo ? 'NPO' : data.dietType}).`);
      setDietForm(f => ({
        ...f,
        allergiesAndRestrictions: '',
        instructions: ''
      }));
      loadAll();
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to create diet order.'));
    } finally {
      setBusy(false);
    }
  };

  const handleAckDiet = async dietId => {
    setNotice('');
    setIsError(false);
    try {
      const { data } = await acknowledgeDietOrder(dietId);
      setNotice(`Acknowledged diet order ${data.dietCode} for ${data.patientName || data.ipid}.`);
      loadAll();
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to acknowledge diet order.'));
    }
  };

  const handleMealStatus = async (mealId, nextStatus, intakePercent = null, toleranceNotes = null) => {
    setNotice('');
    setIsError(false);
    try {
      await updateIpMealStatus(mealId, nextStatus, '', intakePercent, toleranceNotes);
      setNotice(
        intakePercent
          ? `Recorded meal intake ${intakePercent === 'REFUSED' ? 'REFUSED' : `${intakePercent}%`}.`
          : `Meal status updated to ${nextStatus}.`
      );
      loadAll();
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to update meal status.'));
    }
  };

  const handleCreateServiceOrder = async e => {
    e.preventDefault();
    setBusy(true);
    setNotice('');
    setIsError(false);
    try {
      const { data } = await createIpServiceOrder({
        ...srvForm,
        serviceId: srvForm.serviceId ? Number(srvForm.serviceId) : null,
        quantity: Number(srvForm.quantity) || 1
      });
      setNotice(`Ordered ward service ${data.orderCode} (${data.serviceName}).`);
      setSrvForm(f => ({ ...f, serviceId: '', serviceName: '', quantity: 1, notes: '' }));
      loadAll();
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to order service.'));
    } finally {
      setBusy(false);
    }
  };

  const handleServiceStatus = async (id, status) => {
    setNotice('');
    setIsError(false);
    try {
      const { data } = await updateIpServiceOrderStatus(id, status);
      setNotice(
        status === 'COMPLETED' && data.billedChargeId
          ? `Completed ${data.orderCode} and posted IP charge #${data.billedChargeId}.`
          : `Updated service order ${data.orderCode} to ${status}.`
      );
      loadAll();
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to update service order.'));
    }
  };

  const uniqueWards = [...new Set(admitted.map(a => a.wardName).filter(Boolean))].sort();
  const activeAdmission = admitted.find(a => a.ipid === (dietForm.ipid || srvForm.ipid || preselectedIpid)) || null;

  return (
    <div className="old-reg-stack">
      {!embedded && activeAdmission && <PatientSafetyBanner admission={activeAdmission} />}
      {!servicesOnly && (
        <div className="tabs" style={{ marginBottom: 12 }}>
          <button
            type="button"
            className={subTab === 'diet' ? 'selected' : ''}
            onClick={() => setSubTab('diet')}
          >
            <Utensils size={15} /> Diet Orders &amp; Meal Sheet
          </button>
          <button
            type="button"
            className={subTab === 'services' ? 'selected' : ''}
            onClick={() => setSubTab('services')}
          >
            <ClipboardList size={15} /> Ward Services &amp; Procedures
          </button>
          <div className="field" style={{ marginLeft: 'auto', minWidth: 180, maxWidth: 220 }}>
            <select
              value={wardFilter}
              onChange={e => setWardFilter(e.target.value)}
            >
              <option value="">All Wards</option>
              {uniqueWards.map(w => (
                <option key={w} value={w}>
                  {w}
                </option>
              ))}
            </select>
          </div>
        </div>
      )}

      {notice && <div className={`notice ${isError ? 'error' : 'success'}`}>{notice}</div>}

      {subTab === 'diet' && (
        <>
          {canCreateDiet && (
            <form className="card form-card" onSubmit={handleSaveDiet}>
              <div className="section-title" style={{ marginTop: 0 }}>
                <div className="section-icon">
                  <Utensils size={18} />
                </div>
                <div>
                  <h2>Prescribe Patient Diet Order</h2>
                  <p>
                    Assign nutritional diet or NPO (Nil By Mouth). Saving a new order replaces any
                    prior active diet for that inpatient.
                  </p>
                </div>
              </div>

              {!embedded && (
                <div className="field" style={{ marginBottom: 14 }}>
                  <label>Admitted Patient * (Department Filter + Search by Name / IPID / Bed)</label>
                  <IpPatientPicker
                    patients={admitted}
                    selectedIpid={dietForm.ipid}
                    onSelect={p => setDietForm(f => ({ ...f, ipid: p ? p.ipid : '' }))}
                  />
                </div>
              )}

              <div className="four-col-grid">
                <div className="field">
                  <label>Diet Type *</label>
                  <select
                    value={dietForm.dietType}
                    onChange={e =>
                      setDietForm(f => ({
                        ...f,
                        dietType: e.target.value,
                        npo: e.target.value === 'NPO' ? true : f.npo
                      }))
                    }
                  >
                    {DIET_TYPES.map(dt => (
                      <option key={dt} value={dt}>
                        {dt}
                      </option>
                    ))}
                  </select>
                </div>
                {!servicesOnly && (
                  <div className="field">
                    <label>Calories Target (kcal)</label>
                    <input
                      type="number"
                      min="0"
                      value={dietForm.caloriesTarget}
                      onChange={e => setDietForm(f => ({ ...f, caloriesTarget: e.target.value }))}
                      placeholder="e.g., 1800"
                    />
                  </div>
                )}
                <div className="field" style={{ justifyContent: 'flex-end' }}>
                  <label className="check-pill" style={{ paddingBottom: 8 }}>
                    <input
                      type="checkbox"
                      checked={dietForm.npo || dietForm.dietType === 'NPO'}
                      onChange={e => setDietForm(f => ({ ...f, npo: e.target.checked }))}
                    />
                    <span style={{ color: '#dc2626', fontWeight: 700 }}>
                      NPO (Nil By Mouth Alert)
                    </span>
                  </label>
                </div>
              </div>

              <div className="form-grid" style={{ marginBottom: 14 }}>
                <div className="field">
                  <label>Food Allergies / Restrictions</label>
                  <input
                    value={dietForm.allergiesAndRestrictions}
                    onChange={e =>
                      setDietForm(f => ({ ...f, allergiesAndRestrictions: e.target.value }))
                    }
                    placeholder="No added salt, no dairy, peanut allergy..."
                  />
                </div>
                <div className="field">
                  <label>Kitchen / Nursing Instructions</label>
                  <input
                    value={dietForm.instructions}
                    onChange={e => setDietForm(f => ({ ...f, instructions: e.target.value }))}
                    placeholder="Feed every 2 hrs / elevate head end..."
                  />
                </div>
              </div>

              <div className="actions">
                <button type="submit" className="btn primary" disabled={busy || !dietForm.ipid}>
                  <PlusCircle size={15} /> Save Diet Order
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
              <h2 style={{ margin: 0 }}>Ward Meal Sheet ({filteredMeals.length})</h2>
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'end' }}>
                <div className="field" style={{ minWidth: 145 }}>
                  <input
                    type="date"
                    value={mealDate}
                    onChange={e => setMealDate(e.target.value)}
                  />
                </div>
                <div className="field" style={{ minWidth: 130 }}>
                  <select value={mealSlot} onChange={e => setMealSlot(e.target.value)}>
                    {MEAL_SLOTS.map(ms => (
                      <option key={ms} value={ms}>
                        {ms}
                      </option>
                    ))}
                  </select>
                </div>
              </div>
            </div>

            <div className="table-wrap">
              <table className="data-table fit-page-table">
                <thead>
                  <tr>
                    <th style={{ width: '14%' }}>Ward / Bed</th>
                    <th style={{ width: '18%' }}>Patient</th>
                    <th style={{ width: '14%' }}>Active Diet</th>
                    <th style={{ width: '20%' }}>Restrictions</th>
                    <th style={{ width: '11%' }}>Status</th>
                    <th style={{ width: '23%' }}>Actions &amp; Intake %</th>
                  </tr>
                </thead>
                <tbody>
                  {filteredMeals.length === 0 ? (
                    <tr>
                      <td colSpan={6} className="empty">
                        No active diet orders for admitted patients on this ward.
                      </td>
                    </tr>
                  ) : (
                    mealsPag.pagedItems.map(m => (
                      <tr key={m.id}>
                        <td>
                          <b>{m.bedNumber}</b>
                          <small style={{ display: 'block' }}>{m.wardName}</small>
                        </td>
                        <td>
                          <b>{m.patientName}</b>
                          <small style={{ display: 'block' }}>{m.ipid}</small>
                        </td>
                        <td>
                          {m.npo ? (
                            <span className="pill red" style={{ fontWeight: 700 }}>
                              NPO · NIL BY MOUTH
                            </span>
                          ) : (
                            <b>{m.dietType}</b>
                          )}
                        </td>
                        <td>{m.allergiesAndRestrictions || '-'}</td>
                        <td>
                          <span
                            className={`pill ${
                              m.deliveryStatus === 'SERVED'
                                ? 'green'
                                : m.deliveryStatus === 'HELD'
                                  ? 'red'
                                  : ''
                            }`}
                          >
                            {m.deliveryStatus}
                          </span>
                        </td>
                        <td>
                          {canEditDietOrServices && !m.npo && (
                            <div className="row-actions" style={{ gap: 6, flexWrap: 'wrap', alignItems: 'center' }}>
                              {m.deliveryStatus === 'ORDERED' && (
                                <button
                                  type="button"
                                  className="btn outline btn-sm"
                                  onClick={() => handleMealStatus(m.id, 'PREPARED')}
                                >
                                  Prepared
                                </button>
                              )}
                              {m.deliveryStatus !== 'SERVED' && (
                                <button
                                  type="button"
                                  className="btn primary btn-sm"
                                  onClick={() => handleMealStatus(m.id, 'SERVED', m.intakePercent || '100')}
                                >
                                  <CheckCircle2 size={13} /> Served
                                </button>
                              )}
                              <select
                                value={m.intakePercent || ''}
                                onChange={e =>
                                  handleMealStatus(
                                    m.id,
                                    m.deliveryStatus === 'ORDERED' ? 'SERVED' : m.deliveryStatus,
                                    e.target.value || null,
                                    m.toleranceNotes || null
                                  )
                                }
                                style={{ maxWidth: 115, padding: '4px 6px', fontSize: 12 }}
                                title="Meal Intake % Consumed"
                              >
                                <option value="">Intake %</option>
                                <option value="100">100%</option>
                                <option value="75">75%</option>
                                <option value="50">50%</option>
                                <option value="25">25%</option>
                                <option value="0">0%</option>
                                <option value="REFUSED">REFUSED</option>
                              </select>
                            </div>
                          )}
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
            <PaginationBar {...mealsPag.paginationProps} />

            {activeDietOrders.length > 0 && (
              <div style={{ marginTop: 16 }}>
                <strong style={{ fontSize: 13 }}>Active Diet Prescriptions ({activeDietOrders.length})</strong>
                <div className="table-wrap" style={{ marginTop: 6 }}>
                  <table className="data-table fit-page-table">
                    <thead>
                      <tr>
                        <th style={{ width: '13%' }}>Code</th>
                        <th style={{ width: '18%' }}>Patient / Bed</th>
                        <th style={{ width: '15%' }}>Diet &amp; Calories</th>
                        <th style={{ width: '28%' }}>Allergies &amp; Instructions</th>
                        <th style={{ width: '11%' }}>Nurse Ack</th>
                        <th style={{ width: '15%' }}>Actions</th>
                      </tr>
                    </thead>
                    <tbody>
                      {activeDietsPag.pagedItems.map(d => (
                          <tr key={d.id} style={!d.nurseAcknowledged ? { background: '#fffbeb' } : undefined}>
                            <td>{d.dietCode}</td>
                            <td>
                              <b>{d.patientName}</b>
                              <small style={{ display: 'block' }}>{d.ipid} · {d.wardName}/{d.bedNumber}</small>
                            </td>
                            <td>
                              {d.npo ? <span className="pill red" style={{ fontWeight: 700 }}>NPO · NIL BY MOUTH</span> : <b>{d.dietType}</b>}
                              {d.caloriesTarget ? <small style={{ display: 'block' }}>{d.caloriesTarget} kcal/day</small> : null}
                            </td>
                            <td>
                              {d.allergiesAndRestrictions && (
                                <div style={{ color: '#b91c1c', fontWeight: 600 }}>Allergies: {d.allergiesAndRestrictions}</div>
                              )}
                              <small>{d.instructions || '-'}</small>
                            </td>
                            <td>
                              {d.nurseAcknowledged ? (
                                <span className="pill green">Ack: {d.acknowledgedByNurse}</span>
                              ) : (
                                <span className="pill amber">Pending Ack</span>
                              )}
                            </td>
                            <td>
                              <div className="row-actions" style={{ gap: 6 }}>
                                {canAckDiet && !d.nurseAcknowledged && (
                                  <button
                                    type="button"
                                    className="btn primary btn-sm"
                                    onClick={() => handleAckDiet(d.id)}
                                  >
                                    <CheckCircle2 size={13} /> Acknowledge Diet
                                  </button>
                                )}
                                {canCreateDiet && (
                                  <button
                                    type="button"
                                    className="btn outline btn-sm"
                                    onClick={() =>
                                      updateIpDietOrderStatus(d.id, 'STOPPED').then(loadAll)
                                    }
                                  >
                                    Stop
                                  </button>
                                )}
                              </div>
                            </td>
                          </tr>
                        ))}
                    </tbody>
                  </table>
                </div>
                <PaginationBar {...activeDietsPag.paginationProps} />
              </div>
            )}
          </div>
        </>
      )}

      {subTab === 'services' && (
        <>
          {canEditDietOrServices && (
            <form className="card form-card" onSubmit={handleCreateServiceOrder}>
              <div className="section-title" style={{ marginTop: 0 }}>
                <div className="section-icon">
                  <ClipboardList size={18} />
                </div>
                <div>
                  <h2>Order Ward Service / Bedside Procedure</h2>
                  <p>
                    Order services from Service Master (e.g. Dressing, Physiotherapy, Oxygen, ECG)
                    with optional auto-posting to IP Billing on completion.
                  </p>
                </div>
              </div>

              {!embedded && (
                <div className="field" style={{ marginBottom: 14 }}>
                  <label>Admitted Patient * (Department Filter + Search by Name / IPID / Bed)</label>
                  <IpPatientPicker
                    patients={admitted}
                    selectedIpid={srvForm.ipid}
                    onSelect={p => setSrvForm(f => ({ ...f, ipid: p ? p.ipid : '' }))}
                  />
                </div>
              )}

              <div className="four-col-grid">
                <div className="field">
                  <label>Catalogue Service</label>
                  <select
                    value={srvForm.serviceId}
                    onChange={e => {
                      const found = servicesMaster.find(s => String(s.id) === e.target.value);
                      setSrvForm(f => ({
                        ...f,
                        serviceId: e.target.value,
                        serviceName: found ? found.name : f.serviceName
                      }));
                    }}
                  >
                    <option value="">-- Select from Tariff Master (or type custom) --</option>
                    {servicesMaster.map(s => (
                      <option key={s.id} value={s.id}>
                        {s.code} · {s.name} (₹{s.ipGeneralRate ?? 0})
                      </option>
                    ))}
                  </select>
                </div>
                <div className="field">
                  <label>Service Name *</label>
                  <input
                    required
                    value={srvForm.serviceName}
                    onChange={e => setSrvForm(f => ({ ...f, serviceName: e.target.value }))}
                    placeholder="e.g., Nebulization / Dressing"
                  />
                </div>
                <div className="field">
                  <label>Qty &amp; Priority</label>
                  <div style={{ display: 'flex', gap: 6 }}>
                    <input
                      type="number"
                      min="1"
                      value={srvForm.quantity}
                      onChange={e => setSrvForm(f => ({ ...f, quantity: e.target.value }))}
                      style={{ width: 70 }}
                    />
                    <select
                      value={srvForm.priority}
                      onChange={e => setSrvForm(f => ({ ...f, priority: e.target.value }))}
                    >
                      <option value="ROUTINE">ROUTINE</option>
                      <option value="URGENT">URGENT</option>
                      <option value="STAT">STAT</option>
                    </select>
                  </div>
                </div>
              </div>

              <div className="form-grid" style={{ marginBottom: 14 }}>
                <div className="field">
                  <label>Notes</label>
                  <input
                    value={srvForm.notes}
                    onChange={e => setSrvForm(f => ({ ...f, notes: e.target.value }))}
                    placeholder="Instructions for ward nurse or technician"
                  />
                </div>
                {!servicesOnly && (
                  <div className="field">
                    <label>Calories Target (kcal)</label>
                    <input
                      type="number"
                      min="0"
                      value={dietForm.caloriesTarget}
                      onChange={e => setDietForm(f => ({ ...f, caloriesTarget: e.target.value }))}
                      placeholder="e.g., 1800"
                    />
                  </div>
                )}
                <div className="field" style={{ justifyContent: 'flex-end' }}>
                  <label className="check-pill" style={{ paddingBottom: 8 }}>
                    <input
                      type="checkbox"
                      checked={srvForm.postToBilling}
                      onChange={e =>
                        setSrvForm(f => ({ ...f, postToBilling: e.target.checked }))
                      }
                    />
                    <span>Auto-post charge to IP Billing Ledger upon completion</span>
                  </label>
                </div>
              </div>

              <div className="actions">
                <button type="submit" className="btn primary" disabled={busy || !srvForm.ipid}>
                  <PlusCircle size={15} /> Create Service Order
                </button>
              </div>
            </form>
          )}

          <div className="card search-card">
            <h2 style={{ marginTop: 0 }}>Ward Service Requisitions ({filteredServiceOrders.length})</h2>
            <div className="table-wrap">
              <table className="data-table fit-page-table">
                <thead>
                  <tr>
                    <th style={{ width: '13%' }}>Order #</th>
                    <th style={{ width: '17%' }}>Patient / Bed</th>
                    <th style={{ width: '23%' }}>Service</th>
                    <th style={{ width: '12%' }}>Qty × Rate</th>
                    <th style={{ width: '12%' }}>Billing</th>
                    <th style={{ width: '10%' }}>Status</th>
                    <th style={{ width: '13%' }}>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {filteredServiceOrders.length === 0 ? (
                    <tr>
                      <td colSpan={7} className="empty">
                        No service orders found.
                      </td>
                    </tr>
                  ) : (
                    serviceOrdersPag.pagedItems.map(s => (
                      <tr key={s.id}>
                        <td>
                          <b>{s.orderCode}</b>
                          <small style={{ display: 'block' }}>{s.priority}</small>
                        </td>
                        <td>
                          {s.patientName}
                          <small style={{ display: 'block' }}>
                            {s.ipid} · {s.wardName}/{s.bedNumber}
                          </small>
                        </td>
                        <td>
                          <b>{s.serviceName}</b>
                          {s.notes && <small style={{ display: 'block' }}>{s.notes}</small>}
                        </td>
                        <td>
                          {s.quantity} × ₹{s.estimatedRate}
                        </td>
                        <td>
                          {s.billedChargeId ? (
                            <span className="pill green">Posted (#{s.billedChargeId})</span>
                          ) : s.postToBilling ? (
                            'Pending completion'
                          ) : (
                            'Clinical only'
                          )}
                        </td>
                        <td>
                          <span className={`pill ${s.status === 'COMPLETED' ? 'green' : ''}`}>
                            {s.status}
                          </span>
                        </td>
                        <td>
                          {canEditDietOrServices &&
                            (s.status === 'ORDERED' || s.status === 'IN_PROGRESS') && (
                              <div className="row-actions">
                                {s.status === 'ORDERED' && (
                                  <button
                                    type="button"
                                    className="btn outline btn-sm"
                                    onClick={() => handleServiceStatus(s.id, 'IN_PROGRESS')}
                                  >
                                    Start
                                  </button>
                                )}
                                <button
                                  type="button"
                                  className="btn primary btn-sm"
                                  onClick={() => handleServiceStatus(s.id, 'COMPLETED')}
                                >
                                  Complete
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
            <PaginationBar {...serviceOrdersPag.paginationProps} />
          </div>
        </>
      )}
    </div>
  );
}
