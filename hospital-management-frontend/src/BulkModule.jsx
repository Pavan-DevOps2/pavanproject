import React, { useState } from 'react';
import { Sparkles, Users } from 'lucide-react';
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
          className={bulkTab === 'bulkIp' ? 'selected' : ''}
          onClick={() => setBulkTab('bulkIp')}
        >
          <Sparkles size={16} /> Bulk IP Registration
        </button>
      </div>

      {bulkTab === 'bulkOp' && (
        <BulkRegistration opDepartments={opDepartments} onGenerated={onOpGenerated} />
      )}
      {bulkTab === 'bulkIp' && <BulkIpRegistrationScreen />}
    </div>
  );
}
