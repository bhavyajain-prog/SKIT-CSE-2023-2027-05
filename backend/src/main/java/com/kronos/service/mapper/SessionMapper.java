package com.kronos.service.mapper;

import com.kronos.engine.model.Session;
import com.kronos.persistence.entity.SessionEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class, uses = {BatchMapper.class, FacultyMapper.class, RoomMapper.class})
public interface SessionMapper {
    @Mapping(target = "job", ignore = true)
    SessionEntity toEntity(Session session);

    Session toEngine(SessionEntity entity);
}