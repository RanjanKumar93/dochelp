package com.ranjan.dochelp.users.service;

import com.ranjan.dochelp.response.ApiResponse;
import com.ranjan.dochelp.users.dto.UpdatePasswordRequest;
import com.ranjan.dochelp.users.dto.UserDTO;
import com.ranjan.dochelp.users.entity.User;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface UserService {

    User getCurrentUser();

    ApiResponse<UserDTO> getMyUserDetails();

    ApiResponse<UserDTO> getUserById(Long userId);

    ApiResponse<List<UserDTO>> getAllUsers();

    ApiResponse<?> updatePassword(UpdatePasswordRequest updatePasswordRequest);

    ApiResponse<?> uploadProfilePicture(MultipartFile file);
}
