package com.busymango.resumemaker.resume.service.impl;

import com.busymango.resumemaker.core.exception.BusinessException;
import com.busymango.resumemaker.core.common.ErrorCode;
import com.busymango.resumemaker.resume.common.dto.ResumeModuleDataVO;
import com.busymango.resumemaker.resume.common.dto.ResumeVO;
import com.busymango.resumemaker.resume.service.ExportService;
import com.busymango.resumemaker.resume.service.ResumeService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.xwpf.usermodel.*;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTP;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTabStop;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTabs;
import org.springframework.stereotype.Service;
import org.xhtmlrenderer.pdf.ITextRenderer;

import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExportServiceImpl implements ExportService {

    private final ResumeService resumeService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    // --- style config defaults ---
    // Flying Saucer interprets CSS px as PDF pt (1pt = 1/72in vs 1px = 1/96in).
    // To match frontend on-screen sizes, multiply px by 72/96 = 0.75:
    //   26px → 19.5pt (name), 17px → 12.75pt (title), 14px → 10.5pt (body), etc.
    // Page: A4 794×1123px at 96dpi → convert to @page physical mm
    //   padding 40px at 96dpi = 40/96*25.4 ≈ 10.6mm
    private static final String DEFAULT_PRIMARY_COLOR = "#5a5f6b";
    private static final String DEFAULT_TITLE_COLOR = "#2E3440";
    private static final String DEFAULT_TITLE_FONT_SIZE = "11.25pt";   // 15px * 0.75
    private static final String DEFAULT_BODY_FONT_SIZE = "10.5pt";     // 14px * 0.75
    private static final String DEFAULT_LINE_COLOR = "#d0d3da";
    private static final String DEFAULT_BACKGROUND_COLOR = "#ffffff";
    private static final int DEFAULT_PAGE_PADDING = 40;

    @Override
    public byte[] exportPdf(Long resumeId, Long userId) {
        ResumeVO resume = resumeService.getResumeDetail(resumeId, userId);

        // --- Step 1: detect and register Chinese fonts first ---
        // FontFactory.register(path) returns the font's internal family name
        // (e.g. "SimHei" or "黑体"), which we MUST use in CSS for a match.
        java.util.List<String> detectedFontNames = new java.util.ArrayList<>();
        String[][] fontPaths = {
            // Bundled font (classpath)
            {"classpath:fonts/simhei.ttf"},
            // Windows
            {"C:/Windows/Fonts/simhei.ttf"},
            {"C:/Windows/Fonts/simsun.ttc", "C:/Windows/Fonts/simsunb.ttf"},
            {"C:/Windows/Fonts/msyh.ttc", "C:/Windows/Fonts/msyhbd.ttc"},
            {"C:/Windows/Fonts/msyh.ttf"},
            // Linux
            {"/usr/share/fonts/truetype/wqy/wqy-microhei.ttc"},
            {"/usr/share/fonts/wqy-microhei/wqy-microhei.ttc"},
            {"/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc"},
            {"/usr/share/fonts/truetype/droid/DroidSansFallbackFull.ttf"},
            // macOS
            {"/System/Library/Fonts/PingFang.ttc"},
            {"/System/Library/Fonts/STHeiti Light.ttc"},
            {"/System/Library/Fonts/Hiragino Sans GB.ttc"},
        };

        for (String[] group : fontPaths) {
            for (String path : group) {
                try {
                    String realPath = resolveFontPath(path);
                    if (realPath != null && new java.io.File(realPath).exists()) {
                        // Use BaseFont to detect the font's actual family name
                        com.lowagie.text.pdf.BaseFont bf =
                            com.lowagie.text.pdf.BaseFont.createFont(realPath,
                                com.lowagie.text.pdf.BaseFont.IDENTITY_H,
                                com.lowagie.text.pdf.BaseFont.EMBEDDED);
                        String[][] familyNames = bf.getFamilyFontName();
                        if (familyNames != null) {
                            for (String[] entry : familyNames) {
                                for (String name : entry) {
                                    if (name != null && !name.isBlank()
                                        && !detectedFontNames.contains(name)) {
                                        detectedFontNames.add(name);
                                        log.info("Detected font family: '{}' from {}",
                                            name, new java.io.File(realPath).getName());
                                    }
                                }
                            }
                        }
                        break; // one per group is enough
                    }
                } catch (Exception e) {
                    log.warn("Font detection failed: {} — {}", path, e.getMessage());
                }
            }
        }
        if (detectedFontNames.isEmpty()) {
            log.warn("No CJK fonts found — PDF will lack Chinese text");
        }

        Map<String, String> style = parseStyleConfig(resume.getStyleConfig());
        String html = buildHtml(resume, style, detectedFontNames);
        try {
            ITextRenderer renderer = new ITextRenderer();
            // Register fonts with Flying Saucer's resolver (required for rendering)
            for (String[] group : fontPaths) {
                for (String path : group) {
                    try {
                        String realPath = resolveFontPath(path);
                        if (realPath != null && new java.io.File(realPath).exists()) {
                            renderer.getFontResolver().addFont(realPath,
                                com.lowagie.text.pdf.BaseFont.IDENTITY_H,
                                com.lowagie.text.pdf.BaseFont.EMBEDDED);
                            break;
                        }
                    } catch (Exception e) {
                        // font already logged in detection phase
                    }
                }
            }
            renderer.setDocumentFromString(html);
            renderer.layout();
            ByteArrayOutputStream os = new ByteArrayOutputStream();
            renderer.createPDF(os);
            os.close();
            return os.toByteArray();
        } catch (Exception e) {
            log.error("导出PDF失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "导出PDF失败: " + e.getMessage());
        }
    }

    /** Resolve "classpath:" prefix to a temp file so iText can read it. */
    private String resolveFontPath(String path) {
        if (path.startsWith("classpath:")) {
            String resource = path.substring("classpath:".length());
            try {
                java.io.InputStream is = getClass().getClassLoader().getResourceAsStream(resource);
                if (is == null) return null;
                java.io.File tmp = java.io.File.createTempFile("font_", ".ttf");
                tmp.deleteOnExit();
                try (java.io.FileOutputStream fos = new java.io.FileOutputStream(tmp)) {
                    is.transferTo(fos);
                }
                is.close();
                return tmp.getAbsolutePath();
            } catch (Exception e) {
                log.warn("Failed to extract classpath font: {}", resource);
                return null;
            }
        }
        return path;
    }

    /** Build font-family CSS value from detected font names + hardcoded fallbacks. */
    private String buildFontFamilyString(java.util.List<String> detected) {
        String[] hardcoded = {
            "SimHei", "SimSun", "Microsoft YaHei",
            "WenQuanYi Micro Hei", "PingFang SC",
            "Noto Sans CJK SC", "Hiragino Sans GB",
        };
        StringBuilder sb = new StringBuilder();
        // Detected names first (guaranteed to match registered fonts)
        for (String name : detected) {
            if (sb.length() > 0) sb.append(",");
            sb.append("'").append(name).append("'");
        }
        // Then hardcoded fallbacks
        for (String name : hardcoded) {
            if (sb.length() > 0) sb.append(",");
            sb.append("'").append(name).append("'");
        }
        sb.append(",serif");
        return sb.toString();
    }

    @SuppressWarnings("unchecked")
    private Map<String, String> parseStyleConfig(String styleConfigJson) {
        Map<String, String> style = new java.util.LinkedHashMap<>();
        // defaults
        style.put("primaryColor", DEFAULT_PRIMARY_COLOR);
        style.put("titleColor", DEFAULT_TITLE_COLOR);
        style.put("titleFontSize", DEFAULT_TITLE_FONT_SIZE);
        style.put("bodyFontSize", DEFAULT_BODY_FONT_SIZE);
        style.put("lineColor", DEFAULT_LINE_COLOR);
        style.put("backgroundColor", DEFAULT_BACKGROUND_COLOR);
        style.put("pagePadding", String.valueOf(DEFAULT_PAGE_PADDING));
        if (styleConfigJson != null && !styleConfigJson.isBlank()) {
            try {
                Map<String, Object> parsed = objectMapper.readValue(styleConfigJson, new TypeReference<>() {});
                if (parsed != null) {
                    parsed.forEach((k, v) -> {
                        if (v != null) style.put(k, String.valueOf(v));
                    });
                }
            } catch (Exception e) {
                log.warn("解析styleConfig失败: {}", e.getMessage());
            }
        }
        return style;
    }

    // ======================== HTML builder ========================

    private String buildHtml(ResumeVO resume, Map<String, String> style,
                             java.util.List<String> fontFamilies) {
        String pc = style.get("primaryColor");
        String tc = style.get("titleColor");
        String tfs = style.get("titleFontSize");
        String bfs = style.get("bodyFontSize");
        String lc = style.get("lineColor");
        String bg = style.get("backgroundColor");
        String pp = style.get("pagePadding");
        String bgImg = style.get("backgroundImage");
        String fontFamily = buildFontFamilyString(fontFamilies);

        // Convert pagePadding (px at 96dpi frontend) to mm for @page
        int pagePadPx;
        try { pagePadPx = Integer.parseInt(pp); } catch (NumberFormatException e) { pagePadPx = 40; }
        double pagePadMm = pagePadPx * 25.4 / 96.0;
        String marginMm = String.format("%.2f", pagePadMm);

        StringBuilder h = new StringBuilder();
        h.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>");
        h.append("<!DOCTYPE html PUBLIC \"-//W3C//DTD XHTML 1.0 Strict//EN\" \"http://www.w3.org/TR/xhtml1/DTD/xhtml1-strict.dtd\">");
        h.append("<html xmlns=\"http://www.w3.org/1999/xhtml\"><head><meta charset=\"UTF-8\"/><style>");

        // @page controls physical PDF page margins
        h.append("@page{size:A4;margin:").append(marginMm).append("mm;}");
        // body
        h.append("*{margin:0;padding:0;box-sizing:border-box;}");
        h.append("body{font-family:").append(fontFamily).append(";");
        h.append("font-size:").append(bfs).append(";margin:0;");
        h.append("color:#000;");
        if (bgImg != null && !bgImg.isBlank()) {
            h.append("background-image:url('").append(escAttr(bgImg)).append("');background-size:cover;");
        } else {
            h.append("background-color:").append(bg).append(";");
        }
        h.append("}");

        // basic module
        h.append(".bm-name{text-align:center;font-size:19.5pt;font-weight:700;letter-spacing:2px;");
        h.append("color:").append(tc).append(";margin:0 0 8px;}");
        h.append(".bm-target{text-align:center;font-size:12pt;color:").append(pc).append(";margin:0 0 12px;}");
        h.append(".bm-contact{text-align:center;font-size:11.25pt;color:").append(pc).append(";");
        h.append("margin-bottom:0;}");
        h.append(".bm-contact span{display:inline-block;margin:0 6px;}");
        h.append(".bm-contact .bm-sep{color:#c0c4cc;font-size:9pt;margin:0;}");
        h.append(".bm-summary{font-size:").append(bfs).append(";color:#000;");
        h.append("line-height:1.6;margin:14px 0 0;text-align:center;}");
        h.append(".bm-summary p{margin:0;}");
        h.append(".bm-layout{width:100%;}");
        h.append(".bm-layout.has-photo .bm-left{display:table-cell;vertical-align:top;}");
        h.append(".bm-layout.has-photo .bm-right{display:table-cell;vertical-align:top;text-align:right;width:131px;}");
        h.append(".bm-layout.has-photo .bm-name,.bm-layout.has-photo .bm-target,");
        h.append(".bm-layout.has-photo .bm-contact,.bm-layout.has-photo .bm-summary{text-align:left;}");
        h.append(".bm-photo{width:95px;height:130px;object-fit:cover;border-radius:2px;}");

        // section title (h2)
        h.append("h2{font-size:").append(tfs).append(";font-weight:700;color:").append(tc).append(";");
        h.append("margin:18px 0 6px;padding-bottom:6px;border-bottom:1px solid ").append(lc).append(";");
        h.append("letter-spacing:1px;}");

        // three-col row (work / project)
        h.append(".row{display:table;width:100%;font-size:10.5pt;font-weight:600;color:").append(tc).append(";}");
        h.append(".row-time{display:table-cell;font-size:9.75pt;color:#8B92A0;white-space:nowrap;min-width:120px;}");
        h.append(".row-center{display:table-cell;text-align:center;}");
        h.append(".row-right{display:table-cell;text-align:right;white-space:nowrap;color:").append(pc).append(";}");
        h.append(".row-gap{margin-top:12px;}");

        // entry content (work / project)
        h.append(".entry-content{font-size:").append(bfs).append(";color:#000;margin:4px 0 0 2px;");
        h.append("line-height:1.5;}");
        h.append(".entry-content p{margin:0;}");

        h.append(".entry-content strong{font-weight:600;}");

        // education variant (gap 10px, desc font 13px → 9.75pt)
        h.append(".edu-gap{margin-top:10px;}");
        h.append(".edu-desc{font-size:9.75pt;color:#000;line-height:1.6;margin:4px 0 0;}");
        h.append(".edu-desc p{margin:0;}");


        // skill
        h.append(".skill-content{font-size:").append(bfs).append(";color:#000;line-height:1.7;}");
        h.append(".skill-content p{margin:0;}");

        h.append(".skill-content strong{font-weight:600;}");

        // strength
        h.append(".strength-content{font-size:").append(bfs).append(";color:#000;line-height:1.6;margin:2px 0 0;}");
        h.append(".strength-content p{margin:0;}");

        h.append(".strength-content strong{font-weight:600;}");

        // links — inherit color, no underline
        h.append("a{color:inherit;text-decoration:none;}");

        // links — inherit color, no underline
        h.append("a{color:inherit;text-decoration:none;}");

        // ==================== 终极列表修复方案 ====================
        // 1. 彻底切断原生列表样式，防止自带的巨型间距搞崩溃排版
        h.append("ol, ul, .rich ol, .rich ul { list-style-type: none; margin: 0; padding: 0; }");

        // 2. 有序列表 (ol)：利用 Table 布局 + 强行不换行，解决数字和点分离、掉行问题
        h.append("ol { counter-reset: resume-counter; }");
        h.append("ol li { display: table; width: 100%; margin: 4px 0; font-weight: normal; }");
        h.append("ol li::before { ");
        h.append("  display: table-cell; ");
        h.append("  counter-increment: resume-counter; ");
        h.append("  content: counter(resume-counter) '.'; "); // 数字与点紧紧黏在一起
        h.append("  width: 18px; ");        // 序号列宽度
        h.append("  white-space: nowrap; "); // 锁死文本，禁止点掉到第二行
        h.append("  vertical-align: top; "); // 与首行文本顶部对齐
        h.append("  padding-right: 4px; ");  // 序号与后面文本的完美间距
        h.append("  color: #000; font-weight: normal; ");
        h.append("}");

        // 3. 无序列表 (ul)：终极解决方案（内置英文字体 + 锚定首行垂直居中）
        h.append("ul li { display: table; width: 100%; margin: 4px 0; font-weight: normal; }");
        h.append("ul li::before { ");
        h.append("  display: table-cell; ");
        h.append("  content: '\\2022'; ");
        h.append("  font-family: Helvetica, Arial, sans-serif !important; ");
        h.append("  width: 14px; ");
        h.append("  white-space: nowrap; ");

        // 【核心修正1】改为 top，让圆点永远死死锚定在多行文本的第一行，而不是整个段落中间
        h.append("  vertical-align: top; ");

        // 【核心修正2】由于 top 会让圆点紧贴单元格最顶部（显得偏左上角），
        // 我们利用 padding-top 把它往下推一点点，完美对齐第一行文字的垂直中心。
        // （如果觉得还偏上，可以改成 3px 或 4px；如果觉得偏下，改成 1px）
        h.append("  padding-top: 2px; ");

        h.append("  padding-right: 6px; ");
        h.append("  font-size: 11pt; ");
        h.append("  color: #000; font-weight: bold; ");
        h.append("  line-height: 1; "); // 锁定圆点自身的行高，防止被外部样式干扰
        h.append("}");
        // ========================================================

        // rich content generic
        h.append(".rich p{margin:0;}");
        h.append(".rich ul{margin:2px 0;}");
        h.append(".rich strong{font-weight:600;}");

        // rich content generic
        h.append(".rich p{margin:0;}");
        h.append(".rich ul{margin:2px 0;}");
        h.append(".rich strong{font-weight:600;}");

        h.append("</style></head><body>");

        if (resume.getModules() != null) {
            for (ResumeModuleDataVO module : resume.getModules()) {
                buildHtmlModule(h, module, style);
            }
        }
        h.append("</body></html>");
        return h.toString();
    }

    @SuppressWarnings("unchecked")
    private void buildHtmlModule(StringBuilder h, ResumeModuleDataVO module, Map<String, String> style) {
        String type = module.getModuleType();
        String json = module.getDataJson();
        if (json == null || json.isBlank()) return;
        try {
            switch (type) {
                case "BASIC" -> buildBasic(h, objectMapper.readValue(json, new TypeReference<Map<String, String>>() {}));
                case "WORK" -> {
                    h.append("<h2>").append(esc(moduleName(module, "工作经历"))).append("</h2>");
                    List<Map<String, String>> list = objectMapper.readValue(json, new TypeReference<>() {});
                    for (int i = 0; i < list.size(); i++) {
                        Map<String, String> e = list.get(i);
                        appendThreeCol(h, timeRange(e), str(e, "company"), str(e, "position"), i > 0 ? " row-gap" : "");
                        String content = str(e, "content");
                        if (!content.isBlank()) h.append("<div class=\"entry-content rich\">").append(richOrEsc(content)).append("</div>");
                    }
                }
                case "PROJECT" -> {
                    h.append("<h2>").append(esc(moduleName(module, "项目经历"))).append("</h2>");
                    List<Map<String, String>> list = objectMapper.readValue(json, new TypeReference<>() {});
                    for (int i = 0; i < list.size(); i++) {
                        Map<String, String> e = list.get(i);
                        appendThreeCol(h, timeRange(e), str(e, "projectName"), str(e, "role"), i > 0 ? " row-gap" : "");
                        String desc = str(e, "description");
                        if (!desc.isBlank()) h.append("<div class=\"entry-content rich\">").append(richOrEsc(desc)).append("</div>");
                    }
                }
                case "EDUCATION" -> {
                    h.append("<h2>").append(esc(moduleName(module, "教育经历"))).append("</h2>");
                    List<Map<String, String>> list = objectMapper.readValue(json, new TypeReference<>() {});
                    for (int i = 0; i < list.size(); i++) {
                        Map<String, String> e = list.get(i);
                        String gap = i > 0 ? " edu-gap" : "";
                        h.append("<div class=\"row").append(gap).append("\">");
                        h.append("<span class=\"row-time\">").append(esc(timeRange(e))).append("</span>");
                        h.append("<span class=\"row-center\">").append(esc(str(e, "school"))).append("</span>");
                        String major = str(e, "major");
                        String degree = str(e, "degree");
                        String right = major;
                        if (!degree.isBlank()) right += "（" + degree + "）";
                        h.append("<span class=\"row-right\">").append(esc(right)).append("</span>");
                        h.append("</div>");
                        String desc = str(e, "description");
                        if (!desc.isBlank()) h.append("<div class=\"edu-desc rich\">").append(richOrEsc(desc)).append("</div>");
                    }
                }
                case "SKILL" -> {
                    h.append("<h2>").append(esc(moduleName(module, "专业技能"))).append("</h2>");
                    String content = objectMapper.readValue(json, String.class);
                    if (content != null && !content.isBlank()) h.append("<div class=\"skill-content rich\">").append(richOrEsc(content)).append("</div>");
                }
                case "STRENGTH" -> {
                    h.append("<h2>").append(esc(moduleName(module, "个人优势"))).append("</h2>");
                    try {
                        String content = objectMapper.readValue(json, String.class);
                        if (content != null && !content.isBlank()) h.append("<div class=\"strength-content rich\">").append(richOrEsc(content)).append("</div>");
                    } catch (Exception ex) {
                        List<Map<String, String>> list = objectMapper.readValue(json, new TypeReference<>() {});
                        for (Map<String, String> e : list) {
                            String title = str(e, "title");
                            if (!title.isBlank()) {
                                h.append("<div style=\"font-weight:600;font-size:").append(style.get("bodyFontSize")).append(";margin-top:6px;\">").append(esc(title)).append("</div>");
                            }
                            String content = str(e, "content");
                            if (!content.isBlank()) h.append("<div class=\"strength-content rich\">").append(richOrEsc(content)).append("</div>");
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.warn("PDF构建模块失败: type={}", type);
        }
    }

    private void buildBasic(StringBuilder h, Map<String, String> d) {
        String photoUrl = str(d, "photo");
        boolean hasPhoto = !photoUrl.isBlank();

        if (hasPhoto) {
            h.append("<table class=\"bm-layout has-photo\" cellpadding=\"0\" cellspacing=\"0\"><tr>");
            h.append("<td class=\"bm-left\" style=\"vertical-align:top;\">");
        }

        // name
        String name = str(d, "name");
        h.append("<div class=\"bm-name\">").append(esc(name.isBlank() ? "姓名" : name)).append("</div>");
        // target position
        String target = str(d, "targetPosition");
        if (!target.isBlank()) {
            h.append("<div class=\"bm-target\">").append(esc("求职意向：" + target)).append("</div>");
        }
        // contact info
        StringBuilder contact = new StringBuilder();
        appendContact(contact, d, "gender");
        appendContact(contact, d, "phone");
        appendContact(contact, d, "email");
        appendContact(contact, d, "location");
        appendContact(contact, d, "github");
        appendContact(contact, d, "portfolio");
        if (contact.length() > 0) {
            h.append("<div class=\"bm-contact\">").append(contact.toString()).append("</div>");
        }
        // summary
        String summary = str(d, "summary");
        if (!summary.isBlank()) {
            h.append("<div class=\"bm-summary rich\">").append(richOrEsc(summary)).append("</div>");
        }

        if (hasPhoto) {
            h.append("</td>");
            h.append("<td class=\"bm-right\" style=\"vertical-align:top;text-align:right;width:131px;\">");
            h.append("<img src=\"").append(escAttr(photoUrl)).append("\" class=\"bm-photo\" />");
            h.append("</td></tr></table>");
        }
    }

    private void appendContact(StringBuilder sb, Map<String, String> d, String key) {
        String v = str(d, key);
        if (v.isBlank()) return;
        if (sb.length() > 0) sb.append("<span class=\"bm-sep\">|</span>");
        sb.append("<span>");
        if ("github".equals(key)) {
            String href = v.startsWith("http") ? v : "https://" + v;
            sb.append("<a href=\"").append(escAttr(href)).append("\" style=\"color:#5a5f6b;text-decoration:none;\">").append(esc(v)).append("</a>");
        } else {
            sb.append(esc(v));
        }
        sb.append("</span>");
    }

    private void appendThreeCol(StringBuilder h, String time, String center, String right, String extraClass) {
        h.append("<div class=\"row").append(extraClass).append("\">");
        h.append("<span class=\"row-time\">").append(esc(time != null ? time : "")).append("</span>");
        h.append("<span class=\"row-center\">").append(esc(center != null ? center : "")).append("</span>");
        h.append("<span class=\"row-right\">").append(esc(right != null ? right : "")).append("</span>");
        h.append("</div>");
    }

    // ======================== DOCX export ========================

    @Override
    public byte[] exportDocx(Long resumeId, Long userId) {
        ResumeVO resume = resumeService.getResumeDetail(resumeId, userId);
        try (XWPFDocument doc = new XWPFDocument()) {
            if (resume.getModules() != null) {
                for (ResumeModuleDataVO module : resume.getModules()) {
                    writeDocxModule(doc, module);
                }
            }
            ByteArrayOutputStream os = new ByteArrayOutputStream();
            doc.write(os);
            return os.toByteArray();
        } catch (Exception e) {
            log.error("导出DOCX失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "导出DOCX失败: " + e.getMessage());
        }
    }

    private void writeDocxModule(XWPFDocument doc, ResumeModuleDataVO module) {
        String type = module.getModuleType();
        String json = module.getDataJson();
        if (json == null || json.isBlank()) return;
        try {
            switch (type) {
                case "BASIC" -> writeDocxBasic(doc, objectMapper.readValue(json, new TypeReference<Map<String, String>>() {}));
                case "WORK" -> {
                    addSectionTitle(doc, module.getModuleName() != null ? module.getModuleName() : "工作经历");
                    List<Map<String, String>> list = objectMapper.readValue(json, new TypeReference<>() {});
                    for (Map<String, String> entry : list) {
                        addThreeColEntry(doc, joinNonEmpty(" - ", str(entry, "startTime"), str(entry, "endTime")), str(entry, "company"), str(entry, "position"));
                        addContent(doc, str(entry, "content"));
                    }
                }
                case "PROJECT" -> {
                    addSectionTitle(doc, module.getModuleName() != null ? module.getModuleName() : "项目经历");
                    List<Map<String, String>> list = objectMapper.readValue(json, new TypeReference<>() {});
                    for (Map<String, String> entry : list) {
                        addThreeColEntry(doc, joinNonEmpty(" - ", str(entry, "startTime"), str(entry, "endTime")), str(entry, "projectName"), str(entry, "role"));
                        addContent(doc, str(entry, "description"));
                    }
                }
                case "EDUCATION" -> {
                    addSectionTitle(doc, module.getModuleName() != null ? module.getModuleName() : "教育经历");
                    List<Map<String, String>> list = objectMapper.readValue(json, new TypeReference<>() {});
                    for (Map<String, String> entry : list) {
                        addThreeColEntry(doc, joinNonEmpty(" - ", str(entry, "startTime"), str(entry, "endTime")), str(entry, "school"), joinNonEmpty("", str(entry, "major"), (!str(entry, "degree").isBlank() ? "（" + str(entry, "degree") + "）" : "")));
                    }
                }
                case "SKILL" -> {
                    addSectionTitle(doc, module.getModuleName() != null ? module.getModuleName() : "专业技能");
                    String content = stripHtml(objectMapper.readValue(json, String.class));
                    if (content != null && !content.isBlank()) {
                        for (String line : content.split("\n")) {
                            XWPFParagraph cp = doc.createParagraph();
                            XWPFRun cr = cp.createRun();
                            cr.setText(line);
                            cr.setFontSize(12);
                        }
                    }
                }
                case "STRENGTH" -> {
                    addSectionTitle(doc, module.getModuleName() != null ? module.getModuleName() : "个人优势");
                    try {
                        String content = stripHtml(objectMapper.readValue(json, String.class));
                        if (content != null && !content.isBlank()) {
                            for (String line : content.split("\n")) {
                                XWPFParagraph cp = doc.createParagraph();
                                XWPFRun cr = cp.createRun();
                                cr.setText(line);
                                cr.setFontSize(12);
                            }
                        }
                    } catch (Exception ex) {
                        List<Map<String, String>> list = objectMapper.readValue(json, new TypeReference<>() {});
                        for (Map<String, String> entry : list) {
                            String title = str(entry, "title");
                            if (!title.isBlank()) {
                                XWPFParagraph tp = doc.createParagraph();
                                tp.setSpacingBefore(100);
                                XWPFRun tr = tp.createRun();
                                tr.setText(title);
                                tr.setBold(true);
                                tr.setFontSize(13);
                            }
                            String content = stripHtml(str(entry, "content"));
                            if (!content.isBlank()) {
                                for (String line : content.split("\n")) {
                                    XWPFParagraph cp = doc.createParagraph();
                                    XWPFRun cr = cp.createRun();
                                    cr.setText(line);
                                    cr.setFontSize(12);
                                }
                            }
                        }
                    }
                }
                default -> {}
            }
        } catch (Exception e) {
            log.warn("解析模块数据失败: type={}, error={}", type, e.getMessage());
        }
    }

    private void writeDocxBasic(XWPFDocument doc, Map<String, String> data) {
        String name = str(data, "name");
        if (!name.isBlank()) {
            XWPFParagraph p = doc.createParagraph();
            p.setAlignment(ParagraphAlignment.CENTER);
            XWPFRun r = p.createRun();
            r.setText(name);
            r.setBold(true);
            r.setFontSize(22);
        }
        String targetPosition = str(data, "targetPosition");
        if (!targetPosition.isBlank()) {
            XWPFParagraph p = doc.createParagraph();
            p.setAlignment(ParagraphAlignment.CENTER);
            XWPFRun r = p.createRun();
            r.setText(targetPosition);
            r.setFontSize(13);
        }
        String photoUrl = str(data, "photo");
        if (!photoUrl.isBlank()) {
            try {
                byte[] imgBytes = downloadImage(photoUrl);
                if (imgBytes != null && imgBytes.length > 0) {
                    XWPFParagraph p = doc.createParagraph();
                    p.setAlignment(ParagraphAlignment.RIGHT);
                    XWPFRun r = p.createRun();
                    r.addPicture(new java.io.ByteArrayInputStream(imgBytes),
                            XWPFDocument.PICTURE_TYPE_JPEG, "photo.jpg",
                            95 * 9525, 130 * 9525);
                }
            } catch (Exception e) {
                log.warn("插入照片失败: {}", e.getMessage());
            }
        }
        String contact = joinNonEmpty("  |  ",
                str(data, "gender"), str(data, "phone"), str(data, "email"),
                str(data, "location"), str(data, "github"), str(data, "portfolio"));
        if (!contact.isBlank()) {
            XWPFParagraph p = doc.createParagraph();
            p.setAlignment(ParagraphAlignment.CENTER);
            XWPFRun r = p.createRun();
            r.setText(contact);
            r.setFontSize(11);
        }
        String summary = stripHtml(str(data, "summary"));
        if (!summary.isBlank()) {
            addContent(doc, summary);
        }
    }

    // ======================== helpers ========================

    private String moduleName(ResumeModuleDataVO module, String defaultName) {
        String n = module.getModuleName();
        return (n != null && !n.isBlank()) ? n : defaultName;
    }

    private String timeRange(Map<String, String> e) {
        return joinNonEmpty(" - ", str(e, "startTime"), str(e, "endTime"));
    }

    private void addSectionTitle(XWPFDocument doc, String title) {
        XWPFParagraph p = doc.createParagraph();
        p.setSpacingBefore(200);
        p.setBorderBottom(Borders.SINGLE);
        XWPFRun r = p.createRun();
        r.setText(title);
        r.setBold(true);
        r.setFontSize(15);
    }

    private void addThreeColEntry(XWPFDocument doc, String time, String center, String right) {
        XWPFParagraph p = doc.createParagraph();
        p.setSpacingBefore(100);
        CTP ctp = p.getCTP();
        CTPPr ctpPr = ctp.isSetPPr() ? ctp.getPPr() : ctp.addNewPPr();
        CTTabs tabs = ctpPr.isSetTabs() ? ctpPr.getTabs() : ctpPr.addNewTabs();
        CTTabStop rightTab = tabs.addNewTab();
        rightTab.setVal(org.openxmlformats.schemas.wordprocessingml.x2006.main.STTabJc.RIGHT);
        rightTab.setPos(java.math.BigInteger.valueOf(8500));
        CTTabStop centerTab = tabs.addNewTab();
        centerTab.setVal(org.openxmlformats.schemas.wordprocessingml.x2006.main.STTabJc.CENTER);
        centerTab.setPos(java.math.BigInteger.valueOf(4500));
        if (time != null && !time.isBlank()) {
            XWPFRun rt = p.createRun();
            rt.setText(time);
            rt.setBold(true);
            rt.setFontSize(13);
            rt.setColor("8B92A0");
        }
        XWPFRun rtab1 = p.createRun();
        rtab1.addTab();
        XWPFRun rc = p.createRun();
        rc.setText(center != null ? center : "");
        rc.setBold(true);
        rc.setFontSize(13);
        XWPFRun rtab2 = p.createRun();
        rtab2.addTab();
        XWPFRun rr = p.createRun();
        rr.setText(right != null ? right : "");
        rr.setBold(true);
        rr.setFontSize(13);
        rr.setColor("5a5f6b");
    }

    private void addContent(XWPFDocument doc, String text) {
        String plain = stripHtml(text);
        if (plain.isBlank()) return;
        for (String line : plain.split("\n")) {
            XWPFParagraph p = doc.createParagraph();
            XWPFRun r = p.createRun();
            r.setText(line);
            r.setFontSize(12);
        }
    }

    private String str(Map<String, String> map, String key) {
        String v = map.get(key);
        return v != null ? v : "";
    }

    private String joinNonEmpty(String sep, String... parts) {
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p != null && !p.isBlank()) {
                if (sb.length() > 0) sb.append(sep);
                sb.append(p);
            }
        }
        return sb.toString();
    }

    private String stripHtml(String text) {
        if (text == null) return "";
        return text.replaceAll("<[^>]+>", "").replace("&nbsp;", " ")
                .replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">").trim();
    }

    private String richOrEsc(String text) {
        if (text == null) return "";
        if (text.contains("<") && text.contains(">")) return text;
        return esc(text);
    }

    private String esc(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\"", "&quot;");
    }

    private String escAttr(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;").replace("\"", "&quot;");
    }

    private byte[] downloadImage(String url) {
        try {
            java.net.URL u = new java.net.URL(url);
            java.net.HttpURLConnection conn = (java.net.HttpURLConnection) u.openConnection();
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(10000);
            conn.setRequestProperty("User-Agent", "ResumeMaker/1.0");
            try (java.io.InputStream is = conn.getInputStream();
                 java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream()) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = is.read(buf)) != -1) bos.write(buf, 0, n);
                return bos.toByteArray();
            }
        } catch (Exception e) {
            log.warn("下载图片失败: url={}, error={}", url, e.getMessage());
            return null;
        }
    }
}
