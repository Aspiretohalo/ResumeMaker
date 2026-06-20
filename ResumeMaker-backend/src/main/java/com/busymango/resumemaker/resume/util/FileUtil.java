package com.busymango.resumemaker.resume.util;

import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/**
 * 文件工具类 - 仅负责从文件/流中提取文本，不负责存储
 */
@Slf4j
public class FileUtil {

    /**
     * 从本地临时文件提取文本
     */
    public static String extractText(File file, String fileName) throws IOException {
        String lower = fileName.toLowerCase();
        if (lower.endsWith(".pdf")) {
            return extractPdfText(file);
        } else if (lower.endsWith(".docx")) {
            return extractDocxText(file);
        } else {
            throw new IOException("不支持的文件格式，仅支持PDF和DOCX");
        }
    }

    /**
     * 从 InputStream 提取文本（先存临时文件再解析）
     */
    public static String extractText(InputStream inputStream, String fileName) throws IOException {
        File tempFile = File.createTempFile("resume-parse-", getSuffix(fileName));
        try {
            Files.copy(inputStream, tempFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
            String text = extractText(tempFile, fileName);
            // 清理控制字符（\f \v \0 等），保留 \n \r \t
            return text.replaceAll("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F]", "");
        } finally {
            if (!tempFile.delete()) {
                log.warn("临时文件删除失败: {}", tempFile.getAbsolutePath());
            }
        }
    }

    private static String extractPdfText(File file) throws IOException {
        try (PDDocument document = Loader.loadPDF(file)) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
        }
    }

    private static String extractDocxText(File file) throws IOException {
        try (InputStream fis = Files.newInputStream(file.toPath());
             XWPFDocument document = new XWPFDocument(fis)) {
            StringBuilder sb = new StringBuilder();
            for (XWPFParagraph para : document.getParagraphs()) {
                sb.append(para.getText()).append("\n");
            }
            return sb.toString();
        }
    }

    private static String getSuffix(String fileName) {
        if (fileName != null && fileName.contains(".")) {
            return fileName.substring(fileName.lastIndexOf("."));
        }
        return ".tmp";
    }
}
