package com.example.vkapi.statistics;

public record UserStatistics(
    FriendsStatistics friends, GroupsStatistics groups, PostsStatistics posts) {}
