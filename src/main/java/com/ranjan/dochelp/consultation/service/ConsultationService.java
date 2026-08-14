package com.ranjan.dochelp.consultation.service;

import com.ranjan.dochelp.consultation.dto.ConsultationDTO;
import com.ranjan.dochelp.response.ApiResponse;

import java.util.List;

public interface ConsultationService {

    ApiResponse<ConsultationDTO> createConsultation(ConsultationDTO consultationDTO);

    ApiResponse<ConsultationDTO> getConsultationByAppointmentId(Long appointmentId);

    ApiResponse<List<ConsultationDTO>> getConsultationHistoryForPatient(Long patientId);
}