package com.example.vkapi.statistics;

import java.util.List;

public record FriendsStatistics(
    int total,
    List<CityCount> topCities,
    double closedProfilesPercent,
    double averageFriendsFirst50) {}
