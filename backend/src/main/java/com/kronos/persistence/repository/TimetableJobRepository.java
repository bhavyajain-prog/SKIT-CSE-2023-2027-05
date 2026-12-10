package com.kronos.persistence.repository;

import com.kronos.persistence.entity.TimetableJobEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TimetableJobRepository extends JpaRepository<TimetableJobEntity, Long> {
}