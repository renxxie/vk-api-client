package com.example.vkapi.api;

public class VkApiException extends RuntimeException {

  public VkApiException(String message) {
    super(message);
  }

  public VkApiException(String message, Throwable cause) {
    super(message, cause);
  }
}
