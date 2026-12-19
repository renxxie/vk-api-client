package com.example.vkapi.dto;

import java.util.List;

public record FriendsResponse(int count, List<Friend> items) {}
