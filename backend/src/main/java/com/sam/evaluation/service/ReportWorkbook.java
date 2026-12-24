package com.sam.evaluation.service;

import com.sam.evaluation.common.CategoryType;
import com.sam.evaluation.common.ScoreMode;
import com.sam.evaluation.dto.ScoreResultView.Breakdown;
import com.sam.evaluation.dto.ScoreResultView.RankingRow;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.function.Consumer;

final class ReportWorkbook {
    private static final String UNAVAILABLE = "Unavailable";

    private final XSSFWorkbook workbook = new XSSFWorkbook();
    private final CellStyle header = workbook.createCellStyle();
    private final CellStyle decimal = workbook.createCellStyle();
    private final CellStyle wrappingText = workbook.createCellStyle();

    private ReportWorkbook() {
        var font = workbook.createFont();
        font.setBold(true);
        header.setFont(font);
        decimal.setDataFormat(workbook.createDataFormat().getFormat("0.00######"));
        wrappingText.setWrapText(true);
    }

    static byte[] rankings(String period, String scopeLabel, String scopeName, List<RankingRow> rankings) {
        return write(report -> {
            var sheet = report.sheet("Rankings", 14, 35, 30, 14, 14, 14, 14);
            report.row(sheet, 0, true, "Period", period);
            report.row(sheet, 1, true, scopeLabel, scopeName);
            report.row(sheet, 3, true, "Rank", "Student", "Class", "Base", "Bonus", "Deduction", "Total");
            sheet.createFreezePane(0, 4);
            for (int index = 0; index < rankings.size(); index++) {
                var row = rankings.get(index);
                report.row(sheet, 4 + index, false, row.ranking(), row.studentName(), row.className(),
                        row.baseScore(), row.bonusScore(), row.deductionScore(), row.totalScore());
            }
            if (rankings.isEmpty()) {
                report.row(sheet, 4, false, "No published results for this selection");
                sheet.addMergedRegion(new CellRangeAddress(4, 4, 0, 6));
            }
        });
    }

    static byte[] student(String period, Breakdown score) {
        return write(report -> {
            var summary = report.sheet("Student Report", 23, 36);
            report.row(summary, 0, true, "Student report");
            report.row(summary, 2, false, "Student", score.studentName());
            report.row(summary, 3, false, "Class", score.className());
            report.row(summary, 4, false, "Period", period);
            report.row(summary, 5, false, "Score mode", score.scoreMode().name());
            report.row(summary, 6, false, "Calculated at", score.calculatedAt().toString());
            report.row(summary, 8, false, "Base", score.baseScore());
            report.row(summary, 9, false, "Bonus", score.bonusScore());
            report.row(summary, 10, false, "Deduction", score.deductionScore());
            report.row(summary, 11, false, "Total", score.totalScore());
            report.row(summary, 12, false, "Class rank", score.classRank());
            report.row(summary, 13, false, "Major rank", score.majorRank() == null ? UNAVAILABLE : score.majorRank());

            var items = report.sheet("Breakdown", 42, 17, 17, 20, 14, 17);
            boolean weighted = score.scoreMode() == ScoreMode.WEIGHTED;
            if (weighted) {
                report.row(items, 0, true, "Item", "Type", "Raw points", "Effective points", "Weight", "Contribution");
            } else {
                report.row(items, 0, true, "Item", "Type", "Raw points", "Effective points");
            }
            items.createFreezePane(0, 1);
            for (int index = 0; index < score.items().size(); index++) {
                var item = score.items().get(index);
                Object raw = item.type() == CategoryType.BONUS
                        ? (item.rawPoints() == null ? UNAVAILABLE : item.rawPoints()) : null;
                BigDecimal effective = item.type() == CategoryType.DEDUCTION ? item.points().negate() : item.points();
                if (weighted) {
                    report.row(items, index + 1, false, item.name(), item.type().name(), raw, effective,
                            item.weight(), item.contribution());
                } else {
                    report.row(items, index + 1, false, item.name(), item.type().name(), raw, effective);
                }
            }
        });
    }

    private static byte[] write(Consumer<ReportWorkbook> fill) {
        var report = new ReportWorkbook();
        try (var workbook = report.workbook; var output = new ByteArrayOutputStream()) {
            fill.accept(report);
            workbook.write(output);
            return output.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("Could not write the Excel report", e);
        }
    }

    private Sheet sheet(String name, int... widths) {
        var sheet = workbook.createSheet(name);
        for (int column = 0; column < widths.length; column++) {
            sheet.setColumnWidth(column, widths[column] * 256);
        }
        return sheet;
    }

    private void row(Sheet sheet, int index, boolean headings, Object... values) {
        var row = sheet.createRow(index);
        for (int column = 0; column < values.length; column++) {
            var cell = row.createCell(column);
            Object value = values[column];
            if (value instanceof Number number) {
                cell.setCellValue(number.doubleValue());
                if (number instanceof BigDecimal) {
                    cell.setCellStyle(decimal);
                }
            } else if (value != null) {
                cell.setCellValue(value.toString());
                cell.setCellStyle(wrappingText);
            }
            if (headings) {
                cell.setCellStyle(header);
            }
        }
    }
}
