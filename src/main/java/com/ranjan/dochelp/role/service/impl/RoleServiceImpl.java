package com.ranjan.dochelp.role.service.impl;

import com.ranjan.dochelp.exceptions.NotFoundException;
import com.ranjan.dochelp.response.ApiResponse;
import com.ranjan.dochelp.role.entity.Role;
import com.ranjan.dochelp.role.repo.RoleRepo;
import com.ranjan.dochelp.role.service.RoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RoleServiceImpl implements RoleService {

        private final RoleRepo roleRepo;

    @Override
    public ApiResponse<Role> createRole(Role roleRequest) {

        Role savedRole = roleRepo.save(roleRequest);

        return ApiResponse.<Role>builder()
                .message("Role created successfully")
                .data(savedRole)
                .build();
    }

    @Override
    public ApiResponse<Role> updateRole(Role roleRequest) {

        Role role = roleRepo.findById(roleRequest.getId())
                .orElseThrow(() -> new NotFoundException("Role not found"));

        role.setName(roleRequest.getName());

        Role updatedRole = roleRepo.save(role);

        return ApiResponse.<Role>builder()
                .message("Role updated successfully")
                .data(updatedRole)
                .build();
    }

    @Override
    public ApiResponse<List<Role>> getAllRoles() {

        List<Role> roles = roleRepo.findAll();

        return ApiResponse.<List<Role>>builder()
                .message("Roles retrieved successfully")
                .data(roles)
                .build();
    }

    @Override
    public ApiResponse<Void> deleteRole(Long id) {

        Role role = roleRepo.findById(id)
                .orElseThrow(() -> new NotFoundException("Role not found"));

        roleRepo.delete(role);

        return ApiResponse.<Void>builder()
                .message("Role deleted successfully")
                .build();
    }


}
