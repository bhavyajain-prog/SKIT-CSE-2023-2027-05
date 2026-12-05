package com.kronos.service.mapper;

import com.kronos.engine.model.ScheduledSession;
import com.kronos.enums.WeekDay;
import com.kronos.persistence.entity.ScheduledSessionEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(config = CentralMapperConfig.class, uses = {SessionMapper.class, RoomMapper.class})
public interface ScheduledSessionMapper {
    @Mapping(target = "weekDay", source = "dayOfWeek", qualifiedByName = "toWeekDay")
    @Mapping(target = "assignedRoom", source = "room")
    ScheduledSession toEngine(ScheduledSessionEntity entity);

    @Mapping(target = "dayOfWeek", source = "weekDay", qualifiedByName = "toDayOfWeek")
    @Mapping(target = "room", source = "assignedRoom")
    @Mapping(target = "job", ignore = true)
    ScheduledSessionEntity toEntity(ScheduledSession session);

    @Named("toWeekDay")
    default WeekDay toWeekDay(int dayOfWeek) {
        if (dayOfWeek < 0 || dayOfWeek >= WeekDay.values().length) {
            throw new IllegalArgumentException("Invalid dayOfWeek: " + dayOfWeek);
        }
        return WeekDay.values()[dayOfWeek];
    }

    @Named("toDayOfWeek")
    default int toDayOfWeek(WeekDay weekDay) {
        if (weekDay == null) {
            throw new IllegalArgumentException("Weekday is required");
        }
        return weekDay.ordinal();
    }
}