package com.ranjan.dochelp.doctor.service;

import com.ranjan.dochelp.doctor.dto.DoctorDTO;
import com.ranjan.dochelp.enums.Specialization;
import com.ranjan.dochelp.response.ApiResponse;

import java.util.List;

public interface DoctorService {

    ApiResponse<DoctorDTO> getDoctorProfile();

    ApiResponse<?> updateDoctorProfile(DoctorDTO doctorDTO);

    ApiResponse<List<DoctorDTO>> getAllDoctors();

    ApiResponse<DoctorDTO> getDoctorById(Long doctorId);

    ApiResponse<List<DoctorDTO>> searchDoctorsBySpecialization(Specialization specialization);

    ApiResponse<List<Specialization>> getAllSpecializationEnums();
}