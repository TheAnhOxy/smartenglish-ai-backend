package com.smartenglish.auth.service;

import com.smartenglish.auth.dto.response.PageResponseDTO;
import com.smartenglish.auth.dto.response.TeacherRegistrationResponseDTO;

public interface AdminTeacherService {

    PageResponseDTO<TeacherRegistrationResponseDTO> getRegistrations(String status, int page, int size);

    TeacherRegistrationResponseDTO approveRegistration(Long id, String note);

    TeacherRegistrationResponseDTO rejectRegistration(Long id, String note);

    long countPendingRegistrations();

    void deleteRegistration(Long id);
}
