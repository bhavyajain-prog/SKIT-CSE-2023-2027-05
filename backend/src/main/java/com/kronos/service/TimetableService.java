package com.kronos.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kronos.engine.SessionGenerator;
import com.kronos.engine.algorithm.Algo;
import com.kronos.engine.algorithm.HeuristicPlacementAlgo;
import com.kronos.engine.model.ScheduledResult;
import com.kronos.engine.model.ScheduledSession;
import com.kronos.engine.model.Session;
import com.kronos.engine.model.TimetablePreferences;
import com.kronos.persistence.entity.ScheduledSessionEntity;
import com.kronos.persistence.entity.SessionEntity;
import com.kronos.persistence.entity.TimetableJobEntity;
import com.kronos.persistence.repository.*;
import com.kronos.service.mapper.BatchMapper;
import com.kronos.service.mapper.FacultyMapper;
import com.kronos.service.mapper.RoomMapper;
import com.kronos.service.mapper.ScheduledSessionMapper;
import com.kronos.service.mapper.SessionMapper;
import com.kronos.service.mapper.TimetablePreferencesMapper;
import com.kronos.web.dto.PreferencesPayloadDto;
import com.kronos.web.dto.TimetableJobRequestDto;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@AllArgsConstructor
@Slf4j
public class TimetableService {
    private final TeacherRepository teacherRepository;
    private final FacultyMapper teacherMapper;
    private final BatchRepository batchRepository;
    private final BatchMapper batchMapper;
    private final RoomRepository roomRepository;
    private final RoomMapper roomMapper;
    private final TimetablePreferencesMapper timetablePreferencesMapper;
    private final TimetableJobRepository timetableJobRepository;
    private final SessionMapper sessionMapper;
    private final ScheduledSessionMapper scheduledSessionMapper;
    private final SessionRepository sessionRepository;
    private final ScheduledSessionRepository scheduledSessionRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    public Long generateTimetable(TimetableJobRequestDto request) {
        TimetableJobEntity job = createPendingJob(request);
        try {
            var teachers = teacherRepository.findAll().stream().map(teacherMapper::toEngine).toList();
            var batches = batchRepository.findAll().stream().map(batchMapper::toEngine).toList();
            var rooms = new ArrayList<>(roomRepository.findAll().stream().map(roomMapper::toEngine).toList());

            TimetablePreferences preferences = timetablePreferencesMapper.toEngine(request.getPreferences());
            SessionGenerator generator = new SessionGenerator(teachers, batches, rooms, preferences);
            var generatedSessions = generator.generateAllSessions();
            preferences.setPreLockedSessions(resolvePreLockedSessions(request.getPreferences(), generatedSessions, rooms));

            Algo algo = new HeuristicPlacementAlgo(generatedSessions, preferences.getPreLockedSessions(), rooms, request.getWeekDays(), request.getMaxSlots(), request.getLunchStart(), List.of());

            ScheduledResult result = algo.generateTimeTable();

            saveResults(job, result);
            job.setStatus("COMPLETED");
            timetableJobRepository.save(job);
            return job.getId();
        } catch (Exception e) {
            log.error("Algorithm failed for Job ID: {}", job.getId(), e);
            job.setStatus("FAILED");
            timetableJobRepository.save(job);
            throw new RuntimeException("Timetable generation failed", e);
        }
    }

    private TimetableJobEntity createPendingJob(TimetableJobRequestDto request) {
        TimetableJobEntity job = new TimetableJobEntity();
        job.setName(request.getJobName());
        job.setStatus("PROCESSING");
        try {
            job.setPreferences(objectMapper.writeValueAsString(request.getPreferences()));
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Could not serialize timetable preferences", e);
        }
        return timetableJobRepository.save(job);
    }

    private List<ScheduledSession> resolvePreLockedSessions(PreferencesPayloadDto dto, List<Session> sessions, List<com.kronos.engine.model.Room> rooms) {
        List<ScheduledSession> lockedSessions = new ArrayList<>();
        Set<Long> lockedSessionIds = new HashSet<>();
        if (dto.getPreLockedSessions() == null) {
            return lockedSessions;
        }

        for (PreferencesPayloadDto.PreLockedSessionDto lockedDto : dto.getPreLockedSessions()) {
            if (lockedDto.getTeacherId() == null || lockedDto.getBatchId() == null || lockedDto.getSubjectId() == null || lockedDto.getRoomId() == null || lockedDto.getSlotDuration() <= 0) {
                throw new IllegalArgumentException("Locked sessions must include teacher, batch, subject, room, and a positive duration");
            }

            ScheduledSession lockCoordinates = timetablePreferencesMapper.toEngineSession(lockedDto);
            Session session = sessions.stream()
                    .filter(candidate -> !lockedSessionIds.contains(candidate.getId()))
                    .filter(candidate -> candidate.getTeacher().getId() == lockedDto.getTeacherId())
                    .filter(candidate -> candidate.getBatch().getId() == lockedDto.getBatchId())
                    .filter(candidate -> candidate.getSubject().getId() == lockedDto.getSubjectId())
                    .filter(candidate -> candidate.getSlotDuration() == lockedDto.getSlotDuration())
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("No generated session matches a locked-session request"));
            com.kronos.engine.model.Room room = rooms.stream()
                    .filter(candidate -> candidate.getId() == lockedDto.getRoomId())
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Room not found with ID: " + lockedDto.getRoomId()));

            lockedSessionIds.add(session.getId());
            lockedSessions.add(ScheduledSession.builder()
                    .session(session)
                    .weekDay(lockCoordinates.getWeekDay())
                    .startSlot(lockCoordinates.getStartSlot())
                    .assignedRoom(room)
                    .build());
        }
        return lockedSessions;
    }

    private void saveResults(TimetableJobEntity job, ScheduledResult result) {
        List<SessionEntity> allSessionsToSave = new ArrayList<>();
        List<SessionEntity> remainingSessionsToSave = new ArrayList<>();
        List<ScheduledSessionEntity> allScheduledSessionsToSave = new ArrayList<>();

        // Unsuccessful sessions
        for (var unscheduled : result.getUnscheduledSessions()) {
            SessionEntity sessionEntity = sessionMapper.toEntity(unscheduled);
            sessionEntity.setJob(job);
            allSessionsToSave.add(sessionEntity);
            remainingSessionsToSave.add(sessionEntity);
        }

        // Successful sessions
        for (var scheduled : result.getSessions()) {
            SessionEntity sessionEntity = sessionMapper.toEntity(scheduled.getSession());
            sessionEntity.setJob(job);
            allSessionsToSave.add(sessionEntity);

            ScheduledSessionEntity scheduledSessionEntity = scheduledSessionMapper.toEntity(scheduled);
            scheduledSessionEntity.setJob(job);
            scheduledSessionEntity.setSession(sessionEntity);
            allScheduledSessionsToSave.add(scheduledSessionEntity);
        }

        sessionRepository.saveAll(allSessionsToSave);
        scheduledSessionRepository.saveAll(allScheduledSessionsToSave);

        job.setGeneratedSessions(allScheduledSessionsToSave);
        job.setRemainingSessions(remainingSessionsToSave);
    }

}
