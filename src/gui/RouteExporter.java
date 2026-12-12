package gui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import javax.swing.JFileChooser;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * Pure Java route exporter (PNG image and self-contained PDF 1.4) with zero external libraries.
 */
final class RouteExporter {
    private RouteExporter() { }

    static void exportPNG(Component mapComp, String summary, Component parent, Consumer<String> toast) {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Export Route as PNG");
        fc.setFileFilter(new FileNameExtensionFilter("PNG Image (*.png)", "png"));
        fc.setSelectedFile(new File("IoBM_Campus_Route.png"));
        if (fc.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) return;
        File file = ensureExt(fc.getSelectedFile(), ".png");
        try {
            BufferedImage img = renderSnapshot(mapComp, summary);
            ImageIO.write(img, "png", file);
            toast.accept("Exported PNG: " + file.getName());
        } catch (Exception ex) {
            toast.accept("PNG export failed: " + ex.getMessage());
        }
    }

    static void exportPDF(Component mapComp, String summary, List<String> steps, Component parent, Consumer<String> toast) {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Export Route as PDF");
        fc.setFileFilter(new FileNameExtensionFilter("PDF Document (*.pdf)", "pdf"));
        fc.setSelectedFile(new File("IoBM_Campus_Route.pdf"));
        if (fc.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) return;
        File file = ensureExt(fc.getSelectedFile(), ".pdf");
        try {
            BufferedImage snap = renderSnapshot(mapComp, summary);
            writeSimplePdf(file, snap, summary, steps);
            toast.accept("Exported PDF: " + file.getName());
        } catch (Exception ex) {
            toast.accept("PDF export failed: " + ex.getMessage());
        }
    }

    private static BufferedImage renderSnapshot(Component mapComp, String summary) {
        int w = Math.max(640, mapComp.getWidth());
        int h = Math.max(420, mapComp.getHeight());
        int bannerH = 54;
        BufferedImage out = new BufferedImage(w, h + bannerH, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        Theme.aa(g);

        g.setColor(Theme.NAVY);
        g.fillRect(0, 0, w, bannerH);
        Theme.paintIoBMBadge(g, 12, 9, 36);
        g.setColor(Color.WHITE);
        g.setFont(Theme.font(Font.BOLD, 15f));
        g.drawString("IoBM Campus Navigator — Route Snapshot", 58, 25);
        g.setColor(Theme.GOLD_BRIGHT);
        g.setFont(Theme.font(Font.PLAIN, 12f));
        g.drawString(summary != null && !summary.isEmpty() ? summary : "Campus 3D Map View", 58, 43);

        g.translate(0, bannerH);
        mapComp.paint(g);
        g.dispose();
        return out;
    }

    /** Minimal valid PDF 1.4 writer embedding the JPEG snapshot + route steps text. */
    private static void writeSimplePdf(File file, BufferedImage img, String summary, List<String> steps) throws Exception {
        ByteArrayOutputStream jpgBaos = new ByteArrayOutputStream();
        ImageIO.write(img, "jpg", jpgBaos);
        byte[] jpg = jpgBaos.toByteArray();

        int pageW = 612, pageH = 792; // US Letter points
        double imgRatio = img.getHeight() / (double) img.getWidth();
        int drawW = pageW - 72;
        int drawH = (int) Math.round(drawW * imgRatio);
        if (drawH > 430) {
            drawH = 430;
            drawW = (int) Math.round(drawH / imgRatio);
        }
        int imgX = (pageW - drawW) / 2;
        int imgY = pageH - 90 - drawH;

        StringBuilder stream = new StringBuilder();
        stream.append("BT /F1 16 Tf 36 748 Td (IoBM Campus Navigator - Route Export) Tj ET\n");
        String sumLine = summary != null && !summary.isEmpty() ? summary : "3D Campus Map Snapshot";
        stream.append("BT /F2 11 Tf 36 728 Td (").append(pdfEsc(sumLine)).append(") Tj ET\n");
        stream.append("q ").append(drawW).append(" 0 0 ").append(drawH).append(" ")
              .append(imgX).append(" ").append(imgY).append(" cm /Im1 Do Q\n");

        int textY = imgY - 26;
        if (steps != null && !steps.isEmpty()) {
            stream.append("BT /F1 12 Tf 36 ").append(textY).append(" Td (Route Steps:) Tj ET\n");
            textY -= 18;
            for (String s : steps) {
                if (textY < 40) break;
                stream.append("BT /F2 10 Tf 44 ").append(textY).append(" Td (").append(pdfEsc(s)).append(") Tj ET\n");
                textY -= 15;
            }
        }
        byte[] contentBytes = stream.toString().getBytes(StandardCharsets.ISO_8859_1);

        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        List<Integer> offsets = new ArrayList<>();
        pdf.write("%PDF-1.4\n".getBytes(StandardCharsets.ISO_8859_1));

        // 1: Catalog
        offsets.add(pdf.size());
        pdf.write("1 0 obj << /Type /Catalog /Pages 2 0 R >> endobj\n".getBytes(StandardCharsets.ISO_8859_1));
        // 2: Pages
        offsets.add(pdf.size());
        pdf.write("2 0 obj << /Type /Pages /Kids [3 0 R] /Count 1 >> endobj\n".getBytes(StandardCharsets.ISO_8859_1));
        // 3: Page
        offsets.add(pdf.size());
        pdf.write(("3 0 obj << /Type /Page /Parent 2 0 R /MediaBox [0 0 " + pageW + " " + pageH + "] "
                + "/Resources << /Font << /F1 4 0 R /F2 5 0 R >> /XObject << /Im1 6 0 R >> >> "
                + "/Contents 7 0 R >> endobj\n").getBytes(StandardCharsets.ISO_8859_1));
        // 4: Font Bold
        offsets.add(pdf.size());
        pdf.write("4 0 obj << /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >> endobj\n".getBytes(StandardCharsets.ISO_8859_1));
        // 5: Font Regular
        offsets.add(pdf.size());
        pdf.write("5 0 obj << /Type /Font /Subtype /Type1 /BaseFont /Helvetica >> endobj\n".getBytes(StandardCharsets.ISO_8859_1));
        // 6: Image XObject
        offsets.add(pdf.size());
        pdf.write(("6 0 obj << /Type /XObject /Subtype /Image /Width " + img.getWidth()
                + " /Height " + img.getHeight() + " /ColorSpace /DeviceRGB /BitsPerComponent 8 "
                + "/Filter /DCTDecode /Length " + jpg.length + " >> stream\n").getBytes(StandardCharsets.ISO_8859_1));
        pdf.write(jpg);
        pdf.write("\nendstream endobj\n".getBytes(StandardCharsets.ISO_8859_1));
        // 7: Page Content
        offsets.add(pdf.size());
        pdf.write(("7 0 obj << /Length " + contentBytes.length + " >> stream\n").getBytes(StandardCharsets.ISO_8859_1));
        pdf.write(contentBytes);
        pdf.write("\nendstream endobj\n".getBytes(StandardCharsets.ISO_8859_1));

        int xrefPos = pdf.size();
        pdf.write(("xref\n0 " + (offsets.size() + 1) + "\n0000000000 65535 f \n").getBytes(StandardCharsets.ISO_8859_1));
        for (int off : offsets) {
            pdf.write(String.format("%010d 00000 n \n", off).getBytes(StandardCharsets.ISO_8859_1));
        }
        pdf.write(("trailer << /Size " + (offsets.size() + 1) + " /Root 1 0 R >>\nstartxref\n" + xrefPos + "\n%%EOF\n")
                .getBytes(StandardCharsets.ISO_8859_1));

        try (FileOutputStream fos = new FileOutputStream(file)) {
            fos.write(pdf.toByteArray());
        }
    }

    private static String pdfEsc(String s) {
        return s.replace("→", "->").replace("•", "-").replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
    }

    private static File ensureExt(File f, String ext) {
        return f.getName().toLowerCase().endsWith(ext) ? f : new File(f.getParentFile(), f.getName() + ext);
    }
}
