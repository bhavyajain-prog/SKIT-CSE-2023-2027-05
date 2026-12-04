package com.kronos.service;

import com.kronos.persistence.entity.SubjectEntity;
import com.kronos.persistence.repository.SubjectRepository;
import com.kronos.service.exception.ResourceNotFoundException;
import com.kronos.service.mapper.SubjectMapper;
import com.kronos.web.dto.SubjectDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SubjectService {
    private final SubjectRepository subjectRepository;
    private final SubjectMapper subjectMapper;

    @Transactional(readOnly = true)
    public List<SubjectDto> getAllSubjects() {
        return subjectRepository.findAll().stream()
                .map(subjectMapper::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public SubjectDto getSubjectById(Long id) {
        SubjectEntity entity = subjectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Subject", id));
        return subjectMapper.toDto(entity);
    }

    @Transactional
    public SubjectDto createSubject(SubjectDto dto) {
        SubjectEntity entity = subjectMapper.toEntity(dto);
        SubjectEntity saved = subjectRepository.save(entity);
        return subjectMapper.toDto(saved);
    }

    @Transactional
    public SubjectDto updateSubject(Long id, SubjectDto dto) {
        SubjectEntity existing = subjectRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Subject not found with ID: " + id));

        existing.setSubjectCode(dto.getSubjectCode());
        existing.setSubjectName(dto.getName());
        existing.setWeight(dto.getWeight());
        existing.setSlotDuration(dto.getSlotDuration());
        existing.setSubjectType(dto.getSubjectType());

        return subjectMapper.toDto(subjectRepository.save(existing));
    }

    @Transactional
    public void deleteSubject(Long id) {
        SubjectEntity existing = subjectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Subject", id));
        subjectRepository.delete(existing);
    }

}
