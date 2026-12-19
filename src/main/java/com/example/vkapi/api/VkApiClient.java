package com.example.vkapi.api;

import com.example.vkapi.config.ConfigReader;
import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

public class VkApiClient {

  private static final Logger LOG = Logger.getLogger(VkApiClient.class.getName());
  private static final String ACCESS_TOKEN_PARAM = "access_token";

  private final HttpClient httpClient;
  private final Gson gson;
  private final String baseUrl;
  private final String token;
  private final String apiVersion;
  private final long requestDelayMs;
  private final Duration requestTimeout;

  public VkApiClient() {
    this.baseUrl = ConfigReader.getBaseUrl();
    this.token = ConfigReader.getToken();
    this.apiVersion = ConfigReader.getApiVersion();
    this.requestDelayMs = ConfigReader.getRequestDelayMs();
    this.requestTimeout = Duration.ofSeconds(ConfigReader.getTimeoutSeconds());
    this.httpClient = HttpClient.newBuilder().connectTimeout(requestTimeout).build();
    this.gson =
        new GsonBuilder()
            .setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES)
            .create();
  }

  public JsonElement call(String method, Map<String, String> params) {
    JsonObject root = callRaw(method, params);
    if (!root.has("response")) {
      throw new VkApiException("Unexpected VK API response: " + root);
    }
    return root.get("response");
  }

  public JsonObject callRaw(String method, Map<String, String> params) {
    Map<String, String> allParams = new LinkedHashMap<>(params);
    allParams.put(ACCESS_TOKEN_PARAM, token);
    allParams.put("v", apiVersion);

    String url = baseUrl + method + "?" + buildQuery(allParams);
    sleepBeforeRequest();

    long startNanos = System.nanoTime();
    HttpResponse<String> response = sendRequest(url);
    long durationMs = (System.nanoTime() - startNanos) / 1_000_000;

    String body = response.body() == null ? "" : response.body();
    LOG.info(
        String.format(
            "GET %s (%dms, %d chars, HTTP %d)",
            maskToken(url), durationMs, body.length(), response.statusCode()));

    if (response.statusCode() != 200) {
      throw new VkApiException("HTTP error " + response.statusCode() + " for " + method);
    }

    JsonObject root = parseJson(body);
    if (root.has("error")) {
      JsonObject error = root.getAsJsonObject("error");
      int errorCode = error.has("error_code") ? error.get("error_code").getAsInt() : 0;
      String errorMessage =
          error.has("error_msg") ? error.get("error_msg").getAsString() : "Unknown error";
      LOG.log(Level.SEVERE, "VK API Error [" + errorCode + "]: " + errorMessage);
      throw new VkApiException("VK API Error [" + errorCode + "]: " + errorMessage);
    }
    return root;
  }

  public <T> T call(String method, Map<String, String> params, Class<T> responseType) {
    return gson.fromJson(call(method, params), responseType);
  }

  public <T> T convert(JsonElement element, Class<T> type) {
    return gson.fromJson(element, type);
  }

  private HttpResponse<String> sendRequest(String url) {
    HttpRequest request =
        HttpRequest.newBuilder().uri(URI.create(url)).timeout(requestTimeout).GET().build();
    try {
      return httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new VkApiException("Request interrupted: " + e.getMessage(), e);
    } catch (IOException e) {
      throw new VkApiException("HTTP request failed: " + e.getMessage(), e);
    }
  }

  private JsonObject parseJson(String body) {
    try {
      return JsonParser.parseString(body).getAsJsonObject();
    } catch (RuntimeException e) {
      throw new VkApiException("Failed to parse VK API response: " + e.getMessage(), e);
    }
  }

  private void sleepBeforeRequest() {
    if (requestDelayMs <= 0) {
      return;
    }
    try {
      Thread.sleep(requestDelayMs);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new VkApiException("Request interrupted: " + e.getMessage(), e);
    }
  }

  private String buildQuery(Map<String, String> params) {
    return params.entrySet().stream()
        .map(entry -> encode(entry.getKey()) + "=" + encode(entry.getValue()))
        .collect(Collectors.joining("&"));
  }

  private String encode(String value) {
    return URLEncoder.encode(value, StandardCharsets.UTF_8);
  }

  // Маскируем токен перед логированием
  private String maskToken(String url) {
    return url.replaceAll(ACCESS_TOKEN_PARAM + "=[^&]+", ACCESS_TOKEN_PARAM + "=***");
  }
}
