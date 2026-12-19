package com.example.vkapi.dto;

public record UserSearchResult(
    long id, String firstName, String lastName, City city, Boolean isClosed, Counters counters) {}
