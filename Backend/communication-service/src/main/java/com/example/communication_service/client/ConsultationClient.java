package com.example.communication_service.client;

import com.example.communication_service.client.RemoteDtos.AppointmentDto;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "consultation-service")
public interface ConsultationClient {

    @GetMapping("/consultations/appointments")
    List<AppointmentDto> appointmentsOfChild(@RequestParam("childId") String childId);
}
