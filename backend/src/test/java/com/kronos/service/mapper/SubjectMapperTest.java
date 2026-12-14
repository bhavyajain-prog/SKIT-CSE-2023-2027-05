package com.kronos.service.mapper;

import com.kronos.engine.model.Subject;
import com.kronos.enums.SubjectType;
import com.kronos.persistence.entity.SubjectEntity;
import com.kronos.web.dto.SubjectDto;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SubjectMapperTest {

    private final SubjectMapper mapper = new SubjectMapperImpl();

    @Test
    void mapsSubjectNameForDtoAndEngineModels() {
        SubjectEntity entity = SubjectEntity.builder()
                .subjectCode("CS101")
                .subjectName("Computer Science")
                .weight(3)
                .slotDuration(2)
                .subjectType(SubjectType.values()[0])
                .build();
        entity.setId(7L);

        SubjectDto dto = mapper.toDto(entity);
        Subject engineSubject = mapper.toEngine(entity);

        assertThat(dto.getName()).isEqualTo("Computer Science");
        assertThat(dto.getSubjectCode()).isEqualTo("CS101");
        assertThat(engineSubject.getName()).isEqualTo("Computer Science");
        assertThat(engineSubject.getSubjectCode()).isEqualTo("CS101");
    }

    @Test
    void mapsDtoAndEngineNamesToEntity() {
        SubjectDto dto = new SubjectDto();
        dto.setSubjectCode("CS101");
        dto.setName("Computer Science");
        Subject engineSubject = Subject.builder().subjectCode("CS101").name("Computer Science").build();

        assertThat(mapper.toEntity(dto).getSubjectName()).isEqualTo("Computer Science");
        assertThat(mapper.toEntity(dto).getSubjectCode()).isEqualTo("CS101");
        assertThat(mapper.toEntity(engineSubject).getSubjectName()).isEqualTo("Computer Science");
        assertThat(mapper.toEntity(engineSubject).getSubjectCode()).isEqualTo("CS101");
    }
}