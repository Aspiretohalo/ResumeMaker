package com.busymango.resumemaker.resume.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.busymango.resumemaker.resume.common.dto.ResumeCreateDTO;
import com.busymango.resumemaker.resume.common.dto.ResumeUpdateDTO;
import com.busymango.resumemaker.resume.common.dto.ResumeVO;

public interface ResumeService {

    Long createResume(Long userId, ResumeCreateDTO dto);

    IPage<ResumeVO> getResumeList(Long userId, Integer page, Integer size);

    ResumeVO getResumeDetail(Long id, Long userId);

    void updateResume(Long id, Long userId, ResumeUpdateDTO dto);

    void deleteResume(Long id, Long userId);

    Long copyResume(Long id, Long userId);

    Long toTemplate(Long id, Long userId);
}
