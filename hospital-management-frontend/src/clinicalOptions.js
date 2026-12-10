export const MEDICATION_ROUTES = [
  { value: 'ORAL', label: 'Oral (PO)' },
  { value: 'IV', label: 'IV (Intravenous)' },
  { value: 'IM', label: 'IM (Intramuscular)' },
  { value: 'SC', label: 'SC (Subcutaneous)' },
  { value: 'SL', label: 'SL (Sublingual)' },
  { value: 'BUCCAL', label: 'Buccal' },
  { value: 'TOPICAL', label: 'Topical' },
  { value: 'TRANSDERMAL', label: 'Transdermal Patch' },
  { value: 'INH', label: 'Inhalation (MDI / DPI)' },
  { value: 'NEBULIZATION', label: 'Nebulization (NEB)' },
  { value: 'OPHTHALMIC', label: 'Ophthalmic (Eye Drops)' },
  { value: 'OTIC', label: 'Otic (Ear Drops)' },
  { value: 'NASAL', label: 'Nasal Spray / Drops' },
  { value: 'PR', label: 'Per Rectum (PR)' },
  { value: 'PV', label: 'Per Vaginum (PV)' },
  { value: 'INTRADERMAL', label: 'Intradermal (ID)' }
];

export const MEDICATION_FREQUENCIES = [
  { value: 'OD', label: 'OD (Once Daily)' },
  { value: 'BD', label: 'BD (Twice Daily)' },
  { value: 'TID', label: 'TID (Three Times Daily)' },
  { value: 'QID', label: 'QID (Four Times Daily)' },
  { value: 'HS', label: 'HS (At Bedtime)' },
  { value: 'SOS', label: 'SOS (As Needed)' },
  { value: 'STAT', label: 'STAT (Immediate)' }
];

export function normalizeRouteOption(route) {
  if (!route) return 'ORAL';
  const r = String(route).trim().toUpperCase();
  if (r === 'PO') return 'ORAL';
  if (r === 'NEB') return 'NEBULIZATION';
  return r;
}

export function normalizeFrequencyOption(freq) {
  if (!freq) return 'BD';
  const f = String(freq).trim().toUpperCase();
  if (f === 'TDS') return 'TID';
  if (f === 'PRN') return 'SOS';
  return f;
}

export function calculateRxQuantity(frequency, durationDays) {
  const days = Math.max(1, Number.parseInt(durationDays, 10) || 1);
  const freq = normalizeFrequencyOption(frequency || 'BD');
  switch (freq) {
    case 'OD':
    case 'HS':
    case 'SOS':
      return days;
    case 'BD':
      return 2 * days;
    case 'TID':
      return 3 * days;
    case 'QID':
      return 4 * days;
    case 'STAT':
      return 1;
    default:
      return 2 * days;
  }
}
