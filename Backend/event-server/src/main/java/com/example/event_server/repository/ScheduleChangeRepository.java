package com.example.event_server.repository;

import com.example.event_server.entity.ScheduleChange;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ScheduleChangeRepository extends JpaRepository<ScheduleChange, Long> {
    List<ScheduleChange> findTop100ByOrderByIdAsc();
}
