package com.example.vkapi.statistics;

import java.util.List;

public record GroupsStatistics(
    int total,
    List<GroupInfo> top10Groups,
    double averageSize,
    GroupInfo smallestGroup,
    GroupInfo largestGroup) {}
