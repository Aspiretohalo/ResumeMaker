package com.busymango.resumemaker.resume.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.busymango.resumemaker.core.annotation.PublicApi;
import com.busymango.resumemaker.core.common.BaseResponse;
import com.busymango.resumemaker.core.common.ResultUtils;
import com.busymango.resumemaker.core.common.UserContext;
import com.busymango.resumemaker.resume.common.dto.TemplateDTO;
import com.busymango.resumemaker.resume.common.dto.TemplateModuleDTO;
import com.busymango.resumemaker.resume.common.dto.TemplateVO;
import com.busymango.resumemaker.resume.entity.ResumeTemplate;
import com.busymango.resumemaker.resume.service.TemplateModuleService;
import com.busymango.resumemaker.resume.service.TemplateService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/template")
@RequiredArgsConstructor
public class TemplateController {

    private final TemplateService templateService;
    private final TemplateModuleService templateModuleService;

    @PostMapping
    public BaseResponse<Long> createTemplate(@Valid @RequestBody TemplateDTO dto) {
        return ResultUtils.success(templateService.createTemplate(UserContext.getUserId(), dto));
    }

    @PublicApi
    @GetMapping("/list")
    public BaseResponse<IPage<ResumeTemplate>> getTemplateList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer isSystem) {
        return ResultUtils.success(templateService.getTemplateList(page, size, keyword, isSystem));
    }

    @GetMapping("/{id}")
    public BaseResponse<TemplateVO> getTemplateDetail(@PathVariable Long id) {
        return ResultUtils.success(templateService.getTemplateDetail(id));
    }

    @PutMapping("/{id}")
    public BaseResponse<Void> updateTemplate(@PathVariable Long id, @Valid @RequestBody TemplateDTO dto) {
        templateService.updateTemplate(id, UserContext.getUserId(), dto);
        return ResultUtils.success(null);
    }

    @DeleteMapping("/{id}")
    public BaseResponse<Void> deleteTemplate(@PathVariable Long id) {
        templateService.deleteTemplate(id, UserContext.getUserId());
        return ResultUtils.success(null);
    }

    @PostMapping("/{id}/module")
    public BaseResponse<Long> addModule(@PathVariable Long id, @Valid @RequestBody TemplateModuleDTO dto) {
        return ResultUtils.success(templateModuleService.addModule(id, dto));
    }

    @PutMapping("/module/{id}")
    public BaseResponse<Void> updateModule(@PathVariable Long id, @Valid @RequestBody TemplateModuleDTO dto) {
        templateModuleService.updateModule(id, dto);
        return ResultUtils.success(null);
    }

    @DeleteMapping("/module/{id}")
    public BaseResponse<Void> deleteModule(@PathVariable Long id) {
        templateModuleService.deleteModule(id);
        return ResultUtils.success(null);
    }

    @PutMapping("/{id}/module/sort")
    public BaseResponse<Void> sortModules(@PathVariable Long id, @RequestBody List<Long> moduleIds) {
        templateModuleService.sortModules(id, moduleIds);
        return ResultUtils.success(null);
    }
}
