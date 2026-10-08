package com.smartenglish.auth.service;

import com.smartenglish.auth.dto.response.AdminActiveUsersDTO;
import com.smartenglish.auth.dto.response.AdminDashboardOverviewDTO;
import com.smartenglish.auth.dto.response.AdminFeatureUsageDTO;
import com.smartenglish.auth.dto.response.AdminRecentActivityDTO;

import java.util.List;

public interface AdminStatsService {

    AdminDashboardOverviewDTO getOverview();

    List<AdminActiveUsersDTO> getActiveUsers();

    List<AdminFeatureUsageDTO> getFeatureUsage();

    List<AdminRecentActivityDTO> getRecentActivity(int limit);
}
