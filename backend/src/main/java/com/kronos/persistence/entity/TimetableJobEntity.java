package com.kronos.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "timetable_jobs")
public class TimetableJobEntity extends BaseEntity {
    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String status;

    @Column(columnDefinition = "TEXT")
    private String preferences;

    @OneToMany(mappedBy = "job")
    private List<ScheduledSessionEntity> generatedSessions;

    @OneToMany(mappedBy = "job")
    private List<SessionEntity> remainingSessions;
}