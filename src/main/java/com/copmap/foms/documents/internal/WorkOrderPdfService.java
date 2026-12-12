package com.copmap.foms.documents.internal;

import com.copmap.foms.operations.WorkOrderReportData;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

@Service
class WorkOrderPdfService {

    private static final DateTimeFormatter ISO_FMT = DateTimeFormatter.ISO_INSTANT.withZone(ZoneOffset.UTC);

    byte[] generateWorkOrderPdf(WorkOrderReportData data) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 36, 36, 48, 36);
        PdfWriter.getInstance(document, out);
        document.open();

        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, new Color(20, 45, 90));
        Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, Color.DARK_GRAY);
        Font labelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.BLACK);
        Font valueFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.DARK_GRAY);

        Paragraph title = new Paragraph("Field Operations Management System", titleFont);
        title.setSpacingAfter(4);
        document.add(title);

        Paragraph subtitle = new Paragraph("Work Order Inspection & Completion Report — " + data.workOrderNumber(), sectionFont);
        subtitle.setSpacingAfter(16);
        document.add(subtitle);

        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{35f, 65f});
        table.setSpacingAfter(16);

        addRow(table, "Work Order Number", data.workOrderNumber(), labelFont, valueFont);
        addRow(table, "Work Order ID", data.workOrderId().toString(), labelFont, valueFont);
        addRow(table, "Service Request ID", data.serviceRequestId().toString(), labelFont, valueFont);
        addRow(table, "Operational Zone ID", data.zoneId().toString(), labelFont, valueFont);
        addRow(table, "Current Status", data.status().name(), labelFont, valueFont);
        addRow(table, "Assigned Technician", data.assignedTechnicianName(), labelFont, valueFont);
        addRow(table, "Created At (UTC)", ISO_FMT.format(data.createdAt()), labelFont, valueFont);
        addRow(table, "Completed At (UTC)", data.completedAt() != null ? ISO_FMT.format(data.completedAt()) : "N/A", labelFont, valueFont);
        document.add(table);

        Paragraph checklistHeader = new Paragraph("Inspection Checklist", sectionFont);
        checklistHeader.setSpacingAfter(6);
        document.add(checklistHeader);
        document.add(new Paragraph(data.checklist() != null ? data.checklist() : "No checklist attached.", valueFont));
        document.add(Chunk.NEWLINE);

        Paragraph notesHeader = new Paragraph("Field Completion & Verification Notes", sectionFont);
        notesHeader.setSpacingAfter(6);
        document.add(notesHeader);
        document.add(new Paragraph(data.completionNotes() != null ? data.completionNotes() : "No completion notes recorded.", valueFont));

        document.close();
        return out.toByteArray();
    }

    private void addRow(PdfPTable table, String label, String value, Font labelFont, Font valueFont) {
        PdfPCell c1 = new PdfPCell(new Phrase(label, labelFont));
        c1.setBackgroundColor(new Color(240, 244, 248));
        c1.setPadding(6);
        table.addCell(c1);

        PdfPCell c2 = new PdfPCell(new Phrase(value != null ? value : "-", valueFont));
        c2.setPadding(6);
        table.addCell(c2);
    }
}
