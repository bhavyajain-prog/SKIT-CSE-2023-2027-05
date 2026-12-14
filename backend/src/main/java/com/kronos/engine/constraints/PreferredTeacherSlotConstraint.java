package com.kronos.engine.constraints;

import com.kronos.engine.TimeTableState;
import com.kronos.engine.model.Room;
import com.kronos.engine.model.Session;
import lombok.AllArgsConstructor;

@AllArgsConstructor
public class PreferredTeacherSlotConstraint implements Constraints{
    private final long classTeacherId;
    private final long targetBatchId;
    private final int rewardScore;
    private final int preferredSlot;

    @Override
    public int evaluate(Session session, Room room, int day, int start, TimeTableState state) {
        if (session.getTeacher().getId() == classTeacherId &&
                session.getBatch().getId() == targetBatchId) {
            if (start == preferredSlot) return rewardScore;
            else return -(rewardScore / 2);
        }
        return 0;
    }
}

