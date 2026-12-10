import React, { useEffect, useState } from 'react';
import {
  ClipboardCheck,
  FileHeart,
  FileText,
  LayoutDashboard,
  Stethoscope
} from 'lucide-react';
import { useAuth } from './AuthContext';
import { usePersistedTab } from './usePersistedTab';
import DoctorDashboardScreen from './DoctorDashboardScreen';
import DoctorIpChartScreen from './DoctorIpChartScreen';
import DoctorOpConsultationScreen from './DoctorOpConsultationScreen';
import IpCaseSheetPrintScreen from './IpCaseSheetPrintScreen';
import IpDischargeSummaryScreen from './IpDischargeSummaryScreen';

export default function DoctorModule() {
  const { hasAnyPermission } = useAuth();
  const canDashboard = hasAnyPermission('DOCTOR_WORKBENCH', 'OP_CONSULTATION', 'DOCTOR_ORDERS', 'IP_ROUNDS');
  const canOpConsult = hasAnyPermission('OP_CONSULTATION', 'DOCTOR_WORKBENCH');
  const canIpChart = hasAnyPermission('DOCTOR_WORKBENCH', 'IP_ROUNDS', 'DOCTOR_ORDERS', 'IP_VIEW', 'IP_DIET_SERVICES');
  const canDischarge = hasAnyPermission('IP_DISCHARGE_SUMMARY', 'DOCTOR_WORKBENCH');
  const canCaseSheet = hasAnyPermission('DOCTOR_WORKBENCH', 'IP_DISCHARGE_SUMMARY', 'IP_VIEW', 'IP_REPORTS');

  const firstAllowed = () => {
    if (canDashboard) return 'dashboard';
    if (canOpConsult) return 'op-consult';
    if (canIpChart) return 'ip-chart';
    if (canDischarge) return 'discharge';
    if (canCaseSheet) return 'dossier';
    return '';
  };

  const [docTab, setDocTab] = usePersistedTab(
    'hms_doctor_tab',
    firstAllowed,
    ['dashboard', 'op-consult', 'ip-chart', 'discharge', 'dossier']
  );
  const [selectedIpid, setSelectedIpid] = useState('');
  const [selectedOpid, setSelectedOpid] = useState('');
  const [preselectedCaseSheetIpid, setPreselectedCaseSheetIpid] = useState('');

  useEffect(() => {
    const allowedMap = {
      dashboard: canDashboard,
      'op-consult': canOpConsult,
      'ip-chart': canIpChart,
      discharge: canDischarge,
      dossier: canCaseSheet
    };
    if (!allowedMap[docTab]) {
      setDocTab(firstAllowed());
    }
  }, [canDashboard, canOpConsult, canIpChart, canDischarge, canCaseSheet]);

  return (
    <div>
      <div className="tabs">
        {canDashboard && (
          <button
            type="button"
            className={docTab === 'dashboard' ? 'selected' : ''}
            onClick={() => setDocTab('dashboard')}
          >
            <LayoutDashboard size={16} /> Doctor Dashboard
          </button>
        )}
        {canOpConsult && (
          <button
            type="button"
            className={docTab === 'op-consult' ? 'selected' : ''}
            onClick={() => setDocTab('op-consult')}
          >
            <Stethoscope size={16} /> OP Consultation
          </button>
        )}
        {canIpChart && (
          <button
            type="button"
            className={docTab === 'ip-chart' ? 'selected' : ''}
            onClick={() => setDocTab('ip-chart')}
          >
            <FileHeart size={16} /> IP Patient Chart
          </button>
        )}
        {canDischarge && (
          <button
            type="button"
            className={docTab === 'discharge' ? 'selected' : ''}
            onClick={() => setDocTab('discharge')}
          >
            <ClipboardCheck size={16} /> Discharge Summary
          </button>
        )}
        {canCaseSheet && (
          <button
            type="button"
            className={docTab === 'dossier' ? 'selected' : ''}
            onClick={() => setDocTab('dossier')}
          >
            <FileText size={16} /> Case Sheet
          </button>
        )}
      </div>

      {canDashboard && docTab === 'dashboard' && (
        <DoctorDashboardScreen
          onOpenOpConsult={opid => {
            setSelectedOpid(opid);
            setDocTab('op-consult');
          }}
          onOpenIpChart={ipid => {
            setSelectedIpid(ipid);
            setDocTab('ip-chart');
          }}
          onOpenDischarge={ipid => {
            setSelectedIpid(ipid);
            setDocTab('discharge');
          }}
        />
      )}
      {canOpConsult && docTab === 'op-consult' && (
        <DoctorOpConsultationScreen preselectedOpid={selectedOpid} />
      )}
      {canIpChart && docTab === 'ip-chart' && <DoctorIpChartScreen preselectedIpid={selectedIpid} />}
      {canDischarge && docTab === 'discharge' && (
        <IpDischargeSummaryScreen
          preselectedIpid={selectedIpid}
          onOpenCaseSheet={ipid => {
            setPreselectedCaseSheetIpid(ipid);
            setDocTab('dossier');
          }}
        />
      )}
      {canCaseSheet && docTab === 'dossier' && (
        <IpCaseSheetPrintScreen preselectedIpid={preselectedCaseSheetIpid} />
      )}
    </div>
  );
}
