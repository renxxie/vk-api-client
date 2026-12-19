package com.example.vkapi.dto;

import java.util.List;

public record CitiesResponse(int count, List<City> items) {}
