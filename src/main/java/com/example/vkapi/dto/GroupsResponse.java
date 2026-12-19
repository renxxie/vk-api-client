package com.example.vkapi.dto;

import java.util.List;

public record GroupsResponse(int count, List<Group> items) {}
