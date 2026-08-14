package com.ranjan.dochelp.users.service;

import com.ranjan.dochelp.response.ApiResponse;
import com.ranjan.dochelp.users.dto.LoginRequest;
import com.ranjan.dochelp.users.dto.LoginResponse;
import com.ranjan.dochelp.users.dto.RegistrationRequest;
import com.ranjan.dochelp.users.dto.ResetPasswordRequest;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;

public interface AuthService {

    ApiResponse<String> register(RegistrationRequest request);

    ApiResponse<LoginResponse> login(LoginRequest loginRequest);

    ApiResponse<?> forgetPassword(String email);

    ApiResponse<?> updatePasswordViaResetCode(ResetPasswordRequest resetPasswordRequest);


    ApiResponse<LoginResponse> loginRegisterByGoogleOAuth2(OAuth2AuthenticationToken authenticationToken);

}
