import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  ArrowLeftRight,
  Banknote,
  BedDouble,
  CheckCircle2,
  ClipboardList,
  Download,
  FileText,
  Lock,
  Plus,
  Printer,
  Receipt,
  RotateCcw,
  Save,
  Search,
  ShoppingBag,
  Trash2,
  Unlock,
  Wallet,
  XCircle
} from 'lucide-react';
import {
  cancelPharmacyIpAdvance,
  collectPharmacyPayment,
  createPharmacySale,
  getPharmacyBatches,
  getPharmacyIpContext,
  getPharmacyIpSummary,
  getPharmacyMedicines,
  recordPharmacyIpAdvance,
  returnPharmacyItems,
  searchIpAdmissions,
  setPharmacyDischargeClearance,
  settlePharmacyIpSummary
} from './api';
import { useAuth } from './AuthContext';
import { calculateRxQuantity, normalizeFrequencyOption } from './clinicalOptions';
import IpPatientPicker from './IpPatientPicker';
import PaginationBar, { usePagination } from './PaginationBar';
import SuggestionSelectInput from './SuggestionSelectInput';
import {
  exportPharmacyBillPdf,
  exportPharmacyIpAdvanceReceiptPdf,
  exportPharmacyIpSummaryBillPdf
} from './pdfReportUtils';
import { extractErrorMessage, formatMoney, formatWholeMoney, getTodayIso, isFormFieldInteraction, roundRupee, scrollElementIntoView } from './opUtils';

const round2 = value => Number((Number(value || 0) + Number.EPSILON).toFixed(2));

export default function PharmacyIpIssueScreen() {
  const { hasPermission } = useAuth();
  const canDispense = hasPermission('PHARMACY_DISPENSE');
  const canCancelAdvance = hasPermission('PHARMACY_MASTER') || hasPermission('BILLING_CANCEL') || canDispense;

  const [notice, setNotice] = useState(null);
  const [admissionFilter, setAdmissionFilter] = useState('ADMITTED');
  const [admissions, setAdmissions] = useState([]);
  const [medicines, setMedicines] = useState([]);
  const [selectedIpid, setSelectedIpid] = useState('');
  const [ipContext, setIpContext] = useState(null);
  const [ipSummary, setIpSummary] = useState(null);
  const [busyContext, setBusyContext] = useState(false);
  const [workspaceTab, setWorkspaceTab] = useState('new_bill');
  const [showMarPanel, setShowMarPanel] = useState(false);
  const [showPatientPicker, setShowPatientPicker] = useState(false);

  // Advance collection form
  const [advEntryType, setAdvEntryType] = useState('ADVANCE');
  const [advAmount, setAdvAmount] = useState('');
  const [advMode, setAdvMode] = useState('CASH');
  const [advRef, setAdvRef] = useState('');
  const [advRemarks, setAdvRemarks] = useState('');
  const [advBusy, setAdvBusy] = useState(false);

  // OP-style IP billing form
  const [medicineSearch, setMedicineSearch] = useState('');
  const [lines, setLines] = useState([]);
  const [settlementMode, setSettlementMode] = useState('ADVANCE');
  const [discountPercent, setDiscountPercent] = useState('0');
  const [advanceToApply, setAdvanceToApply] = useState('0');
  const [advanceManuallyEdited, setAdvanceManuallyEdited] = useState(false);
  const [paidAmount, setPaidAmount] = useState('0');
  const [paidManuallyEdited, setPaidManuallyEdited] = useState(false);
  const [paymentMode, setPaymentMode] = useState('CASH');
  const [issueRemarks, setIssueRemarks] = useState('');
  const [issueBusy, setIssueBusy] = useState(false);
  const [lastBill, setLastBill] = useState(null);
  const ipBillFormRef = useRef(null);
  const ipSaveShortcutRef = useRef(null);

  // Due collection form
  const [collectTarget, setCollectTarget] = useState(null);
  const [collectAmount, setCollectAmount] = useState('');
  const [collectMode, setCollectMode] = useState('CASH');
  const [collectRemarks, setCollectRemarks] = useState('');
  const collectFormRef = useRef(null);

  // Whole summary settlement form
  const [settleUseAdvance, setSettleUseAdvance] = useState(true);
  const [settleCashAmount, setSettleCashAmount] = useState('');
  const [settleMode, setSettleMode] = useState('CASH');
  const [settleRemarks, setSettleRemarks] = useState('');
  const [settleBusy, setSettleBusy] = useState(false);

  // Return items form
  const [returnTarget, setReturnTarget] = useState(null);
  const [returnQtys, setReturnQtys] = useState({});
  const [returnRemarks, setReturnRemarks] = useState('');
  const returnFormRef = useRef(null);
  const getActiveBilledDrugNames = ctx =>
    new Set(
      (ctx?.issuedSales || [])
        .filter(s => s.status !== 'CANCELLED')
        .flatMap(s =>
          (s.items || [])
            .filter(it => Number(it.quantity || 0) - Number(it.returnedQty || 0) > 0)
            .map(it => (it.medicineName || '').trim().toLowerCase())
        )
        .filter(Boolean)
    );

  const isMarOrderBilled = (order, billedNames, medsList) => {
    const q = (order?.drugName || '').trim().toLowerCase();
    if (!q) return false;
    if (billedNames.has(q)) return true;
    const match =
      medsList.find(m => m.name.toLowerCase() === q) ||
      medsList.find(m => m.name.toLowerCase().includes(q) || (m.genericName || '').toLowerCase().includes(q));
    if (match && billedNames.has((match.name || '').trim().toLowerCase())) {
      return true;
    }
    for (const billed of billedNames) {
      if (billed.includes(q) || q.includes(billed)) {
        return true;
      }
    }
    return false;
  };

  const unbilledMarOrders = useMemo(() => {
    const activeOrders = ipContext?.activeMarOrders || [];
    const billedNames = getActiveBilledDrugNames(ipContext);
    return activeOrders.filter(o => !isMarOrderBilled(o, billedNames, medicines));
  }, [ipContext, medicines]);

  const advancesPag = usePagination(ipContext?.advances || [], 10);
  const marOrdersPag = usePagination(unbilledMarOrders, 10);
  const issuedSalesPag = usePagination(ipContext?.issuedSales || [], 10);
  const consolidatedPag = usePagination(ipSummary?.consolidatedItems || [], 10);

  const loadLookups = async (statusFilter = admissionFilter) => {
    try {
      const [admRes, medRes] = await Promise.all([
        searchIpAdmissions('', statusFilter),
        getPharmacyMedicines({ activeOnly: true })
      ]);
      setAdmissions(admRes.data || []);
      setMedicines(medRes.data || []);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load IP patients or medicines.') });
    }
  };

  useEffect(() => {
    loadLookups(admissionFilter);
  }, [admissionFilter]);

  const computeInclusiveMarDays = (startDate, endDate) => {
    if (!startDate || !endDate) return 1;
    const s = new Date(`${startDate}T00:00:00`);
    const e = new Date(`${endDate}T00:00:00`);
    const diff = Math.round((e - s) / 86400000) + 1;
    return Number.isFinite(diff) && diff >= 1 ? diff : 1;
  };

  const loadIpData = async (ipid, autoPopulateMar = false) => {
    if (!ipid) {
      setIpContext(null);
      setIpSummary(null);
      return;
    }
    setBusyContext(true);
    try {
      const [ctxRes, sumRes] = await Promise.all([
        getPharmacyIpContext(ipid),
        getPharmacyIpSummary(ipid)
      ]);
      const ctx = ctxRes.data;
      setIpContext(ctx);
      setIpSummary(sumRes.data);

      if (autoPopulateMar && ctx && ctx.admissionStatus !== 'DISCHARGED') {
        const availAdv = Number(ctx.availableAdvanceBalance || 0);
        setSettlementMode(availAdv > 0 ? 'ADVANCE' : 'PAID_NOW');
        setWorkspaceTab(canDispense ? 'new_bill' : 'bills');
        const activeOrders = ctx.activeMarOrders || [];
        const issuedDrugNames = getActiveBilledDrugNames(ctx);
        let currentMeds = medicines;
        if (currentMeds.length === 0) {
          try {
            const mRes = await getPharmacyMedicines({ activeOnly: true });
            currentMeds = mRes.data || [];
          } catch {
            currentMeds = [];
          }
        }
        let addedCount = 0;
        for (const o of activeOrders) {
          if (isMarOrderBilled(o, issuedDrugNames, currentMeds)) continue;
          const q = (o.drugName || '').trim().toLowerCase();
          const match = currentMeds.find(m => m.name.toLowerCase() === q)
            || currentMeds.find(m => m.name.toLowerCase().includes(q) || (m.genericName || '').toLowerCase().includes(q));
          if (match && Number(match.totalAvailableQty || 0) > 0) {
            const days = computeInclusiveMarDays(o.startDate, o.endDate);
            const qty = calculateRxQuantity(o.frequency, days);
            await addMedLine(match, qty);
            issuedDrugNames.add(match.name.trim().toLowerCase());
            addedCount++;
          }
        }
        if (addedCount > 0) {
          setNotice({
            type: 'success',
            text: `Auto-loaded ${addedCount} un-issued active MAR medication(s) into IP Pharmacy Billing.`
          });
        }
      } else if (autoPopulateMar && ctx) {
        setWorkspaceTab('bills');
      }
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load IP patient pharmacy context.') });
    } finally {
      setBusyContext(false);
    }
  };

  const handleSelectIp = patient => {
    const ipid = patient?.ipid || '';
    if (ipid) {
      setShowPatientPicker(false);
    }
    setSelectedIpid(ipid);
    setNotice(null);
    setLastBill(null);
    setCollectTarget(null);
    setReturnTarget(null);
    setShowMarPanel(false);
    setLines([]);
    setSettlementMode('ADVANCE');
    setDiscountPercent('0');
    setAdvanceToApply('0');
    setAdvanceManuallyEdited(false);
    setPaidAmount('0');
    setPaidManuallyEdited(false);
    loadIpData(ipid, true);
  };

  const availableAdvance = roundRupee(ipContext?.availableAdvanceBalance || 0);

  const totals = useMemo(() => {
    let gross = 0;
    let tax = 0;
    for (const l of lines) {
      const qty = Math.max(0, Number(l.quantity || 0));
      const rate = Math.max(0, Number(l.unitPrice || 0));
      const gst = Math.max(0, Number(l.gstPercent || 0));
      const g = round2(qty * rate);
      const t = round2((g * gst) / 100);
      gross = round2(gross + g);
      tax = round2(tax + t);
    }
    const preDiscount = roundRupee(gross + tax);
    const pct = Math.min(100, Math.max(0, Number(discountPercent || 0)));
    const disc = roundRupee((preDiscount * pct) / 100);
    const net = Math.max(0, preDiscount - disc);
    return { gross, tax, preDiscount, pct, disc, net };
  }, [lines, discountPercent]);

  useEffect(() => {
    if (settlementMode === 'ADVANCE' && availableAdvance <= 0) {
      setSettlementMode('PAID_NOW');
      return;
    }
    const maxAdv = roundRupee(Math.min(availableAdvance, totals.net));
    if (settlementMode === 'ADVANCE') {
      setAdvanceToApply(String(maxAdv));
      setPaidAmount(String(Math.max(0, roundRupee(totals.net - maxAdv))));
      return;
    }
    if (settlementMode === 'PAID_NOW') {
      setAdvanceToApply('0');
      setPaidAmount(String(roundRupee(totals.net)));
      return;
    }
    const effectiveAdv = roundRupee(advanceToApply || 0);
    if (!advanceManuallyEdited) {
      setAdvanceToApply(String(maxAdv));
    } else if (effectiveAdv > maxAdv) {
      setAdvanceToApply(String(maxAdv));
    }
    if (!paidManuallyEdited) {
      setPaidAmount('0');
    }
  }, [totals.net, availableAdvance, settlementMode, advanceManuallyEdited, paidManuallyEdited]);

  useEffect(() => {
    if (!ipSummary) return;
    const totalDue = roundRupee(ipSummary.totalDueBalance || 0);
    const availAdv = roundRupee(ipSummary.availableAdvanceBalance || 0);
    const advCover = settleUseAdvance ? Math.min(totalDue, availAdv) : 0;
    const remCash = Math.max(0, totalDue - advCover);
    setSettleCashAmount(String(roundRupee(remCash)));
  }, [ipSummary, settleUseAdvance]);

  const updateLine = (idx, patch) => {
    setLines(prev => prev.map((r, i) => (i === idx ? { ...r, ...patch } : r)));
  };

  const addMedLine = async (med, initialQty = 1) => {
    if (!med) return;
    let validBatches = [];
    try {
      const bRes = await getPharmacyBatches({ medicineId: med.id, inStockOnly: true, page: 0, size: 50 });
      validBatches = (bRes.data?.content || []).filter(b => !b.expired && b.active);
    } catch {
      validBatches = [];
    }
    const fefoRate = validBatches[0]?.saleRate ?? med.defaultSaleRate ?? med.mrp ?? 0;
    const fefoGst = validBatches[0]?.gstPercent ?? med.gstPercent ?? 5;
    setLines(prev => [
      ...prev,
      {
        medicineId: med.id,
        itemCode: med.itemCode,
        medicineName: med.name,
        genericName: med.genericName || '',
        unitName: med.unitName || 'TAB',
        availableQty: med.totalAvailableQty || 0,
        batchId: '',
        quantity: Math.max(1, Number(initialQty || 1)),
        unitPrice: fefoRate,
        gstPercent: fefoGst,
        batches: validBatches
      }
    ]);
  };

  const handleBatchChange = (idx, batchId) => {
    const line = lines[idx];
    const b = (line.batches || []).find(x => String(x.id) === String(batchId));
    if (b) {
      updateLine(idx, { batchId, unitPrice: b.saleRate, gstPercent: b.gstPercent });
    } else {
      const first = line.batches?.[0];
      updateLine(idx, {
        batchId: '',
        unitPrice: first?.saleRate ?? line.unitPrice,
        gstPercent: first?.gstPercent ?? line.gstPercent
      });
    }
  };

  const quickMatchMarDrug = (drugName, initialQty = 1) => {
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
        text: `No exact catalogue match found for "${drugName}". Pick the medicine manually in the billing section below.`
      });
      return;
    }
    addMedLine(match, initialQty);
  };

  const submitIpAdvance = async e => {
    e.preventDefault();
    if (!ipContext?.ipid) return;
    if (!advAmount || Number(advAmount) <= 0) {
      setNotice({ type: 'error', text: 'Enter a valid advance or refund amount.' });
      return;
    }
    setAdvBusy(true);
    setNotice(null);
    try {
      const res = await recordPharmacyIpAdvance({
        ipid: ipContext.ipid,
        amount: roundRupee(advAmount),
        paymentMode: advMode,
        entryType: advEntryType,
        referenceNo: advRef.trim() || null,
        remarks: advRemarks.trim() || null
      });
      setNotice({
        type: 'success',
        text: `Recorded ${res.data.entryType} receipt ${res.data.receiptNo} (₹${formatWholeMoney(res.data.amount)}).`
      });
      setAdvAmount('');
      setAdvRef('');
      setAdvRemarks('');
      await loadIpData(ipContext.ipid);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to record IP pharmacy advance.') });
    } finally {
      setAdvBusy(false);
    }
  };

  const handleCancelAdvance = async adv => {
    if (!window.confirm(`Cancel advance receipt ${adv.receiptNo} (₹${formatMoney(adv.amount)})?`)) return;
    setNotice(null);
    try {
      await cancelPharmacyIpAdvance(adv.id);
      setNotice({ type: 'success', text: `Cancelled receipt ${adv.receiptNo}.` });
      await loadIpData(ipContext.ipid);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Unable to cancel advance entry.') });
    }
  };

  const saveIpBill = async (andPrint = false) => {
    if (!ipContext?.ipid) return;
    setNotice(null);
    const valid = lines.filter(l => l.medicineId && Number(l.quantity) > 0);
    if (valid.length === 0) {
      setNotice({ type: 'error', text: 'Add at least one medicine line to generate IP pharmacy bill.' });
      return;
    }
    setIssueBusy(true);
    try {
      const res = await createPharmacySale({
        encounterType: 'IP',
        ipid: ipContext.ipid,
        billDate: getTodayIso(),
        discountAmount: roundRupee(totals.disc),
        advanceAmount: advanceToApply === '' ? 0 : roundRupee(advanceToApply),
        paidAmount: paidAmount === '' ? 0 : roundRupee(paidAmount),
        paymentMode,
        remarks: issueRemarks.trim() || `Ward ${ipContext.wardName} / Bed ${ipContext.bedNumber}`,
        items: valid.map(l => ({
          medicineId: Number(l.medicineId),
          batchId: l.batchId ? Number(l.batchId) : null,
          quantity: Number(l.quantity),
          unitPrice: Number(l.unitPrice),
          gstPercent: Number(l.gstPercent)
        }))
      });
      setLastBill(res.data);
      setNotice({
        type: 'success',
        text: `Generated IP Pharmacy Bill ${res.data.billNo} (Net ₹${formatMoney(res.data.netAmount)} · Status ${res.data.status}).`
      });
      if (andPrint) {
        exportPharmacyBillPdf({
          sale: res.data,
          action: 'print',
          onPopupBlocked: msg => setNotice({ type: 'error', text: msg })
        });
      }
      setLines([]);
      setMedicineSearch('');
      setDiscountPercent('0');
      setAdvanceToApply('0');
      setAdvanceManuallyEdited(false);
      setPaidAmount('0');
      setPaidManuallyEdited(false);
      setIssueRemarks('');
      await Promise.all([loadIpData(ipContext.ipid), loadLookups(admissionFilter)]);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to create IP pharmacy bill.') });
    } finally {
      setIssueBusy(false);
    }
  };

  const triggerIpBillSave = (andPrint = false) => {
    if (issueBusy || !canDispense || !ipContext?.ipid || ipContext.admissionStatus === 'DISCHARGED') return;
    saveIpBill(andPrint);
  };

  ipSaveShortcutRef.current = triggerIpBillSave;

  useEffect(() => {
    if (!canDispense || !ipContext?.ipid || ipContext.admissionStatus === 'DISCHARGED') return;
    const onKeyDown = e => {
      const activeForm = document.activeElement?.closest?.('form');
      if (activeForm && ipBillFormRef.current && activeForm !== ipBillFormRef.current) return;
      if (e.altKey && !e.ctrlKey && !e.metaKey) {
        const key = e.key.toLowerCase();
        if (key === 's') {
          e.preventDefault();
          ipSaveShortcutRef.current?.(false);
        } else if (key === 'p') {
          e.preventDefault();
          ipSaveShortcutRef.current?.(true);
        }
      } else if ((e.ctrlKey || e.metaKey) && !e.altKey && e.key.toLowerCase() === 's') {
        e.preventDefault();
        ipSaveShortcutRef.current?.(false);
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [canDispense, ipContext?.ipid, ipContext?.admissionStatus]);

  const submitIpBill = e => {
    e.preventDefault();
    triggerIpBillSave(false);
  };

  useEffect(() => {
    if (returnTarget && returnFormRef.current) {
      scrollElementIntoView(returnFormRef.current, 'start');
    }
  }, [returnTarget]);

  useEffect(() => {
    if (collectTarget && collectFormRef.current) {
      scrollElementIntoView(collectFormRef.current, 'start');
    }
  }, [collectTarget]);

  const clearErrorOnInteract = e => {
    if (notice?.type === 'error' && isFormFieldInteraction(e)) {
      setNotice(null);
    }
  };

  const submitCollectDue = async e => {
    e.preventDefault();
    if (!collectTarget) return;
    setNotice(null);
    try {
      const res = await collectPharmacyPayment(collectTarget.id, {
        amount: roundRupee(collectAmount),
        paymentMode: collectMode,
        remarks: collectRemarks.trim() || 'IP Pharmacy due payment collected'
      });
      setNotice({
        type: 'success',
        text: `Collected ₹${formatWholeMoney(collectAmount)} for ${res.data.billNo} (${res.data.status}).`
      });
      setCollectTarget(null);
      setCollectRemarks('');
      await loadIpData(ipContext.ipid);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'IP due payment failed.') });
    }
  };

  const submitSettleSummary = async e => {
    e.preventDefault();
    if (!ipContext?.ipid) return;
    setSettleBusy(true);
    setNotice(null);
    try {
      const res = await settlePharmacyIpSummary({
        ipid: ipContext.ipid,
        useAvailableAdvance: settleUseAdvance,
        cashAmount: settleCashAmount === '' ? 0 : roundRupee(settleCashAmount),
        paymentMode: settleMode,
        remarks: settleRemarks.trim() || 'Consolidated IP Pharmacy settlement'
      });
      setIpSummary(res.data);
      setNotice({
        type: 'success',
        text: `IP Pharmacy summary dues updated. Remaining Due: ₹${formatWholeMoney(res.data.totalDueBalance)}.`
      });
      setSettleRemarks('');
      await loadIpData(ipContext.ipid);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Summary bill settlement failed.') });
    } finally {
      setSettleBusy(false);
    }
  };

  const toggleClearance = async nextCleared => {
    if (!ipContext?.ipid) return;
    setNotice(null);
    try {
      const res = await setPharmacyDischargeClearance(ipContext.ipid, nextCleared);
      setIpContext(res.data);
      const dsCode = res.data?.dischargeSummaryCode ? ` (${res.data.dischargeSummaryCode})` : '';
      setNotice({
        type: 'success',
        text: nextCleared
          ? `IP Pharmacy Billing closed for ${ipContext.ipid} and synced Pharmacy Cleared to Discharge Summary${dsCode}.`
          : `IP Pharmacy Billing reopened and clearance revoked in Discharge Summary${dsCode}.`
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
    if (!returnRemarks.trim()) {
      setNotice({ type: 'error', text: 'Return reason is required.' });
      return;
    }
    setNotice(null);
    try {
      const res = await returnPharmacyItems(returnTarget.id, {
        remarks: returnRemarks.trim(),
        items: reqItems
      });
      setNotice({
        type: 'success',
        text: `Returned stock on ${res.data.billNo}; unused advance/bill balance updated.`
      });
      setReturnTarget(null);
      await Promise.all([loadIpData(ipContext.ipid), loadLookups(admissionFilter)]);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'IP return failed.') });
    }
  };

  const effectiveAdvPreview = Math.min(
    availableAdvance,
    totals.net,
    Math.max(0, roundRupee(advanceToApply || 0))
  );
  const paidPreview = Math.max(0, roundRupee(paidAmount || 0));
  const duePreview = Math.max(0, roundRupee(totals.net - effectiveAdvPreview - paidPreview));
  const remainingAfterAdv = Math.max(0, roundRupee(totals.net - effectiveAdvPreview));
  const canCreateBill = Boolean(canDispense && ipContext && ipContext.admissionStatus !== 'DISCHARGED');
  const activeWorkspaceTab = !canCreateBill && workspaceTab === 'new_bill' ? 'bills' : workspaceTab;
  const latestBill =
    lastBill && (!ipContext?.ipid || lastBill.ipid === ipContext.ipid)
      ? lastBill
      : ipContext?.issuedSales?.[0] || null;
  const dueBalanceNum = roundRupee(ipContext?.totalDueBalance || 0);
  const summaryDueNum = roundRupee(ipSummary?.totalDueBalance ?? dueBalanceNum);
  const discountPctLabel = totals.pct.toFixed(2).replace(/\.00$/, '');

  const handleMatchPayable = () => {
    if (settlementMode === 'PAID_NOW') {
      setPaidManuallyEdited(false);
      setPaidAmount(String(roundRupee(totals.net)));
    } else if (settlementMode === 'SPLIT') {
      setPaidManuallyEdited(true);
      setPaidAmount(String(roundRupee(remainingAfterAdv)));
    } else {
      setPaidManuallyEdited(false);
      setPaidAmount(String(roundRupee(remainingAfterAdv)));
    }
  };

  const showSelectorCard = (!ipContext && !busyContext) || showPatientPicker;

  return (
    <div className="old-reg-stack">
      {notice && (
        <div className={`notice ${notice.type}`}>
          <span>{notice.text}</span>
          <button type="button" className="notice-close" onClick={() => setNotice(null)} aria-label="Dismiss message">
            ×
          </button>
        </div>
      )}

      {showSelectorCard && (
        <div className="card form-card">
          <div className="section-title" style={{ marginTop: 0, justifyContent: 'space-between', flexWrap: 'wrap' }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 11 }}>
              <div className="section-icon"><BedDouble size={18} /></div>
              <div>
                <h2>{ipContext ? 'Change IP Patient' : 'Select an IP Patient'}</h2>
                <p>Filter by admission status or department and search by Name, IPID, or Bed.</p>
              </div>
            </div>
            <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
              <div className="phm-seg" role="group" aria-label="Filter IP Admissions">
                <button
                  type="button"
                  className={admissionFilter === 'ADMITTED' ? 'active' : ''}
                  onClick={() => setAdmissionFilter('ADMITTED')}
                >
                  Admitted Only
                </button>
                <button
                  type="button"
                  className={admissionFilter === 'ALL' ? 'active' : ''}
                  onClick={() => setAdmissionFilter('ALL')}
                >
                  All Admissions
                </button>
              </div>
              {ipContext && (
                <button
                  type="button"
                  className="btn light btn-sm"
                  onClick={() => setShowPatientPicker(false)}
                >
                  Cancel
                </button>
              )}
            </div>
          </div>

          <div className="field">
            <IpPatientPicker
              patients={admissions}
              selectedIpid={showPatientPicker ? '' : selectedIpid}
              onSelect={handleSelectIp}
              allowClear={!showPatientPicker}
              placeholder="Click to browse or search IP patient by Name / IPID / Bed..."
            />
          </div>
        </div>
      )}

      {busyContext && <div className="card form-card">Loading inpatient pharmacy ledger &amp; summary...</div>}

      {ipContext && (
        <>
          <div className="phm-ip-banner">
            <div className="phm-ip-banner-top">
              <div>
                <div className="phm-ip-patient-line">
                  <h2>{ipContext.patientName}</h2>
                  <span className="phm-pill neutral">{ipContext.ipid}</span>
                  <span className={`phm-pill ${ipContext.admissionStatus === 'DISCHARGED' ? 'neutral' : 'success'}`}>
                    {ipContext.admissionStatus}
                  </span>
                  <span className={`phm-pill ${ipContext.pharmacyCleared ? 'success' : 'teal'}`}>
                    {ipContext.pharmacyCleared ? 'BILLING CLOSED' : 'BILLING OPEN'}
                    {ipContext.dischargeSummaryCode ? ` (${ipContext.dischargeSummaryCode})` : ''}
                  </span>
                </div>
                <p className="phm-ip-submeta">
                  UHID: {ipContext.pmrn} · Ward: {ipContext.wardName} / Bed {ipContext.bedNumber} · Dr. {ipContext.doctorName}
                </p>
              </div>
              <div className="phm-ip-banner-actions">
                <button
                  type="button"
                  className="btn outline btn-sm"
                  onClick={() => setShowPatientPicker(v => !v)}
                >
                  <ArrowLeftRight size={14} />
                  {showPatientPicker ? 'Hide Selector' : 'Change Patient'}
                </button>
                {ipSummary && (
                  <>
                    <button
                      type="button"
                      className="btn outline btn-sm"
                      onClick={() => exportPharmacyIpSummaryBillPdf({ summary: ipSummary, action: 'print' })}
                    >
                      <Printer size={14} /> Print Summary
                    </button>
                    <button
                      type="button"
                      className="btn outline btn-sm"
                      onClick={() => exportPharmacyIpSummaryBillPdf({ summary: ipSummary, action: 'download' })}
                    >
                      <FileText size={14} /> Summary PDF
                    </button>
                  </>
                )}
                {canDispense && ipContext.dischargeSummaryStatus !== 'FINALIZED' && (
                  <button
                    type="button"
                    className={`btn btn-sm ${ipContext.pharmacyCleared ? 'phm-btn-reopen-billing' : 'phm-btn-close-billing'}`}
                    onClick={() => toggleClearance(!ipContext.pharmacyCleared)}
                  >
                    {ipContext.pharmacyCleared ? <Unlock size={14} /> : <Lock size={14} />}
                    {ipContext.pharmacyCleared ? 'Reopen Billing' : 'Close Billing'}
                  </button>
                )}
              </div>
            </div>

            <div className="phm-ip-kpi-grid">
              <div className="phm-ip-kpi">
                <small>Total Billed (Net)</small>
                <strong>₹{formatWholeMoney(ipContext.totalIpPharmacyBilled)}</strong>
              </div>
              <div className="phm-ip-kpi">
                <small>Advance Collected</small>
                <strong>₹{formatWholeMoney(ipContext.totalAdvanceCollected)}</strong>
              </div>
              <div className="phm-ip-kpi">
                <small>Advance Adjusted</small>
                <strong>₹{formatWholeMoney(ipContext.totalAdvanceAdjusted)}</strong>
              </div>
              <div className="phm-ip-kpi teal">
                <small>Available Advance</small>
                <strong>₹{formatWholeMoney(ipContext.availableAdvanceBalance)}</strong>
              </div>
              <div className="phm-ip-kpi teal">
                <small>Direct Bills Paid</small>
                <strong>₹{formatWholeMoney(ipContext.totalDirectPaid)}</strong>
              </div>
              <div className={`phm-ip-kpi ${dueBalanceNum > 0 ? 'due' : 'clear'}`}>
                <small>Net Due Balance</small>
                <strong>₹{formatWholeMoney(ipContext.totalDueBalance)}</strong>
              </div>
            </div>
          </div>

          <div className="phm-ip-subtabs-row">
            <div className="phm-ip-subtabs" role="tablist" aria-label="IP Pharmacy Workspace">
              {canCreateBill && (
                <button
                  type="button"
                  role="tab"
                  aria-selected={activeWorkspaceTab === 'new_bill'}
                  className={`phm-ip-subtab ${activeWorkspaceTab === 'new_bill' ? 'active' : ''}`}
                  onClick={() => setWorkspaceTab('new_bill')}
                >
                  <Receipt size={15} /> New Bill &amp; MAR
                </button>
              )}
              <button
                type="button"
                role="tab"
                aria-selected={activeWorkspaceTab === 'bills'}
                className={`phm-ip-subtab ${activeWorkspaceTab === 'bills' ? 'active' : ''}`}
                onClick={() => setWorkspaceTab('bills')}
              >
                <ShoppingBag size={15} /> Bills &amp; Collection ({(ipContext.issuedSales || []).length})
              </button>
              <button
                type="button"
                role="tab"
                aria-selected={activeWorkspaceTab === 'advance'}
                className={`phm-ip-subtab ${activeWorkspaceTab === 'advance' ? 'active' : ''}`}
                onClick={() => setWorkspaceTab('advance')}
              >
                <Wallet size={15} /> Advance Wallet (₹{formatWholeMoney(ipContext.availableAdvanceBalance)})
              </button>
              <button
                type="button"
                role="tab"
                aria-selected={activeWorkspaceTab === 'summary'}
                className={`phm-ip-subtab ${activeWorkspaceTab === 'summary' ? 'active' : ''}`}
                onClick={() => setWorkspaceTab('summary')}
              >
                <FileText size={15} /> Whole Summary &amp; Dues (₹{formatWholeMoney(summaryDueNum)})
              </button>
            </div>
            {latestBill && (
              <div className="phm-ip-latest">
                Latest: {latestBill.billNo} ({latestBill.status})
              </div>
            )}
          </div>

          {/* Sub-Tab 1: New Bill & MAR */}
          {activeWorkspaceTab === 'new_bill' && canCreateBill && (
            <>
              <form
                ref={ipBillFormRef}
                className="card form-card"
                style={{ padding: '20px 22px' }}
                onSubmit={submitIpBill}
                onMouseDownCapture={clearErrorOnInteract}
                onFocusCapture={clearErrorOnInteract}
                onChangeCapture={clearErrorOnInteract}
              >
                <div className="phm-bill-head">
                  <div className="section-title" style={{ margin: 0 }}>
                    <div className="section-icon"><Receipt size={18} /></div>
                    <div>
                      <h2>New IP Pharmacy Bill ({ipContext.ipid})</h2>
                      <p>Add medicines, review sequential bill calculation, and collect payment or adjust advance.</p>
                    </div>
                  </div>
                  <div className="phm-bill-head-badges">
                    <button
                      type="button"
                      className={`phm-pill ${unbilledMarOrders.length > 0 ? 'amber' : 'neutral'}`}
                      style={{ cursor: 'pointer' }}
                      onClick={() => setShowMarPanel(v => !v)}
                      title="Toggle Active Nursing MAR Orders panel"
                    >
                      MAR Pending: {unbilledMarOrders.length}
                    </button>
                    <span className="phm-pill teal">
                      {lines.length} {lines.length === 1 ? 'item' : 'items'}
                    </span>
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
                    leadingIcon={<Search size={16} />}
                    clearOnSelect
                  />
                </div>

                {lines.length === 0 ? (
                  <div className="empty" style={{ marginBottom: 18 }}>
                    Search and select a medicine above (or click Match &amp; Add on an active MAR order).
                  </div>
                ) : (
                  <div className="phm-lines-box">
                    <table className="phm-lines-table">
                      <thead>
                        <tr>
                          <th style={{ minWidth: 210 }}>Medicine</th>
                          <th style={{ minWidth: 220 }}>Batch (FEFO Default)</th>
                          <th style={{ width: 82 }}>Qty</th>
                          <th style={{ width: 102 }}>Rate (₹)</th>
                          <th style={{ width: 82 }}>GST %</th>
                          <th style={{ width: 105, textAlign: 'right' }}>Line Total</th>
                          <th style={{ width: 52 }}></th>
                        </tr>
                      </thead>
                      <tbody>
                        {lines.map((l, idx) => {
                          const g = round2(Math.max(0, Number(l.quantity || 0)) * Math.max(0, Number(l.unitPrice || 0)));
                          const t = round2((g * Math.max(0, Number(l.gstPercent || 0))) / 100);
                          const lineTotal = round2(g + t);
                          const selectedBatch = l.batchId
                            ? (l.batches || []).find(b => String(b.id) === String(l.batchId))
                            : (l.batches || [])[0];
                          return (
                            <tr key={`${l.medicineId}-${idx}`}>
                              <td>
                                <b>{l.medicineName}</b>
                                <small>{l.itemCode} · Stock: {l.availableQty} {l.unitName}</small>
                              </td>
                              <td>
                                <select
                                  className="phm-batch-select"
                                  value={l.batchId}
                                  title={
                                    selectedBatch
                                      ? `${l.batchId ? 'Selected Batch' : 'Auto FEFO'}: ${selectedBatch.batchNo} (Qty ${selectedBatch.availableQty} · Exp ${selectedBatch.expiryDate})`
                                      : 'FEFO (Auto)'
                                  }
                                  onChange={e => handleBatchChange(idx, e.target.value)}
                                >
                                  <option value="">FEFO (Auto)</option>
                                  {(l.batches || []).map(b => (
                                    <option key={b.id} value={b.id}>
                                      {b.batchNo} (Qty {b.availableQty} · Exp {b.expiryDate})
                                    </option>
                                  ))}
                                </select>
                              </td>
                              <td>
                                <input
                                  type="number"
                                  min="1"
                                  className="count-input phm-line-input"
                                  style={{ width: 68 }}
                                  value={l.quantity}
                                  onChange={e => updateLine(idx, { quantity: e.target.value })}
                                />
                              </td>
                              <td>
                                <input
                                  type="number"
                                  step="0.01"
                                  min="0"
                                  className="count-input phm-line-input"
                                  style={{ width: 88 }}
                                  value={l.unitPrice}
                                  onChange={e => updateLine(idx, { unitPrice: e.target.value })}
                                />
                              </td>
                              <td>
                                <input
                                  type="number"
                                  step="0.01"
                                  min="0"
                                  className="count-input phm-line-input"
                                  style={{ width: 68 }}
                                  value={l.gstPercent}
                                  onChange={e => updateLine(idx, { gstPercent: e.target.value })}
                                />
                              </td>
                              <td style={{ textAlign: 'right' }}><b>₹{formatMoney(lineTotal)}</b></td>
                              <td style={{ textAlign: 'center' }}>
                                <button
                                  type="button"
                                  className="phm-line-del"
                                  title="Remove item"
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

                <div className="phm-bill-split">
                  <div>
                    <h3 className="phm-panel-title">Settlement &amp; Adjustments</h3>
                    <div className="phm-settle-grid">
                      <div className="field">
                        <label>Settlement Type</label>
                        <select
                          value={settlementMode}
                          onChange={e => {
                            setSettlementMode(e.target.value);
                            setAdvanceManuallyEdited(false);
                            setPaidManuallyEdited(false);
                          }}
                        >
                          <option value="ADVANCE" disabled={availableAdvance <= 0}>
                            Adjust from Advance {availableAdvance <= 0 ? '(No Balance)' : `(₹${formatWholeMoney(availableAdvance)})`}
                          </option>
                          <option value="PAID_NOW">Paid Now (Cash / UPI / Card)</option>
                          <option value="SPLIT">Split / Credit Due</option>
                        </select>
                      </div>
                      <div className="field">
                        <label>Payment Mode</label>
                        <select
                          value={paymentMode}
                          disabled={settlementMode !== 'PAID_NOW' && paidPreview <= 0}
                          onChange={e => setPaymentMode(e.target.value)}
                        >
                          <option value="CASH">Cash</option>
                          <option value="UPI">UPI</option>
                          <option value="CARD">Card</option>
                        </select>
                      </div>

                      <div className="field">
                        <div className="phm-field-label-row">
                          <label>Discount (%)</label>
                          <span className="phm-field-hint">-₹{formatWholeMoney(totals.disc)}</span>
                        </div>
                        <input
                          type="number"
                          step="0.01"
                          min="0"
                          max="100"
                          value={discountPercent}
                          onChange={e => setDiscountPercent(e.target.value)}
                        />
                      </div>

                      <div className="field">
                        <div className="phm-field-label-row">
                          <label>Use IP Advance (₹)</label>
                          <span className="phm-field-hint muted">Avail: ₹{formatWholeMoney(availableAdvance)}</span>
                        </div>
                        <input
                          type="number"
                          step="1"
                          min="0"
                          max={Math.min(availableAdvance, totals.net)}
                          disabled={settlementMode !== 'SPLIT'}
                          value={advanceToApply}
                          onChange={e => {
                            setAdvanceManuallyEdited(true);
                            setAdvanceToApply(e.target.value);
                          }}
                        />
                      </div>

                      <div className="field">
                        <div className="phm-field-label-row">
                          <label>Paid Now (₹)</label>
                          <button type="button" className="phm-match-link" onClick={handleMatchPayable}>
                            Match payable
                          </button>
                        </div>
                        <input
                          type="number"
                          step="1"
                          min="0"
                          max={remainingAfterAdv}
                          disabled={settlementMode !== 'SPLIT'}
                          value={paidAmount}
                          onChange={e => {
                            setPaidManuallyEdited(true);
                            setPaidAmount(e.target.value);
                          }}
                        />
                      </div>

                      <div className="field">
                        <label>Remarks</label>
                        <input
                          value={issueRemarks}
                          onChange={e => setIssueRemarks(e.target.value)}
                          placeholder="Ward / billing note"
                        />
                      </div>
                    </div>
                  </div>

                  <div>
                    <div className="phm-panel-title">
                      <span>Bill Summary (Calculation Order)</span>
                      <span
                        className={`phm-pill ${
                          lines.length === 0 ? 'neutral' : duePreview <= 0 ? 'success' : 'amber'
                        }`}
                      >
                        {lines.length === 0
                          ? 'No Items'
                          : duePreview <= 0
                            ? 'Settled'
                            : `Due ₹${formatWholeMoney(duePreview)}`}
                      </span>
                    </div>
                    <div className="phm-calc-box">
                      <div className="phm-calc-row">
                        <span>1. Gross Amount (Excl. GST)</span>
                        <strong>₹{formatMoney(totals.gross)}</strong>
                      </div>
                      <div className="phm-calc-row">
                        <span>2. Add: GST Tax</span>
                        <strong>+₹{formatMoney(totals.tax)}</strong>
                      </div>
                      <div className="phm-calc-row subtotal">
                        <span>3. Total Amount (Incl. GST)</span>
                        <span>₹{formatWholeMoney(totals.preDiscount)}</span>
                      </div>
                      <div className="phm-calc-row discount">
                        <span>4. Less: Discount ({discountPctLabel}%)</span>
                        <span>-₹{formatWholeMoney(totals.disc)}</span>
                      </div>
                      <div className="phm-calc-row net">
                        <span>5. Net Payable (After Discount)</span>
                        <span>₹{formatWholeMoney(totals.net)}</span>
                      </div>
                      {!(settlementMode === 'PAID_NOW' && ['CASH', 'UPI', 'CARD'].includes(paymentMode)) && (
                        <>
                          <div className="phm-calc-row">
                            <span>6. Less: IP Advance Adjusted</span>
                            <strong>-₹{formatWholeMoney(effectiveAdvPreview)}</strong>
                          </div>
                          <div className="phm-calc-row">
                            <span>7. Less: Paid Now</span>
                            <strong>-₹{formatWholeMoney(paidPreview)}</strong>
                          </div>
                          <div className="phm-calc-row due">
                            <span>8. Bill Due Balance</span>
                            <span style={{ color: duePreview > 0 ? '#b91c1c' : '#0f766e' }}>
                              ₹{formatWholeMoney(duePreview)}
                            </span>
                          </div>
                        </>
                      )}
                    </div>
                  </div>
                </div>

                <div className="phm-bill-footer">
                  <div className="phm-bill-footer-summary">
                    <CheckCircle2 size={15} color="#0f766e" />
                    <span>
                      Total ₹{formatWholeMoney(totals.net)} · Discount ₹{formatWholeMoney(totals.disc)} ·{' '}
                      {effectiveAdvPreview > 0 ? `Adv ₹${formatWholeMoney(effectiveAdvPreview)} · ` : ''}
                      Paid ₹{formatWholeMoney(paidPreview)} · Due ₹{formatWholeMoney(duePreview)}
                    </span>
                  </div>
                  <div className="actions">
                    <button
                      type="submit"
                      disabled={issueBusy}
                      className="btn outline"
                      accessKey="s"
                      title="Shortcut: Alt + S"
                    >
                      <Save size={15} />
                      <span>
                        {issueBusy ? 'Saving...' : (
                          <>
                            <u style={{ textUnderlineOffset: 3 }}>S</u>ave
                          </>
                        )}
                      </span>
                    </button>
                    <button
                      type="button"
                      disabled={issueBusy}
                      className="btn primary"
                      accessKey="p"
                      title="Shortcut: Alt + P"
                      onClick={() => triggerIpBillSave(true)}
                    >
                      <Printer size={15} />
                      <span>
                        {issueBusy ? 'Saving...' : (
                          <>
                            Save &amp; <u style={{ textUnderlineOffset: 3 }}>P</u>rint
                          </>
                        )}
                      </span>
                    </button>
                  </div>
                </div>
              </form>

              {(unbilledMarOrders.length > 0 || showMarPanel) && (
                <div className="card search-card">
                  <div className="section-title" style={{ marginTop: 0 }}>
                    <div className="section-icon"><ClipboardList size={18} /></div>
                    <div>
                      <h2>Active Nursing MAR Orders ({unbilledMarOrders.length})</h2>
                      <p>Only unbilled active medication orders appear here; click Match &amp; Add to copy into IP Pharmacy Billing.</p>
                    </div>
                  </div>

                  {unbilledMarOrders.length === 0 ? (
                    <div className="empty">No unbilled active medication orders on Nursing MAR for this patient.</div>
                  ) : (
                    <>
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
                            {marOrdersPag.pagedItems.map(o => (
                              <tr key={o.id}>
                                <td><b>{o.orderCode}</b></td>
                                <td>
                                  <b>{o.drugName}</b>
                                  <small>{o.scheduleTimes} {o.instructions ? `· ${o.instructions}` : ''}</small>
                                </td>
                                <td>{o.dose} · {o.route} · {normalizeFrequencyOption(o.frequency)}</td>
                                <td>{o.orderedByDoctor || '-'}</td>
                                {canDispense && (
                                  <td>
                                    <button
                                      type="button"
                                      className="btn outline btn-sm"
                                      onClick={() => quickMatchMarDrug(o.drugName, calculateRxQuantity(o.frequency, computeInclusiveMarDays(o.startDate, o.endDate)))}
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
                      <PaginationBar {...marOrdersPag.paginationProps} />
                    </>
                  )}
                </div>
              )}
            </>
          )}

          {/* Sub-Tab 2: Bills & Collection */}
          {activeWorkspaceTab === 'bills' && (
            <>
              {lastBill && (
                <div className="saved-ticket">
                  <div>
                    <b>Latest IP Pharmacy Bill Generated: {lastBill.billNo}</b>
                    <span>
                      {lastBill.customerName} ({lastBill.ipid}) · Net ₹{formatWholeMoney(lastBill.netAmount)} · Adv Adj ₹{formatWholeMoney(lastBill.advanceAdjusted)} · Paid ₹{formatWholeMoney(lastBill.paidAmount)} · Due ₹{formatWholeMoney(lastBill.dueAmount)} · Status {lastBill.status}
                    </span>
                  </div>
                  <div className="actions">
                    <button
                      type="button"
                      className="btn outline btn-sm"
                      onClick={() => exportPharmacyBillPdf({ sale: lastBill, action: 'print' })}
                    >
                      <Printer size={14} /> Print Bill
                    </button>
                    <button
                      type="button"
                      className="btn light btn-sm"
                      onClick={() => exportPharmacyBillPdf({ sale: lastBill, action: 'download' })}
                    >
                      <Download size={14} /> Download PDF
                    </button>
                  </div>
                </div>
              )}

              {collectTarget && (
                <form ref={collectFormRef} className="card form-card" onSubmit={submitCollectDue}>
                  <div className="section-heading-row" style={{ marginBottom: 14 }}>
                    <h2 style={{ margin: 0, fontSize: 16 }}>
                      Collect Due for {collectTarget.billNo} (Due: ₹{formatWholeMoney(collectTarget.dueAmount)})
                    </h2>
                    <button type="button" className="btn light btn-sm" onClick={() => setCollectTarget(null)}>Cancel</button>
                  </div>
                  <div className="four-col-grid">
                    <div className="field">
                      <label>Collect Amount (₹) <b>*</b></label>
                      <input
                        type="number"
                        step="1"
                        min="1"
                        max={collectMode === 'ADVANCE_ADJ' ? Math.min(roundRupee(collectTarget.dueAmount), availableAdvance) : roundRupee(collectTarget.dueAmount)}
                        value={collectAmount}
                        onChange={e => setCollectAmount(e.target.value)}
                        required
                      />
                    </div>
                    <div className="field">
                      <label>Payment Mode</label>
                      <select value={collectMode} onChange={e => setCollectMode(e.target.value)}>
                        <option value="CASH">Cash</option>
                        <option value="UPI">UPI</option>
                        <option value="CARD">Card</option>
                        <option value="ADVANCE_ADJ">IP Pharmacy Advance (Avail: ₹{formatWholeMoney(availableAdvance)})</option>
                      </select>
                    </div>
                    <div className="field span-2">
                      <label>Remarks</label>
                      <input
                        value={collectRemarks}
                        onChange={e => setCollectRemarks(e.target.value)}
                        placeholder="Collection note"
                      />
                    </div>
                  </div>
                  <div className="form-actions">
                    <button type="submit" className="btn primary btn-sm">Confirm Payment</button>
                  </div>
                </form>
              )}

              {returnTarget && (
                <form ref={returnFormRef} className="card form-card" onSubmit={submitReturn}>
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
                  <div style={{ display: 'flex', gap: 12, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                    <div className="field" style={{ flex: 1, minWidth: 240 }}>
                      <label>Return Reason <b>*</b></label>
                      <input
                        value={returnRemarks}
                        onChange={e => setReturnRemarks(e.target.value)}
                        placeholder="Enter mandatory return reason..."
                        required
                      />
                    </div>
                    <button type="submit" className="btn primary">Confirm IP Return &amp; Restore Stock</button>
                  </div>
                </form>
              )}

              <div className="card search-card">
                <div className="section-title" style={{ marginTop: 0 }}>
                  <div className="section-icon"><BedDouble size={18} /></div>
                  <div>
                    <h2>IP Pharmacy Bills &amp; Collection ({(ipContext.issuedSales || []).length})</h2>
                    <p>All pharmacy bills for {ipContext.ipid} with advance adjustment, due collection, PDF bill printing &amp; returns.</p>
                  </div>
                </div>

                {!ipContext.issuedSales || ipContext.issuedSales.length === 0 ? (
                  <div className="empty">No pharmacy bills recorded yet for {ipContext.ipid}.</div>
                ) : (
                  <>
                    <div className="table-wrap">
                      <table>
                        <thead>
                          <tr>
                            <th>Bill No</th>
                            <th>Date</th>
                            <th>Items Summary</th>
                            <th>Net Amount</th>
                            <th>Adv. Adj. / Paid / Due</th>
                            <th>Status</th>
                            <th>Actions</th>
                          </tr>
                        </thead>
                        <tbody>
                          {issuedSalesPag.pagedItems.map(s => (
                            <tr key={s.id}>
                              <td><b>{s.billNo}</b></td>
                              <td>{s.billDate}</td>
                              <td style={{ whiteSpace: 'normal' }}>
                                {(s.items || []).map(it => `${it.medicineName} x${it.quantity - (it.returnedQty || 0)}`).join(', ')}
                              </td>
                              <td><b>₹{formatWholeMoney(s.netAmount)}</b></td>
                              <td>
                                Adv ₹{formatWholeMoney(s.advanceAdjusted)} · Paid ₹{formatWholeMoney(s.paidAmount)} ·{' '}
                                <b style={{ color: roundRupee(s.dueAmount) > 0 ? '#b91c1c' : '#0f766e' }}>
                                  Due ₹{formatWholeMoney(s.dueAmount)}
                                </b>
                              </td>
                              <td>
                                <span
                                  className={`badge ${
                                    s.status === 'PAID'
                                      ? 'source-actual'
                                      : s.status === 'RETURNED'
                                        ? 'locked-badge'
                                        : 'source-system'
                                  }`}
                                >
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
                                  {canDispense && Number(s.dueAmount) > 0 && s.status !== 'RETURNED' && s.status !== 'CANCELLED' && (
                                    <button
                                      type="button"
                                      className="btn outline btn-sm"
                                      onClick={() => {
                                        setCollectTarget(s);
                                        setCollectAmount(String(roundRupee(s.dueAmount)));
                                        setCollectMode('CASH');
                                        setCollectRemarks('');
                                      }}
                                    >
                                      <Banknote size={13} /> Pay
                                    </button>
                                  )}
                                  {canDispense && s.status !== 'RETURNED' && s.status !== 'CANCELLED' && (
                                    <button
                                      type="button"
                                      className="btn light btn-sm"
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
                    <PaginationBar {...issuedSalesPag.paginationProps} />
                  </>
                )}
              </div>
            </>
          )}

          {/* Sub-Tab 3: Advance Wallet */}
          {activeWorkspaceTab === 'advance' && (
            <div className="card form-card">
              <div className="section-title" style={{ marginTop: 0 }}>
                <div className="section-icon"><Wallet size={18} /></div>
                <div>
                  <h2>IP Pharmacy Advance Collection (Separate Pharmacy Wallet)</h2>
                  <p>
                    Collect dedicated IP Pharmacy advance deposits or refund unused pharmacy advance (separate from Hospital IP Billing advances).
                  </p>
                </div>
              </div>

              {canDispense && (
                <form onSubmit={submitIpAdvance} style={{ marginBottom: 16 }}>
                  <div className="five-col-grid" style={{ marginBottom: 12 }}>
                    <div className="field">
                      <label>Entry Type</label>
                      <select value={advEntryType} onChange={e => setAdvEntryType(e.target.value)}>
                        <option value="ADVANCE">Advance Deposit</option>
                        <option value="REFUND">Advance Refund</option>
                      </select>
                    </div>
                    <div className="field">
                      <label>Amount (₹) <b>*</b></label>
                      <input
                        type="number"
                        step="1"
                        min="1"
                        max={advEntryType === 'REFUND' ? availableAdvance : undefined}
                        value={advAmount}
                        onChange={e => setAdvAmount(e.target.value)}
                        placeholder="0"
                        required
                      />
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
                      <label>Reference / UTR</label>
                      <input
                        value={advRef}
                        onChange={e => setAdvRef(e.target.value)}
                        placeholder="Txn / Ref No."
                      />
                    </div>
                    <div className="field">
                      <label>Remarks</label>
                      <input
                        value={advRemarks}
                        onChange={e => setAdvRemarks(e.target.value)}
                        placeholder="Optional note"
                      />
                    </div>
                  </div>
                  <div className="form-actions">
                    <button type="submit" className="btn primary btn-sm" disabled={advBusy}>
                      <Wallet size={14} /> {advBusy ? 'Saving...' : advEntryType === 'REFUND' ? 'Record Advance Refund' : 'Collect Pharmacy Advance'}
                    </button>
                  </div>
                </form>
              )}

              {!ipContext.advances || ipContext.advances.length === 0 ? (
                <div className="empty">No IP Pharmacy advances recorded yet for {ipContext.ipid}.</div>
              ) : (
                <>
                  <div className="table-wrap">
                    <table>
                      <thead>
                        <tr>
                          <th>Receipt No</th>
                          <th>Date &amp; Time</th>
                          <th>Type</th>
                          <th>Mode / Ref</th>
                          <th>Amount</th>
                          <th>Status</th>
                          <th>Actions</th>
                        </tr>
                      </thead>
                      <tbody>
                        {advancesPag.pagedItems.map(a => (
                          <tr key={a.id} style={a.cancelled ? { opacity: 0.55 } : undefined}>
                            <td><b>{a.receiptNo}</b></td>
                            <td style={{ fontSize: 12 }}>{a.receivedAt ? String(a.receivedAt).replace('T', ' ').slice(0, 16) : '-'}</td>
                            <td>
                              <span className={`badge ${a.entryType === 'REFUND' ? 'source-system' : 'source-actual'}`}>
                                {a.entryType}
                              </span>
                            </td>
                            <td>{a.paymentMode}{a.referenceNo ? ` · ${a.referenceNo}` : ''}</td>
                            <td><b>₹{formatWholeMoney(a.amount)}</b></td>
                            <td>
                              <span className={`badge ${a.cancelled ? 'locked-badge' : 'source-actual'}`}>
                                {a.cancelled ? 'CANCELLED' : 'ACTIVE'}
                              </span>
                            </td>
                            <td>
                              <div className="row-actions">
                                <button
                                  type="button"
                                  className="btn light btn-sm"
                                  onClick={() => exportPharmacyIpAdvanceReceiptPdf({ advance: a, action: 'print' })}
                                >
                                  <Printer size={13} /> Print
                                </button>
                                {canCancelAdvance && !a.cancelled && (
                                  <button
                                    type="button"
                                    className="btn outline btn-sm"
                                    onClick={() => handleCancelAdvance(a)}
                                  >
                                    <XCircle size={13} /> Cancel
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

          {/* Sub-Tab 4: Whole Summary & Dues */}
          {activeWorkspaceTab === 'summary' && ipSummary && (
            <div className="card search-card">
              <div className="section-title" style={{ marginTop: 0 }}>
                <div className="section-icon"><FileText size={18} /></div>
                <div className="section-heading-row" style={{ flex: 1 }}>
                  <div>
                    <h2>Whole IP Pharmacy Summary Bill ({ipSummary.ipid})</h2>
                    <p>Consolidated itemized medication schedule across all active bills with advance &amp; payment reconciliation.</p>
                  </div>
                  <div className="actions">
                    <button
                      type="button"
                      className="btn outline btn-sm"
                      onClick={() => exportPharmacyIpSummaryBillPdf({ summary: ipSummary, action: 'print' })}
                    >
                      <Printer size={14} /> Print Whole Summary Bill
                    </button>
                    <button
                      type="button"
                      className="btn light btn-sm"
                      onClick={() => exportPharmacyIpSummaryBillPdf({ summary: ipSummary, action: 'download' })}
                    >
                      <Download size={14} /> Download PDF
                    </button>
                  </div>
                </div>
              </div>

              <div className="table-wrap" style={{ marginBottom: 16 }}>
                <table>
                  <thead>
                    <tr>
                      <th>Bill No</th>
                      <th>Date</th>
                      <th>Medicine</th>
                      <th>Batch</th>
                      <th>Net Qty</th>
                      <th>Rate</th>
                      <th>GST%</th>
                      <th>Tax</th>
                      <th>Line Total</th>
                    </tr>
                  </thead>
                  <tbody>
                    {!ipSummary.consolidatedItems || ipSummary.consolidatedItems.length === 0 ? (
                      <tr><td colSpan={9} className="empty">No active billed pharmacy items for {ipSummary.ipid}.</td></tr>
                    ) : (
                      consolidatedPag.pagedItems.map((it, idx) => (
                        <tr key={`${it.billNo}-${it.itemCode}-${it.batchNo}-${idx}`}>
                          <td><b>{it.billNo}</b></td>
                          <td>{it.billDate}</td>
                          <td><b>{it.medicineName}</b><small>{it.itemCode}</small></td>
                          <td>{it.batchNo}</td>
                          <td>{it.netQty}</td>
                          <td>₹{formatMoney(it.unitPrice)}</td>
                          <td>{Number(it.gstPercent || 0).toFixed(1)}%</td>
                          <td>₹{formatMoney(it.taxAmount)}</td>
                          <td><b>₹{formatMoney(it.lineTotal)}</b></td>
                        </tr>
                      ))
                    )}
                  </tbody>
                </table>
              </div>
              <PaginationBar {...consolidatedPag.paginationProps} />

              <div className="id-row" style={{ gridTemplateColumns: 'repeat(4, 1fr)', marginTop: 16, marginBottom: 16 }}>
                <div>
                  <small>GROSS / TAX / DISC</small>
                  <strong>
                    ₹{formatMoney(ipSummary.grossTotal)} + ₹{formatMoney(ipSummary.taxTotal)} - ₹{formatWholeMoney(ipSummary.discountTotal)}
                  </strong>
                </div>
                <div>
                  <small>NET PHARMACY BILLED</small>
                  <strong>₹{formatWholeMoney(ipSummary.netTotal)}</strong>
                </div>
                <div>
                  <small>ADVANCE ADJ + DIRECT PAID</small>
                  <strong>
                    ₹{formatWholeMoney(ipSummary.totalAdvanceAdjusted)} + ₹{formatWholeMoney(ipSummary.totalDirectPaid)}
                  </strong>
                </div>
                <div>
                  <small>WHOLE SUMMARY DUE BALANCE</small>
                  <strong style={{ color: roundRupee(ipSummary.totalDueBalance) > 0 ? '#b91c1c' : '#0f766e' }}>
                    ₹{formatWholeMoney(ipSummary.totalDueBalance)}
                  </strong>
                </div>
              </div>

              {canDispense && roundRupee(ipSummary.totalDueBalance) > 0 && (
                <form onSubmit={submitSettleSummary} className="readonly-grid" style={{ padding: 14 }}>
                  <div style={{ fontWeight: 700, marginBottom: 10, color: '#102a43' }}>
                    Settle Whole Summary Bill Dues (Pending: ₹{formatWholeMoney(ipSummary.totalDueBalance)})
                  </div>
                  <div className="four-col-grid" style={{ marginBottom: 12 }}>
                    <div className="field" style={{ display: 'flex', alignItems: 'center' }}>
                      <label style={{ display: 'flex', alignItems: 'center', gap: 6, margin: 0 }}>
                        <input
                          type="checkbox"
                          checked={settleUseAdvance}
                          onChange={e => setSettleUseAdvance(e.target.checked)}
                          disabled={roundRupee(ipSummary.availableAdvanceBalance || 0) <= 0}
                          style={{ width: 'auto' }}
                        />
                        Use Available Advance (₹{formatWholeMoney(ipSummary.availableAdvanceBalance)})
                      </label>
                    </div>
                    <div className="field">
                      <label>Collect Cash / UPI / Card (₹)</label>
                      <input
                        type="number"
                        step="1"
                        min="0"
                        value={settleCashAmount}
                        onChange={e => setSettleCashAmount(e.target.value)}
                      />
                    </div>
                    <div className="field">
                      <label>Payment Mode</label>
                      <select value={settleMode} onChange={e => setSettleMode(e.target.value)}>
                        <option value="CASH">Cash</option>
                        <option value="UPI">UPI</option>
                        <option value="CARD">Card</option>
                      </select>
                    </div>
                    <div className="field">
                      <label>Settlement Remarks</label>
                      <input
                        value={settleRemarks}
                        onChange={e => setSettleRemarks(e.target.value)}
                        placeholder="Summary settlement note"
                      />
                    </div>
                  </div>
                  <div className="form-actions">
                    <button type="submit" className="btn primary btn-sm" disabled={settleBusy}>
                      <Banknote size={14} /> {settleBusy ? 'Settling...' : 'Collect & Settle Summary Dues'}
                    </button>
                  </div>
                </form>
              )}
            </div>
          )}
        </>
      )}
    </div>
  );
}
