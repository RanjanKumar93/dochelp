package com.ranjan.dochelp.consultation.controller;

import com.ranjan.dochelp.consultation.dto.ConsultationDTO;
import com.ranjan.dochelp.consultation.service.ConsultationService;
import com.ranjan.dochelp.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/consultations")
public class ConsultationController {

    private final ConsultationService consultationService;

    @PostMapping
    @PreAuthorize("hasAuthority('DOCTOR')")
    public ResponseEntity<ApiResponse<ConsultationDTO>> createConsultation(@Valid @RequestBody ConsultationDTO consultationDTO) {
        return ResponseEntity.ok(consultationService.createConsultation(consultationDTO));
    }

    @GetMapping("/appointment/{appointmentId}")
    public ResponseEntity<ApiResponse<ConsultationDTO>> getConsultationByAppointmentId(@PathVariable Long appointmentId) {
        return ResponseEntity.ok(consultationService.getConsultationByAppointmentId(appointmentId));
    }

    @GetMapping("/history")
    public ResponseEntity<ApiResponse<List<ConsultationDTO>>> getConsultationHistoryForPatient(
            @RequestParam(required = false) Long patientId) {
        return ResponseEntity.ok(consultationService.getConsultationHistoryForPatient(patientId));
    }
}