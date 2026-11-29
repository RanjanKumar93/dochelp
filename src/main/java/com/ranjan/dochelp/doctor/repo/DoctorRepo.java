package com.ranjan.dochelp.doctor.repo;

import com.ranjan.dochelp.doctor.entity.Doctor;
import com.ranjan.dochelp.enums.Specialization;
import com.ranjan.dochelp.users.entity.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DoctorRepo extends JpaRepository<Doctor, Long> {

    @Override
    @EntityGraph(attributePaths = {"user", "user.roles"})
    List<Doctor> findAll();

    @Override
    @EntityGraph(attributePaths = {"user", "user.roles"})
    Optional<Doctor> findById(Long id);

    @EntityGraph(attributePaths = {"user", "user.roles"})
    Optional<Doctor> findByUser(User user);

    @EntityGraph(attributePaths = {"user", "user.roles"})
    List<Doctor> findBySpecialization(Specialization specialization);
}