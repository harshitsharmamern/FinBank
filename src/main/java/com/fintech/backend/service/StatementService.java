package com.fintech.backend.service;

import com.fintech.backend.model.User;
import com.fintech.backend.repository.UserRepository;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
public class StatementService {

    private final UserRepository userRepository;

    public StatementService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Generate a PDF statement for the user's account
     * 
     * @param accountNumber The user's account number
     * @return PDF as byte array
     */
    public byte[] generateMonthlyStatement(String accountNumber) throws Exception {
        User user = userRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new RuntimeException("User not found"));

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PdfWriter writer = new PdfWriter(baos);
        PdfDocument pdfDoc = new PdfDocument(writer);
        Document document = new Document(pdfDoc);

        // Add header
        Paragraph header = new Paragraph("MONTHLY ACCOUNT STATEMENT")
                .setFontSize(20)
                .setBold()
                .setTextAlignment(TextAlignment.CENTER);
        document.add(header);

        document.add(new Paragraph("\n"));

        // Account details
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays(30);
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd MMM yyyy");

        document.add(new Paragraph("Account Number: " + user.getAccountNumber()).setBold());
        document.add(
                new Paragraph("Statement Period: " + startDate.format(formatter) + " to " + endDate.format(formatter)));
        document.add(new Paragraph(
                "Current Balance: ₹" + (user.getBalance() != null ? user.getBalance() : BigDecimal.ZERO)));
        document.add(new Paragraph(
                "Generated On: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm"))));

        document.add(new Paragraph("\n"));

        // Transaction table
        Table table = new Table(UnitValue.createPercentArray(new float[] { 2, 2, 3, 2 }));
        table.setWidth(UnitValue.createPercentValue(100));

        // Table headers
        table.addHeaderCell(
                new Cell().add(new Paragraph("Date").setBold()).setBackgroundColor(ColorConstants.LIGHT_GRAY));
        table.addHeaderCell(
                new Cell().add(new Paragraph("Type").setBold()).setBackgroundColor(ColorConstants.LIGHT_GRAY));
        table.addHeaderCell(
                new Cell().add(new Paragraph("Description").setBold()).setBackgroundColor(ColorConstants.LIGHT_GRAY));
        table.addHeaderCell(
                new Cell().add(new Paragraph("Amount").setBold()).setBackgroundColor(ColorConstants.LIGHT_GRAY));

        // Sample transaction data (in a real app, fetch from transaction repository)
        // For now, add a placeholder row
        table.addCell(new Cell().add(new Paragraph(LocalDate.now().format(formatter))));
        table.addCell(new Cell().add(new Paragraph("Opening Balance")));
        table.addCell(new Cell().add(new Paragraph("Account opening balance")));
        table.addCell(
                new Cell().add(new Paragraph("₹" + (user.getBalance() != null ? user.getBalance() : BigDecimal.ZERO))));

        document.add(table);

        document.add(new Paragraph("\n"));

        // Footer
        document.add(new Paragraph("This is a computer-generated statement and does not require a signature.")
                .setFontSize(8)
                .setTextAlignment(TextAlignment.CENTER)
                .setItalic());

        document.close();

        return baos.toByteArray();
    }
}
