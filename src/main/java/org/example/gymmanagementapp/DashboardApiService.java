package org.example.gymmanagementapp;

public final class DashboardApiService {
    public DashboardMetrics getMetrics() {
        return FitlifeApiClient.getValue("/api/admin/dashboard", DashboardMetrics.class, true);
    }
}
