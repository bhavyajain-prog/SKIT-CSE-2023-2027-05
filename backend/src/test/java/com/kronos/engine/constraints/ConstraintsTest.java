package com.kronos.engine.constraints;

import com.kronos.engine.TimeTableState;
import com.kronos.engine.algorithm.ConstraintPropagationAlgo;
import com.kronos.engine.algorithm.HeuristicPlacementAlgo;
import com.kronos.engine.model.Batch;
import com.kronos.engine.model.Room;
import com.kronos.engine.model.ScheduledResult;
import com.kronos.engine.model.Session;
import com.kronos.engine.model.Subject;
import com.kronos.engine.model.Teacher;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ConstraintsTest {

    @Test
    void teacherUnavailabilityPreventsHeuristicPlacement() {
        Batch batch = batch(1, 20);
        Teacher teacher = teacher(1);
        Session session = session(1, teacher, batch, subject(1), 1);
        TeacherUnavailabilityConstraint constraint = new TeacherUnavailabilityConstraint(Map.of(1L, Set.of(0)));
        HeuristicPlacementAlgo algo = new HeuristicPlacementAlgo(
                new ArrayList<>(List.of(session)), List.of(), new ArrayList<>(List.of(room(1, 30))),
                1, 2, 99, List.of(constraint));

        ScheduledResult result = algo.generateTimeTable();

        assertThat(result.getSessions()).isEmpty();
        assertThat(result.getUnscheduledSessions()).containsExactly(session);
    }

    @Test
    void teacherUnavailabilityPreventsConstraintPropagationPlacement() {
        Session session = session(1, teacher(1), batch(1, 20), subject(1), 1);
        TeacherUnavailabilityConstraint constraint = new TeacherUnavailabilityConstraint(Map.of(1L, Set.of(0)));
        ConstraintPropagationAlgo algo = new ConstraintPropagationAlgo(
                new ArrayList<>(List.of(session)), List.of(), List.of(room(1, 30)),
                1, 2, 99, List.of(constraint));

        ScheduledResult result = algo.generateTimeTable();

        assertThat(result.getSessions()).isEmpty();
        assertThat(result.getUnscheduledSessions()).containsExactly(session);
    }

    @Test
    void teacherDailyLoadPenalizesExceedingConfiguredLimit() {
        TimeTableState state = new TimeTableState(2, 4, 99);
        Teacher teacher = teacher(1);
        state.placeSession(session(1, teacher, batch(1, 20), subject(1), 2), room(1, 30), 0, 0, 2);
        Session candidate = session(2, teacher, batch(2, 20), subject(2), 1);

        int score = new TeacherDailyLoadConstraint(2, 3).evaluate(candidate, room(2, 30), 0, 2, state);

        assertThat(score).isEqualTo(-3);
    }

    @Test
    void subjectSpacingPenalizesRepeatingSubjectForBatchOnSameDay() {
        TimeTableState state = new TimeTableState(2, 4, 99);
        Batch batch = batch(1, 20);
        Subject subject = subject(1);
        state.placeSession(session(1, teacher(1), batch, subject, 1), room(1, 30), 0, 0, 1);
        Session candidate = session(2, teacher(2), batch, subject, 1);
        SubjectSpacingConstraint constraint = new SubjectSpacingConstraint(9);

        assertThat(constraint.evaluate(candidate, room(2, 30), 0, 2, state)).isEqualTo(-9);
        assertThat(constraint.evaluate(candidate, room(2, 30), 1, 0, state)).isZero();
    }

    @Test
    void preferredTeacherSlotRewardsPreferredSlotAndPenalizesOtherSlots() {
        TimeTableState state = new TimeTableState(2, 4, 99);
        Batch batch = batch(1, 20);
        Teacher teacher = teacher(1);
        Session candidate = session(1, teacher, batch, subject(1), 1);
        PreferredTeacherSlotConstraint constraint = new PreferredTeacherSlotConstraint(1, 1, 10, 2);

        assertThat(constraint.evaluate(candidate, room(1, 30), 0, 2, state)).isEqualTo(10);
        assertThat(constraint.evaluate(candidate, room(1, 30), 0, 1, state)).isEqualTo(-5);
        assertThat(constraint.evaluate(session(2, teacher(2), batch, subject(2), 1), room(1, 30), 0, 2, state))
                .isZero();
    }

    private static Batch batch(long id, int strength) {
        return Batch.builder().id(id).name("batch-" + id).strength(strength).subjects(new ArrayList<>()).build();
    }

    private static Room room(long id, int capacity) {
        return Room.builder().id(id).name("room-" + id).capacity(capacity).build();
    }

    private static Teacher teacher(long id) {
        return Teacher.builder().id(id).subjects(List.of()).build();
    }

    private static Subject subject(long id) {
        return Subject.builder().id(id).name("subject-" + id).weight(1).slotDuration(1).build();
    }

    private static Session session(long id, Teacher teacher, Batch batch, Subject subject, int duration) {
        return Session.builder().id(id).teacher(teacher).batch(batch).subject(subject).slotDuration(duration).build();
    }
}