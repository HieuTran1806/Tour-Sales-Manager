package org.toursalesmanager.gui.helper;

import java.awt.Component;
import java.io.File;
import java.io.FileOutputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.filechooser.FileNameExtensionFilter;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

public class ExcelHelper {
    public static void xuatHoaDon(JTable table, Component parent, String tenSheet,
                                  String tenFileMacDinh) {
        exportInvoiceExcel(table, parent, tenSheet, tenFileMacDinh, -1);
    }

    public static void xuatMotHoaDon(JTable table, int row, Component parent, String maHoaDon,
                                     String tenFileMacDinh) {
        if (row < 0 || row >= table.getRowCount()) {
            JOptionPane.showMessageDialog(parent, "Dòng được chọn không hợp lệ!",
                    "Cảnh báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        exportInvoiceExcel(table, parent, maHoaDon, tenFileMacDinh, row);
    }

    private static void exportInvoiceExcel(JTable table, Component parent, String tenSheet,
                                           String tenFileMacDinh, int selectedRow) {
        int columnCount = table.getColumnCount();
        if (columnCount == 0) {
            JOptionPane.showMessageDialog(parent, "Không có cột dữ liệu để xuất.",
                    "Cảnh báo", JOptionPane.WARNING_MESSAGE);
            return;
        }

        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Lưu hóa đơn Excel");
        fileChooser.setFileFilter(
                new FileNameExtensionFilter("Excel Workbook (*.xlsx)", "xlsx"));
        fileChooser.setSelectedFile(new File(withXlsxExtension(tenFileMacDinh)));

        if (fileChooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File selectedFile = fileChooser.getSelectedFile();
        File outputFile = new File(withXlsxExtension(selectedFile.getAbsolutePath()));
        if (outputFile.exists()) {
            int overwrite = JOptionPane.showConfirmDialog(parent,
                    "Tệp đã tồn tại. Bạn có muốn ghi đè không?",
                    "Xác nhận ghi đè", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (overwrite != JOptionPane.YES_OPTION) {
                return;
            }
        }

        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet(tenSheet);
            sheet.setDisplayGridlines(false);
            sheet.getPrintSetup().setLandscape(true);
            sheet.getPrintSetup().setFitWidth((short) 1);
            sheet.setFitToPage(true);

            CellStyle titleStyle = workbook.createCellStyle();
            titleStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            titleStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            titleStyle.setAlignment(HorizontalAlignment.LEFT);
            titleStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            Font titleFont = workbook.createFont();
            titleFont.setBold(true);
            titleFont.setColor(IndexedColors.WHITE.getIndex());
            titleFont.setFontHeightInPoints((short) 18);
            titleStyle.setFont(titleFont);

            CellStyle metaStyle = workbook.createCellStyle();
            metaStyle.setAlignment(HorizontalAlignment.RIGHT);
            Font metaFont = workbook.createFont();
            metaFont.setItalic(true);
            metaFont.setColor(IndexedColors.GREY_50_PERCENT.getIndex());
            metaStyle.setFont(metaFont);

            CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setFillForegroundColor(IndexedColors.BLUE_GREY.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            setThinBorders(headerStyle);
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            headerStyle.setFont(headerFont);

            CellStyle bodyStyle = createInvoiceBodyStyle(workbook, false);
            CellStyle alternateBodyStyle = createInvoiceBodyStyle(workbook, true);
            CellStyle amountStyle = createInvoiceBodyStyle(workbook, false);
            amountStyle.setAlignment(HorizontalAlignment.RIGHT);
            amountStyle.setDataFormat(workbook.createDataFormat().getFormat("#,##0 \"₫\""));
            CellStyle alternateAmountStyle = createInvoiceBodyStyle(workbook, true);
            alternateAmountStyle.setAlignment(HorizontalAlignment.RIGHT);
            alternateAmountStyle.setDataFormat(
                    workbook.createDataFormat().getFormat("#,##0 \"₫\""));
            CellStyle quantityStyle = createInvoiceBodyStyle(workbook, false);
            quantityStyle.setAlignment(HorizontalAlignment.RIGHT);
            CellStyle alternateQuantityStyle = createInvoiceBodyStyle(workbook, true);
            alternateQuantityStyle.setAlignment(HorizontalAlignment.RIGHT);

            Row titleRow = sheet.createRow(0);
            titleRow.setHeightInPoints(34);
            Cell titleCell = titleRow.createCell(0);
            titleCell.setCellValue(tenSheet);
            titleCell.setCellStyle(titleStyle);
            if (columnCount > 1) {
                sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, columnCount - 1));
            }

            Row dateRow = sheet.createRow(1);
            Cell dateCell = dateRow.createCell(0);
            dateCell.setCellValue("Ngày xuất: "
                    + LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
            dateCell.setCellStyle(metaStyle);
            if (columnCount > 1) {
                sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, columnCount - 1));
            }

            int headerRowIndex = 3;
            Row headerRow = sheet.createRow(headerRowIndex);
            headerRow.setHeightInPoints(25);
            for (int column = 0; column < columnCount; column++) {
                Cell cell = headerRow.createCell(column);
                cell.setCellValue(table.getColumnName(column));
                cell.setCellStyle(headerStyle);
            }

            int firstDataRow = headerRowIndex + 1;
            int exportedRows = selectedRow < 0 ? table.getRowCount() : 1;
            for (int exportedRow = 0; exportedRow < exportedRows; exportedRow++) {
                int sourceRow = selectedRow < 0 ? exportedRow : selectedRow;
                int targetRowIndex = firstDataRow + exportedRow;
                Row dataRow = sheet.createRow(targetRowIndex);
                for (int column = 0; column < columnCount; column++) {
                    Cell cell = dataRow.createCell(column);
                    Object value = table.getValueAt(sourceRow, column);
                    boolean alternate = exportedRow % 2 == 1;
                    String header = table.getColumnName(column);
                    boolean amountColumn = "Tổng tiền".equalsIgnoreCase(header);
                    boolean quantityColumn = "Số lượng".equalsIgnoreCase(header);
                    CellStyle style = amountColumn
                            ? (alternate ? alternateAmountStyle : amountStyle)
                            : quantityColumn
                                    ? (alternate ? alternateQuantityStyle : quantityStyle)
                                    : (alternate ? alternateBodyStyle : bodyStyle);

                    if (value != null) {
                        String text = value.toString().trim();
                        if ((amountColumn || quantityColumn) && !text.isEmpty()) {
                            try {
                                cell.setCellValue(Double.parseDouble(text.replace(",", "")));
                            } catch (NumberFormatException ex) {
                                cell.setCellValue(text);
                            }
                        } else {
                            cell.setCellValue(text);
                        }
                    }
                    cell.setCellStyle(style);
                }
            }

            int lastDataRow = firstDataRow + exportedRows - 1;
            if (exportedRows > 0) {
                sheet.setAutoFilter(new CellRangeAddress(
                        headerRowIndex, lastDataRow, 0, columnCount - 1));
            }
            sheet.createFreezePane(0, firstDataRow);
            for (int column = 0; column < columnCount; column++) {
                sheet.autoSizeColumn(column);
                sheet.setColumnWidth(column, Math.min(sheet.getColumnWidth(column), 50 * 256));
            }

            try (FileOutputStream out = new FileOutputStream(outputFile)) {
                workbook.write(out);
            }

            JOptionPane.showMessageDialog(parent, "Xuất hóa đơn Excel thành công:\n"
                    + outputFile.getName(), "Thành công", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(parent, "Lỗi khi xuất file: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static CellStyle createInvoiceBodyStyle(Workbook workbook, boolean alternate) {
        CellStyle style = workbook.createCellStyle();
        setThinBorders(style);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        if (alternate) {
            style.setFillForegroundColor(IndexedColors.LIGHT_CORNFLOWER_BLUE.getIndex());
            style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        }
        return style;
    }

    private static void setThinBorders(CellStyle style) {
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
    }

    private static String withXlsxExtension(String fileName) {
        if (fileName.toLowerCase(Locale.ROOT).endsWith(".xlsx")) {
            return fileName;
        }
        return fileName + ".xlsx";
    }

    public static void xuatExcel(JTable table, Component parent, String tenSheet) {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Chọn nơi lưu file Excel");
        FileNameExtensionFilter filter = new FileNameExtensionFilter("Excel Files (*.xlsx)", "xlsx");
        fileChooser.setFileFilter(filter);

        int userSelection = fileChooser.showSaveDialog(parent);

        if (userSelection == JFileChooser.APPROVE_OPTION) {
            File fileToSave = fileChooser.getSelectedFile();

            String filePath = fileToSave.getAbsolutePath();
            if (!filePath.toLowerCase().endsWith(".xlsx")) {
                filePath += ".xlsx";
            }

            try (Workbook workbook = new XSSFWorkbook()) {
                Sheet sheet = workbook.createSheet(tenSheet);


                CellStyle headerStyle = workbook.createCellStyle();
                Font headerFont = workbook.createFont();
                headerFont.setBold(true);
                headerStyle.setFont(headerFont);
                headerStyle.setBorderTop(BorderStyle.THIN);
                headerStyle.setBorderBottom(BorderStyle.THIN);
                headerStyle.setBorderLeft(BorderStyle.THIN);
                headerStyle.setBorderRight(BorderStyle.THIN);


                CellStyle dataStyle = workbook.createCellStyle();
                dataStyle.setBorderTop(BorderStyle.THIN);
                dataStyle.setBorderBottom(BorderStyle.THIN);
                dataStyle.setBorderLeft(BorderStyle.THIN);
                dataStyle.setBorderRight(BorderStyle.THIN);

                int rowIndex = 0;

                CellStyle titleStyle = workbook.createCellStyle();
                Font titleFont = workbook.createFont();
                titleFont.setBold(true);
                titleFont.setFontHeightInPoints((short) 14);
                titleStyle.setFont(titleFont);
                titleStyle.setAlignment(HorizontalAlignment.CENTER);

                Row titleRow = sheet.createRow(rowIndex++);
                Cell titleCell = titleRow.createCell(0);

                titleCell.setCellValue(tenSheet);
                titleCell.setCellStyle(titleStyle);

                sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, Math.max(1, table.getColumnCount() - 1)));

                Row dateRow = sheet.createRow(rowIndex++);

                int colDateLabel = Math.max(0, table.getColumnCount() - 2);
                int colDateValue = Math.max(1, table.getColumnCount() - 1);

                Cell dateLabelCell = dateRow.createCell(colDateLabel);
                dateLabelCell.setCellValue("Ngày xuất");

                Cell dateValueCell = dateRow.createCell(colDateValue);
                String currentDate = LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
                dateValueCell.setCellValue(currentDate);

                rowIndex++;

                Row headerRow = sheet.createRow(rowIndex++);
                for (int i = 0; i < table.getColumnCount(); i++) {
                    Cell cell = headerRow.createCell(i);
                    cell.setCellValue(table.getColumnName(i));
                    cell.setCellStyle(headerStyle);
                }

                for (int i = 0; i < table.getRowCount(); i++) {
                    Row row = sheet.createRow(rowIndex++);
                    for (int j = 0; j < table.getColumnCount(); j++) {
                        Cell cell = row.createCell(j);
                        Object value = table.getValueAt(i, j);
                        if (value != null) {
                            cell.setCellValue(value.toString());
                        }
                        cell.setCellStyle(dataStyle);
                    }
                }

                for (int i = 0; i < table.getColumnCount(); i++) {
                    sheet.autoSizeColumn(i);
                }

                try (FileOutputStream out = new FileOutputStream(filePath)) {
                    workbook.write(out);
                }

                JOptionPane.showMessageDialog(parent, "Xuất file Excel thành công!", "Thành công", JOptionPane.INFORMATION_MESSAGE);

            } catch (Exception e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(parent, "Lỗi khi xuất file: " + e.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    public static void xuatExcel1Dong(JTable table, int row, Component parent, String tenSheet) {
        if (row < 0 || row >= table.getRowCount()) {
            JOptionPane.showMessageDialog(parent, "Dòng được chọn không hợp lệ!", "Cảnh báo", JOptionPane.WARNING_MESSAGE);
            return;
        }

        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Chọn nơi lưu file Excel cho dòng này");
        FileNameExtensionFilter filter = new FileNameExtensionFilter("Excel Files (*.xlsx)", "xlsx");
        fileChooser.setFileFilter(filter);

        int userSelection = fileChooser.showSaveDialog(parent);

        if (userSelection == JFileChooser.APPROVE_OPTION) {
            File fileToSave = fileChooser.getSelectedFile();

            String filePath = fileToSave.getAbsolutePath();
            if (!filePath.toLowerCase().endsWith(".xlsx")) {
                filePath += ".xlsx";
            }

            try (Workbook workbook = new XSSFWorkbook()) {
                Sheet sheet = workbook.createSheet(tenSheet);

                CellStyle headerStyle = workbook.createCellStyle();
                Font headerFont = workbook.createFont();
                headerFont.setBold(true);
                headerStyle.setFont(headerFont);
                headerStyle.setBorderTop(BorderStyle.THIN);
                headerStyle.setBorderBottom(BorderStyle.THIN);
                headerStyle.setBorderLeft(BorderStyle.THIN);
                headerStyle.setBorderRight(BorderStyle.THIN);

                CellStyle dataStyle = workbook.createCellStyle();
                dataStyle.setBorderTop(BorderStyle.THIN);
                dataStyle.setBorderBottom(BorderStyle.THIN);
                dataStyle.setBorderLeft(BorderStyle.THIN);
                dataStyle.setBorderRight(BorderStyle.THIN);

                int rowIndex = 0;

                CellStyle titleStyle = workbook.createCellStyle();
                Font titleFont = workbook.createFont();
                titleFont.setBold(true);
                titleFont.setFontHeightInPoints((short) 14);
                titleStyle.setFont(titleFont);
                titleStyle.setAlignment(HorizontalAlignment.CENTER);

                Row titleRow = sheet.createRow(rowIndex++);
                Cell titleCell = titleRow.createCell(0);
                titleCell.setCellValue(tenSheet);
                titleCell.setCellStyle(titleStyle);

                int colCountToExport = table.getColumnCount() - 1;

                sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, Math.max(1, colCountToExport - 1)));

                Row dateRow = sheet.createRow(rowIndex++);
                int colDateLabel = Math.max(0, colCountToExport - 2);
                int colDateValue = Math.max(1, colCountToExport - 1);

                Cell dateLabelCell = dateRow.createCell(colDateLabel);
                dateLabelCell.setCellValue("Ngày xuất");

                Cell dateValueCell = dateRow.createCell(colDateValue);
                String currentDate = LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
                dateValueCell.setCellValue(currentDate);

                rowIndex++;

                Row headerExcelRow = sheet.createRow(rowIndex++);
                for (int i = 0; i < colCountToExport; i++) {
                    Cell cell = headerExcelRow.createCell(i);
                    cell.setCellValue(table.getColumnName(i));
                    cell.setCellStyle(headerStyle);
                }

                Row dataExcelRow = sheet.createRow(rowIndex++);
                for (int j = 0; j < colCountToExport; j++) {
                    Cell cell = dataExcelRow.createCell(j);
                    Object value = table.getValueAt(row, j);
                    if (value != null) {
                        cell.setCellValue(value.toString());
                    }
                    cell.setCellStyle(dataStyle);
                }

                for (int i = 0; i < colCountToExport; i++) {
                    sheet.autoSizeColumn(i);
                }

                try (FileOutputStream out = new FileOutputStream(filePath)) {
                    workbook.write(out);
                }

                JOptionPane.showMessageDialog(parent, "Xuất dòng " + (row + 1) + " thành công!", "Thành công", JOptionPane.INFORMATION_MESSAGE);

            } catch (Exception e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(parent, "Lỗi khi xuất file: " + e.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}