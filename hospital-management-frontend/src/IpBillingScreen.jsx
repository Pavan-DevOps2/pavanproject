import React, { useEffect, useRef, useState } from 'react';
import {
  BedDouble,
  CheckCircle2,
  FileText,
  PlusCircle,
  Printer,
  Search,
  Wallet,
  XCircle
} from 'lucide-react';
import {
  cancelIpCharge,
  finalizeIpBill,
  getBillingServices,
  getIpBillingLedger,
  postIpCharge,
  postIpDailyBedRent,
  recordIpAdvance,
  searchIpAdmissions
} from './api';
import { useAuth } from './AuthContext';
import AsyncPatientSearchInput from './AsyncPatientSearchInput';
import PaginationBar, { usePagination } from './PaginationBar';
import SuggestionSelectInput from './SuggestionSelectInput';
import { exportBillingReceiptPdf } from './pdfReportUtils';
import { extractErrorMessage, formatMoney, scrollElementIntoView } from './opUtils';

function resolveRateByWard(service, wardName = '', bedType = '') {
  if (!service) return 0;
  const txt = `${wardName} ${bedType}`.toUpperCase();
  if (txt.includes('ICU') || txt.includes('NICU')) return Number(service.ipIcuRate || 0);
  if (txt.includes('SEMI') || txt.includes('SPECIAL') || txt.includes('PRIVATE')) {
    return Number(service.ipSpecialRate || 0);
  }
  return Number(service.ipGeneralRate || 0);
}

export default function IpBillingScreen() {
  const { hasPermission } = useAuth();
  const canCancelCharge = hasPermission('BILLING_CANCEL');
  const [query, setQuery] = useState('');
  const [admissions, setAdmissions] = useState([]);
  const [ledger, setLedger] = useState(null);
  const [ledgerSeq, setLedgerSeq] = useState(0);
  const ledgerRef = useRef(null);
  const [services, setServices] = useState([]);

  const [selectedServiceId, setSelectedServiceId] = useState('');
  const [serviceSearch, setServiceSearch] = useState('');
  const [chargeDesc, setChargeDesc] = useState('');
  const [chargeQty, setChargeQty] = useState('1');
  const [chargeRate, setChargeRate] = useState('');
  const [chargeDisc, setChargeDisc] = useState('0');
  const [chargePriority, setChargePriority] = useState('ROUTINE');

  const [advAmount, setAdvAmount] = useState('');
  const [advType, setAdvType] = useState('ADVANCE');
  const [advMode, setAdvMode] = useState('CASH');
  const [advRef, setAdvRef] = useState('');
  const [advRemarks, setAdvRemarks] = useState('');

  const [finalDisc, setFinalDisc] = useState('0');
  const [finalCharity, setFinalCharity] = useState('0');
  const [finalPaid, setFinalPaid] = useState('0');
  const [finalMode, setFinalMode] = useState('CASH');
  const [finalRemarks, setFinalRemarks] = useState('');

  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState('');
  const [isSuccess, setIsSuccess] = useState(false);
  const admissionsPag = usePagination(admissions, 10);
  const chargesPag = usePagination(ledger?.charges || [], 10);
  const finalBillsPag = usePagination(ledger?.finalBills || [], 10);

  const loadAdmissions = async (q = query) => {
    try {
      const { data } = await searchIpAdmissions(q, 'ALL');
      setAdmissions(data || []);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to search IP admissions.'));
    }
  };

  useEffect(() => {
    loadAdmissions('');
    getBillingServices({ active: true, size: 300 })
      .then(({ data }) => setServices(data.content || []))
      .catch(() => {});
  }, []);

  useEffect(() => {
    if (ledger && ledgerSeq > 0 && ledgerRef.current) {
      scrollElementIntoView(ledgerRef.current, 'start');
    }
  }, [ledger, ledgerSeq]);

  const openLedger = async admissionId => {
    try {
      const { data } = await getIpBillingLedger(admissionId);
      setLedger(data);
      setLedgerSeq(s => s + 1);
      setNotice('');
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to load IP billing ledger.'));
    }
  };

  const handleServiceSelect = svc => {
    if (!svc) return;
    setSelectedServiceId(String(svc.id));
    setServiceSearch(`${svc.code} — ${svc.name}`);
    if (ledger) {
      setChargeDesc(svc.name);
      setChargeRate(String(resolveRateByWard(svc, ledger.wardName, ledger.bedType)));
    }
  };

  const handlePostCharge = async e => {
    e.preventDefault();
    if (!ledger || !chargeDesc.trim()) {
      setIsSuccess(false);
      setNotice('Select a service or enter a charge description.');
      return;
    }
    const svc = services.find(s => String(s.id) === String(selectedServiceId));
    setBusy(true);
    setNotice('');
    try {
      const { data } = await postIpCharge({
        ipAdmissionId: ledger.ipAdmissionId,
        serviceId: svc ? svc.id : null,
        itemCode: svc ? svc.code : null,
        description: chargeDesc.trim(),
        categoryName: svc ? svc.categoryName : 'General',
        quantity: Number(chargeQty || 1),
        unitPrice: Number(chargeRate || 0),
        discountAmount: Number(chargeDisc || 0),
        sourceType: svc?.categoryCode === 'LAB' ? 'LAB' : 'MANUAL',
        labTestId: svc?.labTestId || null,
        priority: svc?.labTestId ? chargePriority : 'ROUTINE'
      });
      setLedger(data);
      setIsSuccess(true);
      setNotice(
        svc?.labTestId
          ? 'Lab charge posted to IP ledger & queued in IP Laboratory for sample collection.'
          : 'Charge posted to IP ledger.'
      );
      setSelectedServiceId('');
      setServiceSearch('');
      setChargeDesc('');
      setChargeQty('1');
      setChargeRate('');
      setChargeDisc('0');
      setChargePriority('ROUTINE');
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to post IP charge.'));
    } finally {
      setBusy(false);
    }
  };

  const handleAdvance = async e => {
    e.preventDefault();
    if (!ledger || !advAmount || Number(advAmount) <= 0) {
      setIsSuccess(false);
      setNotice('Enter a valid advance/refund amount.');
      return;
    }
    setBusy(true);
    setNotice('');
    try {
      const { data } = await recordIpAdvance({
        ipAdmissionId: ledger.ipAdmissionId,
        amount: Number(advAmount),
        paymentMode: advMode,
        entryType: advType,
        referenceNo: advRef.trim() || null,
        remarks: advRemarks.trim() || null
      });
      setLedger(data);
      setIsSuccess(true);
      setNotice(`${advType} entry recorded cleanly.`);
      setAdvAmount('');
      setAdvRef('');
      setAdvRemarks('');
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to record advance.'));
    } finally {
      setBusy(false);
    }
  };

  const handleFinalizeBill = async e => {
    e.preventDefault();
    if (!ledger) return;
    if (!window.confirm(`Finalize IP Bill for ${ledger.ipid} (Unbilled Gross: ₹${formatMoney(ledger.unbilledGross)})?`)) {
      return;
    }
    setBusy(true);
    setNotice('');
    try {
      const { data } = await finalizeIpBill({
        ipAdmissionId: ledger.ipAdmissionId,
        discountAmount: Number(finalDisc || 0),
        charityAmount: Number(finalCharity || 0),
        balancePaid: Number(finalPaid || 0),
        paymentMode: finalMode,
        remarks: finalRemarks.trim() || null
      });
      setLedger(data);
      setIsSuccess(true);
      setNotice('IP Final Bill generated cleanly.');
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to finalize IP bill.'));
    } finally {
      setBusy(false);
    }
  };

  const printInterimOrFinalPdf = (finalBill = null, action = 'print') => {
    if (!ledger) return;
    const rows = (ledger.charges || []).filter(
      c => !c.cancelled && (!finalBill || c.finalBillId === finalBill.id)
    );
    exportBillingReceiptPdf({
      action,
      filename: `${(finalBill ? finalBill.billNo : `${ledger.ipid}-interim`).toLowerCase()}.pdf`,
      billTitle: finalBill ? null : 'INPATIENT INTERIM ESTIMATE',
      billNo: finalBill ? finalBill.billNo : `INTERIM-${ledger.ipid}`,
      billDate: finalBill ? finalBill.billDate : new Date().toISOString().slice(0, 10),
      status: finalBill ? finalBill.status : ledger.status,
      feeType: finalBill?.paymentMode || ledger.feeType || 'CASH',
      patient: {
        name: ledger.patientName,
        pmrn: ledger.pmrn,
        ageSex: `${ledger.age ?? '-'}${ledger.ageUnit || 'Y'} / ${ledger.gender || '-'}`,
        visitLabel: 'IPID',
        visitRef: ledger.ipid,
        mobile: ledger.mobileNumber || '-',
        department: `${ledger.wardName || '-'} / ${ledger.bedNumber || '-'}`
      },
      lineRows: rows.map((c, i) => [
        i + 1,
        c.description,
        c.categoryName || '-',
        c.quantity,
        formatMoney(c.unitPrice),
        formatMoney(c.discountAmount),
        formatMoney(c.netAmount)
      ]),
      summaryRows: finalBill
        ? [
            ['Gross Charges', `Rs. ${formatMoney(finalBill.grossAmount)}`],
            ['Discount', `Rs. ${formatMoney(finalBill.discountAmount)}`],
            ['Charity', `Rs. ${formatMoney(finalBill.charityAmount)}`],
            ['Net Bill', `Rs. ${formatMoney(finalBill.netAmount)}`],
            ['Advance Adjusted', `Rs. ${formatMoney(finalBill.advanceAdjusted)}`],
            ['Settlement Paid', `Rs. ${formatMoney(finalBill.balancePaid)}`],
            ['Due Balance', `Rs. ${formatMoney(finalBill.dueAmount)}`],
            ['Refundable', `Rs. ${formatMoney(finalBill.refundAmount)}`]
          ]
        : [
            ['Total Charges', `Rs. ${formatMoney(ledger.totalGrossCharges)}`],
            ['Net Advances', `Rs. ${formatMoney(ledger.netAdvances)}`],
            ['Est. Balance Due', `Rs. ${formatMoney(ledger.estimatedNetDue)}`],
            ['Est. Refundable', `Rs. ${formatMoney(ledger.estimatedRefundable)}`]
          ],
      onPopupBlocked: msg => {
        setIsSuccess(false);
        setNotice(msg);
      }
    });
  };

  return (
    <div className="old-reg-stack">
      <div className="card search-card">
        <h2>IP Billing — Find Admission</h2>
        {notice && <div className={`notice ${isSuccess ? 'success' : ''}`} style={{ marginTop: 10 }}>{notice}</div>}
        <form
          className="searchbar"
          onSubmit={e => {
            e.preventDefault();
            loadAdmissions(query);
          }}
        >
          <AsyncPatientSearchInput
            value={query}
            onChange={setQuery}
            fetchResults={q => searchIpAdmissions(q, 'ALL').then(r => r.data || [])}
            getOptionKey={a => a.id || a.ipid}
            renderPrimary={a => `${a.patientName} (${a.ipid})`}
            renderSecondary={a =>
              `UHID: ${a.pmrn || '-'} · ${a.wardName || '-'} / Bed ${a.bedNumber || '-'} · ${a.status || '-'} · Dr. ${a.doctor || '-'}`
            }
            onSelect={a => {
              setQuery(a.ipid || a.patientName || '');
              openLedger(a.id);
            }}
            placeholder="Enter min 3 characters (IPID, UHID, Patient Name, or Mobile)..."
            emptyText="No matching IP admissions found."
          />
          <button type="submit" className="btn primary">
            <Search size={15} /> Find Admission
          </button>
        </form>

        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>IPID / UHID</th>
                <th>Patient</th>
                <th>Ward / Bed</th>
                <th>Department / Doctor</th>
                <th>Status</th>
                <th>Billing Ledger</th>
              </tr>
            </thead>
            <tbody>
              {admissionsPag.pagedItems.map(a => (
                <tr key={a.id} className={ledger?.ipAdmissionId === a.id ? 'highlight-row' : ''}>
                  <td>
                    <b>{a.ipid}</b>
                    <small>{a.pmrn}</small>
                  </td>
                  <td>
                    <b>{a.patientName}</b>
                    <small>{a.age} / {a.gender}</small>
                  </td>
                  <td>{a.wardName} / {a.bedNumber}</td>
                  <td>
                    {a.specialization}
                    <small>{a.doctor}</small>
                  </td>
                  <td>
                    <span className={`badge ${a.status === 'ADMITTED' ? 'reg-new' : 'locked-badge'}`}>
                      {a.status}
                    </span>
                  </td>
                  <td>
                    <button type="button" className="btn outline btn-sm" onClick={() => openLedger(a.id)}>
                      Open Ledger
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        <PaginationBar {...admissionsPag.paginationProps} />
      </div>

      {ledger && (
        <div ref={ledgerRef} className="old-reg-stack">
          <div className="report-stats">
            <div className="stat">
              <div className="stat-icon blue"><BedDouble /></div>
              <div>
                <small>Unbilled Charges ({ledger.ipid})</small>
                <strong>₹{formatMoney(ledger.unbilledGross)}</strong>
              </div>
            </div>
            <div className="stat">
              <div className="stat-icon teal"><FileText /></div>
              <div>
                <small>Total Active Charges</small>
                <strong>₹{formatMoney(ledger.totalGrossCharges)}</strong>
              </div>
            </div>
            <div className="stat">
              <div className="stat-icon green"><Wallet /></div>
              <div>
                <small>Net Advances Received</small>
                <strong>₹{formatMoney(ledger.netAdvances)}</strong>
              </div>
            </div>
            <div className="stat">
              <div className="stat-icon purple"><CheckCircle2 /></div>
              <div>
                <small>Est. Net Due / Refund</small>
                <strong>
                  ₹{formatMoney(ledger.estimatedNetDue)} / ₹{formatMoney(ledger.estimatedRefundable)}
                </strong>
              </div>
            </div>
          </div>

          <div className="card form-card">
            <div className="old-reg-header">
              <div>
                <span className="badge">{ledger.ipid}</span>{' '}
                <span className="badge locked-badge">{ledger.wardName} / {ledger.bedNumber}</span>
                <h2 className="selected-patient-name">{ledger.patientName}</h2>
              </div>
              <div className="row-actions">
                <button
                  type="button"
                  className="btn outline btn-sm"
                  disabled={busy || ledger.status !== 'ADMITTED'}
                  onClick={async () => {
                    setBusy(true);
                    try {
                      const { data } = await postIpDailyBedRent(ledger.ipAdmissionId);
                      setLedger(data);
                      setIsSuccess(true);
                      setNotice('Daily bed rent charge posted.');
                    } catch (err) {
                      setIsSuccess(false);
                      setNotice(extractErrorMessage(err, 'Failed to post bed rent.'));
                    } finally {
                      setBusy(false);
                    }
                  }}
                >
                  <BedDouble size={14} /> +1 Day Bed Rent
                </button>
                <button type="button" className="btn outline btn-sm" onClick={() => printInterimOrFinalPdf(null, 'print')}>
                  <Printer size={14} /> Interim Print
                </button>
                <button type="button" className="btn outline btn-sm" onClick={() => printInterimOrFinalPdf(null, 'download')}>
                  <FileText size={14} /> Interim PDF
                </button>
              </div>
            </div>

            <form onSubmit={handlePostCharge}>
              <h3 style={{ marginTop: 0 }}>Post Inpatient Charge</h3>
              <div className="form-grid">
                <div className="field wide">
                  <label>Search Service / Investigation (auto-uses ward tariff tier)</label>
                  <SuggestionSelectInput
                    options={services}
                    value={serviceSearch}
                    onChange={val => {
                      setServiceSearch(val);
                      if (!val.trim()) setSelectedServiceId('');
                    }}
                    onSelect={handleServiceSelect}
                    getSearchText={s => `${s.code} ${s.name} ${s.categoryName || ''} ${s.labTestCode || ''}`}
                    renderPrimary={s => `${s.code} — ${s.name}`}
                    renderSecondary={s =>
                      `${s.categoryName} · Ward Rate: ₹${formatMoney(resolveRateByWard(s, ledger.wardName, ledger.bedType))}`
                    }
                    placeholder="Enter min 3 characters to search service or lab investigation (e.g. Bed, CBC, ECG)..."
                    emptyText="No matching tariff service found."
                    clearOnSelect={false}
                  />
                </div>
                <div className="field">
                  <label>Description <b>*</b></label>
                  <input value={chargeDesc} onChange={e => setChargeDesc(e.target.value)} />
                </div>
                <div className="field">
                  <label>Qty <b>*</b></label>
                  <input type="number" min="1" value={chargeQty} onChange={e => setChargeQty(e.target.value)} />
                </div>
                <div className="field">
                  <label>Unit Price (₹) <b>*</b></label>
                  <input type="number" min="0" step="0.01" value={chargeRate} onChange={e => setChargeRate(e.target.value)} />
                </div>
                <div className="field">
                  <label>Discount (₹)</label>
                  <input type="number" min="0" step="0.01" value={chargeDisc} onChange={e => setChargeDisc(e.target.value)} />
                </div>
                {(() => {
                  const selectedSvc = services.find(s => String(s.id) === String(selectedServiceId));
                  return selectedSvc?.labTestId ? (
                    <div className="field">
                      <label>Lab Priority</label>
                      <select value={chargePriority} onChange={e => setChargePriority(e.target.value)}>
                        <option value="ROUTINE">ROUTINE</option>
                        <option value="STAT">STAT</option>
                      </select>
                    </div>
                  ) : null;
                })()}
              </div>
              <div className="form-actions">
                <button type="submit" className="btn primary" disabled={busy}>
                  <PlusCircle size={15} /> Post Charge
                </button>
              </div>
            </form>
          </div>

          <div className="card form-card">
            <h3>Record IP Advance / Refund</h3>
            <form onSubmit={handleAdvance}>
              <div className="form-grid">
                <div className="field">
                  <label>Entry Type</label>
                  <select value={advType} onChange={e => setAdvType(e.target.value)}>
                    <option value="ADVANCE">Advance Received</option>
                    <option value="REFUND">Refund Issued</option>
                  </select>
                </div>
                <div className="field">
                  <label>Amount (₹) <b>*</b></label>
                  <input type="number" min="1" step="0.01" value={advAmount} onChange={e => setAdvAmount(e.target.value)} />
                </div>
                <div className="field">
                  <label>Payment Mode</label>
                  <select value={advMode} onChange={e => setAdvMode(e.target.value)}>
                    <option value="CASH">Cash</option>
                    <option value="UPI">UPI</option>
                    <option value="CARD">Card</option>
                    <option value="BANK">Bank Transfer</option>
                  </select>
                </div>
                <div className="field">
                  <label>Reference No</label>
                  <input value={advRef} onChange={e => setAdvRef(e.target.value)} />
                </div>
                <div className="field wide">
                  <label>Remarks</label>
                  <input value={advRemarks} onChange={e => setAdvRemarks(e.target.value)} />
                </div>
              </div>
              <div className="form-actions">
                <button type="submit" className="btn primary" disabled={busy}>
                  <Wallet size={15} /> Record {advType === 'REFUND' ? 'Refund' : 'Advance'}
                </button>
              </div>
            </form>
          </div>

          <div className="card search-card">
            <h3>Charges Ledger ({ledger.charges?.length || 0})</h3>
            {ledger.charges?.length > 0 ? (
              <>
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Date</th>
                      <th>Description / Ward</th>
                      <th>Source</th>
                      <th>Qty × Rate</th>
                      <th>Net</th>
                      <th>Bill Status</th>
                      <th>Action</th>
                    </tr>
                  </thead>
                  <tbody>
                    {chargesPag.pagedItems.map(c => (
                      <tr key={c.id}>
                        <td>{c.chargeDate?.replace('T', ' ').slice(0, 16)}</td>
                        <td>
                          <b>{c.description}</b>
                          <small>{c.categoryName} · {c.wardName}/{c.bedNumber}</small>
                        </td>
                        <td>{c.sourceType}</td>
                        <td>{c.quantity} × ₹{formatMoney(c.unitPrice)}</td>
                        <td><b>₹{formatMoney(c.netAmount)}</b></td>
                        <td>
                          {c.cancelled ? (
                            <span className="badge locked-badge">Cancelled</span>
                          ) : c.finalBillId ? (
                            <span className="badge reg-new">Billed #{c.finalBillId}</span>
                          ) : (
                            <span className="badge">Unbilled</span>
                          )}
                        </td>
                        <td>
                          {canCancelCharge && !c.cancelled && !c.finalBillId && (
                            <button
                              type="button"
                              className="icon-btn"
                              onClick={async () => {
                                if (!window.confirm(`Cancel charge "${c.description}"?`)) return;
                                const { data } = await cancelIpCharge(c.id);
                                setLedger(data);
                              }}
                            >
                              <XCircle size={14} />
                            </button>
                          )}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              <PaginationBar {...chargesPag.paginationProps} />
              </>
            ) : (
              <div className="empty">No charges posted yet.</div>
            )}
          </div>

          <div className="card form-card">
            <h3>Finalize Unbilled Charges ({ledger.unbilledGross > 0 ? `₹${formatMoney(ledger.unbilledGross)}` : 'None'})</h3>
            <form onSubmit={handleFinalizeBill}>
              <div className="form-grid">
                <div className="field">
                  <label>Discount (₹)</label>
                  <input type="number" min="0" step="0.01" value={finalDisc} onChange={e => setFinalDisc(e.target.value)} />
                </div>
                <div className="field">
                  <label>Charity (₹)</label>
                  <input type="number" min="0" step="0.01" value={finalCharity} onChange={e => setFinalCharity(e.target.value)} />
                </div>
                <div className="field">
                  <label>Settlement Paid Now (₹)</label>
                  <input type="number" min="0" step="0.01" value={finalPaid} onChange={e => setFinalPaid(e.target.value)} />
                </div>
                <div className="field">
                  <label>Payment Mode</label>
                  <select value={finalMode} onChange={e => setFinalMode(e.target.value)}>
                    <option value="CASH">Cash</option>
                    <option value="UPI">UPI</option>
                    <option value="CARD">Card</option>
                  </select>
                </div>
                <div className="field wide">
                  <label>Final Bill Remarks</label>
                  <input value={finalRemarks} onChange={e => setFinalRemarks(e.target.value)} />
                </div>
              </div>
              <div className="form-actions">
                <button
                  type="submit"
                  className="btn primary"
                  disabled={busy || Number(ledger.unbilledGross) <= 0}
                >
                  <CheckCircle2 size={15} /> Finalize IP Bill
                </button>
              </div>
            </form>

            {ledger.finalBills?.length > 0 && (
              <>
              <div className="table-wrap" style={{ marginTop: 18 }}>
                <table>
                  <thead>
                    <tr>
                      <th>Bill No</th>
                      <th>Date</th>
                      <th>Net Bill</th>
                      <th>Adv Adjusted</th>
                      <th>Paid / Due</th>
                      <th>Print</th>
                    </tr>
                  </thead>
                  <tbody>
                    {finalBillsPag.pagedItems.map(b => (
                      <tr key={b.id}>
                        <td><b>{b.billNo}</b></td>
                        <td>{b.billDate}</td>
                        <td>₹{formatMoney(b.netAmount)}</td>
                        <td>₹{formatMoney(b.advanceAdjusted)}</td>
                        <td>
                          Paid ₹{formatMoney(b.balancePaid)} · Due ₹{formatMoney(b.dueAmount)}
                        </td>
                        <td>
                          <div className="row-actions">
                            <button type="button" className="badge-btn" onClick={() => printInterimOrFinalPdf(b, 'print')}>
                              <Printer size={12} /> Print
                            </button>
                            <button type="button" className="badge-btn" onClick={() => printInterimOrFinalPdf(b, 'download')}>
                              <FileText size={12} /> PDF
                            </button>
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              <PaginationBar {...finalBillsPag.paginationProps} />
              </>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
