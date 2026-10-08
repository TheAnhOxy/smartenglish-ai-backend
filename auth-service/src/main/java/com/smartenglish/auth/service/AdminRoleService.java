package com.smartenglish.auth.service;

import com.smartenglish.auth.dto.request.RoleCreateRequestDTO;
import com.smartenglish.auth.dto.request.RoleUpdateRequestDTO;
import com.smartenglish.auth.dto.response.RoleResponseDTO;

import java.util.List;
import java.util.Map;

public interface AdminRoleService {

    List<RoleResponseDTO> getAllRoles();

    RoleResponseDTO getRoleById(String id);

    RoleResponseDTO createRole(RoleCreateRequestDTO request, Long actorId);

    RoleResponseDTO updateRole(String id, RoleUpdateRequestDTO request, Long actorId);

    void deleteRole(String id, Long actorId);

    RoleResponseDTO resetRoleDefaults(String id, Long actorId);

    List<Map<String, Object>> getPermissionGroups();
}
