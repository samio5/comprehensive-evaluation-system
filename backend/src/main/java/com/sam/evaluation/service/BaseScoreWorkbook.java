package com.sam.evaluation.service;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.ExcelReader;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.enums.CellDataTypeEnum;
import com.alibaba.excel.metadata.data.ReadCellData;
import com.alibaba.excel.read.listener.ReadListener;
import com.alibaba.excel.support.ExcelTypeEnum;
import com.sam.evaluation.common.BusinessException;
import com.sam.evaluation.dto.ScoreEntryView.StudentScore;
import org.apache.poi.ss.usermodel.DateUtil;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class BaseScoreWorkbook {

    static final int MAX_ROWS = 1000;
    private static final List<String> HEADERS = List.of("Student no.", "Academic score");

    private BaseScoreWorkbook() {}

    static byte[] template(Long classId, Long periodId, List<StudentScore> students) {
        List<List<String>> rows = new ArrayList<>();
        rows.add(selection(classId, periodId));
        rows.add(HEADERS);
        students.forEach(student -> rows.add(List.of(student.studentNumber())));
        var output = new ByteArrayOutputStream();
        EasyExcel.write(output).excelType(ExcelTypeEnum.XLSX).sheet("Base Scores").doWrite(rows);
        return output.toByteArray();
    }

    static List<Row> read(MultipartFile file, Long classId, Long periodId) {
        String filename = file.getOriginalFilename();
        if (file.isEmpty() || filename == null || !filename.toLowerCase(Locale.ROOT).endsWith(".xlsx")) {
            throw BusinessException.badRequest("Choose a nonempty .xlsx workbook");
        }
        var reader = new ScoreRows(selection(classId, periodId));
        try (var stream = file.getInputStream();
             ExcelReader excel = EasyExcel.read(stream, reader).excelType(ExcelTypeEnum.XLSX)
                     .headRowNumber(0).useDefaultListener(false).build()) {
            var sheets = excel.excelExecutor().sheetList();
            if (sheets.size() != 1) {
                throw BusinessException.badRequest("The workbook must contain exactly one sheet");
            }
            excel.read(sheets);
        } catch (BusinessException e) {
            throw e;
        } catch (IOException | RuntimeException e) {
            if (e.getCause() instanceof BusinessException business) {
                throw business;
            }
            throw BusinessException.badRequest("The workbook could not be read. Use the downloaded .xlsx template.");
        }
        if (!reader.hasHeaders) {
            throw BusinessException.badRequest("The workbook is missing its template headers");
        }
        return reader.rows;
    }

    private static List<String> selection(Long classId, Long periodId) {
        return List.of("Class ID", classId.toString(), "Period ID", periodId.toString());
    }

    record Row(int number, String studentNumber, BigDecimal score, String error) {}

    private static final class ScoreRows implements ReadListener<Map<Integer, ReadCellData<?>>> {
        private final List<String> selection;
        private final List<Row> rows = new ArrayList<>();
        private boolean hasSelection;
        private boolean hasHeaders;

        private ScoreRows(List<String> selection) {
            this.selection = selection;
        }

        @Override
        public void invoke(Map<Integer, ReadCellData<?>> cells, AnalysisContext context) {
            int row = context.readRowHolder().getRowIndex() + 1;
            if (row == 1) {
                hasSelection = matches(cells, selection);
                if (!hasSelection) {
                    throw BusinessException.badRequest("Row 1: The template must match the selected class and period");
                }
            } else if (row == 2) {
                hasHeaders = hasSelection && matches(cells, HEADERS);
                if (!hasHeaders) {
                    throw BusinessException.badRequest("Row 2: Expected Student no. and Academic score");
                }
            } else {
                if (cells.values().stream().allMatch(ScoreRows::blank)) {
                    return;
                }
                if (row > MAX_ROWS + 2) {
                    throw BusinessException.badRequest("The workbook supports up to " + MAX_ROWS + " student rows");
                }
                String student = text(cells.get(0));
                ReadCellData<?> value = cells.get(1);
                String error = null;
                BigDecimal score = null;
                if (hasExtra(cells, 2)) {
                    error = "Expected only Student no. and Academic score";
                } else if (student == null || student.isEmpty() || student.length() > 32) {
                    error = "Enter the student number as text";
                } else if (!blank(value)) {
                    score = score(value);
                    if (score == null) {
                        error = "Enter a value from 0 to 100 with up to two decimal places";
                    }
                }
                rows.add(new Row(row, student, score, error));
            }
        }

        @Override
        public void doAfterAllAnalysed(AnalysisContext context) {
            // Rows are checked and collected as the sheet is read.
        }

        private static boolean matches(Map<Integer, ReadCellData<?>> cells, List<String> expected) {
            for (int i = 0; i < expected.size(); i++) {
                if (!expected.get(i).equals(text(cells.get(i)))) {
                    return false;
                }
            }
            return !hasExtra(cells, expected.size());
        }

        private static boolean hasExtra(Map<Integer, ReadCellData<?>> cells, int width) {
            return cells.entrySet().stream().anyMatch(entry -> entry.getKey() >= width && !blank(entry.getValue()));
        }

        private static String text(ReadCellData<?> cell) {
            if (cell == null || cell.getFormulaData() != null) {
                return null;
            }
            return switch (cell.getType()) {
                case STRING, DIRECT_STRING, RICH_TEXT_STRING -> cell.getStringValue().strip();
                default -> null;
            };
        }

        private static boolean blank(ReadCellData<?> cell) {
            return cell == null || (cell.getFormulaData() == null
                    && (cell.getType() == CellDataTypeEnum.EMPTY || "".equals(text(cell))));
        }

        private static BigDecimal score(ReadCellData<?> cell) {
            if (cell.getFormulaData() != null) {
                return null;
            }
            BigDecimal decimal;
            if (cell.getType() == CellDataTypeEnum.NUMBER) {
                var format = cell.getDataFormatData();
                if (format != null && DateUtil.isADateFormat(format.getIndex(), format.getFormat())) {
                    return null;
                }
                decimal = cell.getOriginalNumberValue();
                if (decimal == null) {
                    decimal = cell.getNumberValue();
                }
            } else {
                String entered = text(cell);
                if (entered == null || !entered.matches("[0-9]{1,3}(\\.[0-9]{1,2})?")) {
                    return null;
                }
                decimal = new BigDecimal(entered);
            }
            return decimal != null && decimal.signum() >= 0 && decimal.compareTo(BigDecimal.valueOf(100)) <= 0
                    && decimal.stripTrailingZeros().scale() <= 2 ? decimal : null;
        }
    }
}
