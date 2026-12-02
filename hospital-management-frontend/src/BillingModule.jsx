import React, { useState } from 'react';
import { BedDouble, Receipt, Tags } from 'lucide-react';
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
      </div>

      {billingTab === 'op' && <OpBillingScreen />}
      {billingTab === 'ip' && <IpBillingScreen />}
      {billingTab === 'tariff' && <ServiceTariffMaster />}
    </div>
  );
}
