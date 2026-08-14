package com.ranjan.dochelp.users.dto;

import lombok.Data;

@Data
public class ResetPasswordRequest {

    //will be used to request for forgot password
    private String email;

    //will be used to set new password
    private String code;
    private String newPassword;

}