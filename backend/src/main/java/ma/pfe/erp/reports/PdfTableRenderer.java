package ma.pfe.erp.reports;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.color.PDColor;
import org.apache.pdfbox.pdmodel.graphics.color.PDDeviceRGB;

import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import java.util.function.Predicate;

final class PdfTableRenderer {
    private static final PDRectangle PAGE_SIZE = new PDRectangle(PDRectangle.A4.getHeight(), PDRectangle.A4.getWidth());
    private static final float MARGIN = 36f;
    private static final float FOOTER_TOP = 35f;
    private static final float CELL_PADDING = 5f;
    private static final float LINE_HEIGHT = 10f;
    private static final PDColor NAVY = rgb(15, 23, 42);
    private static final PDColor TEAL = rgb(13, 148, 136);
    private static final PDColor WHITE = rgb(255, 255, 255);
    private static final PDColor SLATE_50 = rgb(248, 250, 252);
    private static final PDColor SLATE_200 = rgb(226, 232, 240);
    private static final PDColor SLATE_500 = rgb(100, 116, 139);
    private static final PDColor RED_50 = rgb(254, 242, 242);
    private static final PDColor RED_700 = rgb(185, 28, 28);
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final PDType1Font regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    private final PDType1Font bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

    byte[] render(Report report) throws Exception {
        try (var document = new PDDocument(); var output = new ByteArrayOutputStream()) {
            PDPage page = newPage(document);
            var stream = new PDPageContentStream(document, page);
            float y = drawReportHeader(stream, report);
            if (!report.summaries().isEmpty()) y = drawSummaries(stream, report.summaries(), y);

            if (report.rows().isEmpty()) {
                drawEmptyState(stream, y);
            } else {
                y = drawTableHeader(stream, report.columns(), y);
                int rowIndex = 0;
                for (var row : report.rows()) {
                    var prepared = prepareRow(row, report.columns());
                    float height = rowHeight(prepared);
                    if (y - height < FOOTER_TOP + 16) {
                        stream.close();
                        page = newPage(document);
                        stream = new PDPageContentStream(document, page);
                        y = drawContinuationHeader(stream, report);
                        y = drawTableHeader(stream, report.columns(), y);
                    }
                    drawRow(stream, row, prepared, report.columns(), y, height, rowIndex++, report.highlight());
                    y -= height;
                }
            }
            stream.close();
            addFooters(document, report.generatedAt());
            document.save(output);
            return output.toByteArray();
        }
    }

    private float drawReportHeader(PDPageContentStream stream, Report report) throws Exception {
        fill(stream, MARGIN, 535, 84, 32, NAVY);
        text(stream, bold, 12, MARGIN + 18, 546, "AMP", WHITE);
        text(stream, bold, 19, MARGIN + 100, 548, report.title(), NAVY);
        text(stream, regular, 9, MARGIN + 100, 532, report.subtitle(), SLATE_500);
        textRight(stream, regular, 9, PAGE_SIZE.getWidth() - MARGIN, 548, "Exporte le " + DATE_TIME.format(report.generatedAt()), SLATE_500);
        textRight(stream, bold, 9, PAGE_SIZE.getWidth() - MARGIN, 532, report.rows().size() + " ligne(s)", TEAL);
        stroke(stream, MARGIN, 520, PAGE_SIZE.getWidth() - 2 * MARGIN, 0, SLATE_200);
        return 504;
    }

    private float drawContinuationHeader(PDPageContentStream stream, Report report) throws Exception {
        fill(stream, MARGIN, 545, 58, 22, NAVY);
        text(stream, bold, 9, MARGIN + 15, 552, "AMP", WHITE);
        text(stream, bold, 13, MARGIN + 70, 550, report.title(), NAVY);
        textRight(stream, regular, 8, PAGE_SIZE.getWidth() - MARGIN, 550, "Suite du rapport", SLATE_500);
        return 528;
    }

    private float drawSummaries(PDPageContentStream stream, List<Summary> summaries, float y) throws Exception {
        float gap = 10;
        float width = (PAGE_SIZE.getWidth() - 2 * MARGIN - gap * (summaries.size() - 1)) / summaries.size();
        float x = MARGIN;
        for (var summary : summaries) {
            fill(stream, x, y - 48, width, 48, SLATE_50);
            rectangle(stream, x, y - 48, width, 48, SLATE_200);
            fill(stream, x, y - 48, 4, 48, TEAL);
            text(stream, regular, 8, x + 14, y - 17, summary.label().toUpperCase(Locale.ROOT), SLATE_500);
            text(stream, bold, 15, x + 14, y - 37, summary.value(), NAVY);
            x += width + gap;
        }
        return y - 64;
    }

    private float drawTableHeader(PDPageContentStream stream, List<Column> columns, float y) throws Exception {
        float height = 26;
        float x = MARGIN;
        for (var column : columns) {
            fill(stream, x, y - height, column.width(), height, NAVY);
            rectangle(stream, x, y - height, column.width(), height, NAVY);
            text(stream, bold, 8, x + CELL_PADDING, y - 17, column.label(), WHITE);
            x += column.width();
        }
        return y - height;
    }

    private List<List<String>> prepareRow(Map<String, Object> row, List<Column> columns) throws Exception {
        var result = new ArrayList<List<String>>();
        for (var column : columns) result.add(wrap(column.formatter().apply(row.get(column.key())), column.width() - 2 * CELL_PADDING, 8));
        return result;
    }

    private float rowHeight(List<List<String>> prepared) {
        int lines = prepared.stream().mapToInt(List::size).max().orElse(1);
        return Math.max(24, lines * LINE_HEIGHT + 10);
    }

    private void drawRow(PDPageContentStream stream, Map<String, Object> row, List<List<String>> prepared, List<Column> columns,
                         float y, float height, int index, Predicate<Map<String, Object>> highlight) throws Exception {
        boolean warning = highlight.test(row);
        PDColor background = warning ? RED_50 : (index % 2 == 0 ? WHITE : SLATE_50);
        float x = MARGIN;
        for (int i = 0; i < columns.size(); i++) {
            var column = columns.get(i);
            fill(stream, x, y - height, column.width(), height, background);
            rectangle(stream, x, y - height, column.width(), height, SLATE_200);
            var color = warning && i == 0 ? RED_700 : NAVY;
            float lineY = y - 15;
            for (var line : prepared.get(i)) {
                if (column.alignment() == Alignment.RIGHT) textRight(stream, regular, 8, x + column.width() - CELL_PADDING, lineY, line, color);
                else text(stream, regular, 8, x + CELL_PADDING, lineY, line, color);
                lineY -= LINE_HEIGHT;
            }
            x += column.width();
        }
    }

    private void drawEmptyState(PDPageContentStream stream, float y) throws Exception {
        fill(stream, MARGIN, y - 70, PAGE_SIZE.getWidth() - 2 * MARGIN, 70, SLATE_50);
        rectangle(stream, MARGIN, y - 70, PAGE_SIZE.getWidth() - 2 * MARGIN, 70, SLATE_200);
        text(stream, bold, 12, MARGIN + 24, y - 31, "Aucune donnee de stock", NAVY);
        text(stream, regular, 9, MARGIN + 24, y - 49, "Le catalogue ne contient actuellement aucun produit a exporter.", SLATE_500);
    }

    private void addFooters(PDDocument document, LocalDateTime generatedAt) throws Exception {
        int pages = document.getNumberOfPages();
        for (int i = 0; i < pages; i++) {
            var page = document.getPage(i);
            try (var stream = new PDPageContentStream(document, page, PDPageContentStream.AppendMode.APPEND, true, true)) {
                stroke(stream, MARGIN, 24, PAGE_SIZE.getWidth() - 2 * MARGIN, 0, SLATE_200);
                text(stream, bold, 8, MARGIN, 11, "AMP Stock", NAVY);
                text(stream, regular, 7, MARGIN + 65, 11, DATE_TIME.format(generatedAt), SLATE_500);
                textRight(stream, regular, 8, PAGE_SIZE.getWidth() - MARGIN, 11, "Page " + (i + 1) + " / " + pages, SLATE_500);
            }
        }
    }

    private List<String> wrap(String value, float maxWidth, float fontSize) throws Exception {
        String normalized = safe(value == null ? "-" : value);
        var lines = new ArrayList<String>();
        for (var paragraph : normalized.split("\\R", -1)) {
            var current = new StringBuilder();
            for (var word : paragraph.split("\\s+")) {
                var candidate = current.isEmpty() ? word : current + " " + word;
                if (!current.isEmpty() && regular.getStringWidth(candidate) / 1000f * fontSize > maxWidth) {
                    lines.add(current.toString()); current = new StringBuilder(word);
                } else current = new StringBuilder(candidate);
            }
            lines.add(current.isEmpty() ? "-" : current.toString());
        }
        return lines;
    }

    private void text(PDPageContentStream s, PDType1Font font, float size, float x, float y, String value, PDColor color) throws Exception {
        s.beginText(); s.setNonStrokingColor(color); s.setFont(font, size); s.newLineAtOffset(x, y); s.showText(safe(value)); s.endText();
    }
    private void textRight(PDPageContentStream s, PDType1Font font, float size, float right, float y, String value, PDColor color) throws Exception {
        var safe = safe(value); float width = font.getStringWidth(safe) / 1000f * size; text(s, font, size, right - width, y, safe, color);
    }
    private void fill(PDPageContentStream s, float x, float y, float w, float h, PDColor color) throws Exception { s.setNonStrokingColor(color); s.addRect(x, y, w, h); s.fill(); }
    private void rectangle(PDPageContentStream s, float x, float y, float w, float h, PDColor color) throws Exception { s.setStrokingColor(color); s.setLineWidth(.5f); s.addRect(x, y, w, h); s.stroke(); }
    private void stroke(PDPageContentStream s, float x, float y, float w, float h, PDColor color) throws Exception { s.setStrokingColor(color); s.setLineWidth(.6f); s.moveTo(x, y); s.lineTo(x + w, y + h); s.stroke(); }
    private PDPage newPage(PDDocument document) { var page = new PDPage(PAGE_SIZE); document.addPage(page); return page; }
    private String safe(String value) { return value.replace('\n', ' ').replace('\r', ' ').replace('\u2013', '-').replace('\u2014', '-').replace('\u202f', ' '); }
    private static PDColor rgb(int r, int g, int b) { return new PDColor(new float[]{r / 255f, g / 255f, b / 255f}, PDDeviceRGB.INSTANCE); }

    enum Alignment { LEFT, RIGHT }
    record Column(String key, String label, float width, Alignment alignment, Function<Object, String> formatter) {}
    record Summary(String label, String value) {}
    record Report(String title, String subtitle, LocalDateTime generatedAt, List<Summary> summaries, List<Map<String, Object>> rows,
                  List<Column> columns, Predicate<Map<String, Object>> highlight) {}
}
