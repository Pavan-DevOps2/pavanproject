import React, { useEffect, useState } from 'react';
import {
  BarChart3,
  BedDouble,
  Building2,
  FileCheck2,
  FileText,
  FlaskConical,
  LayoutDashboard,
  Link2,
  ListChecks,
  TestTube2,
  UserCheck
} from 'lucide-react';
import { useAuth } from './AuthContext';
import { usePersistedTab } from './usePersistedTab';
import LabDashboardScreen from './LabDashboardScreen';
import LabDepartmentMaster from './LabDepartmentMaster';
import LabEncounterWorkbench from './LabEncounterWorkbench';
import LabReportsScreen from './LabReportsScreen';
import LabReportTemplateMaster from './LabReportTemplateMaster';
import LabSampleTypeMaster from './LabSampleTypeMaster';
import LabTestMaster from './LabTestMaster';
import LabTestParameterMaster from './LabTestParameterMaster';
import LabTestReportMapping from './LabTestReportMapping';
import LabTestSampleMapping from './LabTestSampleMapping';

const LAB_MASTER_TABS = [
  { id: 'departments', label: 'Department Master', icon: Building2 },
  { id: 'samples', label: 'Sample Type Master', icon: FlaskConical },
  { id: 'tests', label: 'Test Master', icon: TestTube2 },
  { id: 'testSamples', label: 'Test Sample Mapping', icon: Link2 },
  { id: 'parameters', label: 'Test Parameter Master', icon: ListChecks },
  { id: 'templates', label: 'Report Template Master', icon: FileText },
  { id: 'reportMapping', label: 'Test Report Mapping', icon: FileCheck2 }
];

export default function LabModule() {
  const { hasAnyPermission, hasPermission } = useAuth();
  const canDashboard = hasAnyPermission('LAB_WORKBENCH', 'LAB_VERIFY', 'LAB_REPORTS');
  const canWorkbench = hasAnyPermission('LAB_WORKBENCH', 'LAB_VERIFY');
  const canReports = hasPermission('LAB_REPORTS');
  const canMasters = hasPermission('LAB_MASTERS');

  const firstAllowed = () => {
    if (canDashboard) return 'dashboard';
    if (canWorkbench) return 'opLab';
    if (canReports) return 'opReport';
    if (canMasters) return 'masters';
    return '';
  };

  const [section, setSection] = usePersistedTab(
    'hms_lab_section',
    firstAllowed,
    ['dashboard', 'opLab', 'ipLab', 'opReport', 'ipReport', 'masters']
  );
  const [masterTab, setMasterTab] = usePersistedTab(
    'hms_lab_master_tab',
    'departments',
    LAB_MASTER_TABS.map(t => t.id)
  );
  const [jumpOrderId, setJumpOrderId] = useState(null);

  useEffect(() => {
    const allowedMap = {
      dashboard: canDashboard,
      opLab: canWorkbench,
      ipLab: canWorkbench,
      opReport: canReports,
      ipReport: canReports,
      masters: canMasters
    };
    if (!allowedMap[section]) {
      setSection(firstAllowed());
    }
  }, [canDashboard, canWorkbench, canReports, canMasters]);

  const handleOpenFromDashboard = order => {
    setJumpOrderId(order.id);
    setSection(order.encounterType === 'IP' ? 'ipLab' : 'opLab');
  };

  return (
    <div>
      <div className="tabs">
        {canDashboard && (
          <button
            type="button"
            className={section === 'dashboard' ? 'selected' : ''}
            onClick={() => setSection('dashboard')}
          >
            <LayoutDashboard size={16} /> Dashboard
          </button>
        )}
        {canWorkbench && (
          <>
            <button
              type="button"
              className={section === 'opLab' ? 'selected' : ''}
              onClick={() => {
                setJumpOrderId(null);
                setSection('opLab');
              }}
            >
              <UserCheck size={16} /> OP Laboratory
            </button>
            <button
              type="button"
              className={section === 'ipLab' ? 'selected' : ''}
              onClick={() => {
                setJumpOrderId(null);
                setSection('ipLab');
              }}
            >
              <BedDouble size={16} /> IP Laboratory
            </button>
          </>
        )}
        {canReports && (
          <>
            <button
              type="button"
              className={section === 'opReport' ? 'selected' : ''}
              onClick={() => setSection('opReport')}
            >
              <BarChart3 size={16} /> OP Lab Report
            </button>
            <button
              type="button"
              className={section === 'ipReport' ? 'selected' : ''}
              onClick={() => setSection('ipReport')}
            >
              <BarChart3 size={16} /> IP Lab Report
            </button>
          </>
        )}
        {canMasters && (
          <button
            type="button"
            className={section === 'masters' ? 'selected' : ''}
            onClick={() => setSection('masters')}
          >
            <FlaskConical size={16} /> Central Lab Masters (7)
          </button>
        )}
      </div>

      {canDashboard && section === 'dashboard' && (
        <LabDashboardScreen onOpenOrder={canWorkbench ? handleOpenFromDashboard : null} />
      )}
      {canWorkbench && section === 'opLab' && (
        <LabEncounterWorkbench key="lab-op" encounterType="OP" initialOrderId={jumpOrderId} />
      )}
      {canWorkbench && section === 'ipLab' && (
        <LabEncounterWorkbench key="lab-ip" encounterType="IP" initialOrderId={jumpOrderId} />
      )}
      {canReports && section === 'opReport' && <LabReportsScreen key="op-lab-report" scope="OP" />}
      {canReports && section === 'ipReport' && <LabReportsScreen key="ip-lab-report" scope="IP" />}

      {canMasters && section === 'masters' && (
        <div>
          <div className="tabs" style={{ flexWrap: 'wrap', marginBottom: 16 }}>
            {LAB_MASTER_TABS.map(item => {
              const Icon = item.icon;
              return (
                <button
                  key={item.id}
                  type="button"
                  className={masterTab === item.id ? 'selected' : ''}
                  onClick={() => setMasterTab(item.id)}
                >
                  <Icon size={15} /> {item.label}
                </button>
              );
            })}
          </div>

          {masterTab === 'departments' && <LabDepartmentMaster />}
          {masterTab === 'samples' && <LabSampleTypeMaster />}
          {masterTab === 'tests' && <LabTestMaster />}
          {masterTab === 'testSamples' && <LabTestSampleMapping />}
          {masterTab === 'parameters' && <LabTestParameterMaster />}
          {masterTab === 'templates' && <LabReportTemplateMaster />}
          {masterTab === 'reportMapping' && <LabTestReportMapping />}
        </div>
      )}
    </div>
  );
}
