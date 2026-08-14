package com.ranjan.dochelp.appointment.service;

import com.ranjan.dochelp.appointment.dto.AppointmentDTO;
import com.ranjan.dochelp.response.ApiResponse;

import java.util.List;

public interface AppointmentService {

    ApiResponse<AppointmentDTO> bookAppointment(AppointmentDTO appointmentDTO);

    ApiResponse<List<AppointmentDTO>> getMyAppointments();

    ApiResponse<?> cancelAppointment(Long appointmentId);

    ApiResponse<?> completeAppointment(Long appointmentId);
}