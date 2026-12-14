package com.kronos.service.mapper;

import com.kronos.engine.model.Session;
import com.kronos.persistence.entity.SessionEntity;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = {BatchMapper.class, FacultyMapper.class, RoomMapper.class})
public interface SessionMapper {
    SessionEntity toEntity(Session session);

    Session toEngine(SessionEntity entity);
}