package com.ranjan.dochelp.patient.service;

import com.ranjan.dochelp.enums.BloodGroup;
import com.ranjan.dochelp.enums.Genotype;
import com.ranjan.dochelp.patient.dto.PatientDTO;
import com.ranjan.dochelp.response.ApiResponse;

import java.util.List;

public interface PatientService {

    ApiResponse<PatientDTO> getPatientProfile();

    ApiResponse<?> updatePatientProfile(PatientDTO patientDTO);

    ApiResponse<PatientDTO> getPatientById(Long patientId);

    ApiResponse<List<BloodGroup>> getAllBloodGroupEnums();

    ApiResponse<List<Genotype>> getAllGenotypeEnums();
}