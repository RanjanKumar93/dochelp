package com.ranjan.dochelp.appointment.service.impl;

import com.ranjan.dochelp.appointment.dto.AppointmentDTO;
import com.ranjan.dochelp.appointment.entity.Appointment;
import com.ranjan.dochelp.appointment.repo.AppointmentRepo;
import com.ranjan.dochelp.appointment.service.AppointmentService;
import com.ranjan.dochelp.doctor.entity.Doctor;
import com.ranjan.dochelp.doctor.repo.DoctorRepo;
import com.ranjan.dochelp.enums.AppointmentStatus;
import com.ranjan.dochelp.exceptions.BadRequestException;
import com.ranjan.dochelp.exceptions.NotFoundException;
import com.ranjan.dochelp.notification.dto.NotificationDTO;
import com.ranjan.dochelp.notification.service.NotificationService;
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
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AppointmentServiceImpl implements AppointmentService {

    private final AppointmentRepo appointmentRepo;
    private final PatientRepo patientRepo;
    private final DoctorRepo doctorRepo;
    private final UserService userService;
    private final ModelMapper modelMapper;
    private final NotificationService notificationService;

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter
            .ofPattern("EEEE, MMM dd, yyyy 'at' hh:mm a")
            .withZone(ZoneId.systemDefault());

    @Override
    public ApiResponse<AppointmentDTO> bookAppointment(AppointmentDTO appointmentDTO) {

        User currentUser = userService.getCurrentUser();

        // 1. Get the patient initiating the booking
        Patient patient = patientRepo.findByUser(currentUser)
                .orElseThrow(() -> new NotFoundException("Patient profile required for booking."));

        // 2. Get the target doctor
        Doctor doctor = doctorRepo.findById(appointmentDTO.getDoctorId())
                .orElseThrow(() -> new NotFoundException("Doctor not found."));

        // 3. Validation with Instant
        Instant startTime = appointmentDTO.getStartTime();
        Instant endTime = startTime.plus(60, ChronoUnit.MINUTES);

        if (startTime.isBefore(Instant.now().plus(1, ChronoUnit.HOURS))) {
            throw new BadRequestException("Appointments must be booked at least 1 hour in advance.");
        }

        Instant checkStart = startTime.minus(60, ChronoUnit.MINUTES);

        List<Appointment> conflicts = appointmentRepo.findConflictingAppointments(
                doctor.getId(),
                checkStart,
                endTime
        );

        if (!conflicts.isEmpty()) {
            throw new BadRequestException("Doctor is not available at the requested time. Please check their schedule.");
        }

        // 4. Generate Jitsi Meeting Link
        String uuid = UUID.randomUUID().toString().replace("-", "");
        String uniqueRoomName = "dochelp-" + uuid.substring(0, 10);
        String meetingLink = "https://meet.jit.si/" + uniqueRoomName;

        log.info("Generated Jitsi meeting link: {}", meetingLink);

        // 5. Build and Save Appointment
        Appointment appointment = Appointment.builder()
                .startTime(appointmentDTO.getStartTime())
                .endTime(endTime)
                .meetingLink(meetingLink)
                .initialSymptoms(appointmentDTO.getInitialSymptoms())
                .purposeOfConsultation(appointmentDTO.getPurposeOfConsultation())
                .status(AppointmentStatus.SCHEDULED)
                .doctor(doctor)
                .patient(patient)
                .build();

        Appointment savedAppointment = appointmentRepo.save(appointment);

        sendAppointmentConfirmation(savedAppointment);

        return ApiResponse.<AppointmentDTO>builder()
                .message("Appointment booked successfully.")
                .data(modelMapper.map(savedAppointment, AppointmentDTO.class))
                .build();
    }

    @Override
    public ApiResponse<List<AppointmentDTO>> getMyAppointments() {

        User user = userService.getCurrentUser();
        Long userId = user.getId();
        List<Appointment> appointments;

        boolean isDoctor = user.getRoles().stream()
                .anyMatch(r -> r.getName().equals("DOCTOR"));

        if (isDoctor) {
            doctorRepo.findByUser(user)
                    .orElseThrow(() -> new NotFoundException("Doctor profile not found."));

            appointments = appointmentRepo.findByDoctor_User_IdOrderByIdDesc(userId);
        } else {
            patientRepo.findByUser(user)
                    .orElseThrow(() -> new NotFoundException("Patient profile not found."));

            appointments = appointmentRepo.findByPatient_User_IdOrderByIdDesc(userId);
        }

        List<AppointmentDTO> appointmentDTOList = appointments.stream()
                .map(appointment -> modelMapper.map(appointment, AppointmentDTO.class))
                .toList();

        return ApiResponse.<List<AppointmentDTO>>builder()
                .message("Appointments retrieved successfully.")
                .data(appointmentDTOList)
                .build();
    }

    @Override
    public ApiResponse<?> cancelAppointment(Long appointmentId) {

        User user = userService.getCurrentUser();

        Appointment appointment = appointmentRepo.findById(appointmentId)
                .orElseThrow(() -> new NotFoundException("Appointment not found."));

        boolean isOwner = appointment.getPatient().getUser().getId().equals(user.getId()) ||
                appointment.getDoctor().getUser().getId().equals(user.getId());

        if (!isOwner) {
            throw new BadRequestException("You do not have permission to cancel this appointment.");
        }

        appointment.setStatus(AppointmentStatus.CANCELLED);
        Appointment savedAppointment = appointmentRepo.save(appointment);

        sendAppointmentCancellation(savedAppointment, user);

        return ApiResponse.<AppointmentDTO>builder()
                .message("Appointment cancelled successfully.")
                .build();
    }

    @Override
    public ApiResponse<?> completeAppointment(Long appointmentId) {

        User currentUser = userService.getCurrentUser();

        Appointment appointment = appointmentRepo.findById(appointmentId)
                .orElseThrow(() -> new NotFoundException("Appointment not found with ID: " + appointmentId));

        if (!appointment.getDoctor().getUser().getId().equals(currentUser.getId())) {
            throw new BadRequestException("Only the assigned doctor can mark this appointment as complete.");
        }

        appointment.setStatus(AppointmentStatus.COMPLETED);
        appointment.setEndTime(Instant.now());

        appointmentRepo.save(appointment);

        return ApiResponse.builder()
                .message("Appointment successfully marked as completed. You may now proceed to create the consultation notes.")
                .build();
    }

    private void sendAppointmentConfirmation(Appointment appointment) {

        User patientUser = appointment.getPatient().getUser();
        String formattedTime = FORMATTER.format(appointment.getStartTime());

        Map<String, Object> patientVars = new HashMap<>();
        patientVars.put("patientName", patientUser.getName());
        patientVars.put("doctorName", appointment.getDoctor().getUser().getName());
        patientVars.put("appointmentTime", formattedTime);
        patientVars.put("isVirtual", true);
        patientVars.put("meetingLink", appointment.getMeetingLink());
        patientVars.put("purposeOfConsultation", appointment.getPurposeOfConsultation());

        NotificationDTO patientNotification = NotificationDTO.builder()
                .recipient(patientUser.getEmail())
                .subject("DocHelp: Your Appointment is Confirmed")
                .templateName("patient-appointment")
                .templateVariables(patientVars)
                .build();

        notificationService.sendEmail(patientNotification, patientUser);

        User doctorUser = appointment.getDoctor().getUser();

        Map<String, Object> doctorVars = new HashMap<>();
        doctorVars.put("doctorName", doctorUser.getName());
        doctorVars.put("patientFullName", patientUser.getName());
        doctorVars.put("appointmentTime", formattedTime);
        doctorVars.put("isVirtual", true);
        doctorVars.put("meetingLink", appointment.getMeetingLink());
        doctorVars.put("initialSymptoms", appointment.getInitialSymptoms());
        doctorVars.put("purposeOfConsultation", appointment.getPurposeOfConsultation());

        NotificationDTO doctorNotification = NotificationDTO.builder()
                .recipient(doctorUser.getEmail())
                .subject("DocHelp: New Appointment Booked")
                .templateName("doctor-appointment")
                .templateVariables(doctorVars)
                .build();

        notificationService.sendEmail(doctorNotification, doctorUser);
    }

    private void sendAppointmentCancellation(Appointment appointment, User cancelingUser) {

        User patientUser = appointment.getPatient().getUser();
        User doctorUser = appointment.getDoctor().getUser();

        boolean isOwner = patientUser.getId().equals(cancelingUser.getId()) || doctorUser.getId().equals(cancelingUser.getId());
        if (!isOwner) {
            log.error("Cancellation initiated by user not associated with appointment. User ID: {}", cancelingUser.getId());
            return;
        }

        String formattedTime = FORMATTER.format(appointment.getStartTime());

        Map<String, Object> baseVars = new HashMap<>();
        baseVars.put("cancellingPartyName", cancelingUser.getName());
        baseVars.put("appointmentTime", formattedTime);
        baseVars.put("doctorName", appointment.getDoctor().getUser().getName());
        baseVars.put("patientFullName", patientUser.getName());

        Map<String, Object> doctorVars = new HashMap<>(baseVars);
        doctorVars.put("recipientName", doctorUser.getName());

        NotificationDTO doctorNotification = NotificationDTO.builder()
                .recipient(doctorUser.getEmail())
                .subject("DocHelp: Appointment Cancellation")
                .templateName("appointment-cancellation")
                .templateVariables(doctorVars)
                .build();

        notificationService.sendEmail(doctorNotification, doctorUser);

        Map<String, Object> patientVars = new HashMap<>(baseVars);
        patientVars.put("recipientName", patientUser.getName());

        NotificationDTO patientNotification = NotificationDTO.builder()
                .recipient(patientUser.getEmail())
                .subject("DocHelp: Appointment CANCELED (ID: " + appointment.getId() + ")")
                .templateName("appointment-cancellation")
                .templateVariables(patientVars)
                .build();

        notificationService.sendEmail(patientNotification, patientUser);
    }
}