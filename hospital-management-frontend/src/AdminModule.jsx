import React, { useState } from 'react';
import { Building2 } from 'lucide-react';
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
      </div>

      {adminTab === 'specialization' && (
        <OpDepartmentManager onChanged={onOpDepartmentsChanged} />
      )}
    </div>
  );
}
