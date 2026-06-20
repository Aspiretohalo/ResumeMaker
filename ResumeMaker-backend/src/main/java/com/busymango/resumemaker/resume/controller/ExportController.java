package com.busymango.resumemaker.resume.controller;

import com.busymango.resumemaker.core.common.UserContext;
import com.busymango.resumemaker.resume.common.dto.PdfExportDTO;
import com.busymango.resumemaker.resume.service.BrowserPdfService;
import com.busymango.resumemaker.resume.service.ExportService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/export")
@RequiredArgsConstructor
public class ExportController {

    private final ExportService exportService;
    private final BrowserPdfService browserPdfService;

    @PostMapping("/pdf")
    public void exportPdf(@Valid @RequestBody PdfExportDTO dto, HttpServletResponse response) throws Exception {
        byte[] data = browserPdfService.render(dto.getHtml());
        String fileName = sanitizeFileName(dto.getFileName());
        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" +
            URLEncoder.encode(fileName + ".pdf", StandardCharsets.UTF_8).replace("+", "%20"));
        response.setContentLength(data.length);
        response.getOutputStream().write(data);
        response.getOutputStream().flush();
    }

    @GetMapping("/docx/{resumeId}")
    public void exportDocx(@PathVariable Long resumeId, HttpServletResponse response) throws Exception {
        byte[] data = exportService.exportDocx(resumeId, UserContext.getUserId());

        response.setContentType("application/vnd.openxmlformats-officedocument.wordprocessingml.document");
        response.setHeader("Content-Disposition", "attachment; filename=" + URLEncoder.encode("简历.docx", StandardCharsets.UTF_8));
        response.setContentLength(data.length);
        response.getOutputStream().write(data);
        response.getOutputStream().flush();
    }

    private String sanitizeFileName(String value) {
        if (value == null || value.isBlank()) return "简历";
        String sanitized = value.replaceAll("[\\\\/:*?\"<>|\\r\\n]", "_").trim();
        return sanitized.isBlank() ? "简历" : sanitized;
    }
}
