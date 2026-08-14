package com.ranjan.dochelp.users.service.impl;

import com.ranjan.dochelp.exceptions.BadRequestException;
import com.ranjan.dochelp.exceptions.NotFoundException;
import com.ranjan.dochelp.notification.dto.NotificationDTO;
import com.ranjan.dochelp.notification.service.NotificationService;
import com.ranjan.dochelp.response.ApiResponse;
import com.ranjan.dochelp.users.dto.UpdatePasswordRequest;
import com.ranjan.dochelp.users.dto.UserDTO;
import com.ranjan.dochelp.users.entity.User;
import com.ranjan.dochelp.users.repo.UserRepo;
import com.ranjan.dochelp.users.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserServiceImpl implements UserService {

    private final UserRepo userRepo;
    private final ModelMapper modelMapper;
    private final PasswordEncoder passwordEncoder;
    private final NotificationService notificationService;

    private final String uploadDir = "uploads/profile-pictures/";

    @Override
    public User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new NotFoundException("User is not authenticated.");
        }
        String email = authentication.getName();

        return userRepo.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("User not found."));
    }

    @Override
    public ApiResponse<UserDTO> getMyUserDetails() {
        User user = getCurrentUser();
        UserDTO userDTO = modelMapper.map(user, UserDTO.class);

        return ApiResponse.<UserDTO>builder()
                .message("User details retrieved successfully.")
                .data(userDTO)
                .build();
    }

    @Override
    public ApiResponse<UserDTO> getUserById(Long userId) {
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found with ID: " + userId));

        UserDTO userDTO = modelMapper.map(user, UserDTO.class);

        return ApiResponse.<UserDTO>builder()
                .message("User details retrieved successfully.")
                .data(userDTO)
                .build();
    }

    @Override
    public ApiResponse<List<UserDTO>> getAllUsers() {
        List<UserDTO> userDTOs = userRepo.findAll().stream()
                .map(user -> modelMapper.map(user, UserDTO.class))
                .toList();

        return ApiResponse.<List<UserDTO>>builder()
                .message("All users retrieved successfully.")
                .data(userDTOs)
                .build();
    }

    @Override
    public ApiResponse<?> updatePassword(UpdatePasswordRequest updatePasswordRequest) {
        User user = getCurrentUser();

        String newPassword = updatePasswordRequest.getNewPassword();
        String oldPassword = updatePasswordRequest.getOldPassword();

        if (oldPassword == null || newPassword == null) {
            throw new BadRequestException("Old and new password required.");
        }

        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new BadRequestException("Old password is incorrect.");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepo.save(user);

        // Send password change notification email
        NotificationDTO notificationDTO = NotificationDTO.builder()
                .recipient(user.getEmail())
                .subject("DocHelp: Your Password Was Successfully Changed")
                .templateName("password-change")
                .templateVariables(Map.of("name", user.getName()))
                .build();

        notificationService.sendEmail(notificationDTO, user);

        return ApiResponse.builder()
                .message("Password changed successfully.")
                .build();
    }

    @Override
    public ApiResponse<?> uploadProfilePicture(MultipartFile file) {
        User user = getCurrentUser();

        try {
            Path uploadPath = Paths.get(uploadDir);

            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            // Clean up existing profile picture if available
            if (user.getProfilePictureUrl() != null && !user.getProfilePictureUrl().isEmpty()) {
                try {
                    Path oldFile = Paths.get(user.getProfilePictureUrl());
                    Files.deleteIfExists(oldFile);
                } catch (Exception e) {
                    log.warn("Failed to delete previous profile picture for user {}: {}", user.getId(), e.getMessage());
                }
            }

            // Generate unique filename
            String originalFileName = file.getOriginalFilename();
            String fileExtension = "";

            if (originalFileName != null && originalFileName.contains(".")) {
                fileExtension = originalFileName.substring(originalFileName.lastIndexOf("."));
            }

            String newFileName = UUID.randomUUID() + fileExtension;
            Path filePath = uploadPath.resolve(newFileName);

            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

            String fileUrl = "/" + uploadDir + newFileName;

            user.setProfilePictureUrl(fileUrl);
            userRepo.save(user);

            return ApiResponse.builder()
                    .message("Profile picture uploaded successfully.")
                    .data(fileUrl)
                    .build();

        } catch (IOException e) {
            log.error("Error occurred while saving profile picture for user ID {}: {}", user.getId(), e.getMessage());
            throw new BadRequestException("Could not store profile picture file. Please try again.");
        }
    }
}