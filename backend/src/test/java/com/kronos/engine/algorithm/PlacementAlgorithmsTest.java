package com.kronos.engine.algorithm;

import com.kronos.engine.TimeTableState;
import com.kronos.engine.model.Batch;
import com.kronos.engine.model.Room;
import com.kronos.engine.model.ScheduledResult;
import com.kronos.engine.model.ScheduledSession;
import com.kronos.engine.model.Session;
import com.kronos.engine.model.Subject;
import com.kronos.engine.model.Teacher;
import com.kronos.enums.WeekDay;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PlacementAlgorithmsTest {

    @Test
    void lockedSessionsAreReturnedAndNotScheduledAgain() {
        Batch batch = batch(1, 20);
        Teacher teacher = teacher(1);
        Room room = room(1, 30, null);
        Session locked = session(1, teacher, batch, 1, null);
        Session toSchedule = session(2, teacher(2), batch, 1, null);
        ScheduledSession lockedPlacement = ScheduledSession.builder()
                .session(locked)
                .weekDay(WeekDay.MONDAY)
                .startSlot(0)
                .assignedRoom(room)
                .build();

        ScheduledResult result = new ConstraintPropagationAlgo(
                new ArrayList<>(List.of(locked, toSchedule)), List.of(lockedPlacement),
                List.of(room), 2, 2, 99, List.of()).generateTimeTable();

        assertThat(result.getSessions()).hasSize(2).contains(lockedPlacement);
        assertThat(result.getSessions())
                .filteredOn(scheduled -> scheduled.getSession() == toSchedule)
                .allSatisfy(scheduled -> assertThat(scheduled.getWeekDay() != WeekDay.MONDAY
                        || scheduled.getStartSlot() != 0).isTrue());
        assertThat(result.getUnscheduledSessions()).isEmpty();
    }

    @Test
    void lockedSessionsArePreloadedByHeuristicPlacement() {
        Batch batch = batch(1, 20);
        Room room = room(1, 30, null);
        Session locked = session(1, teacher(1), batch, 1, null);
        Session toSchedule = session(2, teacher(2), batch, 1, null);
        ScheduledSession lockedPlacement = ScheduledSession.builder()
                .session(locked)
                .weekDay(WeekDay.MONDAY)
                .startSlot(0)
                .assignedRoom(room)
                .build();

        ScheduledResult result = new HeuristicPlacementAlgo(
                new ArrayList<>(List.of(locked, toSchedule)), List.of(lockedPlacement),
                new ArrayList<>(List.of(room)), 2, 2, 99, List.of()).generateTimeTable();

        assertThat(result.getSessions()).hasSize(2).contains(lockedPlacement);
        assertThat(result.getSessions())
                .filteredOn(scheduled -> scheduled.getSession() == toSchedule)
                .allSatisfy(scheduled -> assertThat(scheduled.getWeekDay() != WeekDay.MONDAY
                        || scheduled.getStartSlot() != 0).isTrue());
    }

    @Test
    void heuristicPlacementFallsBackWhenPreferredRoomIsTooSmall() {
        Batch batch = batch(1, 30);
        Session session = session(1, teacher(1), batch, 1, room(1, 10, null));
        Room suitableRoom = room(2, 30, null);

        ScheduledResult result = new HeuristicPlacementAlgo(
                new ArrayList<>(List.of(session)), List.of(), new ArrayList<>(List.of(suitableRoom)),
                1, 2, 99, List.of()).generateTimeTable();

        assertThat(result.getSessions()).singleElement()
                .extracting(ScheduledSession::getAssignedRoom)
                .isSameAs(suitableRoom);
    }

    @Test
    void stateAcceptsRoomReservedForSameBatchAndRejectsOtherBatch() {
        Batch batch = batch(1, 20);
        Room reservedForBatch = room(1, 30, batch);
        Session session = session(1, teacher(1), batch, 1, null);
        TimeTableState state = new TimeTableState(2, 4, 99);

        assertThat(state.canPlace(session, reservedForBatch, 0, 0)).isTrue();
        assertThat(state.canPlace(session, room(2, 30, batch(2, 20)), 0, 0)).isFalse();
        assertThat(state.canPlace(session, room(3, 10, null), 0, 0)).isFalse();
    }

    @Test
    void baseAlgorithmUsesZeroBasedSlotNumbersAndAllowsBatchReservedRooms() {
        Subject subject = subject(1, 1, 1);
        Batch batch = Batch.builder().id(1).name("batch").strength(20).subjects(new ArrayList<>(List.of(subject))).build();
        Teacher teacher = Teacher.builder().id(1).subjects(List.of(subject)).build();
        Room room = room(1, 30, batch);

        ScheduledResult result = new BaseAlgo(1, 1, List.of(teacher), batch, List.of(room), true).generateTimeTable();

        ScheduledSession scheduled = result.getSessions().getFirst();
        assertThat(scheduled.getStartSlot()).isZero();
        assertThat(scheduled.getAssignedRoom().getFixedBatch().getId()).isEqualTo(batch.getId());
    }

    @Test
    void baseAlgorithmRejectsRoomReservedForAnotherBatch() {
        Subject subject = subject(1, 1, 1);
        Batch batch = Batch.builder().id(1).name("batch").strength(20).subjects(new ArrayList<>(List.of(subject))).build();
        Teacher teacher = Teacher.builder().id(1).subjects(List.of(subject)).build();

        assertThatThrownBy(() -> new BaseAlgo(2, 1, List.of(teacher), batch,
                List.of(room(1, 30, batch(2, 20))), true).generateTimeTable())
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("No room available");
    }

    @Test
    void constraintPropagationSortsMostConstrainedSessionsFirst() {
        Batch batch = batch(1, 20);
        Session shortSession = session(1, teacher(1), batch, 1, null);
        Session longSession = session(2, teacher(2), batch, 2, null);
        List<Session> sessions = new ArrayList<>(List.of(shortSession, longSession));
        ConstraintPropagationAlgo algo = new ConstraintPropagationAlgo(sessions, List.of(),
                List.of(room(1, 30, null)), 2, 4, 99, List.of());

        algo.sortSessionsByDifficulty();

        assertThat(sessions).containsExactly(longSession, shortSession);
    }

    @Test
    void constraintImpactCountsOtherSessionStartsThatWouldOverlap() {
        Batch batch = batch(1, 20);
        Teacher teacher = teacher(1);
        Session candidate = session(1, teacher, batch, 2, null);
        Session other = session(2, teacher, batch(2, 20), 2, null);
        ConstraintPropagationAlgo algo = new ConstraintPropagationAlgo(new ArrayList<>(List.of(candidate, other)),
                List.of(), List.of(room(1, 30, null)), 1, 6, 99, List.of());

        int impact = algo.calculateConstraintImpact(candidate, 2, room(1, 30, null), List.of(other));

        assertThat(impact).isEqualTo(6);
    }

    private static Batch batch(long id, int strength) {
        return Batch.builder().id(id).name("batch-" + id).strength(strength).subjects(new ArrayList<>()).build();
    }

    private static Room room(long id, int capacity, Batch fixedBatch) {
        return Room.builder().id(id).name("room-" + id).capacity(capacity).fixedBatch(fixedBatch).build();
    }

    private static Teacher teacher(long id) {
        return Teacher.builder().id(id).subjects(List.of()).build();
    }

    private static Subject subject(long id, int weight, int duration) {
        return Subject.builder().id(id).name("subject-" + id).weight(weight).slotDuration(duration).build();
    }

    private static Session session(long id, Teacher teacher, Batch batch, int duration, Room preferredRoom) {
        return Session.builder().id(id).teacher(teacher).batch(batch).subject(subject(id, 1, duration))
                .slotDuration(duration).preferredRoom(preferredRoom).build();
    }
}