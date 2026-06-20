package com.busymango.resumemaker.resume.service;

public interface ExportService {

    byte[] exportPdf(Long resumeId, Long userId);

    byte[] exportDocx(Long resumeId, Long userId);
}
