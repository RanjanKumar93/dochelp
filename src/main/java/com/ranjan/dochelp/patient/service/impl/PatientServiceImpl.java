package com.ranjan.dochelp.patient.service.impl;

import com.ranjan.dochelp.enums.BloodGroup;
import com.ranjan.dochelp.enums.Genotype;
import com.ranjan.dochelp.exceptions.NotFoundException;
import com.ranjan.dochelp.patient.dto.PatientDTO;
import com.ranjan.dochelp.patient.entity.Patient;
import com.ranjan.dochelp.patient.repo.PatientRepo;
import com.ranjan.dochelp.patient.service.PatientService;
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
public class PatientServiceImpl implements PatientService {

    private final PatientRepo patientRepo;
    private final UserService userService;
    private final ModelMapper modelMapper;

    @Override
    public ApiResponse<PatientDTO> getPatientProfile() {
        User user = userService.getCurrentUser();

        Patient patient = patientRepo.findByUser(user)
                .orElseThrow(() -> new NotFoundException("Patient Not Found"));

        return ApiResponse.<PatientDTO>builder()
                .message("Patient profile retrieved successfully.")
                .data(modelMapper.map(patient, PatientDTO.class))
                .build();
    }

    @Override
    public ApiResponse<?> updatePatientProfile(PatientDTO patientDTO) {

        User currentUser = userService.getCurrentUser();

        Patient patient = patientRepo.findByUser(currentUser)
                .orElseThrow(() -> new NotFoundException("Patient profile not found."));

        if (StringUtils.hasText(patientDTO.getFirstName())) {
            patient.setFirstName(patientDTO.getFirstName());
        }
        if (StringUtils.hasText(patientDTO.getLastName())) {
            patient.setLastName(patientDTO.getLastName());
        }
        if (StringUtils.hasText(patientDTO.getPhone())) {
            patient.setPhone(patientDTO.getPhone());
        }

        Optional.ofNullable(patientDTO.getDateOfBirth()).ifPresent(patient::setDateOfBirth);

        if (StringUtils.hasText(patientDTO.getKnownAllergies())) {
            patient.setKnownAllergies(patientDTO.getKnownAllergies());
        }

        Optional.ofNullable(patientDTO.getBloodGroup()).ifPresent(patient::setBloodGroup);
        Optional.ofNullable(patientDTO.getGenotype()).ifPresent(patient::setGenotype);

        patientRepo.save(patient);
        log.info("Patient profile updated for ID: {}", patient.getId());

        return ApiResponse.builder()
                .message("Patient profile updated successfully.")
                .build();
    }

    @Override
    public ApiResponse<PatientDTO> getPatientById(Long patientId) {

        Patient patient = patientRepo.findById(patientId)
                .orElseThrow(() -> new NotFoundException("Patient not found with ID: " + patientId));

        PatientDTO patientDTO = modelMapper.map(patient, PatientDTO.class);

        return ApiResponse.<PatientDTO>builder()
                .message("Patient retrieved successfully.")
                .data(patientDTO)
                .build();
    }

    @Override
    public ApiResponse<List<BloodGroup>> getAllBloodGroupEnums() {

        List<BloodGroup> bloodGroups = Arrays.asList(BloodGroup.values());

        return ApiResponse.<List<BloodGroup>>builder()
                .message("BloodGroups retrieved successfully.")
                .data(bloodGroups)
                .build();
    }

    @Override
    public ApiResponse<List<Genotype>> getAllGenotypeEnums() {

        List<Genotype> genotypes = Arrays.asList(Genotype.values());

        return ApiResponse.<List<Genotype>>builder()
                .message("Genotypes retrieved successfully.")
                .data(genotypes)
                .build();
    }
}