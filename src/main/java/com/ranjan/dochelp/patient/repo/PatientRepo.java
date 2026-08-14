package com.ranjan.dochelp.patient.repo;

import com.ranjan.dochelp.patient.entity.Patient;
import com.ranjan.dochelp.users.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PatientRepo extends JpaRepository<Patient, Long> {

    Optional<Patient> findByUser(User user);
}