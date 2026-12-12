/**
 * Centralized Hospital Print & PDF Configuration
 * ---------------------------------------------
 * Edit the header fields below once to update ALL Print & PDF documents:
 * OP Registration Tickets, IP Admission Slips, OP/IP Bills, Pharmacy Invoices,
 * Lab Reports, Radiology Reports, Discharge Summaries, and Table Reports.
 *
 * To add your hospital logo later:
 * 1. Place your PNG/JPG logo in `src/assets/hospital-logo.png` (or `public/`),
 * 2. Import it above: `import hospitalLogo from './assets/hospital-logo.png';`
 * 3. Set `logoDataUrl: hospitalLogo` and `showLogo: true`.
 */
export const HOSPITAL_PRINT_CONFIG = {
  // ---- Hospital Branding (edit these later for all Print & PDF headers) ----
  hospitalName: '', // e.g. 'SRI SAI MULTISPECIALTY HOSPITAL'
  hospitalSubtitle: '', // e.g. 'Institute of Medical Sciences & Research Centre'
  addressLine: '', // e.g. 'Main Road, Siddipet District, Telangana - 502276'
  phoneEmail: '', // e.g. 'Ph: 08457-222333 | Email: info@hospital.org'
  registrationNo: '', // e.g. 'Reg No: HCE/2026/001'
  logoDataUrl: '', // Paste base64 DataURL or imported image module
  showLogo: true,

  // ---- Paper & Typography ----
  // 'times' = Classic Serif look matching the reference samples; 'helvetica' = Modern Sans-serif
  fontFamily: 'times',
  paperSize: 'A4', // 'A4' or 'A5'
  showHospitalHeaderInClassic: false, // Automatically draws hospital name/address/logo once set above

  // ---- Sample 1: OP Registration Ticket Options ----
  opNewTitle: 'NEW : OUT PATIENT REGISTRATION',
  opRevisitTitle: 'OLD : OUT PATIENT REGISTRATION',
  investigationsLabel: 'INVESTIGATIONS',
  showGuardian: true,
  showAadhaar: true,
  showProvisionalDiagnosis: true,
  showInvestigationsRxPanel: true,

  // ---- Sample 2: Billing & Receipt Options ----
  opBillTitle: 'OUT PATIENT BILL RECEIPT',
  ipBillTitle: 'INPATIENT FINAL BILL',
  ipAdmissionTitle: 'INPATIENT ADMISSION SLIP',
  pharmacyBillTitle: 'PHARMACY TAX INVOICE / RECEIPT',
  dischargeTitle: 'INPATIENT DISCHARGE SUMMARY',
  showRatePrefixAt: true, // Displays "@ 150.00" in billing line items
  showAmountInWords: true, // Displays "In Words (Rupees ... only )"

  // ---- Signature & Footer ----
  leftSignatureLabel: '',
  rightSignatureLabel: 'Audited by',
  footerNote: ''
};
