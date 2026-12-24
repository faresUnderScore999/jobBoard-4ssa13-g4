package com.example.event_server.client;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.time.Instant;
import java.util.List;

@FeignClient(name = "schedule-service")
public interface ScheduleClient {
    @GetMapping("/schedule/{childId}")
    List<Entry> getSchedule(@PathVariable("childId") String childId);

    record Entry(@JsonProperty("start_at") Instant startAt) {}
}
