package com.kronos.service;

import com.kronos.enums.SubjectType;
import com.kronos.persistence.entity.SubjectEntity;
import com.kronos.persistence.repository.SubjectRepository;
import com.kronos.service.exception.ResourceNotFoundException;
import com.kronos.service.mapper.SubjectMapper;
import com.kronos.web.dto.SubjectDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SubjectServiceTest {

    @Mock
    private SubjectRepository subjectRepository;
    @Mock
    private SubjectMapper subjectMapper;

    @InjectMocks
    private SubjectService service;

    @Test
    void getAllMapsEverySubject() {
        SubjectEntity entity = new SubjectEntity();
        SubjectDto mapped = new SubjectDto();
        when(subjectRepository.findAll()).thenReturn(List.of(entity));
        when(subjectMapper.toDto(entity)).thenReturn(mapped);

        assertThat(service.getAllSubjects()).containsExactly(mapped);
    }

    @Test
    void getUnknownSubjectIs404() {
        when(subjectRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getSubjectById(9L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createSavesTheMappedEntity() {
        SubjectDto dto = new SubjectDto();
        SubjectEntity entity = new SubjectEntity();
        SubjectDto saved = new SubjectDto();
        when(subjectMapper.toEntity(dto)).thenReturn(entity);
        when(subjectRepository.save(entity)).thenReturn(entity);
        when(subjectMapper.toDto(entity)).thenReturn(saved);

        assertThat(service.createSubject(dto)).isSameAs(saved);
    }

    @Test
    void updateCopiesEveryField() {
        SubjectEntity existing = new SubjectEntity();
        SubjectDto dto = new SubjectDto();
        dto.setSubjectCode("MA101");
        dto.setName("Maths");
        dto.setWeight(3);
        dto.setSlotDuration(2);
        dto.setSubjectType(SubjectType.LAB);
        when(subjectRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(subjectRepository.save(existing)).thenReturn(existing);

        service.updateSubject(1L, dto);

        assertThat(existing.getSubjectCode()).isEqualTo("MA101");
        assertThat(existing.getSubjectName()).isEqualTo("Maths");
        assertThat(existing.getWeight()).isEqualTo(3);
        assertThat(existing.getSlotDuration()).isEqualTo(2);
        assertThat(existing.getSubjectType()).isEqualTo(SubjectType.LAB);
    }

    @Test
    void updateUnknownSubjectIs404() {
        when(subjectRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateSubject(1L, new SubjectDto()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteUnknownSubjectIs404AndDeletesNothing() {
        when(subjectRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteSubject(1L)).isInstanceOf(ResourceNotFoundException.class);
        verify(subjectRepository, never()).delete(any());
    }

    @Test
    void deleteRemovesTheSubject() {
        SubjectEntity existing = new SubjectEntity();
        when(subjectRepository.findById(1L)).thenReturn(Optional.of(existing));

        service.deleteSubject(1L);

        verify(subjectRepository).delete(existing);
    }
}
