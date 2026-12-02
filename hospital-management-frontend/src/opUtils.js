export const doctorsBySpecialization = {
  'General Medicine': ['Dr. Ramesh Kumar', 'Dr. Anitha Rao'],
  'Cardiology': ['Dr. Suresh Reddy', 'Dr. Meera Shah'],
  'Orthopedics': ['Dr. Kiran Kumar', 'Dr. Divya'],
  'Pediatrics': ['Dr. Lakshmi', 'Dr. Arun']
};

export const patientTypes = ['General', 'Private', 'Corporate', 'Insurance', 'Emergency'];
export const unitOptions = ['Unit 1', 'Unit 2', 'Unit 3'];
export const feeTypes = ['Cash', 'Credit', 'Insurance', 'Free'];
export const caseTypes = ['New', 'Review', 'Follow-up'];

export function getTodayIso() {
  const now = new Date();
  const yyyy = now.getFullYear();
  const mm = String(now.getMonth() + 1).padStart(2, '0');
  const dd = String(now.getDate()).padStart(2, '0');
  return `${yyyy}-${mm}-${dd}`;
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
    patientType: p.patientType,
    specialization: p.specialization,
    doctor: p.doctor,
    unitName: p.unitName,
    feeType: p.feeType,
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

export function printOpTicket(patient, consultation = null, onPopupBlocked = null) {
  if (!patient) return;
  const visit = consultation || getLatestConsultation(patient);
  const w = window.open('', '_blank', 'width=800,height=700');
  if (!w) {
    if (onPopupBlocked) onPopupBlocked('Allow pop-ups to print the OP ticket.');
    return;
  }
  const rows = [
    ['PMRN', patient.pmrn],
    ['OPID', visit?.opid || patient.opid],
    ['Registration / Visit Date', visit?.registrationDate || patient.registrationDate],
    ['Patient Name', formatPatientName(patient)],
    ['Age / Gender', `${patient.age} / ${patient.gender || ''}`],
    ['Patient Type', visit?.patientType || patient.patientType],
    ['Specialization', visit?.specialization || patient.specialization],
    ['Doctor', visit?.doctor || patient.doctor],
    ['Unit', visit?.unitName || patient.unitName],
    ['Fee Type', visit?.feeType || patient.feeType || '—'],
    ['Case Type', visit?.caseType || patient.caseType || '—'],
    ['Mobile', patient.mobileNumber || ''],
    ['Address', patient.address || '']
  ];
  w.document.write(
    `<html><head><title>OP Ticket</title><style>body{font:14px Arial;padding:32px;color:#111}h2{text-align:center}table{width:100%;border-collapse:collapse}td{padding:9px;border:1px solid #ccc}.muted{color:#555}</style></head><body><h2>HOSPITAL — OP REGISTRATION TICKET</h2><p class="muted">Outpatient Department</p><table>${rows
      .map(x => `<tr><td><b>${x[0]}</b></td><td>${x[1] ?? ''}</td></tr>`)
      .join('')}</table><p>Patient signature: __________________</p><script>window.onload=()=>window.print()<\/script></body></html>`
  );
  w.document.close();
}
