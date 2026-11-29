package com.ranjan.dochelp.doctor.service.impl;

import com.ranjan.dochelp.doctor.dto.DoctorDTO;
import com.ranjan.dochelp.doctor.entity.Doctor;
import com.ranjan.dochelp.doctor.repo.DoctorRepo;
import com.ranjan.dochelp.doctor.service.DoctorService;
import com.ranjan.dochelp.enums.Specialization;
import com.ranjan.dochelp.exceptions.NotFoundException;
import com.ranjan.dochelp.response.ApiResponse;
import com.ranjan.dochelp.users.dto.UserDTO;
import com.ranjan.dochelp.users.entity.User;
import com.ranjan.dochelp.users.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class DoctorServiceImpl implements DoctorService {

    private final DoctorRepo doctorRepo;
    private final UserService userService;

    @Override
    @Transactional(readOnly = true)
    public ApiResponse<DoctorDTO> getDoctorProfile() {
        User user = userService.getCurrentUser();

        Doctor doctor = doctorRepo.findByUser(user)
                .orElseThrow(() -> new NotFoundException("Doctor not found."));

        return ApiResponse.<DoctorDTO>builder()
                .message("Doctor profile retrieved successfully.")
                .data(toDoctorDTO(doctor))
                .build();
    }

    @Override
    @Transactional
    public ApiResponse<?> updateDoctorProfile(DoctorDTO doctorDTO) {
        User currentUser = userService.getCurrentUser();

        Doctor doctor = doctorRepo.findByUser(currentUser)
                .orElseThrow(() -> new NotFoundException("Doctor profile not found."));

        if (StringUtils.hasText(doctorDTO.getFirstName())) {
            doctor.setFirstName(doctorDTO.getFirstName());
        }
        if (StringUtils.hasText(doctorDTO.getLastName())) {
            doctor.setLastName(doctorDTO.getLastName());
        }
        if (StringUtils.hasText(doctorDTO.getLicenseNumber())) {
            doctor.setLicenseNumber(doctorDTO.getLicenseNumber());
        }
        Optional.ofNullable(doctorDTO.getSpecialization()).ifPresent(doctor::setSpecialization);

        doctorRepo.save(doctor);
        log.info("Doctor Profile updated for doctor ID: {}", doctor.getId());

        return ApiResponse.builder()
                .message("Doctor profile updated successfully.")
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public ApiResponse<List<DoctorDTO>> getAllDoctors() {
        List<DoctorDTO> doctorDTOs = doctorRepo.findAll().stream()
                .map(this::toDoctorDTO)
                .toList();

        return ApiResponse.<List<DoctorDTO>>builder()
                .message("All doctors retrieved successfully.")
                .data(doctorDTOs)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public ApiResponse<DoctorDTO> getDoctorById(Long doctorId) {
        Doctor doctor = doctorRepo.findById(doctorId)
                .orElseThrow(() -> new NotFoundException("Doctor not found."));

        return ApiResponse.<DoctorDTO>builder()
                .message("Doctor retrieved successfully.")
                .data(toDoctorDTO(doctor))
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public ApiResponse<List<DoctorDTO>> searchDoctorsBySpecialization(Specialization specialization) {
        List<DoctorDTO> doctorDTOs = doctorRepo.findBySpecialization(specialization).stream()
                .map(this::toDoctorDTO)
                .toList();

        String message = doctorDTOs.isEmpty()
                ? "No doctors found for specialization: " + specialization.name()
                : "Doctors retrieved successfully for specialization: " + specialization.name();

        return ApiResponse.<List<DoctorDTO>>builder()
                .message(message)
                .data(doctorDTOs)
                .build();
    }

    @Override
    public ApiResponse<List<Specialization>> getAllSpecializationEnums() {
        return ApiResponse.<List<Specialization>>builder()
                .message("Specializations retrieved successfully.")
                .data(Arrays.asList(Specialization.values()))
                .build();
    }

    private DoctorDTO toDoctorDTO(Doctor doctor) {
        UserDTO userDTO = null;
        if (doctor.getUser() != null) {
            User u = doctor.getUser();
            userDTO = UserDTO.builder()
                    .id(u.getId())
                    .name(u.getName())
                    .email(u.getEmail())
                    .profilePictureUrl(u.getProfilePictureUrl())
                    .roles(u.getRoles() != null ? new ArrayList<>(u.getRoles()) : List.of())
                    .build();
        }

        return DoctorDTO.builder()
                .id(doctor.getId())
                .firstName(doctor.getFirstName())
                .lastName(doctor.getLastName())
                .specialization(doctor.getSpecialization())
                .licenseNumber(doctor.getLicenseNumber())
                .user(userDTO)
                .build();
    }
}