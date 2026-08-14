package com.ranjan.dochelp.users.service.impl;

import com.ranjan.dochelp.doctor.entity.Doctor;
import com.ranjan.dochelp.doctor.repo.DoctorRepo;
import com.ranjan.dochelp.enums.AuthProvider;
import com.ranjan.dochelp.exceptions.BadRequestException;
import com.ranjan.dochelp.exceptions.NotFoundException;
import com.ranjan.dochelp.notification.dto.NotificationDTO;
import com.ranjan.dochelp.notification.service.NotificationService;
import com.ranjan.dochelp.patient.entity.Patient;
import com.ranjan.dochelp.patient.repo.PatientRepo;
import com.ranjan.dochelp.response.ApiResponse;
import com.ranjan.dochelp.role.entity.Role;
import com.ranjan.dochelp.role.repo.RoleRepo;
import com.ranjan.dochelp.security.JwtService;
import com.ranjan.dochelp.users.dto.*;
import com.ranjan.dochelp.users.entity.PasswordResetCode;
import com.ranjan.dochelp.users.entity.User;
import com.ranjan.dochelp.users.repo.PasswordResetRepo;
import com.ranjan.dochelp.users.repo.UserRepo;
import com.ranjan.dochelp.users.service.AuthService;
import com.ranjan.dochelp.users.service.CodeGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@Slf4j
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepo userRepo;
    private final RoleRepo roleRepo;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final NotificationService notificationService;

    private final PatientRepo patientRepo;
    private final DoctorRepo doctorRepo;

    private final CodeGenerator codeGenerator;
    private final PasswordResetRepo passwordResetRepo;

    @Value("${password.reset.link:http://localhost:4200/reset-password?code=}")
    private String resetLink;

    @Value("${login.link:http://localhost:4200/login}")
    private String loginLink;

    @Override
    @Transactional
    public ApiResponse<String> register(RegistrationRequest request) {
        // 1. Check if user already exists
        if (userRepo.findByEmail(request.getEmail()).isPresent()) {
            throw new BadRequestException("User with email already exists");
        }

        // Determine the roles to assign. Default to PATIENT if none are provided.
        List<String> requestedRoleNames = (request.getRoles() != null && !request.getRoles().isEmpty())
                ? request.getRoles().stream().map(String::toUpperCase).toList()
                : List.of("PATIENT");

        boolean isDoctor = requestedRoleNames.contains("DOCTOR");

        if (isDoctor && (request.getLicenseNumber() == null || request.getLicenseNumber().isBlank())) {
            throw new BadRequestException("License number required to register a doctor.");
        }

        // 2. Load and validate roles from database
        List<Role> roles = requestedRoleNames.stream()
                .map(roleRepo::findByName)
                .flatMap(Optional::stream)
                .toList();

        if (roles.isEmpty()) {
            throw new NotFoundException("Registration failed: Requested roles were not found in the database.");
        }

        // 3. Create and save new user entity
        User newUser = User.builder()
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .name(request.getName())
                .roles(roles)
                .authProvider(AuthProvider.LOCAL)
                .build();

        User savedUser = userRepo.save(newUser);

        log.info("New user registered: {} with {} roles.", savedUser.getEmail(), roles.size());

        // 4. Process Profile Creation
        for (Role role : roles) {
            String roleName = role.getName();

            switch (roleName) {
                case "PATIENT":
                    createPatientProfile(savedUser);
                    log.info("Patient profile created: {}", savedUser.getEmail());
                    break;

                case "DOCTOR":
                    createDoctorProfile(request, savedUser);
                    log.info("Doctor profile created: {}", savedUser.getEmail());
                    break;

                case "ADMIN":
                    log.info("Admin role assigned to user: {}", savedUser.getEmail());
                    break;

                default:
                    log.warn("Assigned role '{}' has no corresponding profile creation logic.", roleName);
                    break;
            }
        }

        // 5. Send welcome email
        sendRegistrationEmail(request, savedUser);

        // 6. Return response
        return ApiResponse.<String>builder()
                .message("Registration successful. A welcome email has been sent to you.")
                .data(savedUser.getEmail())
                .build();
    }

    @Override
    public ApiResponse<LoginResponse> login(LoginRequest loginRequest) {

        String email = loginRequest.getEmail();
        String password = loginRequest.getPassword();

        User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("User Not Found"));

        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new BadRequestException("Password doesn't match");
        }

        String token = jwtService.generateToken(user.getEmail());

        LoginResponse loginResponse = LoginResponse.builder()
                .roles(user.getRoles().stream().map(Role::getName).toList())
                .token(token)
                .build();

        return ApiResponse.<LoginResponse>builder()
                .message("Login Successful")
                .data(loginResponse)
                .build();
    }

    @Override
    @Transactional
    public ApiResponse<?> forgetPassword(String email) {

        User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("User Not Found"));

        passwordResetRepo.deleteByUserId(user.getId());

        String code = codeGenerator.generateUniqueCode();

        PasswordResetCode resetCode = PasswordResetCode.builder()
                .user(user)
                .code(code)
                .expiryDate(calculateExpiryDate())
                .used(false)
                .build();

        passwordResetRepo.save(resetCode);

        // Send reset code email
        NotificationDTO passwordResetEmail = NotificationDTO.builder()
                .recipient(user.getEmail())
                .subject("DocHelp: Password Reset Code")
                .templateName("password-reset")
                .templateVariables(Map.of(
                        "name", user.getName(),
                        "resetLink", resetLink + code
                ))
                .build();

        notificationService.sendEmail(passwordResetEmail, user);

        return ApiResponse.builder()
                .message("Password reset code sent to your email")
                .build();
    }

    @Override
    @Transactional
    public ApiResponse<?> updatePasswordViaResetCode(ResetPasswordRequest resetPasswordRequest) {

        String code = resetPasswordRequest.getCode();
        String newPassword = resetPasswordRequest.getNewPassword();

        log.info("Processing password reset with code: {}", code);

        // Find and validate code
        PasswordResetCode resetCode = passwordResetRepo.findByCode(code)
                .orElseThrow(() -> new BadRequestException("Invalid reset code"));

        // Expiration Check using Instant
        if (resetCode.getExpiryDate().isBefore(Instant.now())) {
            passwordResetRepo.delete(resetCode);
            throw new BadRequestException("Reset code has expired");
        }

        // Update password
        User user = resetCode.getUser();
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepo.save(user);

        // Remove code after use
        passwordResetRepo.delete(resetCode);

        // Send confirmation notification
        NotificationDTO passwordResetEmail = NotificationDTO.builder()
                .recipient(user.getEmail())
                .subject("DocHelp: Password Updated Successfully")
                .templateName("password-update-confirmation")
                .templateVariables(Map.of(
                        "name", user.getName()
                ))
                .build();

        notificationService.sendEmail(passwordResetEmail, user);

        return ApiResponse.builder()
                .message("Password updated successfully")
                .build();
    }

    @Override
    @Transactional
    public ApiResponse<LoginResponse> loginRegisterByGoogleOAuth2(OAuth2AuthenticationToken authenticationToken) {

        if (authenticationToken == null) {
            log.error("OAuth2AuthenticationToken is null.");
            throw new BadRequestException("Authentication token is missing");
        }

        OAuth2User oAuth2User = authenticationToken.getPrincipal();
        String email = oAuth2User.getAttribute("email");
        String firstName = oAuth2User.getAttribute("given_name");

        if (email == null) {
            throw new BadRequestException("Email not provided by OAuth2 Provider");
        }

        User user = userRepo.findByEmail(email.toLowerCase()).orElse(null);

        if (user == null) {
            Role defaultRole = roleRepo.findByName("PATIENT")
                    .orElseThrow(() -> new NotFoundException("PATIENT role Not Found"));

            User userToSave = User.builder()
                    .name(firstName != null ? firstName : "User")
                    .email(email.toLowerCase())
                    .roles(List.of(defaultRole))
                    .authProvider(AuthProvider.GOOGLE)
                    .build();

            user = userRepo.save(userToSave);

            createPatientProfile(user);

            RegistrationRequest registrationRequest = new RegistrationRequest();
            registrationRequest.setName(user.getName());

            sendRegistrationEmail(registrationRequest, user);
        }

        String token = jwtService.generateToken(user.getEmail());

        List<String> roleNames = user.getRoles().stream()
                .map(Role::getName)
                .toList();

        LoginResponse loginData = LoginResponse.builder()
                .token(token)
                .roles(roleNames)
                .build();

        return ApiResponse.<LoginResponse>builder()
                .message("Login Successful")
                .data(loginData)
                .build();
    }

    private void createPatientProfile(User user) {
        Patient patient = Patient.builder()
                .user(user)
                .build();

        patientRepo.save(patient);
        log.info("Patient profile created for user ID: {}", user.getId());
    }

    private void createDoctorProfile(RegistrationRequest request, User user) {
        Doctor doctor = Doctor.builder()
                .specialization(request.getSpecialization())
                .licenseNumber(request.getLicenseNumber())
                .user(user)
                .build();

        doctorRepo.save(doctor);
        log.info("Doctor profile created for user ID: {}", user.getId());
    }

    private void sendRegistrationEmail(RegistrationRequest request, User user) {
        log.info("Sending welcome email to: {}", user.getEmail());

        NotificationDTO welcomeEmail = NotificationDTO.builder()
                .recipient(user.getEmail())
                .subject("Welcome to DocHelp!")
                .templateName("welcome")
                .message("Thank you for registering. Your account is ready.")
                .templateVariables(Map.of(
                        "name", request.getName() != null ? request.getName() : user.getName(),
                        "loginLink", loginLink
                ))
                .build();

        notificationService.sendEmail(welcomeEmail, user);
    }

    private Instant calculateExpiryDate() {
        return Instant.now().plusSeconds(5 * 60 * 60);
    }
}