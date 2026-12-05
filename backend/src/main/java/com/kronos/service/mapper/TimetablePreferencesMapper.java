package com.kronos.service.mapper;

import com.kronos.engine.model.ScheduledSession;
import com.kronos.engine.model.TimetablePreferences;
import com.kronos.web.dto.PreferencesPayloadDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

@Mapper(config = CentralMapperConfig.class)

public abstract class TimetablePreferencesMapper {
    protected CommonMapperUtil commonMapperUtil;

    @Autowired
    public void setCommonMapperUtil(CommonMapperUtil commonMapperUtil) {
        this.commonMapperUtil = commonMapperUtil;
    }

    @Mapping(target = "preLockedSessions", ignore = true)
    public abstract TimetablePreferences toEngine(PreferencesPayloadDto dto);

    @Mapping(target = "preLockedSessions", source = "preLockedSessions", qualifiedByName = "toDtoSessions")
    public abstract PreferencesPayloadDto toDto(TimetablePreferences preferences);

    @Named("toDtoSessions")
    protected List<PreferencesPayloadDto.PreLockedSessionDto> toDtoSessions(List<ScheduledSession> sessions) {
        if (sessions == null) {
            return null;
        }
        return sessions.stream().map(this::toDtoSession).toList();
    }

    public ScheduledSession toEngineSession(PreferencesPayloadDto.PreLockedSessionDto dto) {
        if (dto == null) {
            return null;
        }
        return ScheduledSession.builder().session(null) // Session will be built from IDs by caller
                .weekDay(commonMapperUtil.safeGetWeekDay(dto.getDayOfWeek())).startSlot(dto.getStartSlot()).assignedRoom(null) // Room ID only, resolved by caller
                .build();
    }

    protected PreferencesPayloadDto.PreLockedSessionDto toDtoSession(ScheduledSession session) {
        if (session == null) {
            return null;
        }
        return new PreferencesPayloadDto.PreLockedSessionDto(session.getSession() != null ? session.getSession().getTeacher().getId() : null, session.getSession() != null ? session.getSession().getBatch().getId() : null, session.getSession() != null ? session.getSession().getSubject().getId() : null, session.getAssignedRoom() != null ? session.getAssignedRoom().getId() : null, session.getWeekDay().ordinal(), session.getStartSlot(), session.getSession() != null ? session.getSession().getSlotDuration() : 0);
    }
}
