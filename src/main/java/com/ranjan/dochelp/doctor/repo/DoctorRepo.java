package com.ranjan.dochelp.doctor.repo;

import com.ranjan.dochelp.doctor.entity.Doctor;
import com.ranjan.dochelp.enums.Specialization;
import com.ranjan.dochelp.users.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DoctorRepo extends JpaRepository<Doctor, Long> {

    Optional<Doctor> findByUser(User user);

    List<Doctor> findBySpecialization(Specialization specialization);
}