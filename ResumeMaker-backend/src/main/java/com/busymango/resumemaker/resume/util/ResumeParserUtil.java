package com.busymango.resumemaker.resume.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
public class ResumeParserUtil {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    private static final List<String> SECTION_HEADERS = List.of(
            "基本信息", "个人信息", "联系方式",
            "工作经历", "工作经验",
            "项目经历", "项目经验",
            "教育经历", "教育背景",
            "个人技能", "专业技能", "技能特长",
            "自我评价", "个人简介", "个人总结"
    );

    public static String parse(String text) {
        try {
            Map<String, Object> result = new LinkedHashMap<>();
            Map<String, String> sections = splitSections(text);

            // Parse basic info
            String basicInfoText = sections.getOrDefault("基本信息",
                    sections.getOrDefault("个人信息",
                            sections.getOrDefault("联系方式", "")));
            if (basicInfoText.isEmpty()) {
                // Try to extract from the text before first section header
                basicInfoText = sections.getOrDefault("_header", "");
            }
            result.put("basicInfo", parseBasicInfo(basicInfoText));

            // Parse work experience
            String workText = sections.getOrDefault("工作经历",
                    sections.getOrDefault("工作经验", ""));
            result.put("workExperience", parseExperienceList(workText));

            // Parse project experience
            String projectText = sections.getOrDefault("项目经历",
                    sections.getOrDefault("项目经验", ""));
            result.put("projectExperience", parseExperienceList(projectText));

            // Parse education
            String eduText = sections.getOrDefault("教育经历",
                    sections.getOrDefault("教育背景", ""));
            result.put("education", parseEducation(eduText));

            // Parse skills
            String skillText = sections.getOrDefault("个人技能",
                    sections.getOrDefault("专业技能",
                            sections.getOrDefault("技能特长", "")));
            result.put("skills", parseSkills(skillText));

            // Parse self evaluation
            String evalText = sections.getOrDefault("自我评价",
                    sections.getOrDefault("个人简介",
                            sections.getOrDefault("个人总结", "")));
            result.put("selfEvaluation", evalText.trim());

            return objectMapper.writeValueAsString(result);
        } catch (Exception e) {
            log.error("解析简历文本失败", e);
            return "{}";
        }
    }

    private static Map<String, String> splitSections(String text) {
        Map<String, String> sections = new LinkedHashMap<>();
        String[] lines = text.split("\n");

        String currentSection = "_header";
        StringBuilder sb = new StringBuilder();

        for (String line : lines) {
            String trimmed = line.trim();
            String matchedHeader = null;
            for (String header : SECTION_HEADERS) {
                if (trimmed.startsWith(header) || trimmed.equals(header)) {
                    matchedHeader = header;
                    break;
                }
            }

            if (matchedHeader != null) {
                sections.put(currentSection, sb.toString());
                currentSection = matchedHeader;
                sb = new StringBuilder();
                // Add remaining text on the same line after the header
                String remaining = trimmed.substring(matchedHeader.length()).trim();
                if (remaining.startsWith(":") || remaining.startsWith("：")) {
                    remaining = remaining.substring(1).trim();
                }
                if (!remaining.isEmpty()) {
                    sb.append(remaining).append("\n");
                }
            } else {
                sb.append(line).append("\n");
            }
        }
        sections.put(currentSection, sb.toString());

        return sections;
    }

    private static Map<String, String> parseBasicInfo(String text) {
        Map<String, String> info = new LinkedHashMap<>();
        String[] lines = text.split("\n");

        for (String line : lines) {
            line = line.trim();
            if (line.isEmpty()) continue;

            extractField(info, line, "姓名", "name");
            extractField(info, line, "电话", "phone");
            extractField(info, line, "手机", "phone");
            extractField(info, line, "邮箱", "email");
            extractField(info, line, "邮件", "email");
            extractField(info, line, "年龄", "age");
            extractField(info, line, "性别", "gender");
            extractField(info, line, "地址", "address");
            extractField(info, line, "所在地", "address");

            // Try to extract email by pattern
            if (!info.containsKey("email")) {
                Matcher emailMatcher = Pattern.compile("[\\w.-]+@[\\w.-]+\\.[a-zA-Z]{2,}").matcher(line);
                if (emailMatcher.find()) {
                    info.put("email", emailMatcher.group());
                }
            }

            // Try to extract phone by pattern
            if (!info.containsKey("phone")) {
                Matcher phoneMatcher = Pattern.compile("1[3-9]\\d{9}").matcher(line);
                if (phoneMatcher.find()) {
                    info.put("phone", phoneMatcher.group());
                }
            }
        }

        return info;
    }

    private static void extractField(Map<String, String> info, String line, String label, String key) {
        if (info.containsKey(key)) return;
        if (line.contains(label)) {
            String value = line.substring(line.indexOf(label) + label.length()).trim();
            if (value.startsWith(":") || value.startsWith("：")) {
                value = value.substring(1).trim();
            }
            if (!value.isEmpty()) {
                info.put(key, value);
            }
        }
    }

    private static List<Map<String, String>> parseExperienceList(String text) {
        List<Map<String, String>> list = new ArrayList<>();
        if (text.trim().isEmpty()) return list;

        // Split by date patterns like 2020.01-2021.12 or 2020/01-2021/12
        String[] blocks = text.split("(?=\\d{4}[./年-])");
        for (String block : blocks) {
            block = block.trim();
            if (block.isEmpty()) continue;

            Map<String, String> item = new LinkedHashMap<>();
            String[] lines = block.split("\n");
            if (lines.length > 0) {
                item.put("title", lines[0].trim());
            }
            if (lines.length > 1) {
                StringBuilder desc = new StringBuilder();
                for (int i = 1; i < lines.length; i++) {
                    String l = lines[i].trim();
                    if (!l.isEmpty()) {
                        desc.append(l).append("\n");
                    }
                }
                item.put("description", desc.toString().trim());
            }
            if (!item.isEmpty()) {
                list.add(item);
            }
        }

        return list;
    }

    private static List<Map<String, String>> parseEducation(String text) {
        List<Map<String, String>> list = new ArrayList<>();
        if (text.trim().isEmpty()) return list;

        String[] blocks = text.split("(?=\\d{4}[./年-])");
        for (String block : blocks) {
            block = block.trim();
            if (block.isEmpty()) continue;

            Map<String, String> item = new LinkedHashMap<>();
            String[] lines = block.split("\n");
            if (lines.length > 0) {
                item.put("info", lines[0].trim());
            }
            if (lines.length > 1) {
                item.put("detail", lines[1].trim());
            }
            if (!item.isEmpty()) {
                list.add(item);
            }
        }

        return list;
    }

    private static List<String> parseSkills(String text) {
        List<String> skills = new ArrayList<>();
        if (text.trim().isEmpty()) return skills;

        String[] lines = text.split("\n");
        for (String line : lines) {
            line = line.trim();
            if (line.isEmpty()) continue;
            // Split by common delimiters
            String[] parts = line.split("[,，;；、]");
            for (String part : parts) {
                part = part.trim().replaceAll("^[\\-•·\\*\\d+\\.]+\\s*", "");
                if (!part.isEmpty()) {
                    skills.add(part);
                }
            }
        }

        return skills;
    }
}
