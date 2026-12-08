import React, { useEffect, useState } from 'react';
import {
  BedDouble,
  CheckCircle2,
  ClipboardList,
  Plus,
  Printer,
  RotateCcw,
  ShieldCheck,
  Trash2
} from 'lucide-react';
import {
  createPharmacySale,
  getPharmacyIpContext,
  getPharmacyMedicines,
  returnPharmacyItems,
  searchIpAdmissions,
  setPharmacyDischargeClearance
} from './api';
import { useAuth } from './AuthContext';
import IpPatientPicker from './IpPatientPicker';
import SuggestionSelectInput from './SuggestionSelectInput';
import { exportPharmacyBillPdf } from './pdfReportUtils';
import { extractErrorMessage, formatMoney, getTodayIso } from './opUtils';

const EMPTY_IP_LINE = () => ({
  medicineId: '',
  medicineLabel: '',
  unitName: 'TAB',
  availableQty: 0,
  quantity: 1,
  unitPrice: 0,
  gstPercent: 5
});

export default function PharmacyIpIssueScreen() {
  const { hasPermission } = useAuth();
  const canDispense = hasPermission('PHARMACY_DISPENSE');

  const [notice, setNotice] = useState(null);
  const [admissions, setAdmissions] = useState([]);
  const [medicines, setMedicines] = useState([]);
  const [selectedIpid, setSelectedIpid] = useState('');
  const [ipContext, setIpContext] = useState(null);
  const [busyContext, setBusyContext] = useState(false);

  const [medicineSearch, setMedicineSearch] = useState('');
  const [lines, setLines] = useState([]);
  const [issueRemarks, setIssueRemarks] = useState('');
  const [issueBusy, setIssueBusy] = useState(false);

  const [returnTarget, setReturnTarget] = useState(null);
  const [returnQtys, setReturnQtys] = useState({});
  const [returnRemarks, setReturnRemarks] = useState('');

  const loadLookups = async () => {
    try {
      const [admRes, medRes] = await Promise.all([
        searchIpAdmissions('', 'ADMITTED'),
        getPharmacyMedicines({ activeOnly: true })
      ]);
      setAdmissions(admRes.data || []);
      setMedicines(medRes.data || []);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load IP patients or medicines.') });
    }
  };

  useEffect(() => {
    loadLookups();
  }, []);

  const loadIpContext = async ipid => {
    if (!ipid) {
      setIpContext(null);
      return;
    }
    setBusyContext(true);
    setNotice(null);
    try {
      const res = await getPharmacyIpContext(ipid);
      setIpContext(res.data);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load IP patient pharmacy context.') });
    } finally {
      setBusyContext(false);
    }
  };

  const handleSelectIp = patient => {
    const ipid = patient?.ipid || '';
    setSelectedIpid(ipid);
    loadIpContext(ipid);
  };

  const addMedLine = med => {
    if (!med) return;
    setLines(prev => [
      ...prev,
      {
        medicineId: med.id,
        itemCode: med.itemCode,
        medicineName: med.name,
        unitName: med.unitName || 'TAB',
        availableQty: med.totalAvailableQty || 0,
        quantity: 1,
        unitPrice: med.defaultSaleRate ?? med.mrp ?? 0,
        gstPercent: med.gstPercent ?? 5
      }
    ]);
  };

  const quickMatchMarDrug = drugName => {
    const q = (drugName || '').trim().toLowerCase();
    const firstWord = q.split(/\s+/)[0] || '';
    const match =
      medicines.find(m => m.name.toLowerCase().includes(q) || (m.genericName || '').toLowerCase().includes(q)) ||
      (firstWord.length >= 3
        ? medicines.find(m => m.name.toLowerCase().includes(firstWord) || (m.genericName || '').toLowerCase().includes(firstWord))
        : null);

    if (!match) {
      setNotice({
        type: 'error',
        text: `No exact catalogue match found for "${drugName}". Pick the medicine manually in the issue table below.`
      });
      return;
    }

    addMedLine(match);
  };

  const submitIpIssue = async e => {
    e.preventDefault();
    if (!ipContext?.ipid) return;
    setNotice(null);
    const valid = lines.filter(l => l.medicineId && Number(l.quantity) > 0);
    if (valid.length === 0) {
      setNotice({ type: 'error', text: 'Select at least one medicine to issue to the inpatient.' });
      return;
    }
    setIssueBusy(true);
    try {
      const res = await createPharmacySale({
        encounterType: 'IP',
        ipid: ipContext.ipid,
        billDate: getTodayIso(),
        remarks: issueRemarks.trim() || `Ward ${ipContext.wardName} / Bed ${ipContext.bedNumber}`,
        items: valid.map(l => ({
          medicineId: Number(l.medicineId),
          batchId: null,
          quantity: Number(l.quantity),
          unitPrice: Number(l.unitPrice),
          gstPercent: Number(l.gstPercent)
        }))
      });
      setNotice({
        type: 'success',
        text: `Issued voucher ${res.data.billNo} (₹${formatMoney(res.data.netAmount)}) and posted charge to IP Billing.`
      });
      setLines([]);
      setMedicineSearch('');
      setIssueRemarks('');
      await Promise.all([loadIpContext(ipContext.ipid), loadLookups()]);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to issue IP pharmacy stock.') });
    } finally {
      setIssueBusy(false);
    }
  };

  const toggleClearance = async nextCleared => {
    if (!ipContext?.ipid) return;
    setNotice(null);
    try {
      const res = await setPharmacyDischargeClearance(ipContext.ipid, nextCleared);
      setIpContext(res.data);
      setNotice({
        type: 'success',
        text: `Pharmacy discharge clearance ${nextCleared ? 'marked CLEARED' : 'revoked'} for ${ipContext.ipid}.`
      });
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Unable to update pharmacy discharge clearance.') });
    }
  };

  const submitReturn = async e => {
    e.preventDefault();
    if (!returnTarget) return;
    const reqItems = Object.entries(returnQtys)
      .filter(([, q]) => Number(q) > 0)
      .map(([saleItemId, returnQty]) => ({ saleItemId: Number(saleItemId), returnQty: Number(returnQty) }));
    if (reqItems.length === 0) {
      setNotice({ type: 'error', text: 'Enter return quantity for at least one line item.' });
      return;
    }
    setNotice(null);
    try {
      const res = await returnPharmacyItems(returnTarget.id, {
        remarks: returnRemarks || 'IP ward unused medicine return',
        items: reqItems
      });
      setNotice({
        type: 'success',
        text: `Returned stock on ${res.data.billNo} and updated IP Billing ledger.`
      });
      setReturnTarget(null);
      await Promise.all([loadIpContext(ipContext.ipid), loadLookups()]);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'IP return failed.') });
    }
  };

  return (
    <div className="old-reg-stack">
      <div className="card form-card">
        <div className="section-title" style={{ marginTop: 0 }}>
          <div className="section-icon"><BedDouble size={18} /></div>
          <div>
            <h2>IP Pharmacy Issue, Nursing MAR &amp; Discharge Clearance</h2>
            <p>Review active MAR medication orders &amp; doctor round advice, post FEFO issues to IP Billing, and mark Pharmacy Cleared.</p>
          </div>
        </div>
        <div className="field">
          <label>Select Admitted Patient</label>
          <IpPatientPicker
            patients={admissions}
            selectedIpid={selectedIpid}
            onSelect={handleSelectIp}
            placeholder="Enter min 3 characters to search admitted IP patient by Name / IPID / Bed..."
          />
        </div>
      </div>

      {notice && <div className={`notice ${notice.type}`}>{notice.text}</div>}

      {busyContext && <div className="card form-card">Loading inpatient clinical &amp; pharmacy context...</div>}

      {ipContext && (
        <>
          <div className="card form-card">
            <div className="old-reg-header" style={{ marginBottom: 16 }}>
              <div>
                <span className="badge">{ipContext.ipid}</span>{' '}
                <span className="badge locked-badge">{ipContext.pmrn}</span>{' '}
                <span className="badge source-actual">{ipContext.admissionStatus}</span>
                <h2 className="selected-patient-name">{ipContext.patientName}</h2>
                <p style={{ margin: '4px 0 0', fontSize: 12, color: '#6d8095' }}>
                  Ward: {ipContext.wardName} / Bed {ipContext.bedNumber} · Dr. {ipContext.doctorName}
                </p>
              </div>
              <div className="actions">
                {ipContext.dischargeSummaryCode ? (
                  <>
                    <span className={`badge ${ipContext.pharmacyCleared ? 'source-actual' : 'source-system'}`}>
                      {ipContext.pharmacyCleared ? 'PHARMACY CLEARED' : 'CLEARANCE PENDING'} ({ipContext.dischargeSummaryCode})
                    </span>
                    {canDispense && ipContext.dischargeSummaryStatus !== 'FINALIZED' && (
                      <button
                        type="button"
                        className={`btn btn-sm ${ipContext.pharmacyCleared ? 'light' : 'primary'}`}
                        onClick={() => toggleClearance(!ipContext.pharmacyCleared)}
                      >
                        <ShieldCheck size={14} />
                        {ipContext.pharmacyCleared ? 'Revoke Clearance' : 'Mark Pharmacy Cleared'}
                      </button>
                    )}
                  </>
                ) : (
                  <span className="badge locked-badge">No Discharge Summary Draft Yet</span>
                )}
              </div>
            </div>

            <div className="id-row" style={{ marginBottom: 0 }}>
              <div>
                <small>TOTAL IP PHARMACY BILLED</small>
                <strong>₹{formatMoney(ipContext.totalIpPharmacyBilled)}</strong>
              </div>
              <div>
                <small>ACTIVE MAR ORDERS</small>
                <strong>{(ipContext.activeMarOrders || []).length}</strong>
              </div>
              <div>
                <small>ISSUED VOUCHERS</small>
                <strong>{(ipContext.issuedSales || []).length}</strong>
              </div>
            </div>
          </div>

          <div className="card search-card">
            <div className="section-title" style={{ marginTop: 0 }}>
              <div className="section-icon"><ClipboardList size={18} /></div>
              <div>
                <h2>Active Nursing MAR Orders ({(ipContext.activeMarOrders || []).length})</h2>
                <p>Click Match &amp; Add to copy ordered medications into the IP dispensing issue grid.</p>
              </div>
            </div>

            {!ipContext.activeMarOrders || ipContext.activeMarOrders.length === 0 ? (
              <div className="empty">No active medication orders on Nursing MAR for this patient.</div>
            ) : (
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Order Code</th>
                      <th>Drug Name &amp; Instructions</th>
                      <th>Dose / Route / Frequency</th>
                      <th>Doctor</th>
                      {canDispense && <th>Action</th>}
                    </tr>
                  </thead>
                  <tbody>
                    {ipContext.activeMarOrders.map(o => (
                      <tr key={o.id}>
                        <td><b>{o.orderCode}</b></td>
                        <td>
                          <b>{o.drugName}</b>
                          <small>{o.scheduleTimes} {o.instructions ? `· ${o.instructions}` : ''}</small>
                        </td>
                        <td>{o.dose} · {o.route} · {o.frequency}</td>
                        <td>{o.orderedByDoctor || '-'}</td>
                        {canDispense && (
                          <td>
                            <button
                              type="button"
                              className="btn outline btn-sm"
                              onClick={() => quickMatchMarDrug(o.drugName)}
                            >
                              <Plus size={13} /> Match &amp; Add
                            </button>
                          </td>
                        )}
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>

          {ipContext.roundMedications && ipContext.roundMedications.length > 0 && (
            <div className="card form-card">
              <div className="section-title" style={{ marginTop: 0 }}>
                <div className="section-icon"><BedDouble size={18} /></div>
                <div>
                  <h2>IP Daily Round Medications ({ipContext.roundMedications.length})</h2>
                  <p>Medication notes recorded by doctors during ward rounds.</p>
                </div>
              </div>
              <div style={{ display: 'grid', gap: 10 }}>
                {ipContext.roundMedications.map(r => (
                  <div key={r.id} className="readonly-grid" style={{ padding: 12 }}>
                    <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 11, color: '#6d8095' }}>
                      <b>{r.roundCode} · {r.roundType} · Dr. {r.doctorName}</b>
                      <span>{r.roundDateTime ? r.roundDateTime.replace('T', ' ').slice(0, 16) : ''}</span>
                    </div>
                    <div style={{ marginTop: 6, fontSize: 12, whiteSpace: 'pre-wrap' }}>{r.medications}</div>
                  </div>
                ))}
              </div>
            </div>
          )}

          {canDispense && (
            <form className="card form-card" onSubmit={submitIpIssue}>
              <div className="section-title" style={{ marginTop: 0 }}>
                <div className="section-icon"><CheckCircle2 size={18} /></div>
                <div>
                  <h2>Issue Medicines to IP Billing ({ipContext.ipid})</h2>
                  <p>Search medicines below or use Match &amp; Add from MAR orders. Deducts FEFO stock and posts directly to IP Billing.</p>
                </div>
              </div>

              <div className="searchbar" style={{ marginBottom: 14 }}>
                <SuggestionSelectInput
                  options={medicines}
                  value={medicineSearch}
                  onChange={setMedicineSearch}
                  onSelect={addMedLine}
                  getSearchText={m => `${m.itemCode} ${m.name} ${m.genericName || ''} ${m.manufacturer || ''}`}
                  renderPrimary={m => `${m.name} (${m.itemCode})`}
                  renderSecondary={m =>
                    `${m.genericName || '-'} · FEFO Stock: ${m.totalAvailableQty} ${m.unitName} · Rate: ₹${formatMoney(m.defaultSaleRate)}`
                  }
                  placeholder="Enter min 3 characters to search medicine by name, generic, or code..."
                  emptyText="No matching medicines found."
                  clearOnSelect
                />
              </div>

              {lines.length === 0 ? (
                <div className="empty" style={{ marginBottom: 18 }}>
                  Search and select a medicine above (or click Match &amp; Add on an active MAR order).
                </div>
              ) : (
                <div className="table-wrap" style={{ marginBottom: 18 }}>
                  <table>
                    <thead>
                      <tr>
                        <th style={{ minWidth: 240 }}>Medicine</th>
                        <th style={{ width: 95 }}>Qty</th>
                        <th style={{ width: 115 }}>Rate (₹)</th>
                        <th style={{ width: 90 }}>GST%</th>
                        <th style={{ width: 125 }}>Total to IP Bill</th>
                        <th style={{ width: 50 }}></th>
                      </tr>
                    </thead>
                    <tbody>
                      {lines.map((l, idx) => {
                        const g = Number(l.quantity || 0) * Number(l.unitPrice || 0);
                        const t = g + (g * Number(l.gstPercent || 0)) / 100;
                        return (
                          <tr key={`${l.medicineId}-${idx}`}>
                            <td>
                              <b>{l.medicineName}</b>
                              <small>{l.itemCode} · FEFO Stock: {l.availableQty} {l.unitName}</small>
                            </td>
                            <td>
                              <input
                                type="number"
                                min="1"
                                className="count-input"
                                style={{ width: 80 }}
                                value={l.quantity}
                                onChange={e =>
                                  setLines(prev => prev.map((x, i) => (i === idx ? { ...x, quantity: e.target.value } : x)))
                                }
                              />
                            </td>
                            <td>
                              <input
                                type="number"
                                step="0.01"
                                min="0"
                                className="count-input"
                                style={{ width: 96 }}
                                value={l.unitPrice}
                                onChange={e =>
                                  setLines(prev => prev.map((x, i) => (i === idx ? { ...x, unitPrice: e.target.value } : x)))
                                }
                              />
                            </td>
                            <td>
                              <input
                                type="number"
                                step="0.01"
                                min="0"
                                className="count-input"
                                style={{ width: 76 }}
                                value={l.gstPercent}
                                onChange={e =>
                                  setLines(prev => prev.map((x, i) => (i === idx ? { ...x, gstPercent: e.target.value } : x)))
                                }
                              />
                            </td>
                            <td><b>₹{formatMoney(t)}</b></td>
                            <td>
                              <button
                                type="button"
                                className="btn light btn-sm"
                                onClick={() => setLines(prev => prev.filter((_, i) => i !== idx))}
                              >
                                <Trash2 size={14} />
                              </button>
                            </td>
                          </tr>
                        );
                      })}
                    </tbody>
                  </table>
                </div>
              )}

              <div className="searchbar" style={{ margin: 0 }}>
                <input
                  value={issueRemarks}
                  onChange={e => setIssueRemarks(e.target.value)}
                  placeholder="Ward issue note (optional)"
                />
                <button type="submit" className="btn primary" disabled={issueBusy}>
                  <CheckCircle2 size={15} /> {issueBusy ? 'Posting...' : 'Issue Stock & Post to IP Billing'}
                </button>
              </div>
            </form>
          )}

          {returnTarget && (
            <form className="card form-card" onSubmit={submitReturn}>
              <div className="section-heading-row" style={{ marginBottom: 14 }}>
                <h2 style={{ margin: 0, fontSize: 16 }}>Return Unused IP Medicines — {returnTarget.billNo}</h2>
                <button type="button" className="btn light btn-sm" onClick={() => setReturnTarget(null)}>Cancel</button>
              </div>
              <div className="table-wrap" style={{ marginBottom: 14 }}>
                <table>
                  <thead>
                    <tr>
                      <th>Medicine</th>
                      <th>Batch</th>
                      <th>Issued</th>
                      <th>Returned</th>
                      <th>Return Now</th>
                    </tr>
                  </thead>
                  <tbody>
                    {(returnTarget.items || []).map(it => {
                      const maxRet = Math.max(0, it.quantity - (it.returnedQty || 0));
                      return (
                        <tr key={it.id}>
                          <td>{it.medicineName}</td>
                          <td><b>{it.batchNo}</b></td>
                          <td>{it.quantity}</td>
                          <td>{it.returnedQty || 0}</td>
                          <td>
                            <input
                              type="number"
                              min="0"
                              max={maxRet}
                              disabled={maxRet === 0}
                              className="count-input"
                              style={{ width: 85 }}
                              value={returnQtys[it.id] ?? 0}
                              onChange={e => setReturnQtys(q => ({ ...q, [it.id]: e.target.value }))}
                            />
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>
              <div className="searchbar" style={{ margin: 0 }}>
                <input
                  value={returnRemarks}
                  onChange={e => setReturnRemarks(e.target.value)}
                  placeholder="Return reason..."
                />
                <button type="submit" className="btn primary">Confirm IP Return &amp; Reverse Charge</button>
              </div>
            </form>
          )}

          <div className="card search-card">
            <div className="section-title" style={{ marginTop: 0 }}>
              <div className="section-icon"><BedDouble size={18} /></div>
              <div>
                <h2>Issued IP Pharmacy Vouchers ({(ipContext.issuedSales || []).length})</h2>
                <p>History of medicine issues billed to this admission with PDF voucher printing &amp; returns.</p>
              </div>
            </div>

            {!ipContext.issuedSales || ipContext.issuedSales.length === 0 ? (
              <div className="empty">No pharmacy issues recorded yet for {ipContext.ipid}.</div>
            ) : (
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Voucher No</th>
                      <th>Date</th>
                      <th>Items Summary</th>
                      <th>Net Charge</th>
                      <th>Status</th>
                      <th>Actions</th>
                    </tr>
                  </thead>
                  <tbody>
                    {ipContext.issuedSales.map(s => (
                      <tr key={s.id}>
                        <td><b>{s.billNo}</b></td>
                        <td>{s.billDate}</td>
                        <td style={{ whiteSpace: 'normal' }}>
                          {(s.items || []).map(it => `${it.medicineName} x${it.quantity - (it.returnedQty || 0)}`).join(', ')}
                        </td>
                        <td><b>₹{formatMoney(s.netAmount)}</b></td>
                        <td>
                          <span className={`badge ${s.status === 'BILLED_TO_IP' ? 'source-actual' : 'locked-badge'}`}>
                            {s.status}
                          </span>
                        </td>
                        <td>
                          <div className="row-actions">
                            <button
                              type="button"
                              className="btn light btn-sm"
                              onClick={() => exportPharmacyBillPdf({ sale: s, action: 'print' })}
                            >
                              <Printer size={13} /> Print
                            </button>
                            {canDispense && s.status !== 'RETURNED' && s.status !== 'CANCELLED' && (
                              <button
                                type="button"
                                className="btn outline btn-sm"
                                onClick={() => {
                                  setReturnTarget(s);
                                  setReturnQtys({});
                                  setReturnRemarks('');
                                }}
                              >
                                <RotateCcw size={13} /> Return
                              </button>
                            )}
                          </div>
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
