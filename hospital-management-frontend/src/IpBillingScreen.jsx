import React, { useEffect, useRef, useState } from 'react';
import {
  BedDouble,
  CheckCircle2,
  FileText,
  Pill,
  PlusCircle,
  Printer,
  ShieldCheck,
  Wallet,
  XCircle
} from 'lucide-react';
import {
  cancelIpAdvance,
  cancelIpCharge,
  cancelIpFinalBill,
  collectIpFinalBillPayment,
  finalizeIpBill,
  getBillingServices,
  getIpBillingLedger,
  getPendingIpDoctorOrders,
  getPharmacyIpSummary,
  postIpCharge,
  postIpDailyBedRent,
  recordIpAdvance,
  searchIpAdmissions,
  setIpBillingDischargeClearance
} from './api';
import { useAuth } from './AuthContext';
import IpPatientPicker from './IpPatientPicker';
import PaginationBar, { usePagination } from './PaginationBar';
import SuggestionSelectInput from './SuggestionSelectInput';
import { exportBillingReceiptPdf, exportIpAdvanceReceiptPdf } from './pdfReportUtils';
import { extractErrorMessage, formatMoney, formatWholeMoney, roundRupee, scrollElementIntoView } from './opUtils';

function resolveRateByWard(service, wardName = '', bedType = '') {
  if (!service) return 0;
  const txt = `${wardName} ${bedType}`.toUpperCase();
  if (txt.includes('ICU') || txt.includes('NICU')) return Number(service.ipIcuRate || 0);
  if (txt.includes('SEMI') || txt.includes('SPECIAL') || txt.includes('PRIVATE')) {
    return Number(service.ipSpecialRate || 0);
  }
  return Number(service.ipGeneralRate || 0);
}

function buildCategorySummaryRows(chargeRows = []) {
  const map = new Map();
  for (const c of chargeRows) {
    const cat = c.categoryName || 'General';
    const cur = map.get(cat) || { count: 0, gross: 0, disc: 0, net: 0 };
    cur.count += 1;
    cur.gross += Number(c.quantity || 1) * Number(c.unitPrice || 0);
    cur.disc += Number(c.discountAmount || 0);
    cur.net += Number(c.netAmount || 0);
    map.set(cat, cur);
  }
  return Array.from(map.entries()).map(([cat, v]) => [
    cat,
    String(v.count),
    formatMoney(v.gross),
    formatMoney(v.disc),
    formatMoney(v.net)
  ]);
}

export default function IpBillingScreen() {
  const { hasPermission } = useAuth();
  const canCancelCharge = hasPermission('BILLING_CANCEL');
  const canCloseBilling = hasPermission('BILLING_IP');
  const [admissionFilter, setAdmissionFilter] = useState('ADMITTED');
  const [selectedIpid, setSelectedIpid] = useState('');
  const [admissions, setAdmissions] = useState([]);
  const [ledger, setLedger] = useState(null);
  const [pharmacySummary, setPharmacySummary] = useState(null);
  const [ledgerSeq, setLedgerSeq] = useState(0);
  const ledgerRef = useRef(null);
  const [services, setServices] = useState([]);
  const [activeSection, setActiveSection] = useState('ALL');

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
  const [finalSponsor, setFinalSponsor] = useState('0');
  const [finalPaid, setFinalPaid] = useState('0');
  const [finalMode, setFinalMode] = useState('CASH');
  const [finalRef, setFinalRef] = useState('');
  const [finalRemarks, setFinalRemarks] = useState('');

  const [dueTargetBill, setDueTargetBill] = useState(null);
  const dueCollectFormRef = useRef(null);
  const [duePayAmount, setDuePayAmount] = useState('');
  const [duePayMode, setDuePayMode] = useState('CASH');
  const [duePayRef, setDuePayRef] = useState('');
  const [duePayRemarks, setDuePayRemarks] = useState('');

  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState('');
  const [isSuccess, setIsSuccess] = useState(false);
  const chargesPag = usePagination(ledger?.charges || [], 10);
  const advancesPag = usePagination(ledger?.advances || [], 10);
  const finalBillsPag = usePagination(ledger?.finalBills || [], 10);

  const isBillingClosed = Boolean(ledger?.billingCleared);
  const isSummaryFinalized = ledger?.dischargeSummaryStatus === 'FINALIZED';
  const isCancelledAdmission = ledger?.status === 'CANCELLED';
  const isDischarged = ledger?.status === 'DISCHARGED';
  const isLedgerLocked = isBillingClosed || isSummaryFinalized || isCancelledAdmission;
  const canPostNewCharges = !isLedgerLocked && !isDischarged;
  const canRecordAdvance = !isLedgerLocked && !(isDischarged && advType === 'ADVANCE');

  const availableAdvance = roundRupee(ledger?.availableAdvance ?? ledger?.netAdvances ?? 0);
  const unbilledGrossNum = roundRupee(ledger?.unbilledGross || 0);
  const finalDiscNum = Math.max(0, roundRupee(finalDisc || 0));
  const finalCharityNum = Math.max(0, roundRupee(finalCharity || 0));
  const previewNetBill = Math.max(0, roundRupee(unbilledGrossNum - finalDiscNum - finalCharityNum));
  const finalSponsorNum = Math.min(previewNetBill, Math.max(0, roundRupee(finalSponsor || 0)));
  const previewPatientPayable = Math.max(0, roundRupee(previewNetBill - finalSponsorNum));
  const previewAdvAdjusted = Math.min(availableAdvance, previewPatientPayable);
  const previewRemainingBalance = Math.max(0, roundRupee(previewPatientPayable - previewAdvAdjusted));
  const finalPaidNum = Math.max(0, roundRupee(finalPaid || 0));
  const previewBillDue = Math.max(0, roundRupee(previewRemainingBalance - finalPaidNum));
  const previewExcessAdvance = Math.max(0, roundRupee(availableAdvance - previewPatientPayable));

  const showDepositThresholdAlert =
    ledger &&
    ledger.status === 'ADMITTED' &&
    !isLedgerLocked &&
    unbilledGrossNum > 0 &&
    (availableAdvance <= 0 || unbilledGrossNum >= availableAdvance * 0.8);

  const loadAdmissions = async (status = admissionFilter) => {
    try {
      const { data } = await searchIpAdmissions('', status);
      setAdmissions(data || []);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to search IP admissions.'));
    }
  };

  useEffect(() => {
    loadAdmissions(admissionFilter);
  }, [admissionFilter]);

  useEffect(() => {
    getBillingServices({ active: true, size: 300 })
      .then(({ data }) => setServices(data.content || []))
      .catch(() => {});
  }, []);

  const handleSelectIp = patient => {
    if (!patient) {
      setSelectedIpid('');
      setLedger(null);
      setPharmacySummary(null);
      setDueTargetBill(null);
      setNotice('');
      return;
    }
    setSelectedIpid(patient.ipid || '');
    openLedger(patient.id, patient.ipid);
  };

  useEffect(() => {
    if (ledger && ledgerSeq > 0 && ledgerRef.current) {
      scrollElementIntoView(ledgerRef.current, 'start');
    }
  }, [ledger, ledgerSeq]);

  useEffect(() => {
    if (dueTargetBill && dueCollectFormRef.current) {
      scrollElementIntoView(dueCollectFormRef.current, 'start');
    }
  }, [dueTargetBill]);

  const refreshPharmacySummary = async ipid => {
    if (!ipid) {
      setPharmacySummary(null);
      return;
    }
    try {
      const { data } = await getPharmacyIpSummary(ipid);
      setPharmacySummary(data || null);
    } catch {
      setPharmacySummary(null);
    }
  };

  const openLedger = async (admissionId, ipidHint = '') => {
    setDueTargetBill(null);
    try {
      const [{ data }, pendingRes] = await Promise.all([
        getIpBillingLedger(admissionId),
        getPendingIpDoctorOrders(admissionId).catch(() => ({ data: [] }))
      ]);
      const pendingList = Array.isArray(pendingRes.data) ? pendingRes.data : [];
      let finalLedger = data;
      let autoPostedCount = 0;

      if (
        pendingList.length > 0 &&
        finalLedger?.status === 'ADMITTED' &&
        !finalLedger?.billingCleared &&
        finalLedger?.dischargeSummaryStatus !== 'FINALIZED'
      ) {
        for (const po of pendingList) {
          const { data: updated } = await postIpCharge({
            ipAdmissionId: finalLedger.ipAdmissionId,
            serviceId: po.serviceId || null,
            itemCode: po.itemCode,
            description: `${po.itemName} (${po.orderNo})`,
            categoryName: po.categoryName || (po.orderType === 'LAB' ? 'Laboratory' : 'Radiology'),
            quantity: 1,
            unitPrice: Number(po.unitPrice || 0),
            discountAmount: 0,
            sourceType: po.orderType === 'LAB' ? 'LAB' : 'RADIOLOGY',
            labTestId: po.labTestId || null,
            priority: po.priority || 'ROUTINE',
            labOrderId: po.orderType === 'LAB' ? po.orderId : null,
            radiologyOrderId: po.orderType === 'RADIOLOGY' ? po.orderId : null
          });
          finalLedger = updated;
          autoPostedCount++;
        }
      }

      setLedger(finalLedger);
      setLedgerSeq(s => s + 1);
      refreshPharmacySummary(finalLedger?.ipid || ipidHint);
      if (autoPostedCount > 0) {
        setIsSuccess(true);
        setNotice(`Auto-posted ${autoPostedCount} pending Doctor Lab/Radiology order(s) to IP Billing ledger.`);
      } else {
        setNotice('');
      }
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
    if (advType === 'REFUND' && Number(advAmount) > availableAdvance) {
      setIsSuccess(false);
      setNotice(`Refund amount exceeds available unadjusted advance (₹${formatMoney(availableAdvance)}).`);
      return;
    }
    setBusy(true);
    setNotice('');
    try {
      const { data } = await recordIpAdvance({
        ipAdmissionId: ledger.ipAdmissionId,
        amount: roundRupee(advAmount),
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

  const handleCancelAdvance = async adv => {
    if (!adv || !window.confirm(`Cancel ${adv.entryType} receipt ${adv.receiptNo} (₹${formatMoney(adv.amount)})?`)) {
      return;
    }
    setBusy(true);
    setNotice('');
    try {
      const { data } = await cancelIpAdvance(adv.id);
      setLedger(data);
      setIsSuccess(true);
      setNotice(`${adv.entryType} receipt ${adv.receiptNo} cancelled.`);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to cancel advance entry.'));
    } finally {
      setBusy(false);
    }
  };

  const handleCancelCharge = async c => {
    if (!c || !window.confirm(`Cancel charge "${c.description}"?`)) return;
    setBusy(true);
    setNotice('');
    try {
      const { data } = await cancelIpCharge(c.id);
      setLedger(data);
      setIsSuccess(true);
      setNotice(`Charge "${c.description}" cancelled.`);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to cancel IP charge.'));
    } finally {
      setBusy(false);
    }
  };

  const handleFinalizeBill = async e => {
    e.preventDefault();
    if (!ledger) return;
    if (Number(finalSponsor || 0) > previewNetBill + 0.001) {
      setIsSuccess(false);
      setNotice(`Sponsor/Insurance amount cannot exceed Net Bill (₹${formatMoney(previewNetBill)}).`);
      return;
    }
    if (finalPaidNum > previewRemainingBalance + 0.001) {
      setIsSuccess(false);
      setNotice(`Settlement payment (₹${formatMoney(finalPaidNum)}) exceeds remaining balance (₹${formatMoney(previewRemainingBalance)}).`);
      return;
    }
    if (!window.confirm(
      `Finalize IP Bill for ${ledger.ipid}?\nNet Bill: ₹${formatMoney(previewNetBill)}` +
      (finalSponsorNum > 0 ? ` · Sponsor: ₹${formatMoney(finalSponsorNum)}` : '') +
      ` · Adv Adjusted: ₹${formatMoney(previewAdvAdjusted)} · Paid Now: ₹${formatMoney(finalPaidNum)} · Due: ₹${formatMoney(previewBillDue)}`
    )) {
      return;
    }
    setBusy(true);
    setNotice('');
    try {
      const { data } = await finalizeIpBill({
        ipAdmissionId: ledger.ipAdmissionId,
        discountAmount: finalDiscNum,
        charityAmount: finalCharityNum,
        sponsorAmount: finalSponsorNum,
        balancePaid: finalPaidNum,
        paymentMode: finalMode,
        referenceNo: finalRef.trim() || null,
        remarks: finalRemarks.trim() || null
      });
      setLedger(data);
      setIsSuccess(true);
      setNotice('IP Final Bill generated cleanly.');
      setFinalDisc('0');
      setFinalCharity('0');
      setFinalSponsor('0');
      setFinalPaid('0');
      setFinalRef('');
      setFinalRemarks('');
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to finalize IP bill.'));
    } finally {
      setBusy(false);
    }
  };

  const handleCancelFinalBill = async bill => {
    if (!bill) return;
    if (!window.confirm(
      `Void Final Bill ${bill.billNo}?\nIts billed charges will return to Unbilled, and any linked settlement receipts will be cancelled.`
    )) {
      return;
    }
    setBusy(true);
    setNotice('');
    try {
      const { data } = await cancelIpFinalBill(bill.id);
      setLedger(data);
      if (dueTargetBill?.id === bill.id) setDueTargetBill(null);
      setIsSuccess(true);
      setNotice(`Final Bill ${bill.billNo} voided; charges restored to Unbilled.`);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to void IP final bill.'));
    } finally {
      setBusy(false);
    }
  };

  const openDueCollect = bill => {
    setDueTargetBill(bill);
    setDuePayAmount(String(roundRupee(bill.dueAmount || 0)));
    setDuePayMode('CASH');
    setDuePayRef('');
    setDuePayRemarks('');
  };

  const handleCollectDueSubmit = async e => {
    e.preventDefault();
    if (!dueTargetBill) return;
    const amt = roundRupee(duePayAmount || 0);
    if (!amt || amt <= 0) {
      setIsSuccess(false);
      setNotice('Enter a valid due payment amount.');
      return;
    }
    if (amt > roundRupee(dueTargetBill.dueAmount || 0)) {
      setIsSuccess(false);
      setNotice(`Payment exceeds bill due (₹${formatWholeMoney(dueTargetBill.dueAmount)}).`);
      return;
    }
    setBusy(true);
    setNotice('');
    try {
      const { data } = await collectIpFinalBillPayment(dueTargetBill.id, {
        amount: amt,
        paymentMode: duePayMode,
        referenceNo: duePayRef.trim() || null,
        remarks: duePayRemarks.trim() || null
      });
      setLedger(data);
      setIsSuccess(true);
      setNotice(`Collected ₹${formatMoney(amt)} towards ${dueTargetBill.billNo}.`);
      setDueTargetBill(null);
      setDuePayAmount('');
      setDuePayRef('');
      setDuePayRemarks('');
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to collect due payment.'));
    } finally {
      setBusy(false);
    }
  };

  const handleToggleBillingClearance = async nextCleared => {
    if (!ledger) return;
    setBusy(true);
    setNotice('');
    try {
      const { data } = await setIpBillingDischargeClearance(ledger.ipAdmissionId, nextCleared);
      setLedger(data);
      setIsSuccess(true);
      const dsCode = data?.dischargeSummaryCode ? ` (${data.dischargeSummaryCode})` : '';
      setNotice(
        nextCleared
          ? `IP Billing closed for ${data.ipid} and synced Billing Cleared to Discharge Summary${dsCode}.`
          : `IP Billing reopened and clearance revoked in Discharge Summary${dsCode}.`
      );
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to update IP billing clearance.'));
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
      feeType: finalBill?.paymentMode || finalBill?.feeType || ledger.feeType || 'CASH',
      patient: {
        name: ledger.patientName,
        pmrn: ledger.pmrn,
        ageSex: `${ledger.age ?? '-'}${ledger.ageUnit || 'Y'} / ${ledger.gender || '-'}`,
        visitLabel: 'IPID',
        visitRef: ledger.ipid,
        mobile: ledger.mobileNumber || '-',
        department: `${ledger.wardName || '-'} / ${ledger.bedNumber || '-'}`
      },
      categorySummaryRows: buildCategorySummaryRows(rows),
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
            ['Sponsor / Insurance', `Rs. ${formatMoney(finalBill.sponsorAmount)}`],
            ['Net Bill', `Rs. ${formatMoney(finalBill.netAmount)}`],
            ['Advance Adjusted', `Rs. ${formatMoney(finalBill.advanceAdjusted)}`],
            ['Settlement Paid', `Rs. ${formatMoney(finalBill.balancePaid)}`],
            ['Due Balance', `Rs. ${formatMoney(finalBill.dueAmount)}`],
            ['Refundable', `Rs. ${formatMoney(finalBill.refundAmount)}`]
          ]
        : [
            ['Total Net Charges', `Rs. ${formatMoney(ledger.totalNetCharges ?? ledger.totalGrossCharges)}`],
            ['Available Advance', `Rs. ${formatMoney(availableAdvance)}`],
            ['Settlements Paid', `Rs. ${formatMoney(ledger.totalSettlementsPaid ?? 0)}`],
            ['Est. Balance Due', `Rs. ${formatMoney(ledger.estimatedNetDue)}`],
            ['Est. Refundable', `Rs. ${formatMoney(ledger.estimatedRefundable)}`]
          ],
      onPopupBlocked: msg => {
        setIsSuccess(false);
        setNotice(msg);
      }
    });
  };

  const printAdvanceReceipt = (adv, action = 'print') => {
    exportIpAdvanceReceiptPdf({
      advance: adv,
      ledger,
      action,
      onPopupBlocked: msg => {
        setIsSuccess(false);
        setNotice(msg);
      }
    });
  };

  const showSection = key => activeSection === 'ALL' || activeSection === key;

  return (
    <div className="old-reg-stack">
      <div className="card form-card">
        <div className="section-title" style={{ marginTop: 0 }}>
          <div className="section-icon"><BedDouble size={18} /></div>
          <div className="section-heading-row" style={{ flex: 1 }}>
            <div>
              <h2>IP Billing — Select Patient</h2>
              <p>Manage inpatient deposit wallet, running charges, final bills, due collections, and discharge billing clearance.</p>
            </div>
            <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
              <select
                value={admissionFilter}
                onChange={e => setAdmissionFilter(e.target.value)}
                style={{ width: 'auto', minHeight: 34 }}
                title="Filter IP Admissions"
              >
                <option value="ADMITTED">Admitted Only</option>
                <option value="ALL">All IP Admissions</option>
              </select>
            </div>
          </div>
        </div>
        <div className="field">
          <label>Select IP Patient</label>
          <IpPatientPicker
            patients={admissions}
            selectedIpid={selectedIpid}
            onSelect={handleSelectIp}
            placeholder="Click to browse or search IP patient by Name / IPID / Bed..."
          />
        </div>
      </div>

      {notice && (
        <div className={`notice ${isSuccess ? 'success' : ''}`}>
          <span>{notice}</span>
          <button type="button" className="notice-close" onClick={() => setNotice('')} aria-label="Dismiss message">
            ×
          </button>
        </div>
      )}

      {ledger && (
        <div ref={ledgerRef} className="old-reg-stack">
          <div className="report-stats">
            <div className="stat">
              <div className="stat-icon blue"><BedDouble /></div>
              <div>
                <small>Unbilled Charges ({ledger.ipid})</small>
                <strong>₹{formatWholeMoney(ledger.unbilledGross)}</strong>
              </div>
            </div>
            <div className="stat">
              <div className="stat-icon teal"><FileText /></div>
              <div>
                <small>Net Billable Charges</small>
                <strong>₹{formatWholeMoney(ledger.totalNetCharges ?? ledger.totalGrossCharges)}</strong>
                {(Number(ledger.totalBillDiscounts || 0) > 0 || Number(ledger.totalBillSponsor || 0) > 0) && (
                  <small>
                    Gross ₹{formatWholeMoney(ledger.totalGrossCharges)}
                    {Number(ledger.totalBillDiscounts || 0) > 0 ? ` · Disc ₹${formatWholeMoney(ledger.totalBillDiscounts)}` : ''}
                    {Number(ledger.totalBillSponsor || 0) > 0 ? ` · Sponsor ₹${formatWholeMoney(ledger.totalBillSponsor)}` : ''}
                  </small>
                )}
              </div>
            </div>
            <div className="stat">
              <div className="stat-icon green"><Wallet /></div>
              <div>
                <small>Available Deposit (Advance)</small>
                <strong>₹{formatWholeMoney(availableAdvance)}</strong>
                <small>
                  Adv ₹{formatWholeMoney(ledger.totalAdvancesReceived)} · Settled ₹{formatWholeMoney(ledger.totalSettlementsPaid ?? 0)} · Ref ₹{formatWholeMoney(ledger.totalRefunded)}
                </small>
              </div>
            </div>
            <div className="stat">
              <div className="stat-icon purple"><CheckCircle2 /></div>
              <div>
                <small>Net Balance (Due / Refundable)</small>
                <strong>
                  ₹{formatWholeMoney(ledger.estimatedNetDue)} / ₹{formatWholeMoney(ledger.estimatedRefundable)}
                </strong>
                {roundRupee(ledger.totalFinalBillDue || 0) > 0 && (
                  <small>Final Bill Due: ₹{formatWholeMoney(ledger.totalFinalBillDue)}</small>
                )}
              </div>
            </div>
          </div>

          {pharmacySummary && (
            <div
              style={{
                display: 'flex',
                flexWrap: 'wrap',
                alignItems: 'center',
                justifyContent: 'space-between',
                gap: 12,
                padding: '10px 14px',
                background: '#f0fdfa',
                border: '1px solid #99f6e4',
                borderRadius: 10,
                fontSize: 13
              }}
            >
              <span style={{ display: 'inline-flex', alignItems: 'center', gap: 6, fontWeight: 600, color: '#0f766e' }}>
                <Pill size={15} /> Central Pharmacy IP Wallet ({ledger.ipid})
              </span>
              <div style={{ display: 'flex', flexWrap: 'wrap', gap: 16 }}>
                <span>Pharmacy Net Billed: <b>₹{formatWholeMoney(pharmacySummary.netTotal)}</b></span>
                <span>Pharmacy Adv Avail: <b>₹{formatWholeMoney(pharmacySummary.availableAdvance)}</b></span>
                <span>
                  Pharmacy Due:{' '}
                  <b style={{ color: roundRupee(pharmacySummary.dueTotal || 0) > 0 ? '#b45309' : '#0f766e' }}>
                    ₹{formatWholeMoney(pharmacySummary.dueTotal)}
                  </b>
                </span>
              </div>
            </div>
          )}

          <div className="card form-card">
            <div className="old-reg-header">
              <div>
                <span className="badge">{ledger.ipid}</span>{' '}
                <span className="badge locked-badge">{ledger.wardName} / {ledger.bedNumber}</span>{' '}
                {ledger.feeType && <span className="badge">{ledger.feeType}</span>}{' '}
                <span className={`badge ${ledger.status === 'ADMITTED' ? 'reg-new' : 'locked-badge'}`}>
                  {ledger.status}
                </span>{' '}
                <span className={`badge ${ledger.billingCleared ? 'reg-new' : 'locked-badge'}`}>
                  {ledger.billingCleared ? 'IP BILLING CLOSED' : 'IP BILLING OPEN'}
                  {ledger.dischargeSummaryCode ? ` (${ledger.dischargeSummaryCode})` : ''}
                </span>
                <h2 className="selected-patient-name">{ledger.patientName}</h2>
              </div>
              <div className="row-actions">
                {canCloseBilling && !isSummaryFinalized && !isCancelledAdmission && (
                  <button
                    type="button"
                    className={`btn btn-sm ${ledger.billingCleared ? 'light' : 'primary'}`}
                    disabled={busy}
                    onClick={() => handleToggleBillingClearance(!ledger.billingCleared)}
                  >
                    <ShieldCheck size={14} />
                    {ledger.billingCleared ? 'Reopen IP Billing' : 'Close IP Billing'}
                  </button>
                )}
                <button
                  type="button"
                  className="btn outline btn-sm"
                  disabled={busy || !canPostNewCharges}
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

            {(isLedgerLocked || isDischarged) && (
              <div className="notice" style={{ marginBottom: 12 }}>
                <span>
                  {isSummaryFinalized
                    ? 'Discharge Summary is FINALIZED; IP Billing is permanently locked.'
                    : isCancelledAdmission
                      ? 'This IP admission is CANCELLED; billing changes are disabled.'
                      : isBillingClosed
                        ? 'IP Billing is CLOSED. Click "Reopen IP Billing" above to modify charges, advances, or final bills.'
                        : 'Patient is DISCHARGED. New charges and advances are disabled; you may still issue refunds or settle pending Final Bill dues while IP Billing is open.'}
                </span>
              </div>
            )}

            {showDepositThresholdAlert && (
              <div
                style={{
                  padding: '8px 12px',
                  marginBottom: 12,
                  borderRadius: 8,
                  background: '#fffbeb',
                  border: '1px solid #fde68a',
                  color: '#92400e',
                  fontSize: 13
                }}
              >
                Deposit Alert: Unbilled running charges (<b>₹{formatMoney(unbilledGrossNum)}</b>) have reached or exceeded 80% of available advance (<b>₹{formatMoney(availableAdvance)}</b>). Consider collecting a top-up advance.
              </div>
            )}

            <div className="tabs" style={{ marginBottom: 0 }}>
              <button
                type="button"
                className={activeSection === 'ALL' ? 'selected' : ''}
                onClick={() => setActiveSection('ALL')}
              >
                All Sections
              </button>
              <button
                type="button"
                className={activeSection === 'ADVANCES' ? 'selected' : ''}
                onClick={() => setActiveSection('ADVANCES')}
              >
                1. Deposit Wallet ({ledger.advances?.length || 0})
              </button>
              <button
                type="button"
                className={activeSection === 'CHARGES' ? 'selected' : ''}
                onClick={() => setActiveSection('CHARGES')}
              >
                2. Charges &amp; Bed Rent ({ledger.charges?.length || 0})
              </button>
              <button
                type="button"
                className={activeSection === 'FINALIZE' ? 'selected' : ''}
                onClick={() => setActiveSection('FINALIZE')}
              >
                3. Finalize &amp; Final Bills ({ledger.finalBills?.length || 0})
              </button>
            </div>
          </div>

          {showSection('ADVANCES') && (
            <div className="card form-card">
              <h3 style={{ marginTop: 0 }}>1. Deposit Wallet — Record IP Advance / Refund</h3>
              <p style={{ margin: '0 0 12px', fontSize: 13, color: '#475569' }}>
                Available Unadjusted Advance: <b>₹{formatMoney(availableAdvance)}</b>
                {advType === 'REFUND' && ` · Max Refundable: ₹${formatMoney(availableAdvance)}`}
              </p>
              <form onSubmit={handleAdvance}>
                <div className="form-grid">
                  <div className="field">
                    <label>Entry Type</label>
                    <select value={advType} onChange={e => setAdvType(e.target.value)} disabled={isLedgerLocked}>
                      <option value="ADVANCE" disabled={isDischarged}>Advance Received</option>
                      <option value="REFUND">Refund Issued</option>
                    </select>
                  </div>
                  <div className="field">
                    <label>Amount (₹) <b>*</b></label>
                    <input
                      type="number"
                      min="1"
                      step="1"
                      max={advType === 'REFUND' ? availableAdvance : undefined}
                      value={advAmount}
                      onChange={e => setAdvAmount(e.target.value)}
                      disabled={!canRecordAdvance}
                    />
                  </div>
                  <div className="field">
                    <label>Payment Mode</label>
                    <select value={advMode} onChange={e => setAdvMode(e.target.value)} disabled={!canRecordAdvance}>
                      <option value="CASH">Cash</option>
                      <option value="UPI">UPI</option>
                      <option value="CARD">Card</option>
                      <option value="BANK">Bank Transfer</option>
                    </select>
                  </div>
                  <div className="field">
                    <label>Reference No</label>
                    <input value={advRef} onChange={e => setAdvRef(e.target.value)} disabled={!canRecordAdvance} />
                  </div>
                  <div className="field wide">
                    <label>Remarks</label>
                    <input value={advRemarks} onChange={e => setAdvRemarks(e.target.value)} disabled={!canRecordAdvance} />
                  </div>
                </div>
                <div className="form-actions">
                  <button type="submit" className="btn primary" disabled={busy || !canRecordAdvance}>
                    <Wallet size={15} /> Record {advType === 'REFUND' ? 'Refund' : 'Advance'}
                  </button>
                </div>
              </form>

              {ledger.advances?.length > 0 && (
                <>
                  <h4 style={{ marginTop: 18, marginBottom: 8 }}>
                    Advances, Settlements &amp; Refunds Ledger ({ledger.advances.length})
                  </h4>
                  <div className="table-wrap">
                    <table>
                      <thead>
                        <tr>
                          <th>Receipt / Date</th>
                          <th>Type</th>
                          <th>Mode / Ref</th>
                          <th>Amount</th>
                          <th>Remarks</th>
                          <th>Status</th>
                          <th>Actions</th>
                        </tr>
                      </thead>
                      <tbody>
                        {advancesPag.pagedItems.map(a => (
                          <tr key={a.id}>
                            <td>
                              <b>{a.receiptNo}</b>
                              <small>{a.receivedAt?.replace('T', ' ').slice(0, 16)}</small>
                            </td>
                            <td>
                              <span
                                className={`badge ${
                                  a.entryType === 'REFUND'
                                    ? 'locked-badge'
                                    : a.entryType === 'SETTLEMENT'
                                      ? 'reg-new'
                                      : ''
                                }`}
                              >
                                {a.entryType}
                              </span>
                            </td>
                            <td>
                              {a.paymentMode}
                              {a.referenceNo ? <small>Ref: {a.referenceNo}</small> : null}
                            </td>
                            <td><b>₹{formatWholeMoney(a.amount)}</b></td>
                            <td>{a.remarks || '—'}</td>
                            <td>
                              <span className={`badge ${a.cancelled ? 'locked-badge' : 'reg-new'}`}>
                                {a.cancelled ? 'Cancelled' : 'Active'}
                              </span>
                            </td>
                            <td>
                              <div className="row-actions">
                                <button type="button" className="badge-btn" onClick={() => printAdvanceReceipt(a, 'print')}>
                                  <Printer size={12} /> Print
                                </button>
                                <button type="button" className="badge-btn" onClick={() => printAdvanceReceipt(a, 'download')}>
                                  <FileText size={12} /> PDF
                                </button>
                                {canCancelCharge && !a.cancelled && !isLedgerLocked && a.entryType !== 'SETTLEMENT' && (
                                  <button
                                    type="button"
                                    className="icon-btn"
                                    title={`Cancel ${a.entryType}`}
                                    disabled={busy}
                                    onClick={() => handleCancelAdvance(a)}
                                  >
                                    <XCircle size={14} />
                                  </button>
                                )}
                              </div>
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                  <PaginationBar {...advancesPag.paginationProps} />
                </>
              )}
            </div>
          )}

          {showSection('CHARGES') && (
            <>
              <div className="card form-card">
                <form onSubmit={handlePostCharge}>
                  <h3 style={{ marginTop: 0 }}>2. Running Charges — Post Inpatient Charge</h3>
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
                        disabled={!canPostNewCharges}
                      />
                    </div>
                    <div className="field">
                      <label>Description <b>*</b></label>
                      <input value={chargeDesc} onChange={e => setChargeDesc(e.target.value)} disabled={!canPostNewCharges} />
                    </div>
                    <div className="field">
                      <label>Qty <b>*</b></label>
                      <input type="number" min="1" value={chargeQty} onChange={e => setChargeQty(e.target.value)} disabled={!canPostNewCharges} />
                    </div>
                    <div className="field">
                      <label>Unit Price (₹) <b>*</b></label>
                      <input type="number" min="0" step="0.01" value={chargeRate} onChange={e => setChargeRate(e.target.value)} disabled={!canPostNewCharges} />
                    </div>
                    <div className="field">
                      <label>Discount (₹)</label>
                      <input type="number" min="0" step="0.01" value={chargeDisc} onChange={e => setChargeDisc(e.target.value)} disabled={!canPostNewCharges} />
                    </div>
                    {(() => {
                      const selectedSvc = services.find(s => String(s.id) === String(selectedServiceId));
                      return selectedSvc?.labTestId ? (
                        <div className="field">
                          <label>Lab Priority</label>
                          <select value={chargePriority} onChange={e => setChargePriority(e.target.value)} disabled={!canPostNewCharges}>
                            <option value="ROUTINE">ROUTINE</option>
                            <option value="STAT">STAT</option>
                          </select>
                        </div>
                      ) : null;
                    })()}
                  </div>
                  <div className="form-actions">
                    <button type="submit" className="btn primary" disabled={busy || !canPostNewCharges}>
                      <PlusCircle size={15} /> Post Charge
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
                            <th>Charge Bill Status</th>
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
                                  <span className="badge reg-new">
                                    Billed ({c.finalBillNo || `#${c.finalBillId}`})
                                  </span>
                                ) : (
                                  <span className="badge">Unbilled</span>
                                )}
                              </td>
                              <td>
                                {canCancelCharge && !c.cancelled && !c.finalBillId && !isLedgerLocked && (
                                  <button
                                    type="button"
                                    className="icon-btn"
                                    title="Cancel unbilled charge"
                                    disabled={busy}
                                    onClick={() => handleCancelCharge(c)}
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
            </>
          )}

          {showSection('FINALIZE') && (
            <div className="card form-card">
              <h3 style={{ marginTop: 0 }}>
                3. Finalize Unbilled Charges ({ledger.unbilledGross > 0 ? `₹${formatWholeMoney(ledger.unbilledGross)}` : 'None'})
              </h3>
              {unbilledGrossNum > 0 && (
                <div
                  style={{
                    display: 'flex',
                    flexWrap: 'wrap',
                    gap: 16,
                    background: '#f8fafc',
                    border: '1px solid #e2e8f0',
                    borderRadius: 8,
                    padding: '10px 14px',
                    marginBottom: 14,
                    fontSize: 13
                  }}
                >
                  <span>Unbilled Gross: <b>₹{formatWholeMoney(unbilledGrossNum)}</b></span>
                  <span>Disc + Charity: <b>₹{formatWholeMoney(finalDiscNum + finalCharityNum)}</b></span>
                  <span>Net Bill: <b>₹{formatWholeMoney(previewNetBill)}</b></span>
                  {finalSponsorNum > 0 && (
                    <span>Sponsor/Ins: <b>₹{formatWholeMoney(finalSponsorNum)}</b></span>
                  )}
                  <span>Patient Payable: <b>₹{formatWholeMoney(previewPatientPayable)}</b></span>
                  <span>Adv Adjusted: <b>₹{formatWholeMoney(previewAdvAdjusted)}</b></span>
                  <span>
                    Remaining Payable:{' '}
                    <b style={{ color: previewRemainingBalance > 0 ? '#b45309' : '#0f766e' }}>
                      ₹{formatWholeMoney(previewRemainingBalance)}
                    </b>
                  </span>
                  <span>
                    After Pay Due: <b>₹{formatWholeMoney(previewBillDue)}</b>
                  </span>
                  {previewExcessAdvance > 0 && (
                    <span style={{ color: '#0f766e' }}>
                      Excess Adv After Bill: <b>₹{formatWholeMoney(previewExcessAdvance)}</b>
                    </span>
                  )}
                </div>
              )}

              <form onSubmit={handleFinalizeBill}>
                <div className="form-grid">
                  <div className="field">
                    <label>Discount (₹)</label>
                    <input type="number" min="0" step="1" value={finalDisc} onChange={e => setFinalDisc(e.target.value)} disabled={isLedgerLocked} />
                  </div>
                  <div className="field">
                    <label>Charity (₹)</label>
                    <input type="number" min="0" step="1" value={finalCharity} onChange={e => setFinalCharity(e.target.value)} disabled={isLedgerLocked} />
                  </div>
                  <div className="field">
                    <label>Insurance / Sponsor Approved (₹)</label>
                    <input
                      type="number"
                      min="0"
                      step="1"
                      max={previewNetBill}
                      value={finalSponsor}
                      onChange={e => setFinalSponsor(e.target.value)}
                      disabled={isLedgerLocked}
                    />
                  </div>
                  <div className="field">
                    <label style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                      <span>Settlement Paid Now (₹)</span>
                      {previewRemainingBalance > 0 && !isLedgerLocked && (
                        <button
                          type="button"
                          className="badge-btn"
                          onClick={() => setFinalPaid(String(roundRupee(previewRemainingBalance)))}
                        >
                          Fill ₹{formatWholeMoney(previewRemainingBalance)}
                        </button>
                      )}
                    </label>
                    <input
                      type="number"
                      min="0"
                      step="1"
                      max={previewRemainingBalance}
                      value={finalPaid}
                      onChange={e => setFinalPaid(e.target.value)}
                      disabled={isLedgerLocked}
                    />
                  </div>
                  <div className="field">
                    <label>Payment Mode</label>
                    <select value={finalMode} onChange={e => setFinalMode(e.target.value)} disabled={isLedgerLocked}>
                      <option value="CASH">Cash</option>
                      <option value="UPI">UPI</option>
                      <option value="CARD">Card</option>
                      <option value="BANK">Bank Transfer</option>
                    </select>
                  </div>
                  <div className="field">
                    <label>Reference No</label>
                    <input value={finalRef} onChange={e => setFinalRef(e.target.value)} disabled={isLedgerLocked} />
                  </div>
                  <div className="field wide">
                    <label>Final Bill Remarks</label>
                    <input value={finalRemarks} onChange={e => setFinalRemarks(e.target.value)} disabled={isLedgerLocked} />
                  </div>
                </div>
                <div className="form-actions">
                  <button
                    type="submit"
                    className="btn primary"
                    disabled={busy || isLedgerLocked || Number(ledger.unbilledGross) <= 0}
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
                          <th>Sponsor</th>
                          <th>Adv Adjusted</th>
                          <th>Paid / Due</th>
                          <th>Excess Adv</th>
                          <th>Bill Status</th>
                          <th>Actions</th>
                        </tr>
                      </thead>
                      <tbody>
                        {finalBillsPag.pagedItems.map(b => (
                          <tr key={b.id}>
                            <td><b>{b.billNo}</b></td>
                            <td>{b.billDate}</td>
                            <td>
                              <b>₹{formatWholeMoney(b.netAmount)}</b>
                              {(Number(b.discountAmount || 0) > 0 || Number(b.charityAmount || 0) > 0) && (
                                <small>Gross ₹{formatWholeMoney(b.grossAmount)}</small>
                              )}
                            </td>
                            <td>₹{formatWholeMoney(b.sponsorAmount || 0)}</td>
                            <td>₹{formatWholeMoney(b.advanceAdjusted)}</td>
                            <td>
                              Paid ₹{formatWholeMoney(b.balancePaid)} · Due ₹{formatWholeMoney(b.dueAmount)}
                            </td>
                            <td>₹{formatWholeMoney(b.refundAmount)}</td>
                            <td>
                              <span
                                className={`badge ${
                                  b.status === 'SETTLED' || (b.status === 'FINALIZED' && Number(b.dueAmount) <= 0)
                                    ? 'reg-new'
                                    : b.status === 'CANCELLED'
                                      ? 'locked-badge'
                                      : ''
                                }`}
                              >
                                {b.status}
                              </span>
                            </td>
                            <td>
                              <div className="row-actions">
                                {Number(b.dueAmount) > 0 && b.status !== 'CANCELLED' && !isLedgerLocked && (
                                  <button type="button" className="badge-btn" disabled={busy} onClick={() => openDueCollect(b)}>
                                    <Wallet size={12} /> Collect Due
                                  </button>
                                )}
                                <button type="button" className="badge-btn" onClick={() => printInterimOrFinalPdf(b, 'print')}>
                                  <Printer size={12} /> Print
                                </button>
                                <button type="button" className="badge-btn" onClick={() => printInterimOrFinalPdf(b, 'download')}>
                                  <FileText size={12} /> PDF
                                </button>
                                {canCancelCharge && b.status !== 'CANCELLED' && !isLedgerLocked && (
                                  <button
                                    type="button"
                                    className="icon-btn"
                                    title={`Void ${b.billNo}`}
                                    disabled={busy}
                                    onClick={() => handleCancelFinalBill(b)}
                                  >
                                    <XCircle size={14} />
                                  </button>
                                )}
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

              {dueTargetBill && (
                <form
                  ref={dueCollectFormRef}
                  onSubmit={handleCollectDueSubmit}
                  style={{
                    marginTop: 16,
                    padding: 14,
                    background: '#f8fafc',
                    border: '1px solid #cbd5e1',
                    borderRadius: 8
                  }}
                >
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
                    <h4 style={{ margin: 0 }}>
                      Collect Due for {dueTargetBill.billNo} (Remaining Due: ₹{formatWholeMoney(dueTargetBill.dueAmount)})
                    </h4>
                    <button type="button" className="badge-btn" onClick={() => setDueTargetBill(null)}>
                      Cancel
                    </button>
                  </div>
                  <div className="form-grid">
                    <div className="field">
                      <label>Amount (₹) <b>*</b></label>
                      <input
                        type="number"
                        min="1"
                        step="1"
                        max={roundRupee(dueTargetBill.dueAmount)}
                        value={duePayAmount}
                        onChange={e => setDuePayAmount(e.target.value)}
                      />
                    </div>
                    <div className="field">
                      <label>Payment Mode</label>
                      <select value={duePayMode} onChange={e => setDuePayMode(e.target.value)}>
                        <option value="CASH">Cash</option>
                        <option value="UPI">UPI</option>
                        <option value="CARD">Card</option>
                        <option value="BANK">Bank Transfer</option>
                      </select>
                    </div>
                    <div className="field">
                      <label>Reference No</label>
                      <input value={duePayRef} onChange={e => setDuePayRef(e.target.value)} />
                    </div>
                    <div className="field wide">
                      <label>Remarks</label>
                      <input value={duePayRemarks} onChange={e => setDuePayRemarks(e.target.value)} />
                    </div>
                  </div>
                  <div className="form-actions">
                    <button type="submit" className="btn primary" disabled={busy}>
                      <Wallet size={15} /> Record Due Payment
                    </button>
                  </div>
                </form>
              )}
            </div>
          )}
        </div>
      )}
    </div>
  );
}
