import { jsPDF } from 'jspdf';
import autoTable from 'jspdf-autotable';
import { getStoredUserName } from './api';
import { calculateRxQuantity, normalizeFrequencyOption, normalizeRouteOption } from './clinicalOptions';
import { getGuardianLabel } from './opUtils';
import { HOSPITAL_PRINT_CONFIG } from './printConfig';

// Preload URL-based logo (e.g. '/hospital-logo.png' or Vite asset URL) so jsPDF can embed it synchronously
let cachedUrlLogo = null;
if (
  typeof window !== 'undefined' &&
  HOSPITAL_PRINT_CONFIG.logoDataUrl &&
  !HOSPITAL_PRINT_CONFIG.logoDataUrl.startsWith('data:')
) {
  const img = new Image();
  img.crossOrigin = 'anonymous';
  img.onload = () => {
    cachedUrlLogo = img;
  };
  img.src = HOSPITAL_PRINT_CONFIG.logoDataUrl;
}

export function getPrintConfig(overrides = null) {
  return overrides ? { ...HOSPITAL_PRINT_CONFIG, ...overrides } : HOSPITAL_PRINT_CONFIG;
}

function getFont(cfg) {
  return cfg.fontFamily === 'helvetica' ? 'helvetica' : 'times';
}

function createTemplatedDoc(cfg, orientation = 'portrait') {
  const format = String(cfg.paperSize || 'A4').toLowerCase() === 'a5' ? 'a5' : 'a4';
  const doc = new jsPDF({ orientation, unit: 'mm', format });
  return {
    doc,
    pageWidth: doc.internal.pageSize.getWidth(),
    pageHeight: doc.internal.pageSize.getHeight(),
    marginX: format === 'a5' ? 10 : 12,
    font: getFont(cfg)
  };
}

function drawSignatureImage(doc, dataUrl, x, y, boxW, boxH) {
  if (!dataUrl || typeof dataUrl !== 'string' || !dataUrl.startsWith('data:image/')) return;
  try {
    const fmt = dataUrl.startsWith('data:image/jpeg') || dataUrl.startsWith('data:image/jpg') ? 'JPEG' : 'PNG';
    const props = doc.getImageProperties(dataUrl);
    const ratio = Math.min(boxW / (props.width || boxW), boxH / (props.height || boxH));
    const drawW = Math.max(1, (props.width || boxW) * ratio);
    const drawH = Math.max(1, (props.height || boxH) * ratio);
    const offsetX = x + (boxW - drawW) / 2;
    const offsetY = y + (boxH - drawH);
    doc.addImage(dataUrl, fmt, offsetX, offsetY, drawW, drawH);
  } catch {
    // Ignore malformed image so PDF export still succeeds
  }
}

function drawHeaderLogo(doc, cfg, x, y, maxW = 16, maxH = 16) {
  if (!cfg.showLogo || !cfg.logoDataUrl) return false;
  try {
    if (cfg.logoDataUrl.startsWith('data:image/')) {
      const fmt = cfg.logoDataUrl.startsWith('data:image/jpeg') || cfg.logoDataUrl.startsWith('data:image/jpg')
        ? 'JPEG'
        : 'PNG';
      const props = doc.getImageProperties(cfg.logoDataUrl);
      const ratio = Math.min(maxW / (props.width || maxW), maxH / (props.height || maxH));
      const drawW = Math.max(2, (props.width || maxW) * ratio);
      const drawH = Math.max(2, (props.height || maxH) * ratio);
      doc.addImage(cfg.logoDataUrl, fmt, x, y, drawW, drawH);
      return true;
    }
    if (cachedUrlLogo && cachedUrlLogo.complete && cachedUrlLogo.naturalWidth > 0) {
      const ratio = Math.min(maxW / cachedUrlLogo.naturalWidth, maxH / cachedUrlLogo.naturalHeight);
      const drawW = Math.max(2, cachedUrlLogo.naturalWidth * ratio);
      const drawH = Math.max(2, cachedUrlLogo.naturalHeight * ratio);
      doc.addImage(cachedUrlLogo, 'PNG', x, y, drawW, drawH);
      return true;
    }
  } catch {
    // Ignore invalid logo asset so printing never fails
  }
  return false;
}

/**
 * Draws the shared Hospital Header + centered underlined Document Title.
 * Automatically renders hospitalName, subtitle, addressLine, phoneEmail, and logo
 * once configured in src/printConfig.js.
 */
export function drawTemplatedHeader(doc, cfg, { title, departmentLabel = '' } = {}) {
  const pageWidth = doc.internal.pageSize.getWidth();
  const marginX = cfg.paperSize === 'A5' ? 10 : 12;
  const font = getFont(cfg);

  const hospitalName = String(cfg.hospitalName || '').trim();
  const subtitle = String(cfg.hospitalSubtitle || '').trim();
  const address = String(cfg.addressLine || '').trim();
  const contact = [cfg.phoneEmail, cfg.registrationNo].map(s => String(s || '').trim()).filter(Boolean).join('   |   ');
  const hasBranding = Boolean(hospitalName || address || subtitle || contact || (cfg.showLogo && cfg.logoDataUrl));

  let y = 11;
  const hasLogo = drawHeaderLogo(doc, cfg, marginX, 8, 16, 16);

  if (hasBranding || departmentLabel) {
    const centerX = pageWidth / 2;
    if (hospitalName) {
      doc.setFont(font, 'bold');
      doc.setFontSize(13.5);
      doc.setTextColor(16, 42, 67);
      doc.text(hospitalName, centerX, y + 1, { align: 'center' });
      y += 5;
    } else if (departmentLabel) {
      doc.setFont(font, 'bold');
      doc.setFontSize(10.5);
      doc.setTextColor(13, 148, 136);
      doc.text(departmentLabel, centerX, y + 1, { align: 'center' });
      y += 4.5;
    }

    if (subtitle) {
      doc.setFont(font, 'normal');
      doc.setFontSize(8.5);
      doc.setTextColor(71, 85, 105);
      doc.text(subtitle, centerX, y, { align: 'center' });
      y += 3.8;
    }
    if (address) {
      doc.setFont(font, 'normal');
      doc.setFontSize(8.5);
      doc.setTextColor(51, 65, 85);
      doc.text(address, centerX, y, { align: 'center' });
      y += 3.8;
    }
    if (contact) {
      doc.setFont(font, 'normal');
      doc.setFontSize(8);
      doc.setTextColor(71, 85, 105);
      doc.text(contact, centerX, y, { align: 'center' });
      y += 3.8;
    }
    if (hasLogo && y < 25) {
      y = 25;
    }
  } else if (hasLogo) {
    y = 25;
  }

  y = Math.max(y, 14);
  if (title) {
    doc.setFont(font, 'bold');
    doc.setFontSize(12);
    doc.setTextColor(0, 0, 0);
    doc.text(title, pageWidth / 2, y, { align: 'center' });
    const titleWidth = doc.getTextWidth(title);
    doc.setDrawColor(0, 0, 0);
    doc.setLineWidth(0.45);
    doc.line(pageWidth / 2 - titleWidth / 2 - 2, y + 1.2, pageWidth / 2 + titleWidth / 2 + 2, y + 1.2);
    doc.setLineWidth(0.2);
    y += 7.5;
  }

  return y;
}

/**
 * Draws the two-column colon-aligned metadata block matching the reference samples,
 * followed by a crisp full-width divider line.
 */
export function drawTwoColumnMetadata(doc, cfg, leftPairs = [], rightPairs = [], startY = 24, options = {}) {
  const pageWidth = doc.internal.pageSize.getWidth();
  const marginX = cfg.paperSize === 'A5' ? 10 : 12;
  const font = getFont(cfg);
  const fontSize = cfg.paperSize === 'A5' ? 9 : 9.5;

  const measureWidths = pairs =>
    pairs.map(([label, , , boldLabel = false]) => {
      doc.setFont(font, boldLabel ? 'bold' : 'normal');
      doc.setFontSize(fontSize);
      return doc.getTextWidth(String(label || ''));
    });

  const leftWidths = measureWidths(leftPairs);
  const rightWidths = measureWidths(rightPairs);
  const reasonableLeftMax = Math.max(0, ...leftWidths.filter(w => w <= 28));
  const reasonableRightMax = Math.max(0, ...rightWidths.filter(w => w <= 28));

  const leftX = marginX;
  const leftColonX = leftX + Math.max(14, Math.min(28, reasonableLeftMax + 2));
  const rightX = pageWidth / 2 + (options.rightOffset ?? 2);
  const rightColonX = rightX + Math.max(14, Math.min(28, reasonableRightMax + 2));

  const rowHeight = 5.2;
  doc.setFontSize(fontSize);

  const drawColumn = (pairs, widths, colX, colColonX, colBoundX) => {
    let colY = startY;
    for (let i = 0; i < pairs.length; i++) {
      const [label, value, boldVal = false, boldLabel = false] = pairs[i];
      const colonX = Math.max(colColonX, colX + widths[i] + 1.5);
      const valX = colonX + 2.5;
      doc.setFont(font, boldLabel ? 'bold' : 'normal');
      doc.setTextColor(0, 0, 0);
      doc.text(String(label || ''), colX, colY);
      doc.setFont(font, 'normal');
      doc.text(':', colonX, colY);
      doc.setFont(font, boldVal ? 'bold' : 'normal');
      const maxValW = Math.max(18, colBoundX - valX);
      const lines = doc.splitTextToSize(String(value ?? ''), maxValW);
      doc.text(lines, valX, colY);
      colY += rowHeight + (lines.length - 1) * 4;
    }
    return colY;
  };

  const leftY = drawColumn(leftPairs, leftWidths, leftX, leftColonX, rightX - 3);
  const rightY = drawColumn(rightPairs, rightWidths, rightX, rightColonX, pageWidth - marginX);

  const endY = Math.max(leftY, rightY);
  doc.setDrawColor(0, 0, 0);
  doc.setLineWidth(0.5);
  doc.line(marginX, endY - 1.5, pageWidth - marginX, endY - 1.5);
  doc.setLineWidth(0.2);

  return endY + 3;
}

export function numberToIndianRupeesWords(amount) {
  const num = Math.floor(Math.max(0, Number(amount) || 0));
  if (num === 0) return 'zero';

  const ones = [
    '', 'one', 'two', 'three', 'four', 'five', 'six', 'seven', 'eight', 'nine',
    'ten', 'eleven', 'twelve', 'thirteen', 'fourteen', 'fifteen', 'sixteen',
    'seventeen', 'eighteen', 'nineteen'
  ];
  const tens = ['', '', 'twenty', 'thirty', 'forty', 'fifty', 'sixty', 'seventy', 'eighty', 'ninety'];

  const twoDigits = n => {
    if (n < 20) return ones[n];
    return `${tens[Math.floor(n / 10)]}${n % 10 ? ` ${ones[n % 10]}` : ''}`;
  };

  const threeDigits = n => {
    if (n < 100) return twoDigits(n);
    return `${ones[Math.floor(n / 100)]} hundred${n % 100 ? ` ${twoDigits(n % 100)}` : ''}`;
  };

  const parts = [];
  const crore = Math.floor(num / 10000000);
  const lakh = Math.floor((num % 10000000) / 100000);
  const thousand = Math.floor((num % 100000) / 1000);
  const rem = num % 1000;

  if (crore) parts.push(`${twoDigits(crore)} crore`);
  if (lakh) parts.push(`${twoDigits(lakh)} lakh`);
  if (thousand) parts.push(`${twoDigits(thousand)} thousand`);
  if (rem) parts.push(threeDigits(rem));

  return parts.join(' ').trim();
}

function drawSignatureBlock(doc, cfg, startY, { amountInWords = '' } = {}) {
  const pageWidth = doc.internal.pageSize.getWidth();
  const pageHeight = doc.internal.pageSize.getHeight();
  const marginX = cfg.paperSize === 'A5' ? 10 : 12;
  const font = getFont(cfg);
  let y = startY;

  if (y > pageHeight - 28) {
    doc.addPage();
    y = 20;
  }

  if (amountInWords && cfg.showAmountInWords !== false) {
    doc.setFont(font, 'normal');
    doc.setFontSize(9.5);
    doc.setTextColor(0, 0, 0);
    doc.text(`In Words (Rupees ${amountInWords} only )`, marginX, y);
    y += 10;
  }

  doc.setFont(font, 'normal');
  doc.setFontSize(9.5);
  doc.setTextColor(0, 0, 0);
  if (cfg.leftSignatureLabel) {
    doc.text(cfg.leftSignatureLabel, marginX, y);
  }
  if (cfg.rightSignatureLabel) {
    doc.text(cfg.rightSignatureLabel, pageWidth - marginX - 38, y);
  }
}

export function applyPageFooters(doc, cfg = getPrintConfig(), fallbackTitle = '', options = {}) {
  const resolvedCfg = cfg || getPrintConfig();
  const pageWidth = doc.internal.pageSize.getWidth();
  const pageHeight = doc.internal.pageSize.getHeight();
  const marginX = options.marginX ?? (resolvedCfg.paperSize === 'A5' ? 10 : 12);
  const footerY = pageHeight - (options.footerYOffset ?? 6);
  const font = getFont(resolvedCfg);
  const fontSize = options.fontSize ?? 7.5;
  const textColor = options.textColor ?? [100, 116, 139];
  const totalPages = doc.getNumberOfPages();
  const userName = String(options.printedBy || resolvedCfg.printedByUser || getStoredUserName() || '').trim();
  const showPageNumber = Boolean(options.alwaysShowPageNumber || totalPages > 1);

  for (let i = 1; i <= totalPages; i++) {
    doc.setPage(i);
    const rightParts = [];
    if (showPageNumber) {
      rightParts.push(`Page ${i} of ${totalPages}`);
    }
    if (userName) {
      rightParts.push(`User : ${userName}`);
    }
    const rightText = rightParts.join('   |   ');
    const leftText = options.leftText !== undefined
      ? String(options.leftText || '')
      : (resolvedCfg.footerNote || (showPageNumber ? fallbackTitle : ''));

    if (leftText || rightText) {
      doc.setFont(font, 'normal');
      doc.setFontSize(fontSize);
      doc.setTextColor(...textColor);

      let rightWidth = 0;
      if (rightText) {
        rightWidth = doc.getTextWidth(rightText);
        doc.text(rightText, pageWidth - marginX, footerY, { align: 'right' });
      }

      if (leftText) {
        doc.setFont(font, options.italicLeft ? 'italic' : 'normal');
        const maxLeftWidth = Math.max(20, pageWidth - marginX * 2 - (rightWidth ? rightWidth + 4 : 0));
        const fittedLeft = doc.splitTextToSize(leftText, maxLeftWidth)[0] || '';
        if (fittedLeft) {
          doc.text(fittedLeft, marginX, footerY);
        }
      }
    }
  }
}

export function printPdfDoc(doc, onPopupBlocked = null) {
  doc.autoPrint();
  const blob = doc.output('blob');
  const blobUrl = URL.createObjectURL(blob);

  const iframe = document.createElement('iframe');
  iframe.style.position = 'fixed';
  iframe.style.right = '0';
  iframe.style.bottom = '0';
  iframe.style.width = '0';
  iframe.style.height = '0';
  iframe.style.border = '0';
  iframe.src = blobUrl;

  const cleanup = () => {
    setTimeout(() => {
      if (iframe.parentNode) iframe.parentNode.removeChild(iframe);
      URL.revokeObjectURL(blobUrl);
    }, 60000);
  };

  iframe.onload = () => {
    try {
      iframe.contentWindow?.focus();
      iframe.contentWindow?.print();
      cleanup();
    } catch {
      if (iframe.parentNode) iframe.parentNode.removeChild(iframe);
      const win = window.open(blobUrl, '_blank');
      if (!win && onPopupBlocked) {
        onPopupBlocked('Allow pop-ups to print the PDF report.');
      }
      setTimeout(() => URL.revokeObjectURL(blobUrl), 60000);
    }
  };

  document.body.appendChild(iframe);
}

// ---- Table / Analytical Report PDF ----

export function buildReportPdfDoc({
  hospitalName = null,
  title,
  subtitle = '',
  filterSummary = '',
  summaryLine = '',
  head = [],
  body = [],
  foot = [],
  orientation = 'landscape',
  columnStyles = {},
  fontSize = 7.5
}) {
  const cfg = getPrintConfig(hospitalName ? { hospitalName } : null);
  const doc = new jsPDF({ orientation, unit: 'mm', format: 'a4' });
  const pageWidth = doc.internal.pageSize.getWidth();
  const pageHeight = doc.internal.pageSize.getHeight();
  const marginX = 10;
  const maxTextWidth = pageWidth - marginX * 2;
  const font = getFont(cfg);

  let cursorY = 12;
  const hasLogo = drawHeaderLogo(doc, cfg, marginX, 8, 12, 12);
  const textStartX = hasLogo ? marginX + 15 : marginX;
  const resolvedHospital = cfg.hospitalName || 'HEALTH MANAGEMENT INFORMATION SYSTEM (HMIS)';

  doc.setFont(font, 'bold');
  doc.setFontSize(9.5);
  doc.setTextColor(13, 148, 136);
  doc.text(resolvedHospital, textStartX, cursorY);

  const generatedLabel = `Generated: ${new Date().toLocaleString('en-IN')}`;
  doc.setFont(font, 'normal');
  doc.setFontSize(8);
  doc.setTextColor(100, 116, 139);
  doc.text(generatedLabel, pageWidth - marginX, cursorY, { align: 'right' });

  if (cfg.addressLine) {
    cursorY += 4;
    doc.setFontSize(7.5);
    doc.text(cfg.addressLine, textStartX, cursorY);
  }

  cursorY += 5.5;
  doc.setFont(font, 'bold');
  doc.setFontSize(13);
  doc.setTextColor(16, 42, 67);
  doc.text(title || 'Report', marginX, cursorY);

  if (subtitle) {
    cursorY += 4.5;
    doc.setFont(font, 'normal');
    doc.setFontSize(8.5);
    doc.setTextColor(71, 85, 105);
    const subLines = doc.splitTextToSize(subtitle, maxTextWidth);
    doc.text(subLines, marginX, cursorY);
    cursorY += (subLines.length - 1) * 4;
  }

  if (filterSummary) {
    cursorY += 4.5;
    doc.setFont(font, 'normal');
    doc.setFontSize(8);
    doc.setTextColor(77, 96, 117);
    const filterLines = doc.splitTextToSize(`Filters: ${filterSummary}`, maxTextWidth);
    doc.text(filterLines, marginX, cursorY);
    cursorY += (filterLines.length - 1) * 3.8;
  }

  if (summaryLine) {
    cursorY += 4.5;
    doc.setFont(font, 'bold');
    doc.setFontSize(8.5);
    doc.setTextColor(15, 118, 110);
    const sumLines = doc.splitTextToSize(summaryLine, maxTextWidth);
    doc.text(sumLines, marginX, cursorY);
    cursorY += (sumLines.length - 1) * 4;
  }

  cursorY += 3.5;

  const emptyColSpan = Array.isArray(head[0]) ? head[0].length : 1;
  const tableBody =
    body.length > 0
      ? body
      : [[{ content: 'No records found for the selected filters.', colSpan: emptyColSpan, styles: { halign: 'center' } }]];

  autoTable(doc, {
    startY: cursorY,
    margin: { top: 12, right: marginX, bottom: 14, left: marginX },
    head,
    body: tableBody,
    foot: body.length > 0 && foot.length > 0 ? foot : undefined,
    showHead: 'everyPage',
    showFoot: 'lastPage',
    theme: 'grid',
    styles: {
      font,
      fontSize,
      cellPadding: 1.8,
      textColor: [23, 43, 77],
      lineColor: [220, 229, 237],
      lineWidth: 0.2,
      overflow: 'linebreak'
    },
    headStyles: {
      fillColor: [13, 148, 136],
      textColor: [255, 255, 255],
      fontStyle: 'bold',
      fontSize
    },
    footStyles: {
      fillColor: [230, 246, 243],
      textColor: [16, 42, 67],
      fontStyle: 'bold',
      fontSize
    },
    alternateRowStyles: {
      fillColor: [248, 250, 252]
    },
    columnStyles
  });

  applyPageFooters(doc, cfg, title || 'Report', {
    marginX,
    fontSize: 8,
    textColor: [120, 136, 150],
    alwaysShowPageNumber: true,
    leftText: cfg.footerNote || title || 'Report'
  });

  return doc;
}

export function exportTablePdf({
  action = 'print',
  filename = 'report.pdf',
  onPopupBlocked = null,
  ...docOptions
}) {
  const doc = buildReportPdfDoc(docOptions);
  if (action === 'download') {
    doc.save(filename);
    return;
  }
  printPdfDoc(doc, onPopupBlocked);
}

// ---- OP Registration Ticket PDF (Sample 1: NEW : OUT PATIENT REGISTRATION + INVESTIGATIONS | Rx) ----

function formatShortVisitDateTime(dateStr, createdAtStr) {
  const src = createdAtStr || dateStr;
  if (!src) return '-';
  const d = new Date(src);
  if (Number.isNaN(d.getTime())) return String(src);
  const dd = String(d.getDate()).padStart(2, '0');
  const months = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];
  const mmm = months[d.getMonth()];
  const yyyy = d.getFullYear();
  if (!createdAtStr) return `${dd}-${mmm}-${yyyy}`;
  let hrs = d.getHours();
  const mins = String(d.getMinutes()).padStart(2, '0');
  const ampm = hrs >= 12 ? 'pm' : 'am';
  hrs = hrs % 12 || 12;
  return `${dd}-${mmm}-${yyyy}   ${hrs}:${mins} ${ampm}`;
}

function formatDeduplicatedAddress(record, emptyFallback = '-') {
  if (!record) return emptyFallback;
  const rawSegments = [];
  const addressText = record.address == null ? '' : String(record.address).trim();
  const structuredParts = [
    record.locality || record.area,
    record.village,
    record.mandal,
    record.district || record.city,
    record.state,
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

export function buildOpTicketPdfDoc({ patient, consultation = null, overrides = null }) {
  const cfg = getPrintConfig(overrides);
  const { doc, pageHeight, marginX, font } = createTemplatedDoc(cfg, 'portrait');
  const visit = consultation || null;
  const resolvedCaseType = String(visit?.caseType || patient?.caseType || '').trim().toUpperCase();
  const resolvedVisitType = String(visit?.visitType || patient?.visitType || '').trim().toUpperCase();
  const isFollowupOrReviewCase =
    resolvedVisitType === 'REVISIT' ||
    resolvedVisitType === 'OLD' ||
    resolvedCaseType === 'REVIEW' ||
    resolvedCaseType === 'FOLLOW-UP' ||
    resolvedCaseType === 'FOLLOW UP' ||
    resolvedCaseType === 'FOLLOWUP' ||
    resolvedCaseType === 'REVISIT' ||
    resolvedCaseType === 'OLD';
  const consultations = Array.isArray(patient?.consultations) ? patient.consultations : [];
  const earliestConsultation = consultations.length > 0 ? consultations[consultations.length - 1] : null;
  const isSubsequentVisit = Boolean(
    consultations.length > 1 && visit?.id != null && earliestConsultation?.id != null && visit.id !== earliestConsultation.id
  );
  const isRevisit = isFollowupOrReviewCase || isSubsequentVisit;
  const title = isRevisit
    ? (cfg.opRevisitTitle || 'OLD : OUT PATIENT REGISTRATION')
    : (cfg.opNewTitle || 'NEW : OUT PATIENT REGISTRATION');

  const fullName = [patient?.title || patient?.salutation, patient?.firstName, patient?.middleName, patient?.lastName]
    .filter(Boolean)
    .join(' ')
    .toUpperCase();
  const fullAddress = formatDeduplicatedAddress(patient, '-');

  const ageUnit = patient?.ageUnit || 'YEARS';
  const genderShort = String(patient?.gender || '').slice(0, 1).toUpperCase() || '-';
  const ageSex = `${patient?.age ?? '-'} ${ageUnit}     ${genderShort}`;
  const fmtDate = formatShortVisitDateTime(
    visit?.registrationDate || patient?.registrationDate,
    visit?.createdAt || patient?.createdAt
  );

  const resolvedGuardianLabel = getGuardianLabel(
    patient?.title || patient?.salutation || (/^mrs(?:\.|\s|$)/i.test(fullName) ? 'MRS' : '')
  );

  const leftPairs = [
    ['UHID', patient?.pmrn || '-', false, true],
    ['OP.ID', visit?.opid || patient?.opid || '-', false],
    ['Name', fullName || '-', false],
    ...(cfg.showGuardian ? [[resolvedGuardianLabel, patient?.fatherName || patient?.husbandName || '-', false]] : []),
    ['Patient Type', `[${visit?.patientType || patient?.patientType || 'GENERAL'}]`, false],
    ['Address', fullAddress || '-', false]
  ];

  const rightPairs = [
    ['Date', fmtDate, false],
    ['Age-Sex', ageSex, false],
    ['Department', String(visit?.specialization || patient?.specialization || '-').toUpperCase(), false],
    ['Unit', visit?.unitName || patient?.unitName || '-', false],
    ['Mobile No', patient?.mobileNumber || '-', false],
    ...(cfg.showAadhaar ? [['Aadhaar No', patient?.aadharNumber || '', false]] : []),
    ...(cfg.showProvisionalDiagnosis ? [['Provisional Diagnosis', '', false]] : [])
  ];

  let y = drawTemplatedHeader(doc, cfg, { title });
  y = drawTwoColumnMetadata(doc, cfg, leftPairs, rightPairs, y, { rightOffset: 12 });

  if (cfg.showInvestigationsRxPanel !== false) {
    const invColWidth = cfg.paperSize === 'A5' ? 30 : 36;
    const splitX = marginX + invColWidth;
    const bottomY = pageHeight - 14;

    doc.setDrawColor(0, 0, 0);
    doc.setLineWidth(0.5);
    doc.line(splitX, y - 4.5, splitX, bottomY);
    doc.setLineWidth(0.2);

    doc.setFont(font, 'bold');
    doc.setFontSize(8.5);
    doc.setTextColor(0, 0, 0);
    doc.text(cfg.investigationsLabel || 'INVESTIGATIONS', marginX, y + 3);

    // Classic Rx symbol
    doc.setFont('times', 'bold');
    doc.setFontSize(18);
    doc.text('R', splitX + 4, y + 7);
    doc.setFontSize(11);
    doc.text('x', splitX + 8.3, y + 8.5);
  }

  applyPageFooters(doc, cfg, title);
  return doc;
}

export function exportOpTicketPdf({
  patient,
  consultation = null,
  action = 'print',
  onPopupBlocked = null
}) {
  if (!patient) return;
  const doc = buildOpTicketPdfDoc({ patient, consultation });
  if (action === 'download') {
    doc.save(`op-ticket-${(patient.pmrn || 'patient').toLowerCase()}.pdf`);
    return;
  }
  printPdfDoc(doc, onPopupBlocked);
}

function expandAgeUnit(unit) {
  const u = String(unit || '').trim().toUpperCase();
  if (!u || u === 'Y') return 'YEARS';
  if (u === 'M') return 'MONTHS';
  if (u === 'D') return 'DAYS';
  return u;
}

export function buildOpConsultationRxPdfDoc({ consult, overrides = null }) {
  const cfg = getPrintConfig({ paperSize: 'A4', ...(overrides || {}) });
  const { doc, pageWidth, pageHeight, marginX, font } = createTemplatedDoc(cfg, 'portrait');
  const title = 'OUTPATIENT CLINICAL CONSULTATION & PRESCRIPTION (Rx)';

  const fullName = String(consult.patientFullName || consult.patientName || '-').trim().toUpperCase();
  const ageSex = `${consult.age ?? '-'} ${expandAgeUnit(consult.ageUnit)}     ${String(consult.gender || '').slice(0, 1).toUpperCase() || '-'}`;
  const fmtDate = formatShortVisitDateTime(consult.registrationDate, consult.visitCreatedAt || consult.createdAt);
  const resolvedTitle = consult.patientTitle || consult.title || (/^mrs(?:\.|\s|$)/i.test(fullName) ? 'MRS' : '');
  const resolvedGuardianLabel = getGuardianLabel(resolvedTitle);
  const resolvedGuardianValue = consult.guardianName || consult.fatherName || consult.husbandName || '-';
  const resolvedAddress = consult.patientAddress || formatDeduplicatedAddress(consult, '-');

  const leftPairs = [
    ['UHID', consult.pmrn || '-', false, true],
    ['OP.ID', consult.opid || '-', false],
    ['Name', fullName || '-', false],
    ...(cfg.showGuardian ? [[resolvedGuardianLabel, resolvedGuardianValue, false]] : []),
    ['Patient Type', `[${consult.patientType || 'GENERAL'}]`, false],
    ['Address', resolvedAddress || '-', false]
  ];

  const rightPairs = [
    ['Date', fmtDate, false],
    ['Age-Sex', ageSex, false],
    ['Department', String(consult.specialization || '-').toUpperCase(), false],
    ['Unit', consult.unitName || '-', false],
    ['Mobile No', consult.mobileNumber || '-', false],
    ...(cfg.showAadhaar ? [['Aadhaar No', consult.aadharNumber || '', false]] : []),
    ...(cfg.showProvisionalDiagnosis ? [['Provisional Diagnosis', consult.provisionalDiagnosis || '', false]] : [])
  ];

  let y = drawTemplatedHeader(doc, cfg, { title });
  y = drawTwoColumnMetadata(doc, cfg, leftPairs, rightPairs, y);

  doc.setFont(font, 'normal');
  doc.setFontSize(9);
  doc.setTextColor(30, 41, 59);
  doc.text(
    `Doctor: ${consult.doctor || '-'}   |   Vitals: BP ${consult.bpSystolic || '-'}/${consult.bpDiastolic || '-'} | Pulse ${consult.pulseBpm || '-'} | Temp ${consult.tempF || '-'}°F | SpO2 ${consult.spo2Pct || '-'}% | Wt ${consult.weightKg || '-'}kg`,
    marginX,
    y
  );
  y += 6;

  const ensureSpace = needed => {
    if (y + needed > pageHeight - 18) {
      doc.addPage();
      y = 14;
    }
  };

  const addBlock = (label, val) => {
    if (!val) return;
    doc.setFontSize(9);
    const lines = doc.splitTextToSize(String(val), pageWidth - marginX - 50);
    ensureSpace(Math.max(5.5, lines.length * 4.5) + 2);
    doc.setFont(font, 'bold');
    doc.setTextColor(15, 23, 42);
    doc.text(`${label}:`, marginX, y);
    doc.setFont(font, 'normal');
    doc.setTextColor(30, 41, 59);
    doc.text(lines, marginX + 36, y);
    y += Math.max(5.5, lines.length * 4.5) + 1.5;
  };

  addBlock('Allergies', consult.allergies);
  addBlock('Chief Complaints', consult.chiefComplaints);
  addBlock('Examination', consult.examinationFindings);

  if ((consult.prescriptions || []).length > 0) {
    ensureSpace(22);
    doc.setFont(font, 'bold');
    doc.setFontSize(10);
    doc.setTextColor(15, 23, 42);
    doc.text('Prescription (Rx)', marginX, y + 2);
    autoTable(doc, {
      startY: y + 4,
      margin: { left: marginX, right: marginX },
      head: [['#', 'Medicine', 'Dose', 'Route', 'Frequency', 'Days', 'Qty', 'Instructions']],
      body: consult.prescriptions.map((rx, idx) => [
        idx + 1,
        rx.drugName,
        rx.dose || '-',
        normalizeRouteOption(rx.route || 'ORAL'),
        normalizeFrequencyOption(rx.frequency || 'BD'),
        rx.durationDays || '-',
        rx.quantity || calculateRxQuantity(rx.frequency, rx.durationDays),
        rx.instructions || '-'
      ]),
      styles: { font, fontSize: 8.5 }
    });
    y = doc.lastAutoTable.finalY + 6;
  }

  const allLabTests = [
    ...(consult.labOrders || []).map(o => (o.tests || []).map(t => t.testName || t.testCode).join(', ') || '-'),
    ...(consult.pendingLabItems || []).map(it => `${it.testCode ? `${it.testCode} · ` : ''}${it.testName}`)
  ].filter(Boolean);

  if (allLabTests.length > 0) {
    ensureSpace(18);
    doc.setFont(font, 'bold');
    doc.setFontSize(10);
    doc.setTextColor(15, 23, 42);
    doc.text('Laboratory Investigations Ordered', marginX, y + 2);
    autoTable(doc, {
      startY: y + 4,
      margin: { left: marginX, right: marginX },
      head: [['Tests']],
      body: allLabTests.map(tests => [tests]),
      styles: { font, fontSize: 8.5 }
    });
    y = doc.lastAutoTable.finalY + 6;
  }

  const allRadStudies = [
    ...(consult.radiologyOrders || []).map(
      r => (r.items || []).map(i => `${i.studyName || i.studyCode}${i.modalityType ? ` (${i.modalityType})` : ''}`).join(', ') || '-'
    ),
    ...(consult.pendingRadItems || []).map(
      it => `${it.studyName}${it.modalityType ? ` (${it.modalityType})` : ''}`
    )
  ].filter(Boolean);

  if (allRadStudies.length > 0) {
    ensureSpace(18);
    doc.setFont(font, 'bold');
    doc.setFontSize(10);
    doc.setTextColor(15, 23, 42);
    doc.text('Radiology / Imaging Scans Ordered', marginX, y + 2);
    autoTable(doc, {
      startY: y + 4,
      margin: { left: marginX, right: marginX },
      head: [['Study (Investigation)']],
      body: allRadStudies.map(studies => [studies]),
      styles: { font, fontSize: 8.5 }
    });
    y = doc.lastAutoTable.finalY + 6;
  }

  addBlock('Clinical Advice', consult.clinicalAdvice);
  if (consult.followUpDate) addBlock('Follow-up Date', consult.followUpDate);
  if (consult.admissionAdvised) addBlock('IP Admission Advised', consult.admissionAdviceNotes || 'Yes');

  applyPageFooters(doc, cfg, `OP Rx — ${consult.opid}`, { marginX, alwaysShowPageNumber: true });
  return doc;
}

export function exportOpConsultationRxPdf({ consult, action = 'download', onPopupBlocked = null }) {
  if (!consult) return;
  const doc = buildOpConsultationRxPdfDoc({ consult });
  if (action === 'download') {
    doc.save(`OP_Rx_${consult.opid}.pdf`);
    return;
  }
  printPdfDoc(doc, onPopupBlocked);
}

// ---- IP Admission Slip PDF ----

export function buildIpAdmissionSlipPdfDoc({ admission, overrides = null }) {
  const cfg = getPrintConfig(overrides);
  const { doc } = createTemplatedDoc(cfg, 'portrait');
  const title = cfg.ipAdmissionTitle || 'INPATIENT ADMISSION SLIP';

  const leftPairs = [
    ['IPID', admission?.ipid || '-', true, true],
    ['OPID', admission?.opid || '-', false],
    ['UHID', admission?.pmrn || '-', false],
    ['Patient Name', String(admission?.patientName || '-').toUpperCase(), false],
    ['Admission Type', admission?.admissionType || '-', false],
    ['Address', admission?.address || '-', false]
  ];
  const rightPairs = [
    ['Admit Date', admission?.admitDateTime ? String(admission.admitDateTime).replace('T', ' ').slice(0, 16) : '-', false],
    ['Age-Sex', `${admission?.age ?? '-'} / ${admission?.gender || '-'}`, false],
    ['Department', admission?.specialization || '-', false],
    ['Consultant', admission?.doctor || '-', false],
    ['Ward / Bed', `${admission?.wardName || '-'} / ${admission?.bedNumber || '-'} (${admission?.bedType || '-'})`, false],
    ['Mobile No', admission?.mobileNumber || '-', false]
  ];

  let y = drawTemplatedHeader(doc, cfg, { title });
  y = drawTwoColumnMetadata(doc, cfg, leftPairs, rightPairs, y);
  drawSignatureBlock(doc, cfg, y + 18);
  applyPageFooters(doc, cfg, title);
  return doc;
}

export function exportIpAdmissionSlipPdf({ admission, action = 'print', onPopupBlocked = null }) {
  if (!admission) return;
  const doc = buildIpAdmissionSlipPdfDoc({ admission });
  if (action === 'download') {
    doc.save(`ip-slip-${(admission.ipid || 'admission').toLowerCase()}.pdf`);
    return;
  }
  printPdfDoc(doc, onPopupBlocked);
}

// ---- OP & IP Billing Receipt PDF (Sample 2: OUT PATIENT BILL RECEIPT) ----

export function exportBillingReceiptPdf({
  action = 'print',
  filename = 'hospital-bill.pdf',
  hospitalName = null,
  billTitle = null,
  billNo = '',
  billDate = '',
  status = '',
  feeType = 'CASH',
  patient = {},
  lineHead = [['#', 'Service / Description', 'Category', 'Qty', 'Rate', 'Disc', 'Net Amt']],
  lineRows = [],
  categorySummaryRows = [],
  summaryRows = [],
  footerNote = '',
  onPopupBlocked = null
}) {
  const cfg = getPrintConfig({
    ...(hospitalName ? { hospitalName } : {}),
    ...(footerNote ? { footerNote } : {})
  });
  const { doc, pageWidth, marginX, font } = createTemplatedDoc(cfg, 'portrait');
  const isIp = patient.visitLabel === 'IPID' || String(billTitle || '').toUpperCase().includes('INPATIENT');
  const resolvedTitle = billTitle || (isIp ? cfg.ipBillTitle : cfg.opBillTitle) || 'OUT PATIENT BILL RECEIPT';

  let y = drawTemplatedHeader(doc, cfg, { title: resolvedTitle });

  const leftPairs = [
    ['UHID', patient.pmrn || '-', false],
    [patient.visitLabel || (isIp ? 'IPID' : 'OPID'), patient.visitRef || '-', false],
    ['Patient Name', String(patient.name || '-').toUpperCase(), false],
    ['Age[Sex]', patient.ageSex || '-', false],
    ['Patient Type', patient.patientType || 'GENERAL', false]
  ];
  const rightPairs = [
    [isIp ? 'IP Bill No' : 'OP Bill No', billNo || '-', true],
    ['Bill Date', billDate || '-', false],
    ['Fee Type', feeType || 'CASH', false],
    ['Department', String(patient.department || '-').toUpperCase(), false],
    ...(status && status !== 'PAID' ? [['Status', status, false]] : [])
  ];

  y = drawTwoColumnMetadata(doc, cfg, leftPairs, rightPairs, y - 1);

  if (Array.isArray(categorySummaryRows) && categorySummaryRows.length > 0) {
    autoTable(doc, {
      startY: y,
      margin: { left: marginX, right: marginX, bottom: 26 },
      head: [['Category / Department Summary', 'Items', 'Gross', 'Discount', 'Net Amt']],
      body: categorySummaryRows,
      theme: 'grid',
      styles: { font, fontSize: 8.5, cellPadding: 1.8, textColor: [23, 43, 77] },
      headStyles: { font, fontStyle: 'bold', fontSize: 8.5, fillColor: [241, 245, 249], textColor: [15, 23, 42] },
      columnStyles: {
        1: { halign: 'right', cellWidth: 16 },
        2: { halign: 'right', cellWidth: 26 },
        3: { halign: 'right', cellWidth: 24 },
        4: { halign: 'right', cellWidth: 28 }
      }
    });
    y = (doc.lastAutoTable?.finalY || y + 12) + 4;
  }

  const ratePrefix = cfg.showRatePrefixAt ? '@ ' : '';
  const classicHead = [['Sl. No', lineHead?.[0]?.[1] || 'Lab Investigations / Services', 'Qty', 'Rate', 'Amount']];
  const classicBody = (lineRows.length > 0 ? lineRows : [['-', 'No items', '0', '0.00', '0.00']]).map(r => {
    if (r.length >= 7) {
      return [r[0], r[1], r[3], `${ratePrefix}${r[4]}`, r[6]];
    }
    return [r[0], r[1], r[2] ?? '1', `${ratePrefix}${r[3] ?? '0.00'}`, r[4] ?? '0.00'];
  });

  autoTable(doc, {
    startY: y,
    margin: { left: marginX, right: marginX, bottom: 26 },
    head: classicHead,
    body: classicBody,
    theme: 'plain',
    styles: { font, fontSize: 9, cellPadding: 2, textColor: [0, 0, 0] },
    headStyles: { font, fontStyle: 'bold', fontSize: 9, textColor: [0, 0, 0] },
    columnStyles: {
      0: { cellWidth: 14 },
      2: { halign: 'right', cellWidth: 14 },
      3: { halign: 'right', cellWidth: 28 },
      4: { halign: 'right', cellWidth: 28 }
    },
    didDrawPage: data => {
      const headRow = data.table?.head?.[0];
      const firstCell = headRow?.cells?.[0];
      if (firstCell) {
        doc.setDrawColor(0, 0, 0);
        doc.setLineWidth(0.45);
        doc.line(marginX, firstCell.y + firstCell.height, pageWidth - marginX, firstCell.y + firstCell.height);
        doc.setLineWidth(0.2);
      }
    }
  });

  let endY = (doc.lastAutoTable?.finalY || y + 20) + 4;
  let totalForWords = 0;

  if (summaryRows.length > 0) {
    const netRow = summaryRows.find(([lbl]) => /net|tot/i.test(String(lbl))) || summaryRows[summaryRows.length - 1];
    const totalDisplay = String(netRow?.[1] || '0.00').replace(/^Rs\.\s*/i, '');
    totalForWords = Number(totalDisplay.replace(/,/g, '')) || 0;

    doc.setFont(font, 'bold');
    doc.setFontSize(9.5);
    doc.setTextColor(0, 0, 0);
    doc.text(totalDisplay, marginX + 42, endY, { align: 'right' });
    doc.text('Tot. Amt :', pageWidth / 2 - 2, endY);
    doc.text(totalDisplay, pageWidth / 2 + 34, endY, { align: 'right' });
    endY += 6;

    const otherRows = summaryRows.filter(r => r !== netRow && !/0\.00$/.test(String(r[1] || '')));
    if (otherRows.length > 0) {
      doc.setFont(font, 'normal');
      doc.setFontSize(8.2);
      doc.setTextColor(71, 85, 105);
      doc.text(otherRows.map(([k, v]) => `${k}: ${v}`).join('   |   '), marginX, endY);
      endY += 5;
    }
  }

  drawSignatureBlock(doc, cfg, endY + 2, {
    amountInWords: numberToIndianRupeesWords(totalForWords)
  });
  applyPageFooters(doc, cfg, resolvedTitle);

  if (action === 'download') {
    doc.save(filename);
    return;
  }
  printPdfDoc(doc, onPopupBlocked);
}

// ---- IP Billing Advance / Settlement / Refund Receipt PDF ----

export function exportIpAdvanceReceiptPdf({ advance, ledger, action = 'print', onPopupBlocked = null }) {
  if (!advance || !ledger) return;
  const cfg = getPrintConfig();
  const { doc, marginX, font } = createTemplatedDoc(cfg, 'portrait');
  const entryType = String(advance.entryType || 'ADVANCE').toUpperCase();
  const title =
    entryType === 'REFUND'
      ? 'INPATIENT REFUND VOUCHER'
      : entryType === 'SETTLEMENT'
        ? 'INPATIENT FINAL SETTLEMENT RECEIPT'
        : 'INPATIENT ADVANCE RECEIPT';

  const y = drawTemplatedHeader(doc, cfg, {
    title,
    departmentLabel: `${ledger.wardName || 'INPATIENT'} / ${ledger.bedNumber || '-'}`
  });

  autoTable(doc, {
    startY: y,
    margin: { left: marginX, right: marginX },
    head: [['Field', 'Details']],
    body: [
      ['Receipt No', advance.receiptNo || '-'],
      ['Receipt Date', advance.receivedAt ? String(advance.receivedAt).replace('T', ' ').slice(0, 16) : '-'],
      ['Status', advance.cancelled ? 'CANCELLED' : 'ACTIVE'],
      ['Patient Name', String(ledger.patientName || '-').toUpperCase()],
      ['UHID / IPID', `${ledger.pmrn || '-'} / ${ledger.ipid || '-'}`],
      ['Ward / Bed', `${ledger.wardName || '-'} / ${ledger.bedNumber || '-'}`],
      ['Entry Type', entryType],
      ['Payment Mode', advance.paymentMode || 'CASH'],
      ['Reference No', advance.referenceNo || '-'],
      ['Amount', `Rs. ${Number(advance.amount || 0).toFixed(2)}`],
      ['Remarks', advance.remarks || '-']
    ],
    theme: 'grid',
    headStyles: { font, fillColor: [15, 118, 110], textColor: [255, 255, 255], fontSize: 8.5 },
    styles: { font, fontSize: 9, cellPadding: 2.5, textColor: [23, 43, 77] },
    columnStyles: { 0: { fontStyle: 'bold', cellWidth: 48 } }
  });

  const endY = (doc.lastAutoTable?.finalY || y + 30) + 6;
  drawSignatureBlock(doc, cfg, endY, { amountInWords: numberToIndianRupeesWords(advance.amount || 0) });
  applyPageFooters(doc, cfg, title);

  if (action === 'download') {
    doc.save(`${String(advance.receiptNo || 'ip-advance').toLowerCase()}.pdf`);
  } else {
    printPdfDoc(doc, onPopupBlocked);
  }
}

// ---- Lab Report PDF ----

export function exportLabReportPdf({
  action = 'print',
  filename = 'lab-report-preview.pdf',
  hospitalName = null,
  template = {},
  test = {},
  patient = {},
  rows = [],
  narrativeText = '',
  cultureInfo = null,
  verification = {},
  onPopupBlocked = null
}) {
  const cfg = getPrintConfig(hospitalName ? { hospitalName } : null);
  const doc = new jsPDF({ orientation: 'portrait', unit: 'mm', format: 'a4' });
  const pageWidth = doc.internal.pageSize.getWidth();
  const pageHeight = doc.internal.pageSize.getHeight();
  const marginX = 12;
  const font = getFont(cfg);

  const hasLogo = drawHeaderLogo(doc, cfg, marginX, 9, 14, 14);
  const textX = hasLogo ? marginX + 17 : marginX + 16;
  if (!hasLogo) {
    doc.setFillColor(13, 148, 136);
    doc.rect(marginX, 10, 12, 12, 'F');
    doc.setFont(font, 'bold');
    doc.setFontSize(10);
    doc.setTextColor(255, 255, 255);
    doc.text('LAB', marginX + 6, 17.5, { align: 'center' });
  }

  doc.setFont(font, 'bold');
  doc.setFontSize(13);
  doc.setTextColor(16, 42, 67);
  doc.text(cfg.hospitalName || 'CENTRAL DIAGNOSTIC LABORATORY', textX, 14.5);

  doc.setFont(font, 'normal');
  doc.setFontSize(8.5);
  doc.setTextColor(77, 96, 117);
  doc.text(
    template.headerNote || cfg.addressLine || 'Central Diagnostic Laboratory - Accredited Clinical Reporting',
    textX,
    20
  );

  doc.setDrawColor(203, 213, 225);
  doc.line(marginX, 25, pageWidth - marginX, 25);

  // Patient & Sample Header Box
  doc.setFillColor(248, 250, 252);
  doc.roundedRect(marginX, 28, pageWidth - marginX * 2, 28, 2, 2, 'FD');

  doc.setFontSize(8.5);
  doc.setTextColor(16, 42, 67);
  const leftCol = marginX + 3;
  const rightCol = pageWidth / 2 + 4;

  doc.setFont(font, 'bold');
  doc.text('Patient Name: ', leftCol, 34);
  doc.setFont(font, 'normal');
  doc.text(patient.name || 'Sample Patient (Preview)', leftCol + 24, 34);

  doc.setFont(font, 'bold');
  doc.text('UHID / OPID: ', leftCol, 40);
  doc.setFont(font, 'normal');
  doc.text(`${patient.pmrn || 'UHID-SAMPLE'} / ${patient.opid || 'OP-SAMPLE'}`, leftCol + 24, 40);

  doc.setFont(font, 'bold');
  doc.text('Age / Sex: ', leftCol, 46);
  doc.setFont(font, 'normal');
  doc.text(`${patient.ageSex || '32 Y / Male'}`, leftCol + 24, 46);

  doc.setFont(font, 'bold');
  doc.text('Ref. Doctor: ', leftCol, 52);
  doc.setFont(font, 'normal');
  doc.text(patient.doctorName || 'Dr. Ramesh Kumar', leftCol + 24, 52);

  doc.setFont(font, 'bold');
  doc.text('Department: ', rightCol, 34);
  doc.setFont(font, 'normal');
  doc.text(test.departmentName || 'Central Laboratory', rightCol + 25, 34);

  doc.setFont(font, 'bold');
  doc.text('Sample Type: ', rightCol, 40);
  doc.setFont(font, 'normal');
  doc.text(test.defaultSampleName || 'Whole Blood - EDTA', rightCol + 25, 40);

  doc.setFont(font, 'bold');
  doc.text('Collected At: ', rightCol, 46);
  doc.setFont(font, 'normal');
  doc.text(patient.collectedAt || new Date().toLocaleString('en-IN'), rightCol + 25, 46);

  doc.setFont(font, 'bold');
  doc.text('Report Date: ', rightCol, 52);
  doc.setFont(font, 'normal');
  doc.text(patient.reportedAt || new Date().toLocaleString('en-IN'), rightCol + 25, 52);

  // Report Title
  let y = 64;
  doc.setFont(font, 'bold');
  doc.setFontSize(11);
  doc.setTextColor(13, 148, 136);
  doc.text(
    `${(test.testName || template.templateName || 'LABORATORY INVESTIGATION REPORT').toUpperCase()}`,
    pageWidth / 2,
    y,
    { align: 'center' }
  );
  y += 5;

  const tplType = (template.templateType || 'PARAMETER').toUpperCase();
  if (tplType === 'DESCRIPTIVE') {
    doc.setFont(font, 'normal');
    doc.setFontSize(9.5);
    doc.setTextColor(23, 43, 77);
    const bodyText =
      narrativeText ||
      'Specimen Received: Tissue / Smear Sample\n\nGross & Microscopic Findings:\nNormal cellular architecture observed. No malignant cells seen.\n\nImpression:\nDescriptive template preview for clinical review.';
    const lines = doc.splitTextToSize(bodyText, pageWidth - marginX * 2);
    doc.text(lines, marginX, y + 4);
  } else if (tplType === 'CULTURE') {
    const c = cultureInfo || {
      organism: 'Escherichia coli (Preview)',
      colonyCount: '> 100,000 CFU/mL',
      antibiotics: [
        ['Amikacin', 'Sensitive (S)'],
        ['Ciprofloxacin', 'Resistant (R)'],
        ['Nitrofurantoin', 'Sensitive (S)'],
        ['Piperacillin-Tazobactam', 'Sensitive (S)']
      ]
    };
    doc.setFont(font, 'bold');
    doc.setFontSize(9);
    doc.setTextColor(16, 42, 67);
    doc.text(`Isolated Organism: ${c.organism}`, marginX, y + 3);
    doc.setFont(font, 'normal');
    doc.text(`Colony Count: ${c.colonyCount}`, marginX, y + 8);
    autoTable(doc, {
      startY: y + 12,
      margin: { left: marginX, right: marginX, bottom: 48 },
      head: [['Antibiotic', 'Sensitivity']],
      body: c.antibiotics,
      theme: 'grid',
      headStyles: { font, fillColor: [13, 148, 136], textColor: [255, 255, 255], fontSize: 9 },
      styles: { font, fontSize: 8.5, cellPadding: 2.5 }
    });
  } else {
    const tableRows =
      rows.length > 0
        ? rows
        : [['Sample Parameter', 'Normal', '-', 'Reference Range', 'NORMAL']];
    autoTable(doc, {
      startY: y + 2,
      margin: { left: marginX, right: marginX, bottom: 48 },
      head: [['Investigation / Parameter', 'Result', 'Unit', 'Reference Range', 'Flag']],
      body: tableRows,
      theme: 'grid',
      headStyles: { font, fillColor: [13, 148, 136], textColor: [255, 255, 255], fontSize: 8.5 },
      styles: { font, fontSize: 8.5, cellPadding: 2.5, textColor: [23, 43, 77] },
      alternateRowStyles: { fillColor: [248, 250, 252] }
    });
  }

  const totalPages = doc.getNumberOfPages();
  for (let i = 1; i <= totalPages; i++) {
    doc.setPage(i);
    const sigY = pageHeight - 40;
    doc.setDrawColor(220, 229, 237);
    doc.line(marginX, sigY - 2, pageWidth - marginX, sigY - 2);

    const usableW = pageWidth - marginX * 2;
    const colW = 54;
    const leftX = marginX;
    const centerX = marginX + (usableW - colW) / 2;
    const rightX = pageWidth - marginX - colW;

    const sigCols = [
      {
        x: leftX,
        img: template.technicianSignature,
        title: 'Entered By Technician',
        name: verification.enteredBy || ''
      },
      {
        x: centerX,
        img: template.administratorSignature,
        title: 'Hospital Administrator',
        name: ''
      },
      {
        x: rightX,
        img: template.pathologistSignature,
        title: template.signatoryTitle || 'Verified By Pathologist',
        name: verification.verifiedBy || ''
      }
    ];

    sigCols.forEach(col => {
      if (col.img) {
        drawSignatureImage(doc, col.img, col.x + 5, sigY, 44, 15);
      }
      doc.setDrawColor(148, 163, 184);
      doc.line(col.x + 2, sigY + 17, col.x + colW - 2, sigY + 17);
      doc.setFont(font, 'bold');
      doc.setFontSize(8);
      doc.setTextColor(16, 42, 67);
      doc.text(col.title, col.x + colW / 2, sigY + 21.5, { align: 'center' });
      if (col.name) {
        doc.setFont(font, 'normal');
        doc.setFontSize(7.5);
        doc.setTextColor(77, 96, 117);
        doc.text(col.name, col.x + colW / 2, sigY + 25.5, { align: 'center' });
      }
    });
  }

  applyPageFooters(doc, cfg, '', {
    marginX,
    footerYOffset: 8,
    fontSize: 7.5,
    textColor: [120, 136, 150],
    italicLeft: true,
    alwaysShowPageNumber: true,
    leftText: template.footerDisclaimer || cfg.footerNote || 'Results correlate clinically. Not valid for medico-legal purposes unless signed.'
  });

  if (action === 'download') {
    doc.save(filename);
    return;
  }
  printPdfDoc(doc, onPopupBlocked);
}

function safeParseSensitivity(jsonStr) {
  if (!jsonStr) return [];
  try {
    const parsed = JSON.parse(jsonStr);
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

export function exportLabOrderTestPdf({
  order,
  ot,
  action = 'print',
  onPopupBlocked = null
}) {
  if (!order || !ot) return;
  const isIp = order.encounterType === 'IP';
  const visitRef = isIp
    ? `${order.ipid || '-'} (${order.wardName || '-'} / ${order.bedNumber || '-'})`
    : order.opid || '-';

  exportLabReportPdf({
    action,
    filename: `${(order.labOrderNo || 'lab').toLowerCase()}-${(ot.testCode || 'test').toLowerCase()}.pdf`,
    template: {
      templateName: ot.templateName,
      templateType: ot.templateType,
      headerNote: ot.headerNote,
      footerDisclaimer: ot.footerDisclaimer,
      signatoryTitle: ot.signatoryTitle,
      technicianSignature: ot.technicianSignature,
      administratorSignature: ot.administratorSignature,
      pathologistSignature: ot.pathologistSignature
    },
    test: {
      testName: ot.testName,
      departmentName: ot.departmentName,
      defaultSampleName: ot.sampleName || 'Specimen'
    },
    patient: {
      name: order.patientName,
      pmrn: order.pmrn,
      opid: visitRef,
      ageSex: `${order.age ?? '-'}${order.ageUnit || 'Y'} / ${order.gender || '-'}`,
      doctorName: order.orderingDoctor || '-',
      collectedAt: ot.collectedAt?.replace('T', ' ').slice(0, 16) || '-',
      reportedAt: ot.verifiedAt?.replace('T', ' ').slice(0, 16) || '-'
    },
    rows: (ot.values || []).map(v => [
      v.groupHeader ? `${v.parameterName} (${v.groupHeader})` : v.parameterName,
      v.resultValue || '-',
      v.unit || '-',
      v.referenceRange || '-',
      v.abnormalFlag && v.abnormalFlag !== 'NORMAL'
        ? `ABNORMAL (${String(v.abnormalFlag).replace(/_/g, ' ')})`
        : 'NORMAL'
    ]),
    narrativeText: [
      ot.descriptiveFindings ? `Findings:\n${ot.descriptiveFindings}` : '',
      ot.descriptiveImpression ? `\nImpression:\n${ot.descriptiveImpression}` : '',
      ot.pathologistNote ? `\nComments:\n${ot.pathologistNote}` : ''
    ]
      .filter(Boolean)
      .join('\n'),
    cultureInfo:
      ot.templateType === 'CULTURE'
        ? {
            organism: ot.cultureOrganism || 'No pathogenic organism isolated',
            colonyCount: ot.cultureColonyCount || '-',
            antibiotics: safeParseSensitivity(ot.sensitivityJson).map(a => [
              a.antibiotic,
              a.sensitivity
            ])
          }
        : null,
    verification: {
      enteredBy: ot.enteredBy,
      verifiedBy: ot.verifiedBy,
      status: ot.status
    },
    onPopupBlocked
  });
}

// ---- Pharmacy Bill, Advance & Summary PDFs ----

export function exportPharmacyBillPdf({ sale, action = 'print', onPopupBlocked = null }) {
  if (!sale) return;
  const cfg = getPrintConfig();
  const { doc, pageWidth, marginX, font } = createTemplatedDoc(cfg, 'portrait');
  const title = sale.encounterType === 'IP'
    ? 'IP PHARMACY TAX INVOICE / RECEIPT'
    : (cfg.pharmacyBillTitle || 'PHARMACY TAX INVOICE / RECEIPT');

  let y = drawTemplatedHeader(doc, cfg, { title, departmentLabel: 'HOSPITAL CENTRAL PHARMACY' });

  const leftPairs = [
    ['UHID', sale.pmrn || '-', false],
    [sale.ipid ? 'IPID' : 'OPID', sale.ipid || sale.opid || '-', false],
    ['Patient Name', String(sale.customerName || '-').toUpperCase(), false],
    ['Mobile', sale.customerMobile || '-', false]
  ];
  const rightPairs = [
    ['Bill No', sale.billNo || '-', true],
    ['Bill Date', sale.billDate || '-', false],
    ['Encounter', sale.encounterType || '-', false],
    ['Prescribed By', sale.doctorName || '-', false]
  ];
  y = drawTwoColumnMetadata(doc, cfg, leftPairs, rightPairs, y - 1);

  const body = (sale.items || []).map((item, idx) => [
    String(idx + 1),
    item.medicineName,
    item.batchNo,
    item.expiryDate || '-',
    String(item.quantity - (item.returnedQty || 0)),
    Number(item.unitPrice || 0).toFixed(2),
    `${Number(item.gstPercent || 0).toFixed(1)}%`,
    Number(item.taxAmount || 0).toFixed(2),
    Number(item.lineTotal || 0).toFixed(2)
  ]);

  autoTable(doc, {
    startY: y,
    margin: { left: marginX, right: marginX },
    head: [['#', 'Medicine', 'Batch', 'Expiry', 'Qty', 'Rate', 'GST%', 'Tax', 'Total']],
    body,
    theme: 'plain',
    headStyles: { font, fontStyle: 'bold', fontSize: 8.5, textColor: [0, 0, 0] },
    styles: { font, fontSize: 8.5, cellPadding: 2, textColor: [0, 0, 0] },
    columnStyles: {
      0: { halign: 'center', cellWidth: 8 },
      4: { halign: 'right' },
      5: { halign: 'right' },
      6: { halign: 'right' },
      7: { halign: 'right' },
      8: { halign: 'right' }
    },
    didDrawPage: data => {
      const headRow = data.table?.head?.[0];
      const firstCell = headRow?.cells?.[0];
      if (firstCell) {
        doc.setDrawColor(0, 0, 0);
        doc.setLineWidth(0.45);
        doc.line(marginX, firstCell.y + firstCell.height, pageWidth - marginX, firstCell.y + firstCell.height);
        doc.setLineWidth(0.2);
      }
    }
  });

  const endY = (doc.lastAutoTable?.finalY || y + 20) + 6;
  const rightCol = pageWidth - marginX;
  const labelCol = rightCol - 44;
  doc.setFontSize(9);
  doc.setFont(font, 'normal');
  doc.setTextColor(0, 0, 0);
  doc.text('Gross Amount:', labelCol, endY);
  doc.text(`Rs. ${Number(sale.grossAmount || 0).toFixed(2)}`, rightCol, endY, { align: 'right' });
  doc.text('GST Tax:', labelCol, endY + 5);
  doc.text(`Rs. ${Number(sale.taxAmount || 0).toFixed(2)}`, rightCol, endY + 5, { align: 'right' });
  doc.text('Discount:', labelCol, endY + 10);
  doc.text(`Rs. ${Number(sale.discountAmount || 0).toFixed(2)}`, rightCol, endY + 10, { align: 'right' });

  doc.setFont(font, 'bold');
  doc.setFontSize(10);
  doc.text('Net Amount:', labelCol, endY + 16);
  doc.text(`Rs. ${Number(sale.netAmount || 0).toFixed(2)}`, rightCol, endY + 16, { align: 'right' });
  doc.setFont(font, 'normal');
  doc.setFontSize(9);
  let payY = endY + 21;
  if (Number(sale.advanceAdjusted || 0) > 0) {
    doc.text('Advance Adjusted:', labelCol, payY);
    doc.text(`Rs. ${Number(sale.advanceAdjusted || 0).toFixed(2)}`, rightCol, payY, { align: 'right' });
    payY += 5;
  }
  doc.text(`Paid (${sale.paymentMode || '-'}):`, labelCol, payY);
  doc.text(`Rs. ${Number(sale.paidAmount || 0).toFixed(2)}`, rightCol, payY, { align: 'right' });
  payY += 5;
  doc.text('Due Balance:', labelCol, payY);
  doc.text(`Rs. ${Number(sale.dueAmount || 0).toFixed(2)}`, rightCol, payY, { align: 'right' });

  drawSignatureBlock(doc, cfg, payY + 7, { amountInWords: numberToIndianRupeesWords(sale.netAmount || 0) });
  applyPageFooters(doc, cfg, title);

  if (action === 'download') {
    doc.save(`${(sale.billNo || 'pharmacy-bill').toLowerCase()}.pdf`);
  } else {
    printPdfDoc(doc, onPopupBlocked);
  }
}

export function exportPharmacyIpAdvanceReceiptPdf({ advance, action = 'print', onPopupBlocked = null }) {
  if (!advance) return;
  const cfg = getPrintConfig();
  const { doc, marginX, font } = createTemplatedDoc(cfg, 'portrait');
  const title = advance.entryType === 'REFUND'
    ? 'IP PHARMACY ADVANCE REFUND RECEIPT'
    : 'IP PHARMACY ADVANCE RECEIPT';

  let y = drawTemplatedHeader(doc, cfg, { title, departmentLabel: 'HOSPITAL CENTRAL PHARMACY' });

  autoTable(doc, {
    startY: y,
    margin: { left: marginX, right: marginX },
    head: [['Field', 'Details']],
    body: [
      ['Receipt No', advance.receiptNo || '-'],
      ['Date', advance.receivedAt ? String(advance.receivedAt).replace('T', ' ').slice(0, 16) : '-'],
      ['Status', advance.cancelled ? 'CANCELLED' : 'ACTIVE'],
      ['Patient Name', advance.patientName || '-'],
      ['UHID / IPID', `${advance.pmrn || '-'} / ${advance.ipid || '-'}`],
      ['Entry Type', advance.entryType || 'ADVANCE'],
      ['Payment Mode', advance.paymentMode || 'CASH'],
      ['Reference No', advance.referenceNo || '-'],
      ['Amount', `Rs. ${Number(advance.amount || 0).toFixed(2)}`],
      ['Remarks', advance.remarks || '-'],
      ['Collected By', advance.createdBy || 'Pharmacist']
    ],
    theme: 'grid',
    headStyles: { font, fillColor: [13, 148, 136], textColor: [255, 255, 255], fontSize: 8.5 },
    styles: { font, fontSize: 9, cellPadding: 2.5, textColor: [23, 43, 77] },
    columnStyles: { 0: { fontStyle: 'bold', cellWidth: 48 } }
  });

  const endY = (doc.lastAutoTable?.finalY || y + 30) + 6;
  drawSignatureBlock(doc, cfg, endY, { amountInWords: numberToIndianRupeesWords(advance.amount || 0) });
  applyPageFooters(doc, cfg, title);

  if (action === 'download') {
    doc.save(`${(advance.receiptNo || 'pharmacy-advance').toLowerCase()}.pdf`);
  } else {
    printPdfDoc(doc, onPopupBlocked);
  }
}

export function exportPharmacyIpSummaryBillPdf({ summary, action = 'print', onPopupBlocked = null }) {
  if (!summary) return;
  const cfg = getPrintConfig();
  const { doc, pageWidth, marginX, font } = createTemplatedDoc(cfg, 'portrait');
  const title = 'IP PHARMACY CONSOLIDATED SUMMARY BILL';

  let y = drawTemplatedHeader(doc, cfg, { title, departmentLabel: 'HOSPITAL CENTRAL PHARMACY' });
  y = drawTwoColumnMetadata(
    doc,
    cfg,
    [
      ['Patient Name', String(summary.patientName || '-').toUpperCase(), false],
      ['UHID', summary.pmrn || '-', false],
      ['Ward / Bed', `${summary.wardName || '-'} / ${summary.bedNumber || '-'}`, false]
    ],
    [
      ['IPID', summary.ipid || '-', true],
      ['Doctor', summary.doctorName || '-', false],
      ['Status', summary.admissionStatus || '-', false]
    ],
    y - 1
  );

  const itemRows = (summary.consolidatedItems || []).map((item, idx) => [
    String(idx + 1),
    item.billNo,
    item.billDate || '-',
    item.medicineName,
    item.batchNo || '-',
    String(item.netQty),
    Number(item.unitPrice || 0).toFixed(2),
    `${Number(item.gstPercent || 0).toFixed(1)}%`,
    Number(item.taxAmount || 0).toFixed(2),
    Number(item.lineTotal || 0).toFixed(2)
  ]);

  autoTable(doc, {
    startY: y,
    margin: { left: marginX, right: marginX },
    head: [['#', 'Bill No', 'Date', 'Medicine', 'Batch', 'Qty', 'Rate', 'GST%', 'Tax', 'Total']],
    body: itemRows.length ? itemRows : [['-', '-', '-', 'No active pharmacy items', '-', '-', '-', '-', '-', '0.00']],
    theme: 'grid',
    headStyles: { font, fillColor: [13, 148, 136], textColor: [255, 255, 255], fontSize: 7.5 },
    styles: { font, fontSize: 7.5, cellPadding: 1.8, textColor: [23, 43, 77] },
    columnStyles: {
      0: { halign: 'center', cellWidth: 7 },
      5: { halign: 'right' },
      6: { halign: 'right' },
      7: { halign: 'right' },
      8: { halign: 'right' },
      9: { halign: 'right' }
    }
  });

  let nextY = (doc.lastAutoTable?.finalY || y + 20) + 6;
  const activeAdvances = (summary.advances || []).filter(a => !a.cancelled);
  if (activeAdvances.length > 0) {
    autoTable(doc, {
      startY: nextY,
      margin: { left: marginX, right: marginX },
      head: [['Advance Receipt', 'Date', 'Type', 'Mode', 'Reference', 'Amount']],
      body: activeAdvances.map(a => [
        a.receiptNo,
        a.receivedAt ? String(a.receivedAt).replace('T', ' ').slice(0, 16) : '-',
        a.entryType,
        a.paymentMode,
        a.referenceNo || '-',
        `Rs. ${Number(a.amount || 0).toFixed(2)}`
      ]),
      theme: 'grid',
      headStyles: { font, fillColor: [25, 54, 80], textColor: [255, 255, 255], fontSize: 8 },
      styles: { font, fontSize: 8, cellPadding: 1.8, textColor: [23, 43, 77] },
      columnStyles: { 5: { halign: 'right' } }
    });
    nextY = (doc.lastAutoTable?.finalY || nextY + 15) + 6;
  }

  const rightCol = pageWidth - marginX;
  const labelCol = rightCol - 58;
  const summaryLines = [
    ['Gross Billed Total:', `Rs. ${Number(summary.grossTotal || 0).toFixed(2)}`, false],
    ['GST Tax Total:', `Rs. ${Number(summary.taxTotal || 0).toFixed(2)}`, false],
    ['Discount Total:', `Rs. ${Number(summary.discountTotal || 0).toFixed(2)}`, false],
    ['Net Pharmacy Billed:', `Rs. ${Number(summary.netTotal || 0).toFixed(2)}`, true],
    ['IP Pharmacy Advance Collected:', `Rs. ${Number(summary.totalAdvanceCollected || 0).toFixed(2)}`, false],
    ['Advance Adjusted to Bills:', `Rs. ${Number(summary.totalAdvanceAdjusted || 0).toFixed(2)}`, false],
    ['Advance Refunded:', `Rs. ${Number(summary.totalAdvanceRefunded || 0).toFixed(2)}`, false],
    ['Available Advance Balance:', `Rs. ${Number(summary.availableAdvanceBalance || 0).toFixed(2)}`, false],
    ['Direct Bill Payments:', `Rs. ${Number(summary.totalDirectPaid || 0).toFixed(2)}`, false],
    ['Net Pharmacy Due Balance:', `Rs. ${Number(summary.totalDueBalance || 0).toFixed(2)}`, true]
  ];

  if (nextY + summaryLines.length * 5.5 > doc.internal.pageSize.getHeight() - 18) {
    doc.addPage();
    nextY = 18;
  }

  summaryLines.forEach(([label, val, bold], idx) => {
    doc.setFont(font, bold ? 'bold' : 'normal');
    doc.setFontSize(bold ? 9.5 : 8.5);
    doc.setTextColor(16, 42, 67);
    doc.text(label, labelCol, nextY + idx * 5);
    doc.text(val, rightCol, nextY + idx * 5, { align: 'right' });
  });

  drawSignatureBlock(doc, cfg, nextY + summaryLines.length * 5 + 6);
  applyPageFooters(doc, cfg, title);

  if (action === 'download') {
    doc.save(`ip-pharmacy-summary-${(summary.ipid || 'bill').toLowerCase()}.pdf`);
  } else {
    printPdfDoc(doc, onPopupBlocked);
  }
}

// ---- Radiology Report PDF ----

export function exportRadiologyReportPdf({ order, item = null, action = 'print', onPopupBlocked = null }) {
  if (!order) return;
  const cfg = getPrintConfig();
  const { doc, pageWidth, marginX, font } = createTemplatedDoc(cfg, 'portrait');
  const title = 'DIAGNOSTIC IMAGING REPORT';

  let y = drawTemplatedHeader(doc, cfg, { title, departmentLabel: 'DEPARTMENT OF RADIOLOGY & IMAGING' });

  y = drawTwoColumnMetadata(
    doc,
    cfg,
    [
      ['UHID', order.pmrn || '-', false],
      [order.encounterType === 'IP' ? 'IPID' : 'OPID', order.encounterType === 'IP' ? `${order.ipid || '-'} (${order.wardName || '-'} / ${order.bedNumber || '-'})` : (order.opid || '-'), false],
      ['Patient Name', String(order.patientName || '-').toUpperCase(), false],
      ['Indication', order.clinicalIndication || '-', false]
    ],
    [
      ['Order No', order.radOrderNo || '-', true],
      ['Accession No', order.accessionNo || '-', false],
      ['Age / Sex', `${order.age ?? '-'}${order.ageUnit || 'Y'} / ${order.gender || '-'}`, false],
      ['Referring Dr.', order.orderingDoctor || '-', false]
    ],
    y - 1
  );

  const targetItems = item ? [item] : (order.items || []);
  targetItems.forEach((it, idx) => {
    if (y > 245) {
      doc.addPage();
      y = 18;
    }
    doc.setFillColor(241, 245, 249);
    doc.rect(marginX, y, pageWidth - marginX * 2, 7, 'F');
    doc.setFont(font, 'bold');
    doc.setFontSize(9.5);
    doc.setTextColor(16, 42, 67);
    doc.text(`${idx + 1}. ${it.studyName} (${it.modalityName} · ${it.studyCode})`, marginX + 2, y + 4.8);
    doc.text(it.itemStatus || '-', pageWidth - marginX - 2, y + 4.8, { align: 'right' });
    y += 11;

    const addSection = (label, val) => {
      if (!val) return;
      if (y > 265) {
        doc.addPage();
        y = 18;
      }
      doc.setFont(font, 'bold');
      doc.setFontSize(8.5);
      doc.setTextColor(71, 85, 105);
      doc.text(`${label}:`, marginX, y);
      y += 4;
      doc.setFont(font, 'normal');
      doc.setFontSize(9);
      doc.setTextColor(16, 42, 67);
      const wrapped = doc.splitTextToSize(String(val), pageWidth - marginX * 2);
      doc.text(wrapped, marginX, y);
      y += wrapped.length * 4.2 + 2.5;
    };

    if (it.criticalFinding) {
      doc.setFont(font, 'bold');
      doc.setFontSize(8.5);
      doc.setTextColor(185, 28, 28);
      doc.text(`CRITICAL FINDING ALERT (Notified: ${it.criticalNotifiedTo || 'Recorded'})`, marginX, y);
      y += 5;
    }

    addSection('Contrast & Safety', `${it.contrastUsed || 'NONE'}${it.contrastDetails ? ` (${it.contrastDetails})` : ''} | Portable: ${it.portableScan ? 'Yes' : 'No'}`);
    addSection('Technique', it.technique);
    addSection('Findings', it.findings);
    addSection('Impression', it.impression);
    addSection('Recommendation', it.recommendation);

    doc.setFont(font, 'normal');
    doc.setFontSize(8);
    doc.setTextColor(100, 116, 139);
    doc.text(`Performed By: ${it.performedBy || '-'}`, marginX, y + 2);
    doc.text(`Verified By: ${it.verifiedBy || it.reportedBy || 'Pending Verification'}`, pageWidth - marginX, y + 2, { align: 'right' });
    y += 9;
  });

  drawSignatureBlock(doc, cfg, y + 2);
  applyPageFooters(doc, cfg, title);

  if (action === 'download') {
    doc.save(`${(order.radOrderNo || 'radiology-report').toLowerCase()}.pdf`);
  } else {
    printPdfDoc(doc, onPopupBlocked);
  }
}

// ---- IP Discharge Summary PDF ----

export function buildDischargeSummaryPdfDoc({ summary, overrides = null }) {
  const cfg = getPrintConfig(overrides);
  const { doc, pageWidth, pageHeight, marginX, font } = createTemplatedDoc(cfg, 'portrait');
  const title = cfg.dischargeTitle || 'INPATIENT DISCHARGE SUMMARY';
  const maxWidth = pageWidth - marginX * 2;

  let y = drawTemplatedHeader(doc, cfg, { title, departmentLabel: 'HEALTH MANAGEMENT INFORMATION SYSTEM (HMIS)' });
  y = drawTwoColumnMetadata(
    doc,
    cfg,
    [
      ['Patient Name', String(summary.patientName || '-').toUpperCase(), false],
      ['UHID', summary.pmrn || '-', false],
      ['IPID', summary.ipid || '-', true],
      ['Ward / Bed', `${summary.wardName || '-'} / ${summary.bedNumber || '-'} (${summary.bedType || '-'})`, false]
    ],
    [
      ['Summary No', summary.summaryCode || 'DRAFT', false],
      ['Consultant', `${summary.doctor || '-'} (${summary.specialization || '-'})`, false],
      ['Admitted', summary.admitDateTime ? String(summary.admitDateTime).replace('T', ' ').slice(0, 16) : '-', false],
      ['Discharged', summary.dischargeDateTime ? String(summary.dischargeDateTime).replace('T', ' ').slice(0, 16) : '-', false]
    ],
    y - 1
  );

  const addSection = (label, value) => {
    if (!value) return;
    if (y > pageHeight - 30) {
      doc.addPage();
      y = 18;
    }
    doc.setFont(font, 'bold');
    doc.setFontSize(9.5);
    doc.setTextColor(13, 148, 136);
    doc.text(label, marginX, y);
    y += 4.5;
    doc.setFont(font, 'normal');
    doc.setFontSize(9);
    doc.setTextColor(23, 43, 77);
    const wrapped = doc.splitTextToSize(String(value), maxWidth);
    for (const line of wrapped) {
      if (y > pageHeight - 20) {
        doc.addPage();
        y = 18;
      }
      doc.text(line, marginX, y);
      y += 4.2;
    }
    y += 2.5;
  };

  addSection('Admission Diagnosis', summary.admissionDiagnosis);
  addSection('Final Diagnosis', summary.finalDiagnosis);
  addSection('Hospital Course & Clinical Findings', summary.hospitalCourse);
  addSection('Procedures Performed', summary.proceduresPerformed);
  addSection('Condition on Discharge', `${summary.conditionOnDischarge || '-'} (${summary.dischargeType || '-'})`);
  addSection('Discharge Medications', summary.dischargeMedications);
  addSection('Diet & Activity Advice', summary.dietAndActivityAdvice);
  addSection(
    'Follow-Up Instructions',
    `${summary.followUpDate ? `Next Visit: ${summary.followUpDate}\n` : ''}${summary.followUpInstructions || ''}`.trim()
  );
  addSection(
    'Clearances',
    `Nursing: ${summary.nursingCleared ? 'Cleared' : 'Pending'}   |   Billing: ${summary.billingCleared ? 'Cleared' : 'Pending'}   |   Pharmacy: ${summary.pharmacyCleared ? 'Cleared' : 'Pending'}`
  );

  drawSignatureBlock(doc, cfg, y + 6);
  applyPageFooters(doc, cfg, title);
  return doc;
}

export function exportDischargeSummaryPdf({ summary, action = 'download', onPopupBlocked = null }) {
  if (!summary) return;
  const doc = buildDischargeSummaryPdfDoc({ summary });
  if (action === 'download') {
    doc.save(`${summary.ipid}_Discharge_Summary.pdf`);
  } else {
    printPdfDoc(doc, onPopupBlocked);
  }
}

function fmtDossierDt(dt) {
  if (!dt) return '-';
  const s = String(dt).replace('T', ' ');
  return s.length >= 16 ? s.slice(0, 16) : s;
}

function fmtDossierDate(d) {
  if (!d) return '-';
  return String(d).slice(0, 10);
}

function shiftDisplay(val) {
  const up = String(val || '').toUpperCase();
  if (up === 'EVENING') return 'AFTERNOON / EVENING';
  return up || '-';
}

function drawCaseSheetSubHeader(doc, cfg, adm, sectionTitle) {
  const pageWidth = doc.internal.pageSize.getWidth();
  const marginX = 12;
  const font = getFont(cfg);
  let y = drawTemplatedHeader(doc, cfg, {
    title: sectionTitle,
    departmentLabel: 'INPATIENT CLINICAL CASE SHEET'
  });
  doc.setFillColor(240, 253, 250);
  doc.setDrawColor(153, 246, 228);
  doc.rect(marginX, y - 3, pageWidth - marginX * 2, 11, 'FD');
  doc.setFont(font, 'bold');
  doc.setFontSize(8.5);
  doc.setTextColor(15, 118, 110);
  doc.text(
    `IPID: ${adm?.ipid || '-'}   |   UHID: ${adm?.pmrn || '-'}   |   Patient: ${String(adm?.patientName || '-').toUpperCase()} (${adm?.age ?? '-'} / ${adm?.gender || '-'})`,
    marginX + 3,
    y + 1.5
  );
  doc.setFont(font, 'normal');
  doc.setFontSize(8);
  doc.setTextColor(51, 65, 85);
  doc.text(
    `Dept: ${adm?.specialization || '-'}   |   Consultant: ${adm?.doctor || '-'}   |   Ward/Bed: ${adm?.wardName || '-'} / ${adm?.bedNumber || '-'}`,
    marginX + 3,
    y + 6
  );
  return y + 12;
}

/**
 * Builds the complete page-by-page Inpatient Case Sheet PDF (A4 Portrait):
 * - Page 1: Admission Card
 * - Next Page(s): Date-wise Doctor Notes (Admission -> Discharge)
 * - Next Page(s): Date-wise Nursing Notes (Care Plan, Vitals, Tasks, MAR, Diet)
 * - Next Page(s): Investigations Ordered + Lab, Radiology & Blood Bank Reports
 * - Last Page(s): Complete Discharge Summary
 */
export function buildCompleteCaseSheetPdfDoc({ dossier, overrides = null }) {
  const cfg = getPrintConfig({ paperSize: 'A4', ...overrides });
  const { doc, pageWidth, pageHeight, marginX, font } = createTemplatedDoc(cfg, 'portrait');
  const maxWidth = pageWidth - marginX * 2;
  const adm = dossier?.admission || {};
  const ds = dossier?.dischargeSummary || {};

  const ensureSpace = (currentY, needed = 24, sectionTitle = 'INPATIENT CASE SHEET') => {
    if (currentY + needed > pageHeight - 16) {
      doc.addPage();
      return drawCaseSheetSubHeader(doc, cfg, adm, sectionTitle);
    }
    return currentY;
  };

  const addTextBlock = (currentY, label, value, sectionTitle) => {
    const text = String(value || '').trim();
    if (!text) return currentY;
    let y = ensureSpace(currentY, 16, sectionTitle);
    doc.setFont(font, 'bold');
    doc.setFontSize(9);
    doc.setTextColor(13, 148, 136);
    doc.text(label, marginX, y);
    y += 4.2;
    doc.setFont(font, 'normal');
    doc.setFontSize(8.8);
    doc.setTextColor(23, 43, 77);
    const lines = doc.splitTextToSize(text, maxWidth);
    for (const line of lines) {
      y = ensureSpace(y, 6, sectionTitle);
      doc.text(line, marginX, y);
      y += 4;
    }
    return y + 2;
  };

  // =========================================================================
  // PAGE 1: ADMISSION CARD
  // =========================================================================
  let y = drawTemplatedHeader(doc, cfg, {
    title: 'INPATIENT CASE SHEET — ADMISSION CARD',
    departmentLabel: 'HEALTH MANAGEMENT INFORMATION SYSTEM (HMIS)'
  });

  y = drawTwoColumnMetadata(
    doc,
    cfg,
    [
      ['IPID', adm.ipid || '-', true, true],
      ['UHID', adm.pmrn || '-', true],
      ['OPID', adm.opid || '-', false],
      ['Patient Name', String(adm.patientName || '-').toUpperCase(), true],
      ['Age / Gender', `${adm.age ?? '-'} / ${adm.gender || '-'}`, false],
      ['Marital Status', adm.maritalStatus || '-', false],
      ['Father / Husband', adm.fatherName || adm.husbandName || '-', false],
      ['Next of Kin', adm.nextOfKin || '-', false],
      ['Mobile / Emergency', `${adm.mobileNumber || '-'} / ${adm.emergencyContact || '-'}`, false],
      ['Aadhaar / ABHA', `${adm.aadharNumber || '-'} / ${adm.abhaId || '-'}`, false],
      ['Address', [adm.address, adm.area, adm.city, adm.state, adm.country].filter(Boolean).join(', ') || '-', false]
    ],
    [
      ['Admission Date', fmtDossierDt(adm.admitDateTime), true],
      ['Discharge Date', adm.dischargeDateTime ? fmtDossierDt(adm.dischargeDateTime) : 'Active Inpatient', false],
      ['Admission Status', adm.status || '-', true],
      ['Admission Type', adm.admissionType || '-', false],
      ['Patient / Fee Type', `${adm.patientType || '-'} / ${adm.feeType || '-'}`, false],
      ['Department', `${adm.specialization || '-'}${adm.subDepartment ? ` (${adm.subDepartment})` : ''}`, true],
      ['Unit', adm.unitName || '-', false],
      ['Consultant Doctor', adm.doctor || '-', true],
      ['Ward / Bed', `${adm.wardName || '-'} / ${adm.bedNumber || '-'} (${adm.bedType || '-'})`, false],
      ['Height / Weight', `${adm.heightCm || '-'} cm / ${adm.weightKg || '-'} kg`, false],
      ['MLC Case', adm.mlc ? `YES (${adm.mlcNumber || '-'})` : 'NO', false]
    ],
    y
  );

  y = addTextBlock(
    y + 2,
    'Provisional / Admission Diagnosis',
    dossier?.provisionalDiagnosis || ds?.admissionDiagnosis || adm.remarks || 'Recorded on inpatient clinical evaluation.',
    'INPATIENT CASE SHEET — ADMISSION CARD'
  );
  if (dossier?.plannedStayDays) {
    y = addTextBlock(
      y,
      'Planned Hospital Stay',
      `${dossier.plannedStayDays} Day(s)${dossier.expectedDischargeAt ? ` (Expected Discharge: ${fmtDossierDt(dossier.expectedDischargeAt)})` : ''}`,
      'INPATIENT CASE SHEET — ADMISSION CARD'
    );
  }
  if (adm.remarks) {
    y = addTextBlock(y, 'Admission Remarks', adm.remarks, 'INPATIENT CASE SHEET — ADMISSION CARD');
  }

  const transfers = Array.isArray(dossier?.bedTransfers) ? dossier.bedTransfers : [];
  if (transfers.length > 0) {
    y = ensureSpace(y + 2, 25, 'INPATIENT CASE SHEET — ADMISSION CARD');
    doc.setFont(font, 'bold');
    doc.setFontSize(9.5);
    doc.setTextColor(13, 148, 136);
    doc.text('Ward & Bed Transfer History', marginX, y);
    autoTable(doc, {
      startY: y + 2,
      margin: { left: marginX, right: marginX, bottom: 18 },
      head: [['Date & Time', 'From Ward / Bed', 'To Ward / Bed', 'Allotted Type']],
      body: transfers.map(t => [
        fmtDossierDt(t.transferredAt),
        `${t.fromWardName || '-'} / ${t.fromBedNumber || '-'} (${t.fromBedType || '-'})`,
        `${t.toWardName || '-'} / ${t.toBedNumber || '-'}`,
        t.allottedBedType || t.requestedBedType || '-'
      ]),
      theme: 'grid',
      headStyles: { font, fillColor: [13, 148, 136], textColor: 255, fontSize: 8 },
      styles: { font, fontSize: 8, cellPadding: 2 }
    });
    y = doc.lastAutoTable.finalY + 6;
  }

  drawSignatureBlock(doc, { ...cfg, leftSignatureLabel: 'Admitting Officer / Nurse', rightSignatureLabel: 'Consultant Doctor' }, Math.max(y + 12, pageHeight - 36));

  // =========================================================================
  // SECTION 2 (NEW PAGE): DOCTOR PROGRESS NOTES (DATE-WISE)
  // =========================================================================
  doc.addPage();
  y = drawCaseSheetSubHeader(doc, cfg, adm, 'DOCTOR PROGRESS NOTES (DATE-WISE)');

  const doctorDays = Array.isArray(dossier?.doctorNotesByDate) ? dossier.doctorNotesByDate : [];
  if (doctorDays.length === 0) {
    doc.setFont(font, 'italic');
    doc.setFontSize(9.5);
    doc.setTextColor(100, 116, 139);
    doc.text('No doctor daily round notes recorded for this admission.', marginX, y + 6);
  } else {
    for (const dayGroup of doctorDays) {
      y = ensureSpace(y, 28, 'DOCTOR PROGRESS NOTES (DATE-WISE)');
      doc.setFillColor(241, 245, 249);
      doc.rect(marginX, y, maxWidth, 6.5, 'F');
      doc.setFont(font, 'bold');
      doc.setFontSize(9.5);
      doc.setTextColor(15, 23, 42);
      doc.text(`Date: ${fmtDossierDate(dayGroup.date)}`, marginX + 2.5, y + 4.5);
      y += 8;

      autoTable(doc, {
        startY: y,
        margin: { left: marginX, right: marginX, bottom: 18 },
        head: [['Time / Round', 'Doctor / Flag', 'Subjective & Objective', 'Assessment, Plan & Medications']],
        body: (dayGroup.notes || []).map(n => [
          `${fmtDossierDt(n.roundDateTime).slice(11, 16)}\n${shiftDisplay(n.roundType)}\n(${n.roundCode || '-'})`,
          `${n.doctorName || '-'}\n[${n.severityFlag || 'STABLE'}]`,
          `S: ${n.subjectiveFindings || '-'}\nO: ${n.objectiveFindings || '-'}`,
          `A: ${n.assessment || '-'}\nP: ${n.planAndAdvice || '-'}${n.medications ? `\nRx: ${n.medications}` : ''}`
        ]),
        theme: 'grid',
        headStyles: { font, fillColor: [13, 148, 136], textColor: 255, fontSize: 8 },
        styles: { font, fontSize: 7.8, cellPadding: 2, overflow: 'linebreak', valign: 'top' },
        columnStyles: {
          0: { cellWidth: 28 },
          1: { cellWidth: 28 },
          2: { cellWidth: 62 },
          3: { cellWidth: maxWidth - 118 }
        }
      });
      y = doc.lastAutoTable.finalY + 5;
    }
  }

  // =========================================================================
  // SECTION 3 (NEW PAGE): NURSING NOTES (DATE-WISE)
  // =========================================================================
  doc.addPage();
  y = drawCaseSheetSubHeader(doc, cfg, adm, 'NURSING NOTES, VITALS & MAR (DATE-WISE)');

  const carePlans = Array.isArray(dossier?.nursingCarePlans) ? dossier.nursingCarePlans : [];
  if (carePlans.length > 0) {
    autoTable(doc, {
      startY: y,
      margin: { left: marginX, right: marginX, bottom: 18 },
      head: [['Care Plan', 'Nursing Diagnosis', 'Expected Goal', 'Interventions', 'Status']],
      body: carePlans.map(cp => [
        cp.planCode || '-',
        cp.nursingDiagnosis || '-',
        cp.expectedGoal || '-',
        cp.interventions || '-',
        cp.status || '-'
      ]),
      theme: 'grid',
      headStyles: { font, fillColor: [15, 118, 110], textColor: 255, fontSize: 8 },
      styles: { font, fontSize: 7.8, cellPadding: 2, overflow: 'linebreak', valign: 'top' }
    });
    y = doc.lastAutoTable.finalY + 5;
  }

  const dietOrders = Array.isArray(dossier?.dietOrders) ? dossier.dietOrders : [];
  if (dietOrders.length > 0) {
    y = ensureSpace(y, 20, 'NURSING NOTES, VITALS & MAR (DATE-WISE)');
    autoTable(doc, {
      startY: y,
      margin: { left: marginX, right: marginX, bottom: 18 },
      head: [['Diet Code', 'Diet Type', 'NPO', 'Start / End', 'Instructions', 'Status']],
      body: dietOrders.map(d => [
        d.dietCode || '-',
        d.dietType || '-',
        d.npo ? 'YES' : 'NO',
        `${fmtDossierDt(d.startDateTime)} -> ${d.endDateTime ? fmtDossierDt(d.endDateTime) : 'Active'}`,
        d.instructions || '-',
        d.status || '-'
      ]),
      theme: 'grid',
      headStyles: { font, fillColor: [51, 65, 85], textColor: 255, fontSize: 7.8 },
      styles: { font, fontSize: 7.6, cellPadding: 1.8 }
    });
    y = doc.lastAutoTable.finalY + 5;
  }

  const nursingDays = Array.isArray(dossier?.nursingNotesByDate) ? dossier.nursingNotesByDate : [];
  if (nursingDays.length === 0) {
    doc.setFont(font, 'italic');
    doc.setFontSize(9.5);
    doc.setTextColor(100, 116, 139);
    doc.text('No nursing vitals, tasks, or MAR records found for this admission.', marginX, y + 6);
  } else {
    for (const dayGroup of nursingDays) {
      y = ensureSpace(y, 28, 'NURSING NOTES, VITALS & MAR (DATE-WISE)');
      doc.setFillColor(241, 245, 249);
      doc.rect(marginX, y, maxWidth, 6.5, 'F');
      doc.setFont(font, 'bold');
      doc.setFontSize(9.5);
      doc.setTextColor(15, 23, 42);
      doc.text(`Nursing Record Date: ${fmtDossierDate(dayGroup.date)}`, marginX + 2.5, y + 4.5);
      y += 8;

      const vitals = dayGroup.vitalsAndShiftNotes || [];
      if (vitals.length > 0) {
        autoTable(doc, {
          startY: y,
          margin: { left: marginX, right: marginX, bottom: 18 },
          head: [['Shift / Time', 'Temp', 'Pulse', 'BP', 'RR', 'SpO2', 'Nurse', 'Nursing Shift Note']],
          body: vitals.map(v => [
            `${shiftDisplay(v.shift)}\n${fmtDossierDt(v.recordedAt).slice(11, 16)}`,
            v.tempF != null ? `${v.tempF} F` : '-',
            v.pulseBpm ?? '-',
            v.bpSystolic != null ? `${v.bpSystolic}/${v.bpDiastolic ?? '-'}` : '-',
            v.respRate ?? '-',
            v.spo2Pct != null ? `${v.spo2Pct}%` : '-',
            v.recordedByNurse || '-',
            v.notes || '-'
          ]),
          theme: 'grid',
          headStyles: { font, fillColor: [13, 148, 136], textColor: 255, fontSize: 7.6 },
          styles: { font, fontSize: 7.5, cellPadding: 1.8, overflow: 'linebreak', valign: 'top' },
          columnStyles: { 0: { cellWidth: 28 }, 7: { cellWidth: 66 } }
        });
        y = doc.lastAutoTable.finalY + 3.5;
      }

      const tasks = dayGroup.careTasks || [];
      if (tasks.length > 0) {
        y = ensureSpace(y, 20, 'NURSING NOTES, VITALS & MAR (DATE-WISE)');
        autoTable(doc, {
          startY: y,
          margin: { left: marginX, right: marginX, bottom: 18 },
          head: [['Category', 'Nursing Care Task', 'Status', 'Nurse / Notes']],
          body: tasks.map(t => [
            t.taskCategory || '-',
            `${t.title || '-'}${t.instructions ? `\n(${t.instructions})` : ''}`,
            t.status || '-',
            `${t.completedBy || t.assignedNurse || '-'}${t.completionNotes ? `\n${t.completionNotes}` : ''}`
          ]),
          theme: 'grid',
          headStyles: { font, fillColor: [71, 85, 105], textColor: 255, fontSize: 7.6 },
          styles: { font, fontSize: 7.5, cellPadding: 1.8, overflow: 'linebreak', valign: 'top' }
        });
        y = doc.lastAutoTable.finalY + 3.5;
      }

      const mars = dayGroup.marLogs || [];
      if (mars.length > 0) {
        y = ensureSpace(y, 20, 'NURSING NOTES, VITALS & MAR (DATE-WISE)');
        autoTable(doc, {
          startY: y,
          margin: { left: marginX, right: marginX, bottom: 18 },
          head: [['Slot', 'Medication / Dose / Route', 'Status', 'Administered By / Time', 'Remarks']],
          body: mars.map(m => [
            m.scheduledTimeLabel || '-',
            `${m.drugName || '-'} · ${m.doseGiven || m.dose || '-'} (${m.route || '-'}, ${m.frequency || '-'})`,
            m.actionStatus || '-',
            `${m.administeredBy || '-'}\n${fmtDossierDt(m.administeredAt)}`,
            m.notes || '-'
          ]),
          theme: 'grid',
          headStyles: { font, fillColor: [30, 64, 175], textColor: 255, fontSize: 7.5 },
          styles: { font, fontSize: 7.4, cellPadding: 1.8, overflow: 'linebreak', valign: 'top' }
        });
        y = doc.lastAutoTable.finalY + 5;
      }
    }
  }

  // =========================================================================
  // SECTION 4 (NEW PAGE): INVESTIGATIONS ORDERED & LAB / RADIOLOGY / BLOOD BANK REPORTS
  // =========================================================================
  doc.addPage();
  y = drawCaseSheetSubHeader(doc, cfg, adm, 'INVESTIGATIONS ORDERED & DIAGNOSTIC REPORTS');

  const ordered = Array.isArray(dossier?.investigationsOrdered) ? dossier.investigationsOrdered : [];
  doc.setFont(font, 'bold');
  doc.setFontSize(9.5);
  doc.setTextColor(13, 148, 136);
  doc.text(`1. Investigations & Procedures Ordered (${ordered.length})`, marginX, y);
  y += 2;
  if (ordered.length === 0) {
    doc.setFont(font, 'italic');
    doc.setFontSize(8.5);
    doc.setTextColor(100, 116, 139);
    doc.text('No investigations or procedures ordered.', marginX, y + 4);
    y += 10;
  } else {
    autoTable(doc, {
      startY: y,
      margin: { left: marginX, right: marginX, bottom: 18 },
      head: [['Date & Time', 'Category', 'Order #', 'Investigation / Service', 'Priority', 'Status']],
      body: ordered.map(o => [
        fmtDossierDt(o.orderedAt),
        o.category || '-',
        o.orderCode || '-',
        `${o.itemName || '-'}${o.clinicalIndication ? `\n(${o.clinicalIndication})` : ''}`,
        o.priority || '-',
        o.status || '-'
      ]),
      theme: 'grid',
      headStyles: { font, fillColor: [13, 148, 136], textColor: 255, fontSize: 7.8 },
      styles: { font, fontSize: 7.6, cellPadding: 1.8, overflow: 'linebreak' }
    });
    y = doc.lastAutoTable.finalY + 6;
  }

  // 4.2 Lab Reports
  const labReports = Array.isArray(dossier?.labReports) ? dossier.labReports : [];
  y = ensureSpace(y, 24, 'INVESTIGATIONS ORDERED & DIAGNOSTIC REPORTS');
  doc.setFont(font, 'bold');
  doc.setFontSize(9.5);
  doc.setTextColor(13, 148, 136);
  doc.text(`2. Laboratory Reports (${labReports.length} Order(s))`, marginX, y);
  y += 4;
  if (labReports.length === 0) {
    doc.setFont(font, 'italic');
    doc.setFontSize(8.5);
    doc.setTextColor(100, 116, 139);
    doc.text('No laboratory reports available.', marginX, y + 2);
    y += 8;
  } else {
    for (const lo of labReports) {
      for (const t of (lo.tests || [])) {
        y = ensureSpace(y, 26, 'INVESTIGATIONS ORDERED & DIAGNOSTIC REPORTS');
        doc.setFont(font, 'bold');
        doc.setFontSize(8.8);
        doc.setTextColor(15, 23, 42);
        doc.text(
          `${lo.labOrderNo} · ${t.testName || '-'} (${t.testCode || '-'}) — Status: ${t.status || '-'} | Verified: ${t.verifiedBy || '-'} (${fmtDossierDt(t.verifiedAt)})`,
          marginX,
          y
        );
        y += 2;
        if (Array.isArray(t.values) && t.values.length > 0) {
          autoTable(doc, {
            startY: y,
            margin: { left: marginX, right: marginX, bottom: 18 },
            head: [['Parameter', 'Result', 'Unit', 'Reference Range', 'Flag']],
            body: t.values.map(v => [
              v.parameterName || '-',
              v.resultValue || '-',
              v.unit || '-',
              v.referenceRange || '-',
              v.abnormalFlag || 'NORMAL'
            ]),
            theme: 'grid',
            headStyles: { font, fillColor: [51, 65, 85], textColor: 255, fontSize: 7.5 },
            styles: { font, fontSize: 7.5, cellPadding: 1.6 }
          });
          y = doc.lastAutoTable.finalY + 2;
        } else {
          y += 3;
        }
        if (t.cultureOrganism || t.cultureColonyCount) {
          y = addTextBlock(y, 'Culture Report', `Organism: ${t.cultureOrganism || '-'} | Colony Count: ${t.cultureColonyCount || '-'}`, 'INVESTIGATIONS ORDERED & DIAGNOSTIC REPORTS');
        }
        if (t.descriptiveFindings || t.descriptiveImpression) {
          y = addTextBlock(y, 'Findings & Impression', `Findings: ${t.descriptiveFindings || '-'}\nImpression: ${t.descriptiveImpression || '-'}`, 'INVESTIGATIONS ORDERED & DIAGNOSTIC REPORTS');
        }
        if (t.pathologistNote) {
          y = addTextBlock(y, 'Pathologist Note', t.pathologistNote, 'INVESTIGATIONS ORDERED & DIAGNOSTIC REPORTS');
        }
        y += 2;
      }
    }
  }

  // 4.3 Radiology Reports
  const radReports = Array.isArray(dossier?.radiologyReports) ? dossier.radiologyReports : [];
  y = ensureSpace(y, 24, 'INVESTIGATIONS ORDERED & DIAGNOSTIC REPORTS');
  doc.setFont(font, 'bold');
  doc.setFontSize(9.5);
  doc.setTextColor(13, 148, 136);
  doc.text(`3. Radiology & Imaging Reports (${radReports.length} Order(s))`, marginX, y);
  y += 4;
  if (radReports.length === 0) {
    doc.setFont(font, 'italic');
    doc.setFontSize(8.5);
    doc.setTextColor(100, 116, 139);
    doc.text('No radiology reports available.', marginX, y + 2);
    y += 8;
  } else {
    for (const ro of radReports) {
      for (const item of (ro.items || [])) {
        y = ensureSpace(y, 26, 'INVESTIGATIONS ORDERED & DIAGNOSTIC REPORTS');
        doc.setFont(font, 'bold');
        doc.setFontSize(8.8);
        doc.setTextColor(15, 23, 42);
        doc.text(
          `${ro.radOrderNo} · ${item.studyName || '-'} (${item.modalityName || item.modalityType || '-'}) — ${item.itemStatus || '-'} | Verified: ${item.verifiedBy || item.reportedBy || '-'}`,
          marginX,
          y
        );
        y += 4;
        if (item.technique) y = addTextBlock(y, 'Technique', item.technique, 'INVESTIGATIONS ORDERED & DIAGNOSTIC REPORTS');
        if (item.findings) y = addTextBlock(y, 'Findings', item.findings, 'INVESTIGATIONS ORDERED & DIAGNOSTIC REPORTS');
        if (item.impression) y = addTextBlock(y, 'Impression', item.impression, 'INVESTIGATIONS ORDERED & DIAGNOSTIC REPORTS');
        if (item.recommendation) y = addTextBlock(y, 'Recommendation', item.recommendation, 'INVESTIGATIONS ORDERED & DIAGNOSTIC REPORTS');
      }
    }
  }

  // 4.4 Blood Bank Reports
  const bb = dossier?.bloodBankReports || {};
  const bbReqs = Array.isArray(bb.requests) ? bb.requests : [];
  const bbXms = Array.isArray(bb.crossmatches) ? bb.crossmatches : [];
  const bbIssues = Array.isArray(bb.issues) ? bb.issues : [];
  const bbTransfusions = Array.isArray(bb.transfusions) ? bb.transfusions : [];

  y = ensureSpace(y, 24, 'INVESTIGATIONS ORDERED & DIAGNOSTIC REPORTS');
  doc.setFont(font, 'bold');
  doc.setFontSize(9.5);
  doc.setTextColor(13, 148, 136);
  doc.text(`4. Blood Bank Reports (${bbReqs.length} Request(s), ${bbIssues.length} Issue(s))`, marginX, y);
  y += 3;
  if (bbReqs.length === 0 && bbXms.length === 0 && bbIssues.length === 0 && bbTransfusions.length === 0) {
    doc.setFont(font, 'italic');
    doc.setFontSize(8.5);
    doc.setTextColor(100, 116, 139);
    doc.text('No blood bank requests or transfusion records for this admission.', marginX, y + 3);
    y += 8;
  } else {
    if (bbReqs.length > 0) {
      autoTable(doc, {
        startY: y,
        margin: { left: marginX, right: marginX, bottom: 18 },
        head: [['Request #', 'Date', 'Blood Group', 'Component', 'Units (Req/Iss)', 'Sample', 'Status']],
        body: bbReqs.map(r => [
          r.requestCode || '-',
          fmtDossierDt(r.requestDateTime),
          r.patientBloodGroup || '-',
          r.componentRequired || '-',
          `${r.unitsRequested ?? 0} / ${r.unitsIssued ?? 0}`,
          r.sampleDecision || r.sampleCondition || '-',
          r.status || '-'
        ]),
        theme: 'grid',
        headStyles: { font, fillColor: [185, 28, 28], textColor: 255, fontSize: 7.6 },
        styles: { font, fontSize: 7.5, cellPadding: 1.8 }
      });
      y = doc.lastAutoTable.finalY + 3;
    }
    if (bbXms.length > 0) {
      y = ensureSpace(y, 20, 'INVESTIGATIONS ORDERED & DIAGNOSTIC REPORTS');
      autoTable(doc, {
        startY: y,
        margin: { left: marginX, right: marginX, bottom: 18 },
        head: [['Crossmatch #', 'Bag #', 'Patient / Donor Group', 'Method', 'Result', 'Verified By', 'Valid Until']],
        body: bbXms.map(x => [
          x.crossmatchCode || '-',
          x.componentBagNumber || '-',
          `${x.patientBloodGroup || '-'} / ${x.donorBloodGroup || '-'}`,
          x.compatibilityMethod || '-',
          x.crossmatchResult || '-',
          x.verifiedBy || '-',
          fmtDossierDt(x.validUntil)
        ]),
        theme: 'grid',
        headStyles: { font, fillColor: [153, 27, 27], textColor: 255, fontSize: 7.5 },
        styles: { font, fontSize: 7.4, cellPadding: 1.6 }
      });
      y = doc.lastAutoTable.finalY + 3;
    }
    if (bbIssues.length > 0) {
      y = ensureSpace(y, 20, 'INVESTIGATIONS ORDERED & DIAGNOSTIC REPORTS');
      autoTable(doc, {
        startY: y,
        margin: { left: marginX, right: marginX, bottom: 18 },
        head: [['Issue #', 'Bag #', 'Component / Group', 'Issued At', 'Issued By', 'Received By', 'Status']],
        body: bbIssues.map(i => [
          i.issueCode || '-',
          i.componentBagNumber || '-',
          `${i.componentType || '-'} (${i.bloodGroup || '-'})`,
          fmtDossierDt(i.issueDateTime),
          i.issuedBy || '-',
          i.receivedBy || '-',
          i.issueStatus || '-'
        ]),
        theme: 'grid',
        headStyles: { font, fillColor: [127, 29, 29], textColor: 255, fontSize: 7.5 },
        styles: { font, fontSize: 7.4, cellPadding: 1.6 }
      });
      y = doc.lastAutoTable.finalY + 3;
    }
    if (bbTransfusions.length > 0) {
      y = ensureSpace(y, 20, 'INVESTIGATIONS ORDERED & DIAGNOSTIC REPORTS');
      autoTable(doc, {
        startY: y,
        margin: { left: marginX, right: marginX, bottom: 18 },
        head: [['Transfusion #', 'Bag #', 'Start -> End', 'Nurse / Doctor', 'Reaction', 'Status']],
        body: bbTransfusions.map(t => [
          t.transfusionCode || '-',
          t.componentBagNumber || '-',
          `${fmtDossierDt(t.transfusionStartTime)} -> ${fmtDossierDt(t.transfusionEndTime)}`,
          `${t.nurseName || '-'} / ${t.doctorName || '-'}`,
          t.reactionOccurred ? `YES (${t.reactionSeverity || '-'}): ${t.reactionNotes || ''}` : 'None',
          t.status || '-'
        ]),
        theme: 'grid',
        headStyles: { font, fillColor: [100, 116, 139], textColor: 255, fontSize: 7.5 },
        styles: { font, fontSize: 7.4, cellPadding: 1.6 }
      });
      y = doc.lastAutoTable.finalY + 4;
    }
  }

  // =========================================================================
  // LAST PAGE(S) (NEW PAGE): COMPLETE DISCHARGE SUMMARY
  // =========================================================================
  doc.addPage();
  const dsTitle = cfg.dischargeTitle || 'INPATIENT DISCHARGE SUMMARY';
  y = drawTemplatedHeader(doc, cfg, { title: dsTitle, departmentLabel: 'HEALTH MANAGEMENT INFORMATION SYSTEM (HMIS)' });
  y = drawTwoColumnMetadata(
    doc,
    cfg,
    [
      ['Patient Name', String(ds.patientName || adm.patientName || '-').toUpperCase(), true],
      ['UHID', ds.pmrn || adm.pmrn || '-', false],
      ['IPID', ds.ipid || adm.ipid || '-', true],
      ['Ward / Bed', `${ds.wardName || adm.wardName || '-'} / ${ds.bedNumber || adm.bedNumber || '-'} (${ds.bedType || adm.bedType || '-'})`, false]
    ],
    [
      ['Summary No', ds.summaryCode || 'PENDING', true],
      ['Summary Status', ds.status || 'NOT_STARTED', false],
      ['Consultant', `${ds.doctor || adm.doctor || '-'} (${ds.specialization || adm.specialization || '-'})`, false],
      ['Admitted -> Discharged', `${fmtDossierDt(ds.admitDateTime || adm.admitDateTime)} -> ${ds.dischargeDateTime ? fmtDossierDt(ds.dischargeDateTime) : 'Active'}`, false]
    ],
    y - 1
  );

  y = addTextBlock(y, 'Admission Diagnosis', ds.admissionDiagnosis || dossier?.provisionalDiagnosis || '-', dsTitle);
  y = addTextBlock(y, 'Final Diagnosis', ds.finalDiagnosis || '-', dsTitle);
  y = addTextBlock(y, 'Hospital Course & Clinical Findings', ds.hospitalCourse || 'Discharge summary not finalized yet.', dsTitle);
  y = addTextBlock(y, 'Procedures Performed', ds.proceduresPerformed, dsTitle);
  y = addTextBlock(y, 'Condition on Discharge', `${ds.conditionOnDischarge || '-'} (${ds.dischargeType || '-'})`, dsTitle);
  y = addTextBlock(y, 'Discharge Medications', ds.dischargeMedications, dsTitle);
  y = addTextBlock(y, 'Diet & Activity Advice', ds.dietAndActivityAdvice, dsTitle);
  y = addTextBlock(
    y,
    'Follow-Up Instructions',
    `${ds.followUpDate ? `Next Visit: ${ds.followUpDate}\n` : ''}${ds.followUpInstructions || ''}`.trim(),
    dsTitle
  );
  y = addTextBlock(
    y,
    'Departmental Clearances',
    `Nursing: ${ds.nursingCleared ? `Cleared (${ds.nursingClearedBy || '-'})` : 'Pending'}   |   Billing: ${ds.billingCleared ? `Cleared (${ds.billingClearedBy || '-'})` : 'Pending'}   |   Pharmacy: ${ds.pharmacyCleared ? 'Cleared' : 'Pending'}`,
    dsTitle
  );
  if (ds.remarks) {
    y = addTextBlock(y, 'Remarks', ds.remarks, dsTitle);
  }

  drawSignatureBlock(
    doc,
    { ...cfg, leftSignatureLabel: 'Medical Officer / Resident', rightSignatureLabel: `Consultant: ${ds.doctor || adm.doctor || ''}` },
    y + 12
  );

  applyPageFooters(doc, cfg, `Complete Case Sheet - ${adm.ipid || ''}`, {
    alwaysShowPageNumber: true,
    leftText: `Complete Case Sheet · IPID: ${adm.ipid || '-'} · ${String(adm.patientName || '').toUpperCase()}`
  });

  return doc;
}

export function exportCompleteCaseSheetPdf({ dossier, action = 'print', onPopupBlocked = null }) {
  if (!dossier) return;
  const doc = buildCompleteCaseSheetPdfDoc({ dossier });
  if (action === 'download') {
    const ipid = dossier?.admission?.ipid || 'patient';
    doc.save(`${ipid}_Complete_Case_Sheet.pdf`);
    return;
  }
  printPdfDoc(doc, onPopupBlocked);
}

// ---- MRD Statutory Certificates & Extracts ----

function drawMrdSection(doc, cfg, label, value, startY) {
  const pageWidth = doc.internal.pageSize.getWidth();
  const pageHeight = doc.internal.pageSize.getHeight();
  const marginX = cfg.paperSize === 'A5' ? 10 : 12;
  const font = getFont(cfg);
  let y = startY;
  if (y > pageHeight - 28) {
    doc.addPage();
    y = 18;
  }
  doc.setFont(font, 'bold');
  doc.setFontSize(9);
  doc.setTextColor(15, 23, 42);
  doc.text(String(label || ''), marginX, y);
  y += 4.2;
  doc.setFont(font, 'normal');
  doc.setFontSize(9);
  doc.setTextColor(30, 41, 59);
  const lines = doc.splitTextToSize(String(value || '-'), pageWidth - marginX * 2);
  doc.text(lines, marginX, y);
  return y + lines.length * 4.2 + 3;
}

export function exportMrdWoundCertificatePdf({ record, action = 'print', onPopupBlocked = null }) {
  if (!record) return;
  const cfg = getPrintConfig();
  const { doc } = createTemplatedDoc(cfg, 'portrait');
  let y = drawTemplatedHeader(doc, cfg, {
    title: 'MEDICO-LEGAL WOUND / INTIMATION EXTRACT',
    departmentLabel: 'MEDICAL RECORDS DEPARTMENT (MRD)'
  });
  y = drawTwoColumnMetadata(
    doc,
    cfg,
    [
      ['MLC Reg No', record.mlcRegisterNo || '-', true],
      ['Patient Name', String(record.patientName || '-').toUpperCase(), true],
      ['UHID / PMRN', record.pmrn || '-', false],
      ['IPID / OPID', record.ipid || record.opid || '-', false],
      ['Brought By', `${record.broughtBy || '-'} (${record.broughtByRelation || '-'})`, false]
    ],
    [
      ['MLC Number', record.mlcNumber || '-', true],
      ['Category', record.caseCategory || '-', false],
      ['Incident Time', record.incidentDateTime ? new Date(record.incidentDateTime).toLocaleString('en-IN') : '-', false],
      ['Police Station', record.policeStation || '-', false],
      ['FIR / DD No', record.firNumber || '-', false]
    ],
    y - 1
  );
  y = drawMrdSection(doc, cfg, 'Incident Place & Police Intimation', `Place: ${record.incidentPlace || '-'} | Intimation Sent: ${record.intimationSent ? 'YES' : 'NO'} | Constable: ${record.constableName || '-'} (${record.constableBadge || '-'}) | Ack By: ${record.intimationAckBy || '-'}`, y + 2);
  y = drawMrdSection(doc, cfg, 'Clinical Injury Summary', record.injurySummary || 'Not recorded.', y);
  y = drawMrdSection(doc, cfg, 'Medical Officer Opinion (Simple / Grievous / Reserved)', record.opinionGiven || 'Pending final opinion.', y);
  if (record.remarks) {
    y = drawMrdSection(doc, cfg, 'Remarks', record.remarks, y);
  }
  drawSignatureBlock(
    doc,
    { ...cfg, leftSignatureLabel: 'MRD Custodian', rightSignatureLabel: `Examining Doctor: ${record.examiningDoctor || 'CMO'}` },
    y + 12
  );
  applyPageFooters(doc, cfg, `MLC Extract - ${record.mlcRegisterNo || ''}`, { alwaysShowPageNumber: true });
  if (action === 'download') {
    doc.save(`${record.mlcRegisterNo || 'mlc'}_extract.pdf`);
    return;
  }
  printPdfDoc(doc, onPopupBlocked);
}

export function exportMrdBirthCertificatePdf({ record, action = 'print', onPopupBlocked = null }) {
  if (!record) return;
  const cfg = getPrintConfig();
  const { doc } = createTemplatedDoc(cfg, 'portrait');
  let y = drawTemplatedHeader(doc, cfg, {
    title: 'HOSPITAL BIRTH RECORD CERTIFICATE',
    departmentLabel: 'MEDICAL RECORDS DEPARTMENT (MRD)'
  });
  y = drawTwoColumnMetadata(
    doc,
    cfg,
    [
      ['Birth Reg No', record.birthRegNo || '-', true],
      ['Baby Name', record.babyName || 'Baby of ' + (record.motherName || ''), true],
      ['Baby Gender', record.babyGender || '-', true],
      ['Date & Time of Birth', record.birthDateTime ? new Date(record.birthDateTime).toLocaleString('en-IN') : '-', false],
      ['Birth Weight', record.birthWeightKg != null ? `${record.birthWeightKg} kg` : '-', false]
    ],
    [
      ['Mother Name', String(record.motherName || '-').toUpperCase(), true],
      ['Mother UHID / IPID', `${record.motherPmrn || '-'} / ${record.motherIpid || '-'}`, false],
      ['Father Name', record.fatherName || '-', false],
      ['Delivery Type', record.deliveryType || '-', false],
      ['Municipal Reg No', record.municipalRegNo || 'Pending Municipal Filing', false]
    ],
    y - 1
  );
  y = drawMrdSection(doc, cfg, 'Perinatal Details', `Live Birth: ${record.liveBirth ? 'YES' : 'STILLBIRTH'}   |   APGAR (1m / 5m): ${record.apgar1Min ?? '-'} / ${record.apgar5Min ?? '-'}   |   Attending Obstetrician: ${record.attendingDoctor || '-'}   |   Pediatrician: ${record.pediatrician || '-'}`, y + 2);
  if (record.remarks) {
    y = drawMrdSection(doc, cfg, 'Remarks', record.remarks, y);
  }
  drawSignatureBlock(
    doc,
    { ...cfg, leftSignatureLabel: 'Medical Records Officer', rightSignatureLabel: 'Authorized Medical Superintendent' },
    y + 14
  );
  applyPageFooters(doc, cfg, `Birth Record - ${record.birthRegNo || ''}`, { alwaysShowPageNumber: true });
  if (action === 'download') {
    doc.save(`${record.birthRegNo || 'birth'}_certificate.pdf`);
    return;
  }
  printPdfDoc(doc, onPopupBlocked);
}

export function exportMrdDeathMccdPdf({ record, action = 'print', onPopupBlocked = null }) {
  if (!record) return;
  const cfg = getPrintConfig();
  const { doc } = createTemplatedDoc(cfg, 'portrait');
  let y = drawTemplatedHeader(doc, cfg, {
    title: 'MEDICAL CERTIFICATE OF CAUSE OF DEATH (FORM 4 / MCCD)',
    departmentLabel: 'MEDICAL RECORDS DEPARTMENT (MRD)'
  });
  y = drawTwoColumnMetadata(
    doc,
    cfg,
    [
      ['Death Reg No', record.deathRegNo || '-', true],
      ['Deceased Name', String(record.patientName || '-').toUpperCase(), true],
      ['Age / Gender', `${record.ageDisplay || '-'} / ${record.gender || '-'}`, false],
      ['UHID / IPID', `${record.pmrn || '-'} / ${record.ipid || '-'}`, false],
      ['Place / Ward', `${record.placeOfDeath || '-'} (${record.wardName || '-'})`, false]
    ],
    [
      ['Date & Time of Death', record.deathDateTime ? new Date(record.deathDateTime).toLocaleString('en-IN') : '-', true],
      ['Manner of Death', record.mannerOfDeath || '-', true],
      ['ICD-10 Cause Code', record.icdCauseCode || '-', false],
      ['MLC / Autopsy', `MLC: ${record.mlcCase ? 'YES' : 'NO'} | Autopsy: ${record.autopsyRequired ? (record.autopsyDone ? 'Done' : 'Pending') : 'No'}`, false],
      ['Municipal Reg No', record.municipalRegNo || 'Pending Filing', false]
    ],
    y - 1
  );
  y = drawMrdSection(doc, cfg, 'Part I — (a) Immediate Cause of Death', record.immediateCause || '-', y + 2);
  y = drawMrdSection(doc, cfg, 'Part I — (b) Antecedent Cause (Due to / as a consequence of)', record.antecedentCause || '-', y);
  y = drawMrdSection(doc, cfg, 'Part I — (c) Underlying Cause of Death', record.underlyingCause || '-', y);
  y = drawMrdSection(doc, cfg, 'Part II — Other Significant Conditions Contributing to Death', record.otherSignificantConditions || '-', y);
  y = drawMrdSection(doc, cfg, 'Body Handover Particulars', `Handed Over To: ${record.bodyHandedOverTo || '-'} (${record.bodyHandedOverRelation || '-'})   |   Handover Time: ${record.bodyHandedOverAt ? new Date(record.bodyHandedOverAt).toLocaleString('en-IN') : '-'}`, y);
  drawSignatureBlock(
    doc,
    { ...cfg, leftSignatureLabel: 'Medical Records Officer', rightSignatureLabel: `Certifying Doctor: ${record.certifyingDoctor || '-'}` },
    y + 12
  );
  applyPageFooters(doc, cfg, `MCCD Form 4 - ${record.deathRegNo || ''}`, { alwaysShowPageNumber: true });
  if (action === 'download') {
    doc.save(`${record.deathRegNo || 'death'}_MCCD.pdf`);
    return;
  }
  printPdfDoc(doc, onPopupBlocked);
}

export function exportMrdReleaseCertificatePdf({ record, action = 'print', onPopupBlocked = null }) {
  if (!record) return;
  const cfg = getPrintConfig();
  const { doc } = createTemplatedDoc(cfg, 'portrait');
  let y = drawTemplatedHeader(doc, cfg, {
    title: 'MEDICAL RECORD RELEASE / CERTIFICATE DISPATCH SLIP',
    departmentLabel: 'MEDICAL RECORDS DEPARTMENT (MRD)'
  });
  y = drawTwoColumnMetadata(
    doc,
    cfg,
    [
      ['Request No', record.requestNo || '-', true],
      ['Patient Name', String(record.patientName || '-').toUpperCase(), true],
      ['UHID / IPID / OPID', `${record.pmrn || '-'} / ${record.ipid || record.opid || '-'}`, false],
      ['MRD File No', record.mrdFileNumber || '-', false],
      ['Request Type', record.requestType || '-', true]
    ],
    [
      ['Requester', `${record.requesterName || '-'} (${record.requesterType || '-'})`, false],
      ['Mobile No', record.requesterContact || '-', false],
      ['ID Proof', `${record.idProofType || '-'} : ${record.idProofNumber || '-'}`, true],
      ['Fee / Receipt', `Rs. ${Number(record.feeAmount || 0).toFixed(2)} (${record.receiptRef || '-'})`, false],
      ['Status', record.status || '-', true]
    ],
    y - 1
  );
  y = drawMrdSection(doc, cfg, 'Purpose / Clinical Certification Notes', record.purpose || '-', y + 2);
  y = drawMrdSection(doc, cfg, 'Approval & Dispatch Trail', `Approved By: ${record.approvedBy || '-'} (${record.approvedAt ? new Date(record.approvedAt).toLocaleString('en-IN') : '-'})   |   Dispatched By: ${record.dispatchedBy || '-'} (${record.dispatchedAt ? new Date(record.dispatchedAt).toLocaleString('en-IN') : '-'})`, y);
  if (record.remarks) {
    y = drawMrdSection(doc, cfg, 'Remarks', record.remarks, y);
  }
  drawSignatureBlock(
    doc,
    { ...cfg, leftSignatureLabel: 'Recipient Signature', rightSignatureLabel: 'MRD Officer / Authorized Signatory' },
    y + 14
  );
  applyPageFooters(doc, cfg, `ROI Slip - ${record.requestNo || ''}`, { alwaysShowPageNumber: true });
  if (action === 'download') {
    doc.save(`${record.requestNo || 'roi'}_slip.pdf`);
    return;
  }
  printPdfDoc(doc, onPopupBlocked);
}

export function exportStorePurchaseOrderPdf({
  po,
  action = 'print',
  onPopupBlocked = null,
  title = 'CENTRAL GENERAL STORE — PURCHASE ORDER (PO)',
  departmentLabel = 'CENTRAL STORES & PROCUREMENT',
  leftSignatureLabel = 'Prepared By (Store)'
}) {
  if (!po) return;
  const cfg = getPrintConfig();
  const { doc, pageWidth, marginX, font } = createTemplatedDoc(cfg, 'portrait');

  let y = drawTemplatedHeader(doc, cfg, { title, departmentLabel });

  const leftPairs = [
    ['PO Number', po.poNo || '-', true],
    ['Supplier / Vendor', String(po.supplierName || '-').toUpperCase(), false],
    ['Receiving Store', po.storeName || 'Central Store', false],
    ['Status', po.status || '-', true]
  ];
  const rightPairs = [
    ['PO Date', po.poDate || '-', false],
    ['Expected Delivery', po.expectedDate || '-', false],
    ['Approved By', po.approvedBy || '-', false],
    ['Remarks', po.remarks || '-', false]
  ];
  y = drawTwoColumnMetadata(doc, cfg, leftPairs, rightPairs, y - 1);

  const body = (po.items || []).map((item, idx) => [
    String(idx + 1),
    item.itemCode || '-',
    item.itemName || item.medicineName || '-',
    item.uom || item.unitName || 'NOS',
    String(item.orderedQty || 0),
    String(item.receivedQty || 0),
    Number(item.unitRate || 0).toFixed(2),
    `${Number(item.gstPercent || 0).toFixed(1)}%`,
    Number(item.lineTotal || 0).toFixed(2)
  ]);

  autoTable(doc, {
    startY: y,
    margin: { left: marginX, right: marginX },
    head: [['#', 'Code', 'Item Name', 'UOM', 'Ordered', 'Recvd', 'Unit Rate', 'GST%', 'Total (Rs.)']],
    body,
    theme: 'plain',
    headStyles: { font, fontStyle: 'bold', fontSize: 8.5, textColor: [0, 0, 0] },
    styles: { font, fontSize: 8.5, cellPadding: 2, textColor: [0, 0, 0] },
    columnStyles: {
      0: { halign: 'center', cellWidth: 8 },
      4: { halign: 'right' },
      5: { halign: 'right' },
      6: { halign: 'right' },
      7: { halign: 'right' },
      8: { halign: 'right' }
    },
    didDrawPage: data => {
      const headRow = data.table?.head?.[0];
      const firstCell = headRow?.cells?.[0];
      if (firstCell) {
        doc.setDrawColor(0, 0, 0);
        doc.setLineWidth(0.45);
        doc.line(marginX, firstCell.y + firstCell.height, pageWidth - marginX, firstCell.y + firstCell.height);
        doc.setLineWidth(0.2);
      }
    }
  });

  const endY = (doc.lastAutoTable?.finalY || y + 20) + 6;
  const rightCol = pageWidth - marginX;
  const labelCol = rightCol - 46;
  const netTotal = Number(po.totalAmount || 0);
  const gstAmt = Number(po.gstAmount || 0);
  const baseAmt = Math.max(0, netTotal - gstAmt);

  doc.setFontSize(9);
  doc.setFont(font, 'normal');
  doc.setTextColor(0, 0, 0);
  doc.text('Sub-Total (Excl GST):', labelCol, endY);
  doc.text(`Rs. ${baseAmt.toFixed(2)}`, rightCol, endY, { align: 'right' });
  doc.text('GST Tax:', labelCol, endY + 5);
  doc.text(`Rs. ${gstAmt.toFixed(2)}`, rightCol, endY + 5, { align: 'right' });

  doc.setFont(font, 'bold');
  doc.setFontSize(10);
  doc.text('Total PO Value:', labelCol, endY + 11);
  doc.text(`Rs. ${netTotal.toFixed(2)}`, rightCol, endY + 11, { align: 'right' });
  doc.setFont(font, 'normal');

  drawSignatureBlock(
    doc,
    { ...cfg, leftSignatureLabel, rightSignatureLabel: 'Authorized Signatory' },
    endY + 18,
    { amountInWords: numberToIndianRupeesWords(netTotal) }
  );
  applyPageFooters(doc, cfg, `Purchase Order - ${po.poNo || ''}`, { alwaysShowPageNumber: true });

  if (action === 'download') {
    doc.save(`${(po.poNo || 'purchase-order').toLowerCase()}.pdf`);
  } else {
    printPdfDoc(doc, onPopupBlocked);
  }
}

export function exportPharmacyPurchaseOrderPdf({ po, action = 'print', onPopupBlocked = null }) {
  exportStorePurchaseOrderPdf({
    po,
    action,
    onPopupBlocked,
    title: 'PHARMACY STORE — PURCHASE ORDER (PO)',
    departmentLabel: 'PHARMACY STORES & PROCUREMENT',
    leftSignatureLabel: 'Prepared By (Pharmacist)'
  });
}

