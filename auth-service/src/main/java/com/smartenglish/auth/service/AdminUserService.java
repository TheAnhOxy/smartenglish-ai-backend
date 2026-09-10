package com.smartenglish.auth.service;

import com.smartenglish.auth.dto.request.UserCreateRequestDTO;
import com.smartenglish.auth.dto.request.UserUpdateRequestDTO;
import com.smartenglish.auth.dto.response.PageResponseDTO;
import com.smartenglish.auth.dto.response.UserResponseDTO;

public interface AdminUserService {

    PageResponseDTO<UserResponseDTO> getUsers(
            int page,
            int size,
            String search,
            String role,
            String plan,
            String sortBy,
            String sortDir
    );

    UserResponseDTO getUserById(Long id);

    UserResponseDTO createUser(UserCreateRequestDTO request);

    UserResponseDTO updateUser(Long id, UserUpdateRequestDTO request);

    UserResponseDTO toggleLockUser(Long id, boolean lock);

    void deleteUser(Long id);
}
