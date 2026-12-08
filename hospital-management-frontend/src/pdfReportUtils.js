import { jsPDF } from 'jspdf';
import autoTable from 'jspdf-autotable';

export function buildReportPdfDoc({
  hospitalName = 'HEALTH MANAGEMENT INFORMATION SYSTEM (HMIS)',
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
  const doc = new jsPDF({ orientation, unit: 'mm', format: 'a4' });
  const pageWidth = doc.internal.pageSize.getWidth();
  const pageHeight = doc.internal.pageSize.getHeight();
  const marginX = 10;
  const maxTextWidth = pageWidth - marginX * 2;

  let cursorY = 12;

  doc.setFont('helvetica', 'bold');
  doc.setFontSize(9);
  doc.setTextColor(13, 148, 136);
  doc.text(hospitalName, marginX, cursorY);

  const generatedLabel = `Generated: ${new Date().toLocaleString('en-IN')}`;
  doc.setFont('helvetica', 'normal');
  doc.setFontSize(8);
  doc.setTextColor(100, 116, 139);
  doc.text(generatedLabel, pageWidth - marginX, cursorY, { align: 'right' });

  cursorY += 5.5;
  doc.setFont('helvetica', 'bold');
  doc.setFontSize(13);
  doc.setTextColor(16, 42, 67);
  doc.text(title || 'Report', marginX, cursorY);

  if (subtitle) {
    cursorY += 4.5;
    doc.setFont('helvetica', 'normal');
    doc.setFontSize(8.5);
    doc.setTextColor(71, 85, 105);
    const subLines = doc.splitTextToSize(subtitle, maxTextWidth);
    doc.text(subLines, marginX, cursorY);
    cursorY += (subLines.length - 1) * 4;
  }

  if (filterSummary) {
    cursorY += 4.5;
    doc.setFont('helvetica', 'normal');
    doc.setFontSize(8);
    doc.setTextColor(77, 96, 117);
    const filterLines = doc.splitTextToSize(`Filters: ${filterSummary}`, maxTextWidth);
    doc.text(filterLines, marginX, cursorY);
    cursorY += (filterLines.length - 1) * 3.8;
  }

  if (summaryLine) {
    cursorY += 4.5;
    doc.setFont('helvetica', 'bold');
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
      font: 'helvetica',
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
      fontSize: fontSize
    },
    footStyles: {
      fillColor: [230, 246, 243],
      textColor: [16, 42, 67],
      fontStyle: 'bold',
      fontSize: fontSize
    },
    alternateRowStyles: {
      fillColor: [248, 250, 252]
    },
    columnStyles
  });

  const totalPages = doc.getNumberOfPages();
  for (let i = 1; i <= totalPages; i++) {
    doc.setPage(i);
    doc.setFont('helvetica', 'normal');
    doc.setFontSize(8);
    doc.setTextColor(120, 136, 150);
    doc.text(title || 'Report', marginX, pageHeight - 6);
    doc.text(`Page ${i} of ${totalPages}`, pageWidth - marginX, pageHeight - 6, {
      align: 'right'
    });
  }

  return doc;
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
    // Ignore malformed signature image so PDF export still succeeds
  }
}

export function exportLabReportPdf({
  action = 'print',
  filename = 'lab-report-preview.pdf',
  hospitalName = 'CAREPOINT HOSPITAL & DIAGNOSTICS',
  template = {},
  test = {},
  patient = {},
  rows = [],
  narrativeText = '',
  cultureInfo = null,
  verification = {},
  onPopupBlocked = null
}) {
  const doc = new jsPDF({ orientation: 'portrait', unit: 'mm', format: 'a4' });
  const pageWidth = doc.internal.pageSize.getWidth();
  const pageHeight = doc.internal.pageSize.getHeight();
  const marginX = 12;

  // Hospital Banner
  doc.setFillColor(13, 148, 136);
  doc.rect(marginX, 10, 12, 12, 'F');
  doc.setFont('helvetica', 'bold');
  doc.setFontSize(10);
  doc.setTextColor(255, 255, 255);
  doc.text('LAB', marginX + 6, 17.5, { align: 'center' });

  doc.setFont('helvetica', 'bold');
  doc.setFontSize(13);
  doc.setTextColor(16, 42, 67);
  doc.text(hospitalName, marginX + 16, 15);

  doc.setFont('helvetica', 'normal');
  doc.setFontSize(8.5);
  doc.setTextColor(77, 96, 117);
  doc.text(
    template.headerNote || 'Central Diagnostic Laboratory - Accredited Clinical Reporting',
    marginX + 16,
    20.5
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

  doc.setFont('helvetica', 'bold');
  doc.text(`Patient Name: `, leftCol, 34);
  doc.setFont('helvetica', 'normal');
  doc.text(patient.name || 'Sample Patient (Preview)', leftCol + 24, 34);

  doc.setFont('helvetica', 'bold');
  doc.text(`PMRN / OPID: `, leftCol, 40);
  doc.setFont('helvetica', 'normal');
  doc.text(`${patient.pmrn || 'PMRN-SAMPLE'} / ${patient.opid || 'OP-SAMPLE'}`, leftCol + 24, 40);

  doc.setFont('helvetica', 'bold');
  doc.text(`Age / Sex: `, leftCol, 46);
  doc.setFont('helvetica', 'normal');
  doc.text(`${patient.ageSex || '32 Y / Male'}`, leftCol + 24, 46);

  doc.setFont('helvetica', 'bold');
  doc.text(`Ref. Doctor: `, leftCol, 52);
  doc.setFont('helvetica', 'normal');
  doc.text(patient.doctorName || 'Dr. Ramesh Kumar', leftCol + 24, 52);

  doc.setFont('helvetica', 'bold');
  doc.text(`Department: `, rightCol, 34);
  doc.setFont('helvetica', 'normal');
  doc.text(test.departmentName || 'Central Laboratory', rightCol + 25, 34);

  doc.setFont('helvetica', 'bold');
  doc.text(`Sample Type: `, rightCol, 40);
  doc.setFont('helvetica', 'normal');
  doc.text(test.defaultSampleName || 'Whole Blood - EDTA', rightCol + 25, 40);

  doc.setFont('helvetica', 'bold');
  doc.text(`Collected At: `, rightCol, 46);
  doc.setFont('helvetica', 'normal');
  doc.text(patient.collectedAt || new Date().toLocaleString('en-IN'), rightCol + 25, 46);

  doc.setFont('helvetica', 'bold');
  doc.text(`Report Date: `, rightCol, 52);
  doc.setFont('helvetica', 'normal');
  doc.text(patient.reportedAt || new Date().toLocaleString('en-IN'), rightCol + 25, 52);

  // Report Title
  let y = 64;
  doc.setFont('helvetica', 'bold');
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
    doc.setFont('helvetica', 'normal');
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
    doc.setFont('helvetica', 'bold');
    doc.setFontSize(9);
    doc.setTextColor(16, 42, 67);
    doc.text(`Isolated Organism: ${c.organism}`, marginX, y + 3);
    doc.setFont('helvetica', 'normal');
    doc.text(`Colony Count: ${c.colonyCount}`, marginX, y + 8);
    autoTable(doc, {
      startY: y + 12,
      margin: { left: marginX, right: marginX, bottom: 48 },
      head: [['Antibiotic', 'Sensitivity']],
      body: c.antibiotics,
      theme: 'grid',
      headStyles: { fillColor: [13, 148, 136], textColor: [255, 255, 255], fontSize: 9 },
      styles: { fontSize: 8.5, cellPadding: 2.5 }
    });
  } else {
    const tableRows =
      rows.length > 0
        ? rows
        : [[
            'Sample Parameter',
            'Normal',
            '-',
            'Reference Range',
            'NORMAL'
          ]];
    autoTable(doc, {
      startY: y + 2,
      margin: { left: marginX, right: marginX, bottom: 48 },
      head: [['Investigation / Parameter', 'Result', 'Unit', 'Reference Range', 'Flag']],
      body: tableRows,
      theme: 'grid',
      headStyles: { fillColor: [13, 148, 136], textColor: [255, 255, 255], fontSize: 8.5 },
      styles: { fontSize: 8.5, cellPadding: 2.5, textColor: [23, 43, 77] },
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
      doc.setFont('helvetica', 'bold');
      doc.setFontSize(8);
      doc.setTextColor(16, 42, 67);
      doc.text(col.title, col.x + colW / 2, sigY + 21.5, { align: 'center' });
      if (col.name) {
        doc.setFont('helvetica', 'normal');
        doc.setFontSize(7.5);
        doc.setTextColor(77, 96, 117);
        doc.text(col.name, col.x + colW / 2, sigY + 25.5, { align: 'center' });
      }
    });

    doc.setFont('helvetica', 'italic');
    doc.setFontSize(7.5);
    doc.setTextColor(120, 136, 150);
    doc.text(
      template.footerDisclaimer || 'Results correlate clinically. Not valid for medico-legal purposes unless signed.',
      marginX,
      pageHeight - 8
    );
    doc.setFont('helvetica', 'normal');
    doc.text(`Page ${i} of ${totalPages}`, pageWidth - marginX, pageHeight - 8, { align: 'right' });
  }

  if (action === 'download') {
    doc.save(filename);
    return;
  }
  printPdfDoc(doc, onPopupBlocked);
}

export function exportBillingReceiptPdf({
  action = 'print',
  filename = 'hospital-bill.pdf',
  hospitalName = 'CAREPOINT HOSPITAL',
  billTitle = 'BILL / RECEIPT',
  billNo = '',
  billDate = '',
  status = '',
  patient = {},
  lineHead = [['#', 'Service / Description', 'Category', 'Qty', 'Rate', 'Disc', 'Net Amt']],
  lineRows = [],
  summaryRows = [],
  footerNote = 'Thank you. This is a computer-generated hospital bill receipt.',
  onPopupBlocked = null
}) {
  const doc = new jsPDF({ orientation: 'portrait', unit: 'mm', format: 'a4' });
  const pageWidth = doc.internal.pageSize.getWidth();
  const pageHeight = doc.internal.pageSize.getHeight();
  const marginX = 12;

  doc.setFont('helvetica', 'bold');
  doc.setFontSize(13);
  doc.setTextColor(13, 148, 136);
  doc.text(hospitalName, marginX, 14);

  doc.setFont('helvetica', 'bold');
  doc.setFontSize(12);
  doc.setTextColor(16, 42, 67);
  doc.text(billTitle, pageWidth - marginX, 14, { align: 'right' });

  doc.setFont('helvetica', 'normal');
  doc.setFontSize(8.5);
  doc.setTextColor(77, 96, 117);
  doc.text(`Bill / Receipt No: ${billNo || '-'}   |   Date: ${billDate || '-'}`, marginX, 20);
  if (status) {
    doc.text(`Status: ${status}`, pageWidth - marginX, 20, { align: 'right' });
  }

  doc.setDrawColor(203, 213, 225);
  doc.line(marginX, 23.5, pageWidth - marginX, 23.5);

  doc.setFillColor(248, 250, 252);
  doc.roundedRect(marginX, 26.5, pageWidth - marginX * 2, 22, 2, 2, 'FD');

  doc.setFontSize(8.5);
  doc.setTextColor(16, 42, 67);
  const left = marginX + 3;
  const right = pageWidth / 2 + 4;

  doc.setFont('helvetica', 'bold');
  doc.text('Patient:', left, 32.5);
  doc.setFont('helvetica', 'normal');
  doc.text(patient.name || '-', left + 18, 32.5);

  doc.setFont('helvetica', 'bold');
  doc.text('PMRN:', left, 38.5);
  doc.setFont('helvetica', 'normal');
  doc.text(patient.pmrn || '-', left + 18, 38.5);

  doc.setFont('helvetica', 'bold');
  doc.text('Age / Sex:', left, 44.5);
  doc.setFont('helvetica', 'normal');
  doc.text(patient.ageSex || '-', left + 18, 44.5);

  doc.setFont('helvetica', 'bold');
  doc.text('Visit / Ref:', right, 32.5);
  doc.setFont('helvetica', 'normal');
  doc.text(patient.visitRef || '-', right + 22, 32.5);

  doc.setFont('helvetica', 'bold');
  doc.text('Mobile:', right, 38.5);
  doc.setFont('helvetica', 'normal');
  doc.text(patient.mobile || '-', right + 22, 38.5);

  doc.setFont('helvetica', 'bold');
  doc.text('Ward / Dept:', right, 44.5);
  doc.setFont('helvetica', 'normal');
  doc.text(patient.department || '-', right + 22, 44.5);

  autoTable(doc, {
    startY: 53,
    margin: { left: marginX, right: marginX, bottom: 26 },
    head: lineHead,
    body: lineRows.length > 0 ? lineRows : [['-', 'No items', '-', '-', '-', '-', '0.00']],
    theme: 'grid',
    headStyles: { fillColor: [13, 148, 136], textColor: [255, 255, 255], fontSize: 8.5 },
    styles: { fontSize: 8.5, cellPadding: 2.2, textColor: [23, 43, 77] },
    alternateRowStyles: { fillColor: [248, 250, 252] }
  });

  if (summaryRows.length > 0) {
    const summaryStartY = (doc.lastAutoTable?.finalY || 90) + 5;
    autoTable(doc, {
      startY: summaryStartY,
      margin: { left: pageWidth - marginX - 82, right: marginX, bottom: 22 },
      body: summaryRows,
      theme: 'grid',
      styles: { fontSize: 8.5, cellPadding: 2, textColor: [16, 42, 67] },
      columnStyles: {
        0: { fontStyle: 'bold', fillColor: [246, 250, 252] },
        1: { halign: 'right' }
      }
    });
  }

  const totalPages = doc.getNumberOfPages();
  for (let i = 1; i <= totalPages; i++) {
    doc.setPage(i);
    doc.setFont('helvetica', 'italic');
    doc.setFontSize(7.5);
    doc.setTextColor(120, 136, 150);
    doc.text(footerNote, marginX, pageHeight - 9);
    doc.setFont('helvetica', 'normal');
    doc.text(`Page ${i} of ${totalPages}`, pageWidth - marginX, pageHeight - 9, { align: 'right' });
  }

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

export function exportPharmacyBillPdf({ sale, action = 'print', onPopupBlocked = null }) {
  if (!sale) return;
  const doc = new jsPDF({ orientation: 'portrait', unit: 'mm', format: 'a4' });
  const pageWidth = doc.internal.pageSize.getWidth();
  const marginX = 12;

  doc.setFont('helvetica', 'bold');
  doc.setFontSize(10);
  doc.setTextColor(13, 148, 136);
  doc.text('HOSPITAL CENTRAL PHARMACY', marginX, 14);

  doc.setFontSize(14);
  doc.setTextColor(16, 42, 67);
  doc.text(
    sale.encounterType === 'IP' ? 'IP PHARMACY TAX INVOICE / RECEIPT' : 'PHARMACY TAX INVOICE / RECEIPT',
    marginX,
    21
  );

  doc.setFont('helvetica', 'normal');
  doc.setFontSize(8.5);
  doc.setTextColor(71, 85, 105);
  doc.text(`Bill No: ${sale.billNo}`, pageWidth - marginX, 14, { align: 'right' });
  doc.text(`Date: ${sale.billDate || '-'}`, pageWidth - marginX, 19, { align: 'right' });
  doc.text(`Status: ${sale.status || '-'}`, pageWidth - marginX, 24, { align: 'right' });

  doc.setDrawColor(215, 224, 232);
  doc.line(marginX, 27, pageWidth - marginX, 27);

  let y = 33;
  doc.setFontSize(9);
  doc.setTextColor(16, 42, 67);
  doc.text(`Patient / Customer: ${sale.customerName || '-'}`, marginX, y);
  doc.text(`Encounter: ${sale.encounterType || '-'}`, pageWidth - marginX, y, { align: 'right' });
  y += 5;
  const refIds = [
    sale.pmrn ? `PMRN: ${sale.pmrn}` : '',
    sale.opid ? `OPID: ${sale.opid}` : '',
    sale.ipid ? `IPID: ${sale.ipid}` : ''
  ]
    .filter(Boolean)
    .join(' | ');
  doc.text(refIds || `Mobile: ${sale.customerMobile || '-'}`, marginX, y);
  doc.text(`Prescribed By: ${sale.doctorName || '-'}`, pageWidth - marginX, y, { align: 'right' });
  y += 5;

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
    startY: y + 2,
    margin: { left: marginX, right: marginX },
    head: [['#', 'Medicine', 'Batch', 'Expiry', 'Qty', 'Rate', 'GST%', 'Tax', 'Total']],
    body,
    theme: 'grid',
    headStyles: { fillColor: [13, 148, 136], textColor: [255, 255, 255], fontSize: 8 },
    styles: { fontSize: 8, cellPadding: 2, textColor: [23, 43, 77] },
    columnStyles: {
      0: { halign: 'center', cellWidth: 8 },
      4: { halign: 'right' },
      5: { halign: 'right' },
      6: { halign: 'right' },
      7: { halign: 'right' },
      8: { halign: 'right' }
    }
  });

  const endY = (doc.lastAutoTable?.finalY || y + 20) + 6;
  const rightCol = pageWidth - marginX;
  const labelCol = rightCol - 42;
  doc.setFontSize(9);
  doc.setFont('helvetica', 'normal');
  doc.text('Gross Amount:', labelCol, endY);
  doc.text(`Rs. ${Number(sale.grossAmount || 0).toFixed(2)}`, rightCol, endY, { align: 'right' });
  doc.text('GST Tax:', labelCol, endY + 5);
  doc.text(`Rs. ${Number(sale.taxAmount || 0).toFixed(2)}`, rightCol, endY + 5, { align: 'right' });
  doc.text('Discount:', labelCol, endY + 10);
  doc.text(`Rs. ${Number(sale.discountAmount || 0).toFixed(2)}`, rightCol, endY + 10, { align: 'right' });

  doc.setFont('helvetica', 'bold');
  doc.setFontSize(10);
  doc.text('Net Amount:', labelCol, endY + 16);
  doc.text(`Rs. ${Number(sale.netAmount || 0).toFixed(2)}`, rightCol, endY + 16, { align: 'right' });
  doc.setFont('helvetica', 'normal');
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

  doc.setFontSize(8);
  doc.setTextColor(100, 116, 139);
  doc.text(`Issued By: ${sale.createdBy || 'Pharmacist'}`, marginX, payY);

  if (action === 'download') {
    doc.save(`${(sale.billNo || 'pharmacy-bill').toLowerCase()}.pdf`);
  } else {
    printPdfDoc(doc, onPopupBlocked);
  }
}

export function exportPharmacyIpAdvanceReceiptPdf({ advance, action = 'print', onPopupBlocked = null }) {
  if (!advance) return;
  const doc = new jsPDF({ orientation: 'portrait', unit: 'mm', format: 'a4' });
  const pageWidth = doc.internal.pageSize.getWidth();
  const marginX = 12;

  doc.setFont('helvetica', 'bold');
  doc.setFontSize(10);
  doc.setTextColor(13, 148, 136);
  doc.text('HOSPITAL CENTRAL PHARMACY', marginX, 14);

  doc.setFontSize(14);
  doc.setTextColor(16, 42, 67);
  doc.text(
    advance.entryType === 'REFUND' ? 'IP PHARMACY ADVANCE REFUND RECEIPT' : 'IP PHARMACY ADVANCE RECEIPT',
    marginX,
    21
  );

  doc.setFont('helvetica', 'normal');
  doc.setFontSize(8.5);
  doc.setTextColor(71, 85, 105);
  doc.text(`Receipt No: ${advance.receiptNo}`, pageWidth - marginX, 14, { align: 'right' });
  doc.text(
    `Date: ${advance.receivedAt ? String(advance.receivedAt).replace('T', ' ').slice(0, 16) : '-'}`,
    pageWidth - marginX,
    19,
    { align: 'right' }
  );
  doc.text(`Status: ${advance.cancelled ? 'CANCELLED' : 'ACTIVE'}`, pageWidth - marginX, 24, { align: 'right' });

  doc.setDrawColor(215, 224, 232);
  doc.line(marginX, 27, pageWidth - marginX, 27);

  autoTable(doc, {
    startY: 33,
    margin: { left: marginX, right: marginX },
    head: [['Field', 'Details']],
    body: [
      ['Patient Name', advance.patientName || '-'],
      ['PMRN / IPID', `${advance.pmrn || '-'} / ${advance.ipid || '-'}`],
      ['Entry Type', advance.entryType || 'ADVANCE'],
      ['Payment Mode', advance.paymentMode || 'CASH'],
      ['Reference No', advance.referenceNo || '-'],
      ['Amount', `Rs. ${Number(advance.amount || 0).toFixed(2)}`],
      ['Remarks', advance.remarks || '-'],
      ['Collected By', advance.createdBy || 'Pharmacist']
    ],
    theme: 'grid',
    headStyles: { fillColor: [13, 148, 136], textColor: [255, 255, 255], fontSize: 8.5 },
    styles: { fontSize: 9, cellPadding: 2.5, textColor: [23, 43, 77] },
    columnStyles: { 0: { fontStyle: 'bold', cellWidth: 48 } }
  });

  if (action === 'download') {
    doc.save(`${(advance.receiptNo || 'pharmacy-advance').toLowerCase()}.pdf`);
  } else {
    printPdfDoc(doc, onPopupBlocked);
  }
}

export function exportPharmacyIpSummaryBillPdf({ summary, action = 'print', onPopupBlocked = null }) {
  if (!summary) return;
  const doc = new jsPDF({ orientation: 'portrait', unit: 'mm', format: 'a4' });
  const pageWidth = doc.internal.pageSize.getWidth();
  const marginX = 12;

  doc.setFont('helvetica', 'bold');
  doc.setFontSize(10);
  doc.setTextColor(13, 148, 136);
  doc.text('HOSPITAL CENTRAL PHARMACY', marginX, 14);

  doc.setFontSize(14);
  doc.setTextColor(16, 42, 67);
  doc.text('IP PHARMACY CONSOLIDATED SUMMARY BILL', marginX, 21);

  doc.setFont('helvetica', 'normal');
  doc.setFontSize(8.5);
  doc.setTextColor(71, 85, 105);
  doc.text(`IPID: ${summary.ipid || '-'}`, pageWidth - marginX, 14, { align: 'right' });
  doc.text(`PMRN: ${summary.pmrn || '-'}`, pageWidth - marginX, 19, { align: 'right' });
  doc.text(`Status: ${summary.admissionStatus || '-'}`, pageWidth - marginX, 24, { align: 'right' });

  doc.setDrawColor(215, 224, 232);
  doc.line(marginX, 27, pageWidth - marginX, 27);

  let y = 33;
  doc.setFontSize(9);
  doc.setTextColor(16, 42, 67);
  doc.text(`Patient: ${summary.patientName || '-'}`, marginX, y);
  doc.text(`Doctor: ${summary.doctorName || '-'}`, pageWidth - marginX, y, { align: 'right' });
  y += 5;
  doc.text(`Ward / Bed: ${summary.wardName || '-'} / ${summary.bedNumber || '-'}`, marginX, y);
  doc.text(
    `Admitted: ${summary.admissionDate ? String(summary.admissionDate).replace('T', ' ').slice(0, 16) : '-'}`,
    pageWidth - marginX,
    y,
    { align: 'right' }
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
    startY: y + 4,
    margin: { left: marginX, right: marginX },
    head: [['#', 'Bill No', 'Date', 'Medicine', 'Batch', 'Qty', 'Rate', 'GST%', 'Tax', 'Total']],
    body: itemRows.length ? itemRows : [['-', '-', '-', 'No active pharmacy items', '-', '-', '-', '-', '-', '0.00']],
    theme: 'grid',
    headStyles: { fillColor: [13, 148, 136], textColor: [255, 255, 255], fontSize: 7.5 },
    styles: { fontSize: 7.5, cellPadding: 1.8, textColor: [23, 43, 77] },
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
      headStyles: { fillColor: [25, 54, 80], textColor: [255, 255, 255], fontSize: 8 },
      styles: { fontSize: 8, cellPadding: 1.8, textColor: [23, 43, 77] },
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

  if (nextY + summaryLines.length * 5.5 > doc.internal.pageSize.getHeight() - 14) {
    doc.addPage();
    nextY = 18;
  }

  summaryLines.forEach(([label, val, bold], idx) => {
    doc.setFont('helvetica', bold ? 'bold' : 'normal');
    doc.setFontSize(bold ? 9.5 : 8.5);
    doc.setTextColor(16, 42, 67);
    doc.text(label, labelCol, nextY + idx * 5);
    doc.text(val, rightCol, nextY + idx * 5, { align: 'right' });
  });

  if (action === 'download') {
    doc.save(`ip-pharmacy-summary-${(summary.ipid || 'bill').toLowerCase()}.pdf`);
  } else {
    printPdfDoc(doc, onPopupBlocked);
  }
}

export function exportRadiologyReportPdf({ order, item = null, action = 'print', onPopupBlocked = null }) {
  if (!order) return;
  const doc = new jsPDF({ orientation: 'portrait', unit: 'mm', format: 'a4' });
  const pageWidth = doc.internal.pageSize.getWidth();
  const marginX = 12;

  doc.setFont('helvetica', 'bold');
  doc.setFontSize(10);
  doc.setTextColor(13, 148, 136);
  doc.text('CAREPOINT HOSPITAL — DEPARTMENT OF RADIOLOGY & IMAGING', marginX, 14);

  doc.setFontSize(14);
  doc.setTextColor(16, 42, 67);
  doc.text('DIAGNOSTIC IMAGING REPORT', marginX, 21);

  doc.setFont('helvetica', 'normal');
  doc.setFontSize(8.5);
  doc.setTextColor(71, 85, 105);
  doc.text(`Order No: ${order.radOrderNo || '-'}`, pageWidth - marginX, 14, { align: 'right' });
  doc.text(`Accession No: ${order.accessionNo || '-'}`, pageWidth - marginX, 19, { align: 'right' });
  doc.text(`Status: ${order.status || '-'}`, pageWidth - marginX, 24, { align: 'right' });

  doc.setDrawColor(215, 224, 232);
  doc.line(marginX, 27, pageWidth - marginX, 27);

  let y = 33;
  doc.setFontSize(9);
  doc.setTextColor(16, 42, 67);
  doc.text(`Patient: ${order.patientName || '-'} (${order.pmrn || '-'})`, marginX, y);
  doc.text(
    `Age/Sex: ${order.age ?? '-'}${order.ageUnit || 'Y'} / ${order.gender || '-'}`,
    pageWidth - marginX,
    y,
    { align: 'right' }
  );
  y += 5;
  const ref = order.encounterType === 'IP'
    ? `IPID: ${order.ipid || '-'} (${order.wardName || '-'} / ${order.bedNumber || '-'})`
    : `OPID: ${order.opid || '-'}`;
  doc.text(ref, marginX, y);
  doc.text(`Referring Dr.: ${order.orderingDoctor || '-'}`, pageWidth - marginX, y, { align: 'right' });
  y += 5;
  doc.text(`Clinical Indication: ${order.clinicalIndication || '-'}`, marginX, y);
  y += 6;

  const targetItems = item ? [item] : (order.items || []);
  targetItems.forEach((it, idx) => {
    if (y > 245) {
      doc.addPage();
      y = 18;
    }
    doc.setFillColor(241, 245, 249);
    doc.rect(marginX, y, pageWidth - marginX * 2, 7, 'F');
    doc.setFont('helvetica', 'bold');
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
      doc.setFont('helvetica', 'bold');
      doc.setFontSize(8.5);
      doc.setTextColor(71, 85, 105);
      doc.text(`${label}:`, marginX, y);
      y += 4;
      doc.setFont('helvetica', 'normal');
      doc.setFontSize(9);
      doc.setTextColor(16, 42, 67);
      const wrapped = doc.splitTextToSize(String(val), pageWidth - marginX * 2);
      doc.text(wrapped, marginX, y);
      y += wrapped.length * 4.2 + 2.5;
    };

    if (it.criticalFinding) {
      doc.setFont('helvetica', 'bold');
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

    doc.setFont('helvetica', 'normal');
    doc.setFontSize(8);
    doc.setTextColor(100, 116, 139);
    doc.text(`Performed By: ${it.performedBy || '-'}`, marginX, y + 2);
    doc.text(
      `Verified By: ${it.verifiedBy || it.reportedBy || 'Pending Verification'}`,
      pageWidth - marginX,
      y + 2,
      { align: 'right' }
    );
    y += 9;
  });

  if (action === 'download') {
    doc.save(`${(order.radOrderNo || 'radiology-report').toLowerCase()}.pdf`);
  } else {
    printPdfDoc(doc, onPopupBlocked);
  }
}
