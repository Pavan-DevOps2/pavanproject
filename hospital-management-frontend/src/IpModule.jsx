import React, { useEffect, useState } from 'react';
import {
  ArrowRightLeft,
  BarChart3,
  BedDouble,
  ClipboardCheck,
  FileText,
  LayoutDashboard,
  UserPlus
} from 'lucide-react';
import { useAuth } from './AuthContext';
import { usePersistedTab } from './usePersistedTab';
import IpAdmissionScreen from './IpAdmissionScreen';
import IpBedStatusScreen from './IpBedStatusScreen';
import IpCaseSheetPrintScreen from './IpCaseSheetPrintScreen';
import IpDashboardScreen from './IpDashboardScreen';
import IpDischargeSummaryScreen from './IpDischargeSummaryScreen';
import IpReportsScreen from './IpReportsScreen';
import IpTransferScreen from './IpTransferScreen';

export default function IpModule() {
  const { hasAnyPermission, hasPermission } = useAuth();
  const hasDoctorWorkbench = hasPermission('DOCTOR_WORKBENCH');
  const canAdmit = hasPermission('IP_ADMIT');
  const canBeds = hasAnyPermission('IP_ADMIT', 'IP_VIEW');
  const canDashboard = hasAnyPermission('IP_ADMIT', 'IP_VIEW', 'IP_REPORTS');
  const canDischargeSummary = hasPermission('IP_DISCHARGE_SUMMARY') && !hasDoctorWorkbench;
  const canCaseSheetPrint = hasAnyPermission('IP_DISCHARGE_SUMMARY', 'IP_ADMIT', 'IP_VIEW', 'IP_REPORTS') && !hasDoctorWorkbench;
  const canReports = hasPermission('IP_REPORTS');

  const firstAllowed = () => {
    if (canDashboard) return 'dashboard';
    if (canAdmit) return 'admit';
    if (canBeds) return 'beds';
    if (canDischargeSummary) return 'discharge';
    if (canCaseSheetPrint) return 'case-sheet';
    if (canReports) return 'reports';
    return '';
  };

  const [ipTab, setIpTab] = usePersistedTab(
    'hms_ip_tab',
    firstAllowed,
    ['dashboard', 'admit', 'transfer', 'beds', 'discharge', 'case-sheet', 'reports']
  );
  const [preselectedBed, setPreselectedBed] = useState(null);
  const [preselectedAdvisedOp, setPreselectedAdvisedOp] = useState(null);
  const [preselectedIpid, setPreselectedIpid] = useState('');
  const [preselectedDischargeIpid, setPreselectedDischargeIpid] = useState('');
  const [preselectedCaseSheetIpid, setPreselectedCaseSheetIpid] = useState('');

  useEffect(() => {
    const allowedMap = {
      dashboard: canDashboard,
      admit: canAdmit,
      transfer: canAdmit,
      beds: canBeds,
      discharge: canDischargeSummary,
      'case-sheet': canCaseSheetPrint,
      reports: canReports
    };
    if (!allowedMap[ipTab]) {
      setIpTab(firstAllowed());
    }
  }, [canDashboard, canAdmit, canBeds, canDischargeSummary, canCaseSheetPrint, canReports]);

  return (
    <div>
      <div className="tabs">
        {canDashboard && (
          <button className={ipTab === 'dashboard' ? 'selected' : ''} onClick={() => setIpTab('dashboard')}>
            <LayoutDashboard size={16} /> IP Dashboard
          </button>
        )}
        {canAdmit && (
          <>
            <button className={ipTab === 'admit' ? 'selected' : ''} onClick={() => setIpTab('admit')}>
              <UserPlus size={16} /> Admissions
            </button>
            <button
              className={ipTab === 'transfer' ? 'selected' : ''}
              onClick={() => setIpTab('transfer')}
            >
              <ArrowRightLeft size={16} /> Transfers
            </button>
          </>
        )}
        {canBeds && (
          <button className={ipTab === 'beds' ? 'selected' : ''} onClick={() => setIpTab('beds')}>
            <BedDouble size={16} /> Bed Status
          </button>
        )}
        {canDischargeSummary && (
          <button
            className={ipTab === 'discharge' ? 'selected' : ''}
            onClick={() => setIpTab('discharge')}
          >
            <ClipboardCheck size={16} /> Discharge Summary
          </button>
        )}
        {canCaseSheetPrint && (
          <button
            className={ipTab === 'case-sheet' ? 'selected' : ''}
            onClick={() => setIpTab('case-sheet')}
          >
            <FileText size={16} /> Case Sheet Print
          </button>
        )}
        {canReports && (
          <button
            className={ipTab === 'reports' ? 'selected' : ''}
            onClick={() => setIpTab('reports')}
          >
            <BarChart3 size={16} /> IP Reports
          </button>
        )}
      </div>

      {canDashboard && ipTab === 'dashboard' && (
        <IpDashboardScreen
          onAdmitAdvised={
            canAdmit
              ? item => {
                  setPreselectedAdvisedOp({ ...item, _ts: Date.now() });
                  setIpTab('admit');
                }
              : undefined
          }
          onOpenBeds={canBeds ? () => setIpTab('beds') : undefined}
          onOpenReports={canReports ? () => setIpTab('reports') : undefined}
        />
      )}
      {canAdmit && ipTab === 'admit' && (
        <IpAdmissionScreen
          preselectedBed={preselectedBed}
          preselectedAdvisedOp={preselectedAdvisedOp}
          onConsumedAdvisedOp={() => setPreselectedAdvisedOp(null)}
        />
      )}
      {canAdmit && ipTab === 'transfer' && <IpTransferScreen preselectedIpid={preselectedIpid} />}
      {canBeds && ipTab === 'beds' && (
        <IpBedStatusScreen
          onSelectAvailableBed={bed => {
            if (!canAdmit) return;
            setPreselectedBed(bed);
            setIpTab('admit');
          }}
          onSelectTransferIpid={ipid => {
            if (!canAdmit) return;
            setPreselectedIpid(ipid);
            setIpTab('transfer');
          }}
          onSelectDischargeIpid={
            canDischargeSummary
              ? ipid => {
                  setPreselectedDischargeIpid(ipid);
                  setIpTab('discharge');
                }
              : undefined
          }
        />
      )}
      {canDischargeSummary && ipTab === 'discharge' && (
        <IpDischargeSummaryScreen
          preselectedIpid={preselectedDischargeIpid}
          onOpenCaseSheet={ipid => {
            setPreselectedCaseSheetIpid(ipid);
            setIpTab('case-sheet');
          }}
        />
      )}
      {canCaseSheetPrint && ipTab === 'case-sheet' && (
        <IpCaseSheetPrintScreen preselectedIpid={preselectedCaseSheetIpid} />
      )}
      {canReports && ipTab === 'reports' && <IpReportsScreen />}
    </div>
  );
}
