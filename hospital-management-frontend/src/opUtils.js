export function buildDoctorsMap(opDepartments = []) {
  return opDepartments.reduce((acc, dept) => {
    acc[dept.name] = Array.isArray(dept.doctors) ? dept.doctors : [];
    return acc;
  }, {});
}

export function findOpDepartment(opDepartments = [], name = '') {
  if (!name) return null;
  const target = name.trim().toLowerCase();
  return opDepartments.find(d => d.name?.trim().toLowerCase() === target) || null;
}

export function toEquivalentYears(age, ageUnit = 'Y') {
  if (age == null || age === '') return null;
  const numericAge = Number(age);
  if (Number.isNaN(numericAge)) return null;
  const unit = String(ageUnit || 'Y').trim().toUpperCase();
  if (unit === 'M') return numericAge / 12;
  if (unit === 'D') return numericAge / 365;
  return numericAge;
}

export function isAgeAllowedForDept(dept, age, ageUnit = 'Y') {
  if (!dept || age == null || age === '') return true;
  const equivYears = toEquivalentYears(age, ageUnit);
  if (equivYears == null) return true;
  if (dept.minAge != null && equivYears < dept.minAge) return false;
  if (dept.maxAge != null && equivYears > dept.maxAge) return false;
  return true;
}

export function formatAgeRange(dept) {
  if (!dept) return '';
  if (dept.minAge != null && dept.maxAge != null) {
    return `${dept.minAge}–${dept.maxAge} yrs`;
  }
  if (dept.minAge != null) {
    return `${dept.minAge}+ yrs`;
  }
  if (dept.maxAge != null) {
    return `Up to ${dept.maxAge} yrs`;
  }
  return '';
}

export function getAgeErrorMessage(dept, age, ageUnit = 'Y') {
  if (!dept || age == null || age === '') return null;
  const equivYears = toEquivalentYears(age, ageUnit);
  if (equivYears == null) return null;
  const unit = String(ageUnit || 'Y').trim().toUpperCase();
  if (dept.minAge != null && equivYears < dept.minAge) {
    return `${dept.name} accepts patients aged ${dept.minAge} years or older (patient age is ${age} ${unit}).`;
  }
  if (dept.maxAge != null && equivYears > dept.maxAge) {
    return `${dept.name} accepts patients up to ${dept.maxAge} years of age only (patient age is ${age} ${unit}).`;
  }
  return null;
}

export function formatAgeDisplay(age, ageUnit = 'Y') {
  if (age == null || age === '') return '—';
  return `${age} ${String(ageUnit || 'Y').toUpperCase()}`;
}

export const patientTypes = [
  'General',
  'Private',
  'Corporate',
  'Insurance',
  'Emergency',
  'Aarogyasri',
  'CAMP'
];
export const unitOptions = [];
export const feeTypes = ['Cash', 'Credit', 'Insurance', 'Free'];
export const caseTypes = ['New', 'Review', 'Follow-up'];
export const WEEK_DAYS = [
  'MONDAY',
  'TUESDAY',
  'WEDNESDAY',
  'THURSDAY',
  'FRIDAY',
  'SATURDAY',
  'SUNDAY'
];
export const ROSTER_DAY_OPTIONS = ['ALL', ...WEEK_DAYS];

export function formatDayLabel(day) {
  if (!day) return '';
  const up = String(day).trim().toUpperCase();
  if (up === 'ALL') return 'All Days';
  return up.charAt(0) + up.slice(1).toLowerCase();
}

export function getTodayDayOfWeek() {
  const map = ['SUNDAY', 'MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY'];
  return map[new Date().getDay()] || 'MONDAY';
}

export function collectUnitOptions(schedules = [], specialization = '', fallback = []) {
  const normSpec = (specialization || '').trim().toLowerCase();
  const activeSchedules = schedules.filter(s => s && s.active !== false && s.unitName);

  const specSet = new Set();
  if (normSpec) {
    activeSchedules
      .filter(s => (s.specialization || '').trim().toLowerCase() === normSpec)
      .forEach(s => specSet.add(s.unitName.trim()));
  }
  if (specSet.size > 0) {
    (fallback || []).filter(Boolean).forEach(u => specSet.add(u));
    return Array.from(specSet);
  }

  const allSet = new Set();
  activeSchedules.forEach(s => allSet.add(s.unitName.trim()));
  (fallback || []).filter(Boolean).forEach(u => allSet.add(u));
  return Array.from(allSet);
}

export function resolveDepartmentDayRoster({
  schedules = [],
  specialization = '',
  dayOfWeek = getTodayDayOfWeek(),
  departmentDoctors = [],
  preferredDoctor = ''
}) {
  const normSpec = (specialization || '').trim().toLowerCase();
  const normDay = (dayOfWeek || getTodayDayOfWeek()).trim().toUpperCase();

  const deptActive = schedules.filter(
    s => s && s.active !== false && (s.specialization || '').trim().toLowerCase() === normSpec
  );
  const exactDay = deptActive.filter(s => (s.dayOfWeek || '').trim().toUpperCase() === normDay);
  const allDay = deptActive.filter(s => (s.dayOfWeek || '').trim().toUpperCase() === 'ALL');
  const dayMatches = [...exactDay, ...allDay];

  const scheduledDoctors = Array.from(
    new Set(dayMatches.map(s => (s.doctorName || '').trim()).filter(Boolean))
  );
  const availableDoctors =
    scheduledDoctors.length > 0
      ? scheduledDoctors
      : departmentDoctors.length > 0
        ? departmentDoctors
        : specialization
          ? ['Dr. On Duty']
          : [];

  let matchedSchedule = null;
  if (preferredDoctor) {
    matchedSchedule =
      dayMatches.find(
        s => (s.doctorName || '').trim().toLowerCase() === preferredDoctor.trim().toLowerCase()
      ) || null;
  }
  if (!matchedSchedule && dayMatches.length > 0) {
    matchedSchedule = dayMatches[0];
  }

  const autoDoctor =
    preferredDoctor && availableDoctors.includes(preferredDoctor)
      ? preferredDoctor
      : dayMatches.length > 0
        ? dayMatches[0].doctorName
        : '';

  const availableUnits = collectUnitOptions(schedules, specialization);
  const autoUnit =
    matchedSchedule?.unitName || (availableUnits.length === 1 ? availableUnits[0] : '');
  const autoFee =
    matchedSchedule?.consultationFee != null ? String(matchedSchedule.consultationFee) : '';

  return {
    dayMatches,
    scheduledDoctors,
    availableDoctors,
    availableUnits,
    autoDoctor,
    autoUnit,
    autoFee,
    hasDayRoster: dayMatches.length > 0
  };
}

export function getScheduleMatchForDoctorOnDay({
  schedules = [],
  specialization = '',
  dayOfWeek = getTodayDayOfWeek(),
  doctor = ''
}) {
  if (!specialization || !doctor) return null;
  const normSpec = specialization.trim().toLowerCase();
  const normDoc = doctor.trim().toLowerCase();
  const normDay = (dayOfWeek || getTodayDayOfWeek()).trim().toUpperCase();

  const candidates = schedules.filter(
    s =>
      s &&
      s.active !== false &&
      (s.specialization || '').trim().toLowerCase() === normSpec &&
      (s.doctorName || '').trim().toLowerCase() === normDoc
  );
  return (
    candidates.find(s => (s.dayOfWeek || '').trim().toUpperCase() === normDay) ||
    candidates.find(s => (s.dayOfWeek || '').trim().toUpperCase() === 'ALL') ||
    null
  );
}

export function getUnitForDoctorOnDay(args) {
  return getScheduleMatchForDoctorOnDay(args)?.unitName || '';
}

export function getTodayIso() {
  const now = new Date();
  const yyyy = now.getFullYear();
  const mm = String(now.getMonth() + 1).padStart(2, '0');
  const dd = String(now.getDate()).padStart(2, '0');
  return `${yyyy}-${mm}-${dd}`;
}

export function formatDateTime(dateStr, dateTimeStr) {
  const datePart = dateStr || (dateTimeStr ? String(dateTimeStr).slice(0, 10) : '');
  if (!dateTimeStr) return datePart || '—';
  const parsed = new Date(dateTimeStr);
  if (Number.isNaN(parsed.getTime())) return datePart || '—';
  const timePart = parsed.toLocaleTimeString('en-IN', {
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit'
  });
  return datePart ? `${datePart}, ${timePart}` : timePart;
}

export function formatLiveDateTime(dateObj = new Date()) {
  const d = dateObj instanceof Date ? dateObj : new Date(dateObj);
  return `${d.toLocaleDateString('en-IN')}, ${d.toLocaleTimeString('en-IN', {
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit'
  })}`;
}

export function parseDobDdMmYyToIso(dobStr) {
  if (!dobStr) return null;
  const trimmed = String(dobStr).trim();
  if (!trimmed) return null;

  let year;
  let month;
  let day;

  const isoMatch = /^(\d{4})-(\d{1,2})-(\d{1,2})$/.exec(trimmed);
  const dmyMatch = /^(\d{1,2})[\/\-](\d{1,2})[\/\-](\d{2}|\d{4})$/.exec(trimmed);

  if (isoMatch) {
    year = Number(isoMatch[1]);
    month = Number(isoMatch[2]);
    day = Number(isoMatch[3]);
  } else if (dmyMatch) {
    day = Number(dmyMatch[1]);
    month = Number(dmyMatch[2]);
    const rawYear = Number(dmyMatch[3]);
    if (dmyMatch[3].length === 4) {
      year = rawYear;
    } else {
      const currentYY = new Date().getFullYear() % 100;
      year = rawYear <= currentYY ? 2000 + rawYear : 1900 + rawYear;
    }
  } else {
    return null;
  }

  if (month < 1 || month > 12 || day < 1 || day > 31) return null;
  const candidate = new Date(year, month - 1, day);
  if (
    candidate.getFullYear() !== year ||
    candidate.getMonth() !== month - 1 ||
    candidate.getDate() !== day
  ) {
    return null;
  }
  return `${String(year).padStart(4, '0')}-${String(month).padStart(2, '0')}-${String(day).padStart(2, '0')}`;
}

export function formatDobDdMmYy(dobValue) {
  if (!dobValue) return '';
  const iso = parseDobDdMmYyToIso(dobValue);
  if (!iso) return String(dobValue);
  const [yyyy, mm, dd] = iso.split('-');
  return `${dd}/${mm}/${yyyy.slice(-2)}`;
}

export function formatDateInputMask(nextRaw, prevRaw = '', yearDigits = 2) {
  if (typeof nextRaw !== 'string') return '';
  const maxChars = 6 + yearDigits;
  if (nextRaw.length < prevRaw.length) {
    return nextRaw.replace(/[^0-9/]/g, '').slice(0, maxChars);
  }
  const digits = nextRaw.replace(/\D/g, '').slice(0, 4 + yearDigits);
  if (digits.length <= 2) return digits;
  if (digits.length <= 4) return `${digits.slice(0, 2)}/${digits.slice(2)}`;
  return `${digits.slice(0, 2)}/${digits.slice(2, 4)}/${digits.slice(4)}`;
}

export function formatDobInputMask(nextRaw, prevRaw = '') {
  return formatDateInputMask(nextRaw, prevRaw, 2);
}

export function parseDdMmYyyyToIso(raw) {
  if (!raw) return null;
  const trimmed = String(raw).trim();
  if (!trimmed) return null;

  const isoMatch = /^(\d{4})-(\d{1,2})-(\d{1,2})$/.exec(trimmed);
  const dmyMatch = /^(\d{1,2})[\/\-](\d{1,2})[\/\-](\d{4})$/.exec(trimmed);
  if (!isoMatch && !dmyMatch) return null;

  const year = Number(isoMatch ? isoMatch[1] : dmyMatch[3]);
  const month = Number(isoMatch ? isoMatch[2] : dmyMatch[2]);
  const day = Number(isoMatch ? isoMatch[3] : dmyMatch[1]);
  if (year < 1900 || year > 2199 || month < 1 || month > 12 || day < 1 || day > 31) {
    return null;
  }
  const candidate = new Date(year, month - 1, day);
  if (
    candidate.getFullYear() !== year ||
    candidate.getMonth() !== month - 1 ||
    candidate.getDate() !== day
  ) {
    return null;
  }
  return `${String(year).padStart(4, '0')}-${String(month).padStart(2, '0')}-${String(day).padStart(2, '0')}`;
}

export function formatIsoToDdMmYyyy(val) {
  if (!val) return '';
  const iso = parseDdMmYyyyToIso(val);
  if (!iso) return String(val);
  const [yyyy, mm, dd] = iso.split('-');
  return `${dd}/${mm}/${yyyy}`;
}

export function calculateAgeFromDob(dobStr) {
  if (!dobStr) return { age: '', ageUnit: 'Y' };
  const iso = parseDdMmYyyyToIso(dobStr);
  if (!iso) return { age: '', ageUnit: 'Y' };
  const [year, month, day] = iso.split('-').map(Number);
  const dob = new Date(year, month - 1, day);
  const now = new Date();
  const today = new Date(now.getFullYear(), now.getMonth(), now.getDate());
  if (dob > today) return { age: '', ageUnit: 'Y' };

  let years = today.getFullYear() - year;
  const mDiff = today.getMonth() + 1 - month;
  if (mDiff < 0 || (mDiff === 0 && today.getDate() < day)) {
    years--;
  }
  if (years > 125) return { age: '', ageUnit: 'Y' };
  if (years >= 1) return { age: String(years), ageUnit: 'Y' };

  let months = (today.getFullYear() - year) * 12 + (today.getMonth() + 1 - month);
  if (today.getDate() < day) {
    months--;
  }
  if (months >= 1) return { age: String(months), ageUnit: 'M' };

  const days = Math.max(0, Math.floor((today - dob) / (1000 * 60 * 60 * 24)));
  return { age: String(days), ageUnit: 'D' };
}

export function calculateNetAmount(conFee, charity) {
  const fee = Number(conFee || 0);
  const ch = Number(charity || 0);
  if (Number.isNaN(fee) || Number.isNaN(ch)) return '0.00';
  return Math.max(0, fee - ch).toFixed(2);
}

export function formatMoney(val) {
  const num = Number(val ?? 0);
  return Number.isNaN(num) ? '0.00' : num.toFixed(2);
}

export function formatPatientName(p) {
  if (!p) return '';
  return [p.title, p.firstName, p.middleName, p.lastName].filter(Boolean).join(' ');
}

export function getLatestConsultation(p) {
  if (!p) return null;
  if (Array.isArray(p.consultations) && p.consultations.length > 0) {
    return p.consultations[0];
  }
  return {
    opid: p.opid,
    pmrn: p.pmrn,
    registrationDate: p.registrationDate,
    createdAt: p.createdAt,
    patientType: p.patientType,
    specialization: p.specialization,
    doctor: p.doctor,
    unitName: p.unitName,
    feeType: p.feeType,
    consultationFee: p.consultationFee,
    charity: p.charity,
    netAmount: p.netAmount,
    caseType: p.caseType
  };
}

export function extractErrorMessage(err, fallback) {
  const msg = err?.response?.data;
  if (typeof msg === 'string' && msg.trim()) return msg;
  if (msg?.errors && typeof msg.errors === 'object' && !Array.isArray(msg.errors)) {
    const joined = Object.values(msg.errors).filter(Boolean).join(', ');
    if (joined) return joined;
  }
  if (msg?.message) return msg.message;
  return fallback;
}

function escapeHtml(val) {
  return String(val ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

export function printOpTicket(
  patient,
  consultation = null,
  onPopupBlocked = null,
  explicitTemplate = null
) {
  if (!patient) return;
  const visit = consultation || getLatestConsultation(patient);
  const formattedAddress = formatRecordAddress(patient, {
    includeCountry: true,
    emptyFallback: ''
  });
  const rows = [
    ['UHID', patient.pmrn],
    ['OPID', visit?.opid || patient.opid],
    [
      'Registration / Visit Date & Time',
      formatDateTime(
        visit?.registrationDate || patient.registrationDate,
        visit?.createdAt || patient.createdAt
      )
    ],
    ['Patient Name', formatPatientName(patient)],
    ...(patient.dateOfBirth ? [['Date of Birth', formatIsoToDdMmYyyy(patient.dateOfBirth)]] : []),
    ...(patient.aadharNumber ? [['Aadhar ID', patient.aadharNumber]] : []),
    ...(patient.abhaId ? [['ABHA ID', patient.abhaId]] : []),
    ...(patient.mlc ? [['MLC', patient.mlcNumber ? `Yes (${patient.mlcNumber})` : 'Yes']] : []),
    ['Age / Gender', `${formatAgeDisplay(patient.age, patient.ageUnit)} / ${patient.gender || ''}`],
    ['Patient Type', visit?.patientType || patient.patientType],
    ['Specialization', visit?.specialization || patient.specialization],
    ['Doctor', visit?.doctor || patient.doctor],
    ['Unit', visit?.unitName || patient.unitName],
    ['Fee Type', visit?.feeType || patient.feeType || '—'],
    ['Fee', formatMoney(visit?.consultationFee ?? patient.consultationFee)],
    ['Discount', formatMoney(visit?.charity ?? patient.charity)],
    ['Net Amount', formatMoney(visit?.netAmount ?? patient.netAmount)],
    ...((visit?.caseType || patient.caseType) ? [['Case Type', visit?.caseType || patient.caseType]] : []),
    ['Mobile', patient.mobileNumber || ''],
    ['Address', formattedAddress]
  ];

  const ackChannelName = `op-ticket-ack-${Date.now()}-${Math.random().toString(36).slice(2)}`;
  const html = `<!DOCTYPE html>
<html>
<head>
<meta charset="utf-8" />
<title>OP Ticket</title>
<style>
  body { font: 14px Arial, sans-serif; padding: 32px; color: #111; }
  h2 { text-align: center; margin-top: 0; }
  table { width: 100%; border-collapse: collapse; }
  td { padding: 9px; border: 1px solid #ccc; }
  .muted { color: #555; }
  .toolbar { display: flex; justify-content: flex-end; gap: 8px; margin-bottom: 16px; }
  .toolbar button { padding: 7px 14px; font-size: 13px; border-radius: 6px; border: 1px solid #cbd5e1; background: #fff; cursor: pointer; }
  .toolbar button.primary { background: #0f766e; color: #fff; border-color: #0f766e; }
  @media print { .no-print { display: none !important; } }
</style>
</head>
<body>
<div class="toolbar no-print">
  <button type="button" class="primary" onclick="window.print()">Print</button>
  <button type="button" onclick="window.close()">Close</button>
</div>
<h2>HOSPITAL — OP REGISTRATION TICKET</h2>
<p class="muted">Outpatient Department</p>
<table>${rows
    .map(x => `<tr><td><b>${escapeHtml(x[0])}</b></td><td>${escapeHtml(x[1] ?? '')}</td></tr>`)
    .join('')}</table>
<p>Patient signature: __________________</p>
<script>
(function () {
  try {
    if (typeof BroadcastChannel !== 'undefined') {
      var bc = new BroadcastChannel(${JSON.stringify(ackChannelName)});
      bc.postMessage('opened');
      bc.close();
    }
  } catch (e) {}
  window.addEventListener('load', function () {
    setTimeout(function () {
      window.print();
    }, 80);
  });
})();
</script>
</body>
</html>`;

  const blob = new Blob([html], { type: 'text/html;charset=utf-8' });
  const blobUrl = URL.createObjectURL(blob);

  let channel = null;
  let ackTimer = null;
  const cleanup = (revokeNow = false) => {
    if (ackTimer) {
      clearTimeout(ackTimer);
      ackTimer = null;
    }
    if (channel) {
      try {
        channel.close();
      } catch {
        // Ignore close errors
      }
      channel = null;
    }
    if (revokeNow) {
      URL.revokeObjectURL(blobUrl);
    } else {
      setTimeout(() => URL.revokeObjectURL(blobUrl), 60000);
    }
  };

  if (typeof BroadcastChannel !== 'undefined') {
    try {
      channel = new BroadcastChannel(ackChannelName);
      channel.onmessage = () => {
        cleanup(false);
      };
      ackTimer = setTimeout(() => {
        cleanup(true);
        if (onPopupBlocked) onPopupBlocked('Allow pop-ups to print the OP ticket.');
      }, 1500);
    } catch {
      cleanup(false);
    }
  } else {
    setTimeout(() => URL.revokeObjectURL(blobUrl), 60000);
  }

  window.open(blobUrl, '_blank', 'noopener,noreferrer,width=860,height=800');
}

export function formatRecordAddress(record, { includeCountry = false, emptyFallback = '—' } = {}) {
  if (!record) return emptyFallback;
  const rawSegments = [];
  const addressText = record.address == null ? '' : String(record.address).trim();
  const structuredParts = [
    record.locality || record.area,
    record.village,
    record.mandal,
    record.district || record.city,
    record.state,
    ...(includeCountry ? [record.country] : []),
    record.pin
  ];
  const hasStructuredParts = structuredParts.some(v => v != null && String(v).trim() !== '');

  if (addressText && !(addressText === 'Saved Address' && hasStructuredParts)) {
    addressText.split(',').forEach(part => rawSegments.push(part));
  }
  structuredParts.forEach(part => rawSegments.push(part));

  const seen = new Set();
  const unique = [];
  for (const part of rawSegments) {
    const trimmed = part == null ? '' : String(part).trim();
    if (!trimmed) continue;
    const key = trimmed.toLowerCase();
    if (seen.has(key)) continue;
    seen.add(key);
    unique.push(trimmed);
  }
  return unique.length > 0 ? unique.join(', ') : emptyFallback;
}

export function sanitizeMobileInput(value) {
  const digits = String(value || '').replace(/\D/g, '');
  return digits.replace(/^[0-5]+/, '').slice(0, 10);
}

export function isValidIndianMobile(value) {
  return /^[6-9][0-9]{9}$/.test(String(value || '').trim());
}

export function getCurrentDateTimeLocal() {
  const d = new Date();
  const pad = n => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
}

export function formatDateTimePayload(value) {
  if (!value) return null;
  return value.length === 16 ? `${value}:00` : value.slice(0, 19);
}

export function scrollElementIntoView(el, block = 'start') {
  if (!el || typeof el.scrollIntoView !== 'function') return;
  requestAnimationFrame(() => {
    el.scrollIntoView({ behavior: 'smooth', block });
  });
}

export function isFormFieldInteraction(e) {
  const target = e?.target;
  if (!(target instanceof HTMLElement)) return false;
  if (target.closest('.sticky-form-actions, .form-actions, .notice')) return false;
  return Boolean(
    target.closest('input, select, textarea, .id-choice-btn, .suggestion-item')
  );
}

export function getGuardianLabel(title) {
  return String(title || '').trim().toUpperCase() === 'MRS'
    ? "Husband's Name"
    : "Father's Name";
}
