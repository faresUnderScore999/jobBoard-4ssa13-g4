package com.example.communication_service.client;

import com.example.communication_service.client.RemoteDtos.EventDto;
import com.example.communication_service.client.RemoteDtos.RegistrationDto;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "event-server")
public interface EventClient {

    @GetMapping("/events/registrations")
    List<RegistrationDto> allRegistrations();

    @GetMapping("/events/events/{id}")
    EventDto getEvent(@PathVariable("id") Long id);
}
