import React, { useState } from 'react';
import { Building2, Layers } from 'lucide-react';
import IpManagementScreen from './IpManagementScreen';
import OpDepartmentManager from './OpDepartmentManager';

export default function AdminModule({ onOpDepartmentsChanged }) {
  const [adminTab, setAdminTab] = useState('specialization');

  return (
    <div>
      <div className="tabs">
        <button
          className={adminTab === 'specialization' ? 'selected' : ''}
          onClick={() => setAdminTab('specialization')}
        >
          <Building2 size={16} /> Create Specialization
        </button>
        <button
          className={adminTab === 'ipManagement' ? 'selected' : ''}
          onClick={() => setAdminTab('ipManagement')}
        >
          <Layers size={16} /> IP Management
        </button>
      </div>

      {adminTab === 'specialization' && (
        <OpDepartmentManager onChanged={onOpDepartmentsChanged} />
      )}
      {adminTab === 'ipManagement' && <IpManagementScreen />}
    </div>
  );
}
