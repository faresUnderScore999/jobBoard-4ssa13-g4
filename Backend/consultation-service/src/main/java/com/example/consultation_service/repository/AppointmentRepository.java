package com.example.consultation_service.repository;

import com.example.consultation_service.entity.Appointment;
import com.example.consultation_service.entity.AppointmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AppointmentRepository extends JpaRepository<Appointment, UUID> {

    // historique des rendez-vous d'un enfant : GET /appointments?childId=
    List<Appointment> findByChildId(String childId);

    // dernier rendez-vous terminé d'un enfant (le plus récent en premier)
    Optional<Appointment> findFirstByChildIdAndStatusOrderByEndAtDesc(String childId, AppointmentStatus status);
}