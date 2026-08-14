package com.ranjan.dochelp.consultation.service.impl;

import com.ranjan.dochelp.appointment.entity.Appointment;
import com.ranjan.dochelp.appointment.repo.AppointmentRepo;
import com.ranjan.dochelp.consultation.dto.ConsultationDTO;
import com.ranjan.dochelp.consultation.entity.Consultation;
import com.ranjan.dochelp.consultation.repo.ConsultationRepo;
import com.ranjan.dochelp.consultation.service.ConsultationService;
import com.ranjan.dochelp.enums.AppointmentStatus;
import com.ranjan.dochelp.exceptions.BadRequestException;
import com.ranjan.dochelp.exceptions.NotFoundException;
import com.ranjan.dochelp.patient.entity.Patient;
import com.ranjan.dochelp.patient.repo.PatientRepo;
import com.ranjan.dochelp.response.ApiResponse;
import com.ranjan.dochelp.users.entity.User;
import com.ranjan.dochelp.users.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ConsultationServiceImpl implements ConsultationService {

    private final ConsultationRepo consultationRepo;
    private final AppointmentRepo appointmentRepo;
    private final UserService userService;
    private final ModelMapper modelMapper;
    private final PatientRepo patientRepo;

    @Override
    public ApiResponse<ConsultationDTO> createConsultation(ConsultationDTO consultationDTO) {

        User user = userService.getCurrentUser();
        Long appointmentId = consultationDTO.getAppointmentId();

        Appointment appointment = appointmentRepo.findById(appointmentId)
                .orElseThrow(() -> new NotFoundException("Appointment not found."));

        // Security Check 1: Must be the doctor linked to the appointment
        if (!appointment.getDoctor().getUser().getId().equals(user.getId())) {
            throw new BadRequestException("You are not authorized to create notes for this consultation.");
        }

        // Complete the appointment
        appointment.setStatus(AppointmentStatus.COMPLETED);
        appointmentRepo.save(appointment);

        // Security Check 2: Ensure a consultation doesn't already exist for this appointment
        if (consultationRepo.findByAppointmentId(appointmentId).isPresent()) {
            throw new BadRequestException("Consultation notes already exist for this appointment.");
        }

        Consultation consultation = Consultation.builder()
                .consultationDate(Instant.now())
                .subjectiveNotes(consultationDTO.getSubjectiveNotes())
                .objectiveFindings(consultationDTO.getObjectiveFindings())
                .assessment(consultationDTO.getAssessment())
                .plan(consultationDTO.getPlan())
                .appointment(appointment)
                .build();

        Consultation savedConsultation = consultationRepo.save(consultation);

        return ApiResponse.<ConsultationDTO>builder()
                .message("Consultation notes saved successfully.")
                .data(modelMapper.map(savedConsultation, ConsultationDTO.class))
                .build();
    }

    @Override
    public ApiResponse<ConsultationDTO> getConsultationByAppointmentId(Long appointmentId) {

        Consultation consultation = consultationRepo.findByAppointmentId(appointmentId)
                .orElseThrow(() -> new NotFoundException("Consultation notes not found for appointment ID: " + appointmentId));

        return ApiResponse.<ConsultationDTO>builder()
                .message("Consultation notes retrieved successfully.")
                .data(modelMapper.map(consultation, ConsultationDTO.class))
                .build();
    }

    @Override
    public ApiResponse<List<ConsultationDTO>> getConsultationHistoryForPatient(Long patientId) {

        User user = userService.getCurrentUser();

        // If patientId is null, retrieve the ID of the current authenticated patient
        if (patientId == null) {
            Patient currentPatient = patientRepo.findByUser(user)
                    .orElseThrow(() -> new BadRequestException("Patient profile not found for the current user."));
            patientId = currentPatient.getId();
        }

        patientRepo.findById(patientId)
                .orElseThrow(() -> new NotFoundException("Patient not found."));

        List<Consultation> history = consultationRepo.findByAppointmentPatientIdOrderByConsultationDateDesc(patientId);

        if (history.isEmpty()) {
            return ApiResponse.<List<ConsultationDTO>>builder()
                    .message("No consultation history found for this patient.")
                    .data(List.of())
                    .build();
        }

        List<ConsultationDTO> historyDTOs = history.stream()
                .map(consultation -> modelMapper.map(consultation, ConsultationDTO.class))
                .toList();

        return ApiResponse.<List<ConsultationDTO>>builder()
                .message("Consultation history retrieved successfully.")
                .data(historyDTOs)
                .build();
    }
}