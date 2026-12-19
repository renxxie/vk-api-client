package com.example.vkapi.statistics;

public record StatisticsReport(UserInfo user, UserStatistics statistics, String generatedAt) {}
