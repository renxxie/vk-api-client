package com.example.vkapi.dto;

public record Post(
    long id,
    long ownerId,
    String text,
    String postType,
    Likes likes,
    Reposts reposts,
    Comments comments,
    Long date) {}
