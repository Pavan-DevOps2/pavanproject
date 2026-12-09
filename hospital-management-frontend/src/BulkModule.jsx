import React from 'react';
import { BedDouble, ClipboardList, Clock, FlaskConical, Scan, Sparkles, Users } from 'lucide-react';
import { usePersistedTab } from './usePersistedTab';
import BulkAutoScheduleScreen from './BulkAutoScheduleScreen';
import BulkInvestigationScreen from './BulkInvestigationScreen';
import BulkIpRegistrationScreen from './BulkIpRegistrationScreen';
import BulkRadiologyScreen from './BulkRadiologyScreen';
import BulkRegistration from './BulkRegistration';
import DiagnosticAutoScheduleScreen from './DiagnosticAutoScheduleScreen';
import IpAutoScheduleScreen from './IpAutoScheduleScreen';
import ModelCaseSheetsScreen from './ModelCaseSheetsScreen';

export default function BulkModule({ opDepartments = [], onOpGenerated }) {
  const [bulkTab, setBulkTab] = usePersistedTab(
    'hms_bulk_tab',
    'bulkOp',
    ['bulkOp', 'autoOp', 'bulkIp', 'modelCaseSheets', 'bulkOpInv', 'bulkIpInv', 'bulkOpRad', 'bulkIpRad']
  );
  const [autoSubTab, setAutoSubTab] = usePersistedTab('hms_bulk_auto_subtab', 'op', ['op', 'ip', 'diag']);

  return (
    <div>
      <div className="tabs">
        <button
          className={bulkTab === 'bulkOp' ? 'selected' : ''}
          onClick={() => setBulkTab('bulkOp')}
        >
          <Users size={16} /> Bulk OP Registration
        </button>
        <button
          className={bulkTab === 'autoOp' ? 'selected' : ''}
          onClick={() => setBulkTab('autoOp')}
        >
          <Clock size={16} /> Auto-Schedule Agent
        </button>
        <button
          className={bulkTab === 'bulkIp' ? 'selected' : ''}
          onClick={() => setBulkTab('bulkIp')}
        >
          <Sparkles size={16} /> Bulk IP Registration
        </button>
        <button
          className={bulkTab === 'modelCaseSheets' ? 'selected' : ''}
          onClick={() => setBulkTab('modelCaseSheets')}
        >
          <ClipboardList size={16} /> Model Case Sheets
        </button>
        <button
          className={bulkTab === 'bulkOpInv' ? 'selected' : ''}
          onClick={() => setBulkTab('bulkOpInv')}
        >
          <FlaskConical size={16} /> Bulk OP Investigations
        </button>
        <button
          className={bulkTab === 'bulkIpInv' ? 'selected' : ''}
          onClick={() => setBulkTab('bulkIpInv')}
        >
          <FlaskConical size={16} /> Bulk IP Investigations
        </button>
        <button
          className={bulkTab === 'bulkOpRad' ? 'selected' : ''}
          onClick={() => setBulkTab('bulkOpRad')}
        >
          <Scan size={16} /> Bulk OP Radiology
        </button>
        <button
          className={bulkTab === 'bulkIpRad' ? 'selected' : ''}
          onClick={() => setBulkTab('bulkIpRad')}
        >
          <Scan size={16} /> Bulk IP Radiology
        </button>
      </div>

      {bulkTab === 'bulkOp' && (
        <BulkRegistration opDepartments={opDepartments} onGenerated={onOpGenerated} />
      )}
      {bulkTab === 'autoOp' && (
        <div style={{ display: 'grid', gridTemplateColumns: 'minmax(0, 1fr)', gap: 14, width: '100%', minWidth: 0 }}>
          <div className="card" style={{ padding: '10px 14px', display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'center' }}>
            <strong style={{ fontSize: 13, marginRight: 6 }}>Auto-Schedule Agents:</strong>
            <button
              type="button"
              className={`btn btn-sm ${autoSubTab === 'op' ? 'primary' : 'outline'}`}
              onClick={() => setAutoSubTab('op')}
            >
              <Users size={14} /> OP Registration Agent
            </button>
            <button
              type="button"
              className={`btn btn-sm ${autoSubTab === 'ip' ? 'primary' : 'outline'}`}
              onClick={() => setAutoSubTab('ip')}
            >
              <BedDouble size={14} /> IP Occupancy &amp; Auto-Discharge (75%–90%)
            </button>
            <button
              type="button"
              className={`btn btn-sm ${autoSubTab === 'diag' ? 'primary' : 'outline'}`}
              onClick={() => setAutoSubTab('diag')}
            >
              <FlaskConical size={14} /> Lab &amp; Radiology Agent (OP &amp; IP)
            </button>
          </div>

          {autoSubTab === 'op' && (
            <BulkAutoScheduleScreen opDepartments={opDepartments} onGenerated={onOpGenerated} />
          )}
          {autoSubTab === 'ip' && (
            <IpAutoScheduleScreen opDepartments={opDepartments} />
          )}
          {autoSubTab === 'diag' && (
            <DiagnosticAutoScheduleScreen />
          )}
        </div>
      )}
      {bulkTab === 'bulkIp' && <BulkIpRegistrationScreen />}
      {bulkTab === 'modelCaseSheets' && <ModelCaseSheetsScreen opDepartments={opDepartments} />}
      {bulkTab === 'bulkOpInv' && (
        <BulkInvestigationScreen key="bulk-op-inv" scope="OP" opDepartments={opDepartments} />
      )}
      {bulkTab === 'bulkIpInv' && (
        <BulkInvestigationScreen key="bulk-ip-inv" scope="IP" opDepartments={opDepartments} />
      )}
      {bulkTab === 'bulkOpRad' && (
        <BulkRadiologyScreen key="bulk-op-rad" scope="OP" opDepartments={opDepartments} />
      )}
      {bulkTab === 'bulkIpRad' && (
        <BulkRadiologyScreen key="bulk-ip-rad" scope="IP" opDepartments={opDepartments} />
      )}
    </div>
  );
}
