package com.kronos.engine.algorithm;

import com.kronos.engine.TimeTableState;
import com.kronos.engine.model.ScheduledResult;
import com.kronos.engine.model.ScheduledSession;
import com.kronos.engine.model.Session;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public abstract class AbstractPlacementAlgo implements Algo{
    protected final List<Session> sessions;
    protected final List<ScheduledSession> lockedSessions;

    public AbstractPlacementAlgo(List<Session> sessions, List<ScheduledSession> lockedSessions) {
        this.sessions = sessions != null ? sessions : new ArrayList<>();
        this.lockedSessions = lockedSessions != null ? lockedSessions : new ArrayList<>();
    }

    protected final void initializeLockedSessions(TimeTableState state) {
        for (ScheduledSession lockedSession : lockedSessions) {
            if (lockedSession == null || lockedSession.getSession() == null || lockedSession.getWeekDay() == null) {
                throw new IllegalArgumentException("Locked sessions must include a session and weekday");
            }
            Session session = lockedSession.getSession();
            int day = lockedSession.getWeekDay().ordinal();
            int start = lockedSession.getStartSlot();
            if (!state.canPlace(session, lockedSession.getAssignedRoom(), day, start)) {
                throw new IllegalArgumentException("Locked session cannot be placed in the timetable");
            }
            state.placeSession(session, lockedSession.getAssignedRoom(), day, start, session.getSlotDuration());
        }
    }

    @Override
    public final ScheduledResult generateTimeTable() {
        sortSessionsByDifficulty();

        List<ScheduledSession> scheduledSessions = new ArrayList<>();
        List<Session> unscheduledSessions = new ArrayList<>();
        Set<Long> lockedSessionIds = new HashSet<>();
        for (ScheduledSession lockedSession : lockedSessions) {
            lockedSessionIds.add(lockedSession.getSession().getId());
            scheduledSessions.add(lockedSession);
        }

        for (Session session : sessions) {
            if (lockedSessionIds.contains(session.getId())) continue;
            boolean isPlaced = attemptPlacing(session, scheduledSessions);
            if (!isPlaced) {
                unscheduledSessions.add(session);
            }
        }

        return ScheduledResult.builder()
                .sessions(scheduledSessions)
                .unscheduledSessions(unscheduledSessions)
                .build();
    }

    protected abstract void sortSessionsByDifficulty();
    protected abstract boolean attemptPlacing(Session session, List<ScheduledSession> scheduledSessions);

}
