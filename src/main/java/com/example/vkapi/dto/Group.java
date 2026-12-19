package com.example.vkapi.dto;

public record Group(
    long id, String name, String screenName, Integer membersCount, Integer isClosed) {}
