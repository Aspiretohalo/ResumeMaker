package com.busymango.resumemaker.resume.controller;

import com.busymango.resumemaker.core.common.BaseResponse;
import com.busymango.resumemaker.core.common.ResultUtils;
import com.busymango.resumemaker.core.common.UserContext;
import com.busymango.resumemaker.resume.entity.ResumeParseTask;
import com.busymango.resumemaker.resume.service.ResumeParseService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/parse")
@RequiredArgsConstructor
public class ParseController {

    private final ResumeParseService resumeParseService;

    @PostMapping("/upload")
    public BaseResponse<ResumeParseTask> uploadAndParse(@RequestParam("file") MultipartFile file) {
        return ResultUtils.success(resumeParseService.uploadAndParse(UserContext.getUserId(), file));
    }

    @GetMapping("/{id}")
    public BaseResponse<ResumeParseTask> getParseResult(@PathVariable Long id) {
        return ResultUtils.success(resumeParseService.getParseResult(id, UserContext.getUserId()));
    }

    @PostMapping("/{id}/import")
    public BaseResponse<Long> importParseResult(@PathVariable Long id, @RequestParam Long templateId) {
        return ResultUtils.success(resumeParseService.importParseResult(id, templateId, UserContext.getUserId()));
    }
}
