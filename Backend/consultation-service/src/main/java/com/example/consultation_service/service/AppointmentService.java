package com.example.consultation_service.service;

import com.example.consultation_service.dto.AppointmentRequest;
import com.example.consultation_service.entity.Appointment;
import com.example.consultation_service.entity.AppointmentStatus;
import com.example.consultation_service.entity.FollowUpNote;
import com.example.consultation_service.messaging.ConsultationEventPublisher;
import com.example.consultation_service.repository.AppointmentRepository;
import com.example.consultation_service.repository.FollowUpNoteRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final FollowUpNoteRepository noteRepository;
    private final SpecialistService specialistService;
    private final ConsultationEventPublisher eventPublisher;

    public AppointmentService(AppointmentRepository appointmentRepository,
                              FollowUpNoteRepository noteRepository,
                              SpecialistService specialistService,
                              ConsultationEventPublisher eventPublisher) {
        this.appointmentRepository = appointmentRepository;
        this.noteRepository = noteRepository;
        this.specialistService = specialistService;
        this.eventPublisher = eventPublisher;
    }

    // READ : tous les rendez-vous, ou ceux d'un enfant
    public List<Appointment> findAll(String childId) {
        if (childId != null) {
            return appointmentRepository.findByChildId(childId);
        }
        return appointmentRepository.findAll();
    }

    // READ : un seul rendez-vous
    public Appointment getById(UUID id) {
        return appointmentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Rendez-vous introuvable"));
    }

    // CREATE : prendre un rendez-vous
    public Appointment book(AppointmentRequest request) {
        Appointment appointment = new Appointment();
        fill(appointment, request);
        appointment.setStatus(AppointmentStatus.EN_ATTENTE); // un nouveau RDV est toujours en attente
        return appointmentRepository.save(appointment);
    }

    // UPDATE : modifier un rendez-vous
    public Appointment update(UUID id, AppointmentRequest request) {
        Appointment appointment = getById(id);
        fill(appointment, request);
        return appointmentRepository.save(appointment);
    }

    // UPDATE du statut (ancienne version, gardée pour compatibilité)
    public Appointment changeStatus(UUID id, AppointmentStatus status) {
        return changeStatus(id, status, null);
    }

    // UPDATE du statut avec règles métier + événements A1 / A2
    public Appointment changeStatus(UUID id, AppointmentStatus newStatus, String cancelReason) {
        Appointment appointment = getById(id);
        LocalDateTime now = LocalDateTime.now();

        checkTransition(appointment.getStatus(), newStatus);

        if (newStatus == AppointmentStatus.CONFIRME
                && appointment.getStartAt() != null && appointment.getStartAt().isBefore(now)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Impossible de confirmer un rendez-vous déjà passé");
        }
        if (newStatus == AppointmentStatus.ANNULE && (cancelReason == null || cancelReason.isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Le motif d'annulation (cancelReason) est obligatoire");
        }

        appointment.setStatus(newStatus);
        Appointment saved = appointmentRepository.save(appointment);

        // A1 : confirmation
        if (newStatus == AppointmentStatus.CONFIRME) {
            eventPublisher.publishConfirmed(saved);
        }
        // A2 : annulation (tardive si moins de 24h avant le RDV)
        if (newStatus == AppointmentStatus.ANNULE) {
            boolean late = saved.getStartAt() != null && saved.getStartAt().isBefore(now.plusHours(24));
            eventPublisher.publishCancelled(saved, cancelReason, late);
        }
        return saved;
    }

    // DELETE : supprimer un rendez-vous
    public void delete(UUID id) {
        appointmentRepository.delete(getById(id));
    }

    // notes de suivi + événement A3
    public FollowUpNote addNote(UUID appointmentId, FollowUpNote note) {
        Appointment appointment = getById(appointmentId);

        if (appointment.getStatus() != AppointmentStatus.CONFIRME
                && appointment.getStatus() != AppointmentStatus.TERMINE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Une note ne peut être ajoutée qu'à un rendez-vous CONFIRME ou TERMINE");
        }

        note.setAppointment(appointment);   // lien note -> rendez-vous
        FollowUpNote saved = noteRepository.save(note);

        // A3 : seulement si la note est visible par le parent
        if (saved.isVisibleToParent()) {
            eventPublisher.publishNoteShared(saved);
        }
        return saved;
    }

    public List<FollowUpNote> getNotes(UUID appointmentId) {
        getById(appointmentId);   // 404 si le rendez-vous n'existe pas
        return noteRepository.findByAppointmentId(appointmentId);
    }

    // transitions autorisées : EN_ATTENTE -> CONFIRME/ANNULE ; CONFIRME -> TERMINE/ANNULE
    private void checkTransition(AppointmentStatus current, AppointmentStatus next) {
        if (next == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le statut est obligatoire");
        }
        if (current == null) {
            return;
        }
        boolean allowed =
                (current == AppointmentStatus.EN_ATTENTE
                        && (next == AppointmentStatus.CONFIRME || next == AppointmentStatus.ANNULE))
                        || (current == AppointmentStatus.CONFIRME
                        && (next == AppointmentStatus.TERMINE || next == AppointmentStatus.ANNULE));
        if (!allowed) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Changement de statut interdit : " + current + " -> " + next);
        }
    }

    // copie les données reçues dans l'entité
    private void fill(Appointment appointment, AppointmentRequest request) {
        appointment.setSpecialist(specialistService.getById(request.specialistId()));
        appointment.setParentId(request.parentId());
        appointment.setChildId(request.childId());
        appointment.setStartAt(request.startAt());
        appointment.setEndAt(request.endAt());
        appointment.setMode(request.mode());
        appointment.setReason(request.reason());
    }
}