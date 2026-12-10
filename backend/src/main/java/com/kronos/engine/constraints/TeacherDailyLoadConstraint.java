package com.kronos.engine.constraints;

import com.kronos.engine.TimeTableState;
import com.kronos.engine.model.Room;
import com.kronos.engine.model.Session;
import lombok.AllArgsConstructor;

@AllArgsConstructor
public class TeacherDailyLoadConstraint implements Constraints {
    private final int maxHoursPerDay;
    private final int penaltyPerHour;

    @Override
    public int evaluate(Session session, Room room, int day, int start, TimeTableState state) {
        long teacherId = session.getTeacher().getId();
        int currentHours = state.getTeacherHoursOnDay(teacherId, day);
        int proposedHours = currentHours + session.getSlotDuration();
        if (proposedHours > maxHoursPerDay) {
            int diff = proposedHours - maxHoursPerDay;
            return -(diff * penaltyPerHour);
        }
        return 0;
    }
}
