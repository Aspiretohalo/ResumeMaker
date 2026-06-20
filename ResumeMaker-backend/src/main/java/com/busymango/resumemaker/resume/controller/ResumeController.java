package com.busymango.resumemaker.resume.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.busymango.resumemaker.core.common.BaseResponse;
import com.busymango.resumemaker.core.common.ResultUtils;
import com.busymango.resumemaker.core.common.UserContext;
import com.busymango.resumemaker.resume.common.dto.ResumeCreateDTO;
import com.busymango.resumemaker.resume.common.dto.ResumeModuleDataDTO;
import com.busymango.resumemaker.resume.common.dto.ResumeUpdateDTO;
import com.busymango.resumemaker.resume.common.dto.ResumeVO;
import com.busymango.resumemaker.resume.entity.ResumeModuleData;
import com.busymango.resumemaker.resume.service.ResumeModuleDataService;
import com.busymango.resumemaker.resume.service.ResumeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/resume")
@RequiredArgsConstructor
public class ResumeController {

    private final ResumeService resumeService;
    private final ResumeModuleDataService resumeModuleDataService;

    @PostMapping
    public BaseResponse<Long> createResume(@Valid @RequestBody ResumeCreateDTO dto) {
        return ResultUtils.success(resumeService.createResume(UserContext.getUserId(), dto));
    }

    @GetMapping("/list")
    public BaseResponse<IPage<ResumeVO>> getResumeList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        return ResultUtils.success(resumeService.getResumeList(UserContext.getUserId(), page, size));
    }

    @GetMapping("/{id}")
    public BaseResponse<ResumeVO> getResumeDetail(@PathVariable Long id) {
        return ResultUtils.success(resumeService.getResumeDetail(id, UserContext.getUserId()));
    }

    @PutMapping("/{id}")
    public BaseResponse<Void> updateResume(@PathVariable Long id, @RequestBody ResumeUpdateDTO dto) {
        resumeService.updateResume(id, UserContext.getUserId(), dto);
        return ResultUtils.success(null);
    }

    @DeleteMapping("/{id}")
    public BaseResponse<Void> deleteResume(@PathVariable Long id) {
        resumeService.deleteResume(id, UserContext.getUserId());
        return ResultUtils.success(null);
    }

    @PostMapping("/{id}/copy")
    public BaseResponse<Long> copyResume(@PathVariable Long id) {
        return ResultUtils.success(resumeService.copyResume(id, UserContext.getUserId()));
    }

    @PostMapping("/{id}/to-template")
    public BaseResponse<Long> toTemplate(@PathVariable Long id) {
        return ResultUtils.success(resumeService.toTemplate(id, UserContext.getUserId()));
    }

    @PutMapping("/{id}/modules")
    public BaseResponse<Void> saveModuleData(@PathVariable Long id, @RequestBody List<ResumeModuleDataDTO> modules) {
        resumeModuleDataService.saveModuleData(id, UserContext.getUserId(), modules);
        return ResultUtils.success(null);
    }

    @PostMapping("/{id}/module/add")
    public BaseResponse<ResumeModuleData> addModuleData(@PathVariable Long id, @RequestBody ResumeModuleDataDTO dto) {
        return ResultUtils.success(resumeModuleDataService.addModuleData(id, UserContext.getUserId(), dto));
    }

    @DeleteMapping("/module/{id}")
    public BaseResponse<Void> deleteModuleData(@PathVariable Long id) {
        resumeModuleDataService.deleteModuleData(id, UserContext.getUserId());
        return ResultUtils.success(null);
    }
}
