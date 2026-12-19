package com.example.vkapi.dto;

public record Friend(
    long id, String firstName, String lastName, City city, Boolean isClosed, Counters counters) {}
