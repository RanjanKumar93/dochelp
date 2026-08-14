package com.ranjan.dochelp.role.service;

import com.ranjan.dochelp.response.ApiResponse;
import com.ranjan.dochelp.role.entity.Role;

import java.util.List;

public interface RoleService {

    ApiResponse<Role> createRole(Role roleRequest);

    ApiResponse<Role> updateRole(Role roleRequest);

    ApiResponse<List<Role>> getAllRoles();

    ApiResponse<Void> deleteRole(Long id);
}