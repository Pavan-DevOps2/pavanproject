import React from 'react';
import DeptStoreIndentTab from './DeptStoreIndentTab';

export default function NursingWardStoreTab({ wardName = '' }) {
  return (
    <DeptStoreIndentTab
      departmentType="WARD"
      sourceModule="NURSING"
      allowPharmacy={true}
      allowCentral={true}
      wardName={wardName}
    />
  );
}
