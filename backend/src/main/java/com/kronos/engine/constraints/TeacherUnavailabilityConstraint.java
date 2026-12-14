package com.kronos.engine.constraints;

import com.kronos.engine.TimeTableState;
import com.kronos.engine.model.Room;
import com.kronos.engine.model.Session;
import lombok.AllArgsConstructor;

import java.util.Map;
import java.util.Set;
@AllArgsConstructor
public class TeacherUnavailabilityConstraint implements Constraints{
    private final Map<Long, Set<Integer>> unavailableTeachers;

    @Override
    public int evaluate(Session session, Room room, int day, int start, TimeTableState state) {
        long teacherId = session.getTeacher().getId();
        if (unavailableTeachers.containsKey(teacherId)) {
            if (unavailableTeachers.get(teacherId).contains(day)) {
                return -(Integer.MIN_VALUE / 2);
            }
        }
        return 0;
    }
}
