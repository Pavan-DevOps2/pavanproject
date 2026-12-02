import React, { useState } from 'react';
import { BarChart3, BedDouble, Receipt, Tags } from 'lucide-react';
import BillingReportsScreen from './BillingReportsScreen';
import IpBillingScreen from './IpBillingScreen';
import OpBillingScreen from './OpBillingScreen';
import ServiceTariffMaster from './ServiceTariffMaster';

export default function BillingModule() {
  const [billingTab, setBillingTab] = useState('op');

  return (
    <div>
      <div className="tabs">
        <button
          type="button"
          className={billingTab === 'op' ? 'selected' : ''}
          onClick={() => setBillingTab('op')}
        >
          <Receipt size={16} /> OP Billing
        </button>
        <button
          type="button"
          className={billingTab === 'ip' ? 'selected' : ''}
          onClick={() => setBillingTab('ip')}
        >
          <BedDouble size={16} /> IP Billing
        </button>
        <button
          type="button"
          className={billingTab === 'tariff' ? 'selected' : ''}
          onClick={() => setBillingTab('tariff')}
        >
          <Tags size={16} /> Service & Tariff Master
        </button>
        <button
          type="button"
          className={billingTab === 'op-report' ? 'selected' : ''}
          onClick={() => setBillingTab('op-report')}
        >
          <BarChart3 size={16} /> OP Billing Report
        </button>
        <button
          type="button"
          className={billingTab === 'ip-report' ? 'selected' : ''}
          onClick={() => setBillingTab('ip-report')}
        >
          <BarChart3 size={16} /> IP Billing Report
        </button>
      </div>

      {billingTab === 'op' && <OpBillingScreen />}
      {billingTab === 'ip' && <IpBillingScreen />}
      {billingTab === 'tariff' && <ServiceTariffMaster />}
      {billingTab === 'op-report' && <BillingReportsScreen key="op-report" scope="OP" />}
      {billingTab === 'ip-report' && <BillingReportsScreen key="ip-report" scope="IP" />}
    </div>
  );
}
