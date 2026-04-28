package com.library.utils;

import com.library.database.DatabaseConnection;
import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.export.JRPdfExporter;
import net.sf.jasperreports.export.SimpleExporterInput;
import net.sf.jasperreports.export.SimpleOutputStreamExporterOutput;
import net.sf.jasperreports.export.SimplePdfExporterConfiguration;
import net.sf.jasperreports.view.JasperViewer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.InputStream;
import java.sql.Connection;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class ReportGenerator {
    private static final Logger logger = LogManager.getLogger(ReportGenerator.class);

    /**
     * Generate and display a report.
     * @param reportName Name of the report (without .jrxml extension)
     * @param parameters Map of report parameters
     */
    public static void generateReport(String reportName, Map<String, Object> parameters) {
        try (Connection conn = DatabaseConnection.getConnection()) {
            // Load report from classpath – ensure the file is in src/main/resources/reports/
            String reportPath = "/reports/" + reportName + ".jrxml";
            InputStream reportStream = ReportGenerator.class.getResourceAsStream(reportPath);

            if (reportStream == null) {
                String errorMsg = "Report file not found: " + reportPath +
                        ". Make sure the file exists in src/main/resources/reports/";
                logger.error(errorMsg);
                System.err.println(errorMsg);
                return;
            }

            // Compile report
            JasperReport jasperReport = JasperCompileManager.compileReport(reportStream);

            // Add default parameters if not provided
            if (parameters == null) {
                parameters = new HashMap<>();
            }
            if (!parameters.containsKey("companyName")) {
                parameters.put("companyName", "Library Management System");
            }
            if (!parameters.containsKey("reportDate")) {
                parameters.put("reportDate", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
            }
            if (!parameters.containsKey("generatedBy") && parameters.containsKey("generatedBy") == false) {
                // The caller should provide generatedBy, but if not, use a default
                parameters.put("generatedBy", "System");
            }

            // Fill report
            JasperPrint jasperPrint = JasperFillManager.fillReport(jasperReport, parameters, conn);

            // Display report in a viewer window
            JasperViewer.viewReport(jasperPrint, false);

        } catch (JRException e) {
            logger.error("JasperReports error: " + e.getMessage());
            e.printStackTrace();
        } catch (Exception e) {
            logger.error("Unexpected error generating report: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Export report to PDF file.
     * @param reportName Name of the report (without .jrxml extension)
     * @param parameters Map of report parameters
     * @param outputPath Full path for the output PDF file
     */
    public static void exportToPdf(String reportName, Map<String, Object> parameters, String outputPath) {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String reportPath = "/reports/" + reportName + ".jrxml";
            InputStream reportStream = ReportGenerator.class.getResourceAsStream(reportPath);
            if (reportStream == null) {
                logger.error("Report not found: " + reportPath);
                return;
            }

            JasperReport jasperReport = JasperCompileManager.compileReport(reportStream);

            if (parameters == null) {
                parameters = new HashMap<>();
            }

            // Add default parameters if missing
            if (!parameters.containsKey("companyName")) {
                parameters.put("companyName", "Library Management System");
            }
            if (!parameters.containsKey("reportDate")) {
                parameters.put("reportDate", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
            }

            JasperPrint jasperPrint = JasperFillManager.fillReport(jasperReport, parameters, conn);

            // Export to PDF
            JRPdfExporter exporter = new JRPdfExporter();
            exporter.setExporterInput(new SimpleExporterInput(jasperPrint));
            exporter.setExporterOutput(new SimpleOutputStreamExporterOutput(outputPath));
            SimplePdfExporterConfiguration config = new SimplePdfExporterConfiguration();
            exporter.setConfiguration(config);
            exporter.exportReport();

            logger.info("Report exported to: " + outputPath);
            System.out.println("PDF saved to: " + outputPath);

        } catch (Exception e) {
            logger.error("Error exporting report: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Check if a report exists (for debugging).
     * @param reportName Name of the report (without .jrxml)
     * @return true if the report file exists in the classpath
     */
    public static boolean reportExists(String reportName) {
        String path = "/reports/" + reportName + ".jrxml";
        return ReportGenerator.class.getResourceAsStream(path) != null;
    }
}