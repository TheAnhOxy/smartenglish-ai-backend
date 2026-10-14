package com.englishsmart.notification.util;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.lowagie.text.pdf.draw.LineSeparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Map;

/**
 * Sinh file PDF Hoa Don Dien Tu A4 chuan Nghi dinh 123/2020/ND-CP.
 * Luu y: Font Helvetica (latin) khong ho tro Unicode tieng Viet co dau.
 * Vi vay toan bo van ban trong PDF su dung ky tu khong dau (ASCII-safe)
 * de tranh hien thi loi hop am (????). Day la ky thuat chap nhan duoc
 * trong cac he thong PDF Java khong nhung file font Unicode.
 */
@Slf4j
@Component
public class InvoicePdfGenerator {

    // ---------- Brand Colors ----------
    private static final Color PRIMARY_BLUE  = new Color(37, 99, 235);   // #2563eb
    private static final Color DARK_NAVY     = new Color(15, 23, 42);    // #0f172a
    private static final Color TEXT_MUTED    = new Color(100, 116, 139); // #64748b
    private static final Color BG_LIGHT      = new Color(248, 250, 252); // #f8fafc
    private static final Color SUCCESS_GREEN = new Color(21, 128, 61);   // #15803d
    private static final Color BORDER_LIGHT  = new Color(226, 232, 240); // #e2e8f0
    private static final Color HEADER_BG     = new Color(241, 245, 249); // #f1f5f9

    /**
     * Sinh PDF Hoa Don Dien Tu tra ve mang byte[].
     *
     * @param vars Map chua cac bien tu NotificationProducerClient:
     *   - invoiceNo   : Ma hoa don (vi du: SEAI-20261013-00042)
     *   - orderId     : fallback cho invoiceNo
     *   - planName    : Ten goi dich vu
     *   - amount      : So tien da dinh dang (vi du: "20.000")
     *   - customerName: Ten khach hang
     *   - userEmail   : Email nguoi mua
     *   - email       : fallback email
     *   - gateway     : Phuong thuc thanh toan (vi du: SEPAY)
     *   - billingCycle: Ky han (MONTHLY | YEARLY | "1 thang" | "1 nam")
     */
    public byte[] generateInvoicePdf(Map<String, Object> vars) {
        if (vars == null) vars = Map.of();

        // A4: left=40, right=40, top=36, bottom=36
        Document document = new Document(PageSize.A4, 40, 40, 36, 36);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();

        try {
            PdfWriter.getInstance(document, baos);
            document.open();

            // ---- Fonts ----
            Font fontBrand   = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 15, PRIMARY_BLUE);
            Font fontTitle   = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13, DARK_NAVY);
            Font fontSub     = FontFactory.getFont(FontFactory.HELVETICA, 8,  TEXT_MUTED);
            Font fontSection = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9,  DARK_NAVY);
            Font fontBold    = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9,  DARK_NAVY);
            Font fontRegular = FontFactory.getFont(FontFactory.HELVETICA, 9,  DARK_NAVY);
            Font fontSmall   = FontFactory.getFont(FontFactory.HELVETICA, 7,  TEXT_MUTED);
            Font fontSuccess = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9,  SUCCESS_GREEN);
            Font fontMono    = FontFactory.getFont(FontFactory.COURIER_BOLD, 9,  PRIMARY_BLUE);
            Font fontTotalVal= FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, SUCCESS_GREEN);

            // ---- Resolve vars ----
            String invoiceNo     = str(vars, "invoiceNo", str(vars, "orderId", "INV-" + System.currentTimeMillis()));
            String planName      = str(vars, "planName", "Goi Giang Vien Pro (Teacher Pro)");
            String amountRaw     = str(vars, "amount", "0");
            String customerName  = str(vars, "customerName", "Quy Khach Hang");
            String customerEmail = str(vars, "userEmail", str(vars, "email", ""));
            String gatewayRaw    = str(vars, "gateway", "SEPAY").toUpperCase();
            String billingCycleRaw = str(vars, "billingCycle", "MONTHLY");
            String dateStr       = new SimpleDateFormat("dd/MM/yyyy HH:mm").format(new Date());

            // Friendly billing cycle label (ASCII-safe)
            String billingLabel = billingCycleRaw.toUpperCase().contains("YEAR") || billingCycleRaw.contains("NAM") || billingCycleRaw.contains("1 nam")
                    ? "1 nam (365 ngay)" : "1 thang (30 ngay)";

            // Friendly gateway label
            String gatewayLabel;
            if (gatewayRaw.contains("SEPAY") || gatewayRaw.contains("MB") || gatewayRaw.contains("VIETQR")) {
                gatewayLabel = "Chuyen khoan VietQR Napas 24/7 (SePay)";
            } else if (gatewayRaw.contains("STRIPE")) {
                gatewayLabel = "The Quoc te Visa/Mastercard (Stripe)";
            } else if (gatewayRaw.contains("VNPAY")) {
                gatewayLabel = "Cong VNPAY (ATM/QR Pay)";
            } else if (gatewayRaw.contains("MOMO")) {
                gatewayLabel = "Vi Dien tu MoMo";
            } else {
                gatewayLabel = "Chuyen khoan VietQR Napas 24/7 (SePay)";
            }

            // Format amount display — handle both "20.000" and numeric string "20000"
            String amountDisplay = amountRaw;
            try {
                String digits = amountRaw.replaceAll("[^\\d]", "");
                if (!digits.isEmpty()) {
                    long amountLong = Long.parseLong(digits);
                    amountDisplay = NumberFormat.getInstance(new Locale("vi", "VN")).format(amountLong);
                }
            } catch (NumberFormatException ignored) { /* keep original */ }

            String invoiceSerial = "SE/26E";

            // =====================================================================
            // SECTION 1: HEADER — Company Info (left) + Invoice Meta (right)
            // =====================================================================
            PdfPTable headerTable = new PdfPTable(2);
            headerTable.setWidthPercentage(100);
            headerTable.setWidths(new float[]{58f, 42f});
            headerTable.setSpacingAfter(6f);

            // Left: Company
            PdfPCell compCell = new PdfPCell();
            compCell.setBorder(Rectangle.NO_BORDER);
            compCell.setPaddingBottom(4f);

            Paragraph pBrand = new Paragraph("SMARTENGLISH AI PLATFORM", fontBrand);
            compCell.addElement(pBrand);
            compCell.addElement(new Paragraph("He Thong Giao Duc Cong Nghe Tri Tue Nhan Tao (Du An KLTN 2026)", fontSub));
            compCell.addElement(new Paragraph("MST: 010988XXXX  |  TP. Ho Chi Minh", fontSub));
            compCell.addElement(new Paragraph("Email: support@smartenglish.vn", fontSub));
            compCell.addElement(new Paragraph("Website: smartenglish.vn  |  Hotline: 1900 XXXX", fontSub));
            headerTable.addCell(compCell);

            // Right: Invoice meta box
            PdfPCell invCell = new PdfPCell();
            invCell.setBorder(Rectangle.BOX);
            invCell.setBorderColor(BORDER_LIGHT);
            invCell.setBackgroundColor(BG_LIGHT);
            invCell.setPadding(8f);

            Paragraph pInvTitle = new Paragraph("HOA DON DIEN TU (E-INVOICE)", fontSection);
            pInvTitle.setAlignment(Element.ALIGN_CENTER);
            invCell.addElement(pInvTitle);

            addMetaRow(invCell, "Mau so:", "01GTKT0/001", fontSmall, fontBold);
            addMetaRow(invCell, "Ky hieu:", invoiceSerial, fontSmall, fontBold);
            Paragraph pNo = new Paragraph();
            pNo.add(new Chunk("So HD: ", fontSmall));
            pNo.add(new Chunk(invoiceNo, fontMono));
            invCell.addElement(pNo);
            addMetaRow(invCell, "Ngay lap:", dateStr, fontSmall, fontRegular);

            Paragraph pPaid = new Paragraph("[ DA THANH TOAN / PAID ]", fontSuccess);
            pPaid.setAlignment(Element.ALIGN_CENTER);
            pPaid.setSpacingBefore(4f);
            invCell.addElement(pPaid);

            headerTable.addCell(invCell);
            document.add(headerTable);

            // Invoice title
            Paragraph invoiceHeading = new Paragraph("HOA DON GIA TRI GIA TANG (DIEN TU)", fontTitle);
            invoiceHeading.setAlignment(Element.ALIGN_CENTER);
            invoiceHeading.setSpacingBefore(8f);
            invoiceHeading.setSpacingAfter(2f);
            document.add(invoiceHeading);

            Paragraph subHeading = new Paragraph(
                    "Ngay lap: " + dateStr + "  (Ban the hien dien tu theo Nghi dinh 123/2020/ND-CP)", fontSub);
            subHeading.setAlignment(Element.ALIGN_CENTER);
            subHeading.setSpacingAfter(8f);
            document.add(subHeading);

            // Divider
            LineSeparator sep = new LineSeparator(1f, 100f, BORDER_LIGHT, Element.ALIGN_CENTER, -2f);
            document.add(sep);
            document.add(new Paragraph(" "));

            // =====================================================================
            // SECTION 2: BUYER INFO + PAYMENT INFO (2 columns)
            // =====================================================================
            PdfPTable buyerTable = new PdfPTable(2);
            buyerTable.setWidthPercentage(100);
            buyerTable.setWidths(new float[]{50f, 50f});
            buyerTable.setSpacingAfter(10f);

            // Buyer cell
            PdfPCell b1 = new PdfPCell();
            b1.setBackgroundColor(BG_LIGHT);
            b1.setPadding(9f);
            b1.setBorderColor(BORDER_LIGHT);
            b1.addElement(new Paragraph("THONG TIN KHACH HANG / BUYER:", fontSection));
            b1.addElement(blankLine(3f));
            b1.addElement(labelValue("Ho ten: ", customerName, fontSmall, fontBold));
            b1.addElement(labelValue("Email: ", customerEmail, fontSmall, fontRegular));
            b1.addElement(labelValue("Dia chi: ", "TP. Ho Chi Minh", fontSmall, fontRegular));
            buyerTable.addCell(b1);

            // Payment cell
            PdfPCell b2 = new PdfPCell();
            b2.setBackgroundColor(BG_LIGHT);
            b2.setPadding(9f);
            b2.setBorderColor(BORDER_LIGHT);
            b2.addElement(new Paragraph("THONG TIN THANH TOAN / PAYMENT:", fontSection));
            b2.addElement(blankLine(3f));
            b2.addElement(labelValue("Phuong thuc: ", gatewayLabel, fontSmall, fontRegular));
            b2.addElement(labelValue("Ma hoa don: ", invoiceNo, fontSmall, fontBold));
            b2.addElement(labelValue("Trang thai: ", "Da doi soat - Thanh cong", fontSmall, fontSuccess));
            buyerTable.addCell(b2);

            document.add(buyerTable);

            // =====================================================================
            // SECTION 3: LINE ITEMS TABLE
            // =====================================================================
            PdfPTable itemTable = new PdfPTable(5);
            itemTable.setWidthPercentage(100);
            itemTable.setWidths(new float[]{6f, 44f, 16f, 14f, 20f});
            itemTable.setSpacingAfter(8f);

            // Table header row
            String[] colHeaders = {"STT", "Ten dich vu / Description", "Ky han", "SL", "Thanh tien (VND)"};
            for (String h : colHeaders) {
                PdfPCell th = new PdfPCell(new Phrase(h, fontBold));
                th.setBackgroundColor(HEADER_BG);
                th.setPadding(7f);
                th.setBorderColor(new Color(203, 213, 225));
                if ("Thanh tien (VND)".equals(h)) th.setHorizontalAlignment(Element.ALIGN_RIGHT);
                else if ("STT".equals(h) || "SL".equals(h) || "Ky han".equals(h)) th.setHorizontalAlignment(Element.ALIGN_CENTER);
                itemTable.addCell(th);
            }

            // Data row
            PdfPCell c1 = cellCenter("1", fontRegular);
            itemTable.addCell(c1);

            PdfPCell c2 = new PdfPCell();
            c2.setPadding(7f);
            c2.setBorderColor(BORDER_LIGHT);
            c2.addElement(new Paragraph(planName, fontBold));
            c2.addElement(new Paragraph("Ban quyen su dung dich vu giang day tieng Anh thong minh (AI),\nquan ly hoc vien, tao de thi va cham Speaking/Writing tu dong.", fontSmall));
            itemTable.addCell(c2);

            itemTable.addCell(cellCenter(billingLabel, fontRegular));
            itemTable.addCell(cellCenter("1", fontRegular));

            PdfPCell c5 = new PdfPCell(new Phrase(amountDisplay + " VND", fontBold));
            c5.setHorizontalAlignment(Element.ALIGN_RIGHT);
            c5.setPadding(7f);
            c5.setBorderColor(BORDER_LIGHT);
            itemTable.addCell(c5);

            document.add(itemTable);

            // =====================================================================
            // SECTION 4: TOTALS
            // =====================================================================
            PdfPTable totalsTable = new PdfPTable(2);
            totalsTable.setWidthPercentage(55f);
            totalsTable.setHorizontalAlignment(Element.ALIGN_RIGHT);
            totalsTable.setWidths(new float[]{62f, 38f});
            totalsTable.setSpacingAfter(10f);

            addTotalRow(totalsTable, "Cong tien dich vu:", amountDisplay + " VND", fontRegular, fontRegular, BORDER_LIGHT, BG_LIGHT);
            addTotalRow(totalsTable, "Thue suat GTGT:", "0% (Khong chiu thue)", fontRegular, fontRegular, BORDER_LIGHT, BG_LIGHT);
            addTotalRow(totalsTable, "Tien thue GTGT:", "0 VND", fontRegular, fontRegular, BORDER_LIGHT, BG_LIGHT);

            // Grand total row
            PdfPCell totalLbl = new PdfPCell(new Phrase("TONG CONG THANH TOAN:", fontBold));
            totalLbl.setPadding(8f);
            totalLbl.setBackgroundColor(HEADER_BG);
            totalLbl.setBorderColor(new Color(203, 213, 225));
            totalLbl.setHorizontalAlignment(Element.ALIGN_RIGHT);
            totalsTable.addCell(totalLbl);

            PdfPCell totalVal = new PdfPCell(new Phrase(amountDisplay + " VND", fontTotalVal));
            totalVal.setPadding(8f);
            totalVal.setBackgroundColor(HEADER_BG);
            totalVal.setBorderColor(new Color(203, 213, 225));
            totalVal.setHorizontalAlignment(Element.ALIGN_RIGHT);
            totalsTable.addCell(totalVal);

            document.add(totalsTable);

            // =====================================================================
            // SECTION 5: SEAL + LEGAL NOTE
            // =====================================================================
            PdfPTable sealTable = new PdfPTable(2);
            sealTable.setWidthPercentage(100);
            sealTable.setWidths(new float[]{55f, 45f});

            PdfPCell sealLeft = new PdfPCell();
            sealLeft.setBorder(Rectangle.NO_BORDER);
            sealLeft.addElement(new Paragraph("Ghi chu / Notes:", fontBold));
            sealLeft.addElement(new Paragraph("- Hoa don dien tu hop le theo Nghi dinh 123/2020/ND-CP.", fontSmall));
            sealLeft.addElement(new Paragraph("- Tra cuu truc tuyen tai: smartenglish.vn/invoice", fontSmall));
            sealLeft.addElement(new Paragraph("- Lien he: support@smartenglish.vn", fontSmall));
            sealTable.addCell(sealLeft);

            PdfPCell sealRight = new PdfPCell();
            sealRight.setBorderColor(SUCCESS_GREEN);
            sealRight.setPadding(9f);
            sealRight.setBackgroundColor(new Color(240, 253, 244));

            Paragraph pSeal = new Paragraph();
            pSeal.add(new Chunk("DA KY SO DIEN TU\n", fontSuccess));
            pSeal.add(new Chunk("SMARTENGLISH AI CA\n", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, PRIMARY_BLUE)));
            pSeal.add(new Chunk("Don vi ban: HE THONG GIAO DUC CONG NGHE\nSMARTENGLISH AI (KLTN 2026)\n", fontSmall));
            pSeal.add(new Chunk("Ngay ky: " + dateStr, fontSmall));
            pSeal.setAlignment(Element.ALIGN_CENTER);
            sealRight.addElement(pSeal);
            sealTable.addCell(sealRight);

            document.add(sealTable);

            document.close();
            log.info("[InvoicePdfGenerator] Da tao PDF thanh cong cho hoa don: {} ({} bytes)", invoiceNo, baos.size());

        } catch (Exception e) {
            log.error("[InvoicePdfGenerator] Loi khi sinh PDF hoa don: {}", e.getMessage(), e);
            return new byte[0];
        }

        return baos.toByteArray();
    }

    // ---- Helpers ----

    private String str(Map<String, Object> vars, String key, String defaultVal) {
        Object v = vars.get(key);
        return (v != null && !String.valueOf(v).isBlank()) ? String.valueOf(v) : defaultVal;
    }

    private Paragraph labelValue(String label, String value, Font labelFont, Font valueFont) {
        Paragraph p = new Paragraph();
        p.add(new Chunk(label, labelFont));
        p.add(new Chunk(value != null ? value : "", valueFont));
        return p;
    }

    private Paragraph blankLine(float spacing) {
        Paragraph p = new Paragraph(" ");
        p.setSpacingBefore(spacing);
        p.setSpacingAfter(0f);
        return p;
    }

    private PdfPCell cellCenter(String text, Font font) {
        PdfPCell c = new PdfPCell(new Phrase(text, font));
        c.setHorizontalAlignment(Element.ALIGN_CENTER);
        c.setPadding(7f);
        c.setBorderColor(BORDER_LIGHT);
        return c;
    }

    private void addMetaRow(PdfPCell parent, String label, String value, Font labelFont, Font valueFont) {
        Paragraph p = new Paragraph();
        p.add(new Chunk(label + " ", labelFont));
        p.add(new Chunk(value, valueFont));
        parent.addElement(p);
    }

    private void addTotalRow(PdfPTable table, String label, String value,
                             Font labelFont, Font valueFont,
                             Color borderColor, Color bgColor) {
        PdfPCell lbl = new PdfPCell(new Phrase(label, labelFont));
        lbl.setPadding(5f);
        lbl.setBorderColor(borderColor);
        lbl.setBackgroundColor(bgColor);
        lbl.setHorizontalAlignment(Element.ALIGN_RIGHT);
        table.addCell(lbl);

        PdfPCell val = new PdfPCell(new Phrase(value, valueFont));
        val.setPadding(5f);
        val.setBorderColor(borderColor);
        val.setBackgroundColor(bgColor);
        val.setHorizontalAlignment(Element.ALIGN_RIGHT);
        table.addCell(val);
    }
}
