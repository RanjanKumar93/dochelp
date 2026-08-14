package com.ranjan.dochelp.doctor.service.impl;

import com.ranjan.dochelp.doctor.dto.DoctorDTO;
import com.ranjan.dochelp.doctor.entity.Doctor;
import com.ranjan.dochelp.doctor.repo.DoctorRepo;
import com.ranjan.dochelp.doctor.service.DoctorService;
import com.ranjan.dochelp.enums.Specialization;
import com.ranjan.dochelp.exceptions.NotFoundException;
import com.ranjan.dochelp.response.ApiResponse;
import com.ranjan.dochelp.users.entity.User;
import com.ranjan.dochelp.users.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class DoctorServiceImpl implements DoctorService {

    private final DoctorRepo doctorRepo;
    private final UserService userService;
    private final ModelMapper modelMapper;

    @Override
    public ApiResponse<DoctorDTO> getDoctorProfile() {

        User user = userService.getCurrentUser();

        Doctor doctor = doctorRepo.findByUser(user)
                .orElseThrow(() -> new NotFoundException("Doctor not found."));

        return ApiResponse.<DoctorDTO>builder()
                .message("Doctor profile retrieved successfully.")
                .data(modelMapper.map(doctor, DoctorDTO.class))
                .build();
    }

    @Override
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

        Optional.ofNullable(doctorDTO.getSpecialization()).ifPresent(doctor::setSpecialization);

        doctorRepo.save(doctor);
        log.info("Doctor Profile updated for doctor ID: {}", doctor.getId());

        return ApiResponse.builder()
                .message("Doctor profile updated successfully.")
                .build();
    }

    @Override
    public ApiResponse<List<DoctorDTO>> getAllDoctors() {

        List<Doctor> doctors = doctorRepo.findAll();

        List<DoctorDTO> doctorDTOs = doctors.stream()
                .map(doctor -> modelMapper.map(doctor, DoctorDTO.class))
                .toList();

        return ApiResponse.<List<DoctorDTO>>builder()
                .message("All doctors retrieved successfully.")
                .data(doctorDTOs)
                .build();
    }

    @Override
    public ApiResponse<DoctorDTO> getDoctorById(Long doctorId) {

        Doctor doctor = doctorRepo.findById(doctorId)
                .orElseThrow(() -> new NotFoundException("Doctor not found."));

        return ApiResponse.<DoctorDTO>builder()
                .message("Doctor retrieved successfully.")
                .data(modelMapper.map(doctor, DoctorDTO.class))
                .build();
    }

    @Override
    public ApiResponse<List<DoctorDTO>> searchDoctorsBySpecialization(Specialization specialization) {

        List<Doctor> doctors = doctorRepo.findBySpecialization(specialization);

        List<DoctorDTO> doctorDTOs = doctors.stream()
                .map(doctor -> modelMapper.map(doctor, DoctorDTO.class))
                .toList();

        String message = doctors.isEmpty() ?
                "No doctors found for specialization: " + specialization.name() :
                "Doctors retrieved successfully for specialization: " + specialization.name();

        return ApiResponse.<List<DoctorDTO>>builder()
                .message(message)
                .data(doctorDTOs)
                .build();
    }

    @Override
    public ApiResponse<List<Specialization>> getAllSpecializationEnums() {

        List<Specialization> specializations = Arrays.asList(Specialization.values());

        return ApiResponse.<List<Specialization>>builder()
                .message("Specializations retrieved successfully.")
                .data(specializations)
                .build();
    }
}