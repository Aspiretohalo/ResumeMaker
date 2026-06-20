package com.busymango.resumemaker.resume.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.busymango.resumemaker.resume.service.ResumeModuleDataService;
import com.busymango.resumemaker.core.exception.BusinessException;
import com.busymango.resumemaker.core.common.ErrorCode;
import com.busymango.resumemaker.resume.common.dto.ResumeModuleDataDTO;
import com.busymango.resumemaker.resume.entity.Resume;
import com.busymango.resumemaker.resume.entity.ResumeModuleData;
import com.busymango.resumemaker.resume.mapper.ResumeMapper;
import com.busymango.resumemaker.resume.mapper.ResumeModuleDataMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ResumeModuleDataServiceImpl implements ResumeModuleDataService {

    private final ResumeMapper resumeMapper;
    private final ResumeModuleDataMapper resumeModuleDataMapper;

    @Override
    @Transactional
    public void saveModuleData(Long resumeId, Long userId, List<ResumeModuleDataDTO> modules) {
        Resume resume = resumeMapper.selectById(resumeId);
        if (resume == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "简历不存在");
        }
        if (!resume.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN_ERROR, "无权修改此简历");
        }

        // Delete existing module data
        LambdaQueryWrapper<ResumeModuleData> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ResumeModuleData::getResumeId, resumeId);
        resumeModuleDataMapper.delete(wrapper);

        // Insert new module data
        if (modules != null) {
            for (int i = 0; i < modules.size(); i++) {
                ResumeModuleDataDTO dto = modules.get(i);
                ResumeModuleData data = new ResumeModuleData();
                data.setResumeId(resumeId);
                data.setModuleType(dto.getModuleType());
                data.setModuleName(dto.getModuleName());
                data.setOrderIndex(dto.getOrderIndex() != null ? dto.getOrderIndex() : i);
                data.setDataJson(dto.getDataJson());
                resumeModuleDataMapper.insert(data);
            }
        }

        // Touch resume updatedAt
        resumeMapper.updateById(resume);
    }

    @Override
    @Transactional
    public ResumeModuleData addModuleData(Long resumeId, Long userId, ResumeModuleDataDTO dto) {
        Resume resume = resumeMapper.selectById(resumeId);
        if (resume == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "简历不存在");
        }
        if (!resume.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN_ERROR, "无权修改此简历");
        }

        ResumeModuleData data = new ResumeModuleData();
        data.setResumeId(resumeId);
        data.setModuleType(dto.getModuleType());
        data.setModuleName(dto.getModuleName());
        data.setOrderIndex(dto.getOrderIndex() != null ? dto.getOrderIndex() : 0);
        data.setDataJson(dto.getDataJson());
        resumeModuleDataMapper.insert(data);

        resumeMapper.updateById(resume);
        return data;
    }

    @Override
    @Transactional
    public void deleteModuleData(Long id, Long userId) {
        ResumeModuleData data = resumeModuleDataMapper.selectById(id);
        if (data == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "模块数据不存在");
        }

        Resume resume = resumeMapper.selectById(data.getResumeId());
        if (resume == null || !resume.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN_ERROR, "无权操作");
        }

        resumeModuleDataMapper.deleteById(id);
    }
}
