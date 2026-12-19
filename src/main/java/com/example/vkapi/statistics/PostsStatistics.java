package com.example.vkapi.statistics;

import java.util.List;
import java.util.Map;

public record PostsStatistics(
    int total,
    double averageActivity,
    List<PostInfo> top3Posts,
    double averageTextLength,
    Map<String, Long> postTypes) {}
