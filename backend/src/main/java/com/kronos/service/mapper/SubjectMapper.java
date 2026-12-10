package com.kronos.service.mapper;

import com.kronos.engine.model.Subject;
import com.kronos.persistence.entity.SubjectEntity;
import com.kronos.web.dto.SubjectDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class)
public interface SubjectMapper {
    // 1. DB <-> Engine POJO (Used by your TimetableService / Engine)
    @Mapping(target = "name", source = "subjectName")
    Subject toEngine(SubjectEntity entity);

    @Mapping(target = "subjectName", source = "name")
    SubjectEntity toEntity(Subject pojo);

    // 2. DB <-> Web DTO (Used by your SubjectService / REST Controller)
    @Mapping(target = "name", source = "subjectName")
    SubjectDto toDto(SubjectEntity entity);

    @Mapping(target = "subjectName", source = "name")
    SubjectEntity toEntity(SubjectDto dto);
}
