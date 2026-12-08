import React, { useState } from 'react';
import { Clock, FlaskConical, Sparkles, Users } from 'lucide-react';
import BulkAutoScheduleScreen from './BulkAutoScheduleScreen';
import BulkInvestigationScreen from './BulkInvestigationScreen';
import BulkIpRegistrationScreen from './BulkIpRegistrationScreen';
import BulkRegistration from './BulkRegistration';

export default function BulkModule({ opDepartments = [], onOpGenerated }) {
  const [bulkTab, setBulkTab] = useState('bulkOp');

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
      </div>

      {bulkTab === 'bulkOp' && (
        <BulkRegistration opDepartments={opDepartments} onGenerated={onOpGenerated} />
      )}
      {bulkTab === 'autoOp' && (
        <BulkAutoScheduleScreen opDepartments={opDepartments} onGenerated={onOpGenerated} />
      )}
      {bulkTab === 'bulkIp' && <BulkIpRegistrationScreen />}
      {bulkTab === 'bulkOpInv' && (
        <BulkInvestigationScreen key="bulk-op-inv" scope="OP" opDepartments={opDepartments} />
      )}
      {bulkTab === 'bulkIpInv' && (
        <BulkInvestigationScreen key="bulk-ip-inv" scope="IP" opDepartments={opDepartments} />
      )}
    </div>
  );
}
