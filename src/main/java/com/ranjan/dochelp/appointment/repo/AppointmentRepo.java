package com.ranjan.dochelp.appointment.repo;

import com.ranjan.dochelp.appointment.entity.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface AppointmentRepo extends JpaRepository<Appointment, Long> {

    // Fetch appointments of the doctor
    List<Appointment> findByDoctor_User_IdOrderByIdDesc(Long userId);

    // Fetch appointments of the patient
    List<Appointment> findByPatient_User_IdOrderByIdDesc(Long userId);

    @Query("SELECT a FROM Appointment a " +
            "WHERE a.doctor.id = :doctorId " +
            "AND a.status = 'SCHEDULED' " +
            "AND (a.startTime < :newEndTime AND a.endTime > :newStartTime)")
    List<Appointment> findConflictingAppointments(
            @Param("doctorId") Long doctorId,
            @Param("newStartTime") Instant newStartTime,
            @Param("newEndTime") Instant newEndTime
    );
}