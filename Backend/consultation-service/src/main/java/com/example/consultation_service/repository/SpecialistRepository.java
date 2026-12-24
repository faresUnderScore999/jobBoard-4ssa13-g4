package com.example.consultation_service.repository;

import com.example.consultation_service.entity.Specialist;
import com.example.consultation_service.entity.Specialty;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SpecialistRepository extends JpaRepository<Specialist, UUID> {

    // spécialistes d'une spécialité donnée
    List<Specialist> findBySpecialty(Specialty specialty);
}