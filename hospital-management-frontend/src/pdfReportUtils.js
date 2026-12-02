import { jsPDF } from 'jspdf';
import autoTable from 'jspdf-autotable';

export function buildReportPdfDoc({
  hospitalName = 'HOSPITAL MANAGEMENT SYSTEM',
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
