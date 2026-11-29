package com.ranjan.dochelp.role.controller;

import com.ranjan.dochelp.response.ApiResponse;
import com.ranjan.dochelp.role.entity.Role;
import com.ranjan.dochelp.role.service.RoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/roles")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('ADMIN')")
public class RoleController {

    private final RoleService roleService;

    @PostMapping
    public ResponseEntity<ApiResponse<Role>> createRole(@RequestBody Role roleRequest) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(roleService.createRole(roleRequest));
    }

    @PutMapping
    public ResponseEntity<ApiResponse<Role>> updateRole(@RequestBody Role roleRequest) {

        return ResponseEntity.ok(
                roleService.updateRole(roleRequest)
        );
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<Role>>> getAllRoles() {

        return ResponseEntity.ok(
                roleService.getAllRoles()
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteRole(@PathVariable Long id) {

        return ResponseEntity.ok(
                roleService.deleteRole(id)
        );
    }
}