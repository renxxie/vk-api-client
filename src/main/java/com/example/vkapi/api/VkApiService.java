package com.example.vkapi.api;

import com.example.vkapi.config.ConfigReader;
import com.example.vkapi.dto.CitiesResponse;
import com.example.vkapi.dto.City;
import com.example.vkapi.dto.Counters;
import com.example.vkapi.dto.Friend;
import com.example.vkapi.dto.FriendsResponse;
import com.example.vkapi.dto.Group;
import com.example.vkapi.dto.GroupsResponse;
import com.example.vkapi.dto.Post;
import com.example.vkapi.dto.UserSearchResponse;
import com.example.vkapi.dto.UserSearchResult;
import com.example.vkapi.dto.WallResponse;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

public class VkApiService {

  private static final Logger LOG = Logger.getLogger(VkApiService.class.getName());
  // VK отдаёт по городу около 500 записей на запрос, поэтому ищем по буквам и цифрам
  private static final String SEARCH_QUERIES = "абвгдеёжзийклмнопрстуфхцчшщъыьэюя0123456789";
  // execute принимает не больше 25 вызовов API
  private static final int EXECUTE_BATCH_SIZE = 25;

  private final VkApiClient client;
  private final int usersPageSize;
  private final int friendsPageSize;
  private final int groupsPageSize;

  public VkApiService(VkApiClient client) {
    this.client = client;
    this.usersPageSize = ConfigReader.getUsersPageSize();
    this.friendsPageSize = ConfigReader.getFriendsPageSize();
    this.groupsPageSize = ConfigReader.getGroupsPageSize();
  }

  public City findCity(String cityName) {
    Map<String, String> params = new LinkedHashMap<>();
    params.put("q", cityName);
    params.put("country_id", "1");
    params.put("count", "10");

    JsonElement response = client.call("database.getCities", params);
    List<City> cities = parseCities(response);
    City city =
        cities.stream()
            .filter(c -> cityName.equalsIgnoreCase(c.title()))
            .findFirst()
            .orElse(cities.isEmpty() ? null : cities.get(0));
    if (city == null) {
      throw new VkApiException("City not found: " + cityName);
    }
    LOG.info("City resolved: " + city.title() + " (id: " + city.id() + ")");
    return city;
  }

  public List<UserSearchResult> getUsersFromCity(int cityId, int minCount) {
    Map<Long, UserSearchResult> uniqueUsers = new LinkedHashMap<>();

    for (char queryChar : SEARCH_QUERIES.toCharArray()) {
      if (uniqueUsers.size() >= minCount) {
        break;
      }
      String query = String.valueOf(queryChar);
      int offset = 0;

      while (uniqueUsers.size() < minCount) {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("city", String.valueOf(cityId));
        params.put("q", query);
        params.put("count", String.valueOf(usersPageSize));
        params.put("offset", String.valueOf(offset));
        params.put("fields", "city");

        UserSearchResponse response = client.call("users.search", params, UserSearchResponse.class);
        List<UserSearchResult> items = response.items() == null ? List.of() : response.items();
        if (items.isEmpty()) {
          break;
        }
        int before = uniqueUsers.size();
        for (UserSearchResult user : items) {
          uniqueUsers.putIfAbsent(user.id(), user);
        }
        offset += items.size();
        LOG.info(
            "users.search q='"
                + query
                + "' offset="
                + (offset - items.size())
                + ": "
                + items.size()
                + " items, +"
                + (uniqueUsers.size() - before)
                + " new, total "
                + uniqueUsers.size());

        if (offset >= response.count()) {
          break;
        }
      }
    }

    if (uniqueUsers.size() < minCount) {
      LOG.warning("Collected only " + uniqueUsers.size() + " users, required " + minCount);
    }
    return new ArrayList<>(uniqueUsers.values());
  }

  public List<UserSearchResult> enrichUsersWithFriendsCounts(List<UserSearchResult> users) {
    List<Long> openUserIds =
        users.stream()
            .filter(user -> !Boolean.TRUE.equals(user.isClosed()))
            .map(UserSearchResult::id)
            .toList();
    Map<Long, Integer> friendsCounts = loadFriendsCounts(openUserIds);

    return users.stream()
        .map(user -> {
          Integer friendsCount = friendsCounts.get(user.id());
          if (friendsCount == null) {
            return user;
          }
          return new UserSearchResult(
              user.id(),
              user.firstName(),
              user.lastName(),
              user.city(),
              user.isClosed(),
              new Counters(friendsCount));
        })
        .toList();
  }

  // counters.friends в списке не приходит, а лимит метода 5000 вызовов в сутки
  public List<Friend> enrichFriendsWithCounts(List<Friend> friends, int limit) {
    int end = Math.min(limit, friends.size());
    List<Long> openFriendIds =
        friends.subList(0, end).stream()
            .filter(friend -> !Boolean.TRUE.equals(friend.isClosed()))
            .map(Friend::id)
            .toList();
    Map<Long, Integer> friendsCounts = loadFriendsCounts(openFriendIds);

    return friends.stream()
        .map(friend -> {
          Integer friendsCount = friendsCounts.get(friend.id());
          if (friendsCount == null) {
            return friend;
          }
          return new Friend(
              friend.id(),
              friend.firstName(),
              friend.lastName(),
              friend.city(),
              friend.isClosed(),
              new Counters(friendsCount));
        })
        .toList();
  }

  private Map<Long, Integer> loadFriendsCounts(List<Long> userIds) {
    Map<Long, Integer> friendsCounts = new HashMap<>();

    for (int start = 0; start < userIds.size(); start += EXECUTE_BATCH_SIZE) {
      List<Long> batch =
          userIds.subList(start, Math.min(start + EXECUTE_BATCH_SIZE, userIds.size()));
      // Берём только count, чтобы ответ execute был меньше
      String code =
          batch.stream()
              .map(id ->
                  String.format(
                      "API.friends.get({\"user_id\": \"%d\", \"count\": \"0\"}).count", id))
              .collect(Collectors.joining(", ", "return [", "];"));
      Map<String, String> params = new LinkedHashMap<>();
      params.put("code", code);

      JsonObject root = client.callRaw("execute", params);
      logExecuteErrors(root);

      JsonElement response = root.get("response");
      if (response == null || !response.isJsonArray()) {
        break;
      }
      JsonArray counts = response.getAsJsonArray();
      int loadedInBatch = 0;
      for (int i = 0; i < counts.size() && i < batch.size(); i++) {
        JsonElement countElement = counts.get(i);
        // Для закрытых профилей приходит null
        if (countElement != null
            && countElement.isJsonPrimitive()
            && countElement.getAsJsonPrimitive().isNumber()) {
          friendsCounts.put(batch.get(i), countElement.getAsInt());
          loadedInBatch++;
        }
      }
      LOG.info("Friends counts loaded: " + friendsCounts.size() + " / " + userIds.size());

      // Весь батч null - скорее всего лимит метода, дальше идти нет смысла
      if (loadedInBatch == 0) {
        LOG.warning("VK returned no friends counts for batch, stopping early");
        break;
      }
    }
    return friendsCounts;
  }

  private void logExecuteErrors(JsonObject root) {
    if (!root.has("execute_errors")) {
      return;
    }
    for (JsonElement errorElement : root.getAsJsonArray("execute_errors")) {
      JsonObject error = errorElement.getAsJsonObject();
      int code = error.has("error_code") ? error.get("error_code").getAsInt() : 0;
      String message =
          error.has("error_msg") ? error.get("error_msg").getAsString() : "Unknown error";
      LOG.log(Level.SEVERE, "VK API Error [" + code + "]: " + message);
    }
  }

  public List<Friend> getFriends(long userId) {
    return loadAllPages(offset -> {
      Map<String, String> params = new LinkedHashMap<>();
      params.put("user_id", String.valueOf(userId));
      params.put("count", String.valueOf(friendsPageSize));
      params.put("offset", String.valueOf(offset));
      params.put("fields", "city");

      FriendsResponse response = client.call("friends.get", params, FriendsResponse.class);
      return new Page<>(response.count(), response.items());
    });
  }

  public List<Group> getGroups(long userId) {
    return loadAllPages(offset -> {
      Map<String, String> params = new LinkedHashMap<>();
      params.put("user_id", String.valueOf(userId));
      params.put("extended", "1");
      params.put("count", String.valueOf(groupsPageSize));
      params.put("offset", String.valueOf(offset));
      params.put("fields", "members_count");

      GroupsResponse response = client.call("groups.get", params, GroupsResponse.class);
      return new Page<>(response.count(), response.items());
    });
  }

  public List<Post> getWallPosts(long userId, int count) {
    Map<String, String> params = new LinkedHashMap<>();
    params.put("owner_id", String.valueOf(userId));
    params.put("count", String.valueOf(count));

    WallResponse response = client.call("wall.get", params, WallResponse.class);
    return response.items() == null ? List.of() : response.items();
  }

  private <T> List<T> loadAllPages(IntFunction<Page<T>> pageLoader) {
    List<T> result = new ArrayList<>();
    int offset = 0;

    while (true) {
      Page<T> page = pageLoader.apply(offset);
      List<T> items = page.items() == null ? List.of() : page.items();
      if (items.isEmpty()) {
        break;
      }
      result.addAll(items);
      offset += items.size();
      if (offset >= page.count()) {
        break;
      }
    }
    return result;
  }

  private List<City> parseCities(JsonElement response) {
    if (response.isJsonArray()) {
      return Arrays.asList(client.convert(response, City[].class));
    }
    CitiesResponse citiesResponse = client.convert(response, CitiesResponse.class);
    return citiesResponse.items() == null ? List.of() : citiesResponse.items();
  }

  private record Page<T>(int count, List<T> items) {}
}
