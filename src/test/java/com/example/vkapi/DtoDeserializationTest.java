package com.example.vkapi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.vkapi.dto.FriendsResponse;
import com.example.vkapi.dto.GroupsResponse;
import com.example.vkapi.dto.Post;
import com.example.vkapi.dto.UserSearchResponse;
import com.example.vkapi.dto.WallResponse;
import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.junit.jupiter.api.Test;

class DtoDeserializationTest {

  private final Gson gson =
      new GsonBuilder()
          .setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES)
          .create();

  @Test
  void deserializesUserSearchResponse() {
    String json =
        """
        {
          "count": 2,
          "items": [
            {
              "id": 100,
              "first_name": "Иван",
              "last_name": "Иванов",
              "is_closed": false,
              "city": {"id": 1, "title": "Москва"},
              "counters": {"friends": 523, "photos": 10}
            },
            {
              "id": 101,
              "first_name": "Пётр",
              "last_name": "Петров",
              "is_closed": true
            }
          ]
        }
        """;

    UserSearchResponse response = gson.fromJson(json, UserSearchResponse.class);

    assertEquals(2, response.count());
    assertEquals(2, response.items().size());
    assertEquals("Иван", response.items().get(0).firstName());
    assertEquals("Москва", response.items().get(0).city().title());
    assertEquals(523, response.items().get(0).counters().friends());
    assertFalse(response.items().get(0).isClosed());
    assertTrue(response.items().get(1).isClosed());
    assertNull(response.items().get(1).city());
  }

  @Test
  void deserializesFriendsResponse() {
    String json =
        """
        {
          "count": 1,
          "items": [
            {
              "id": 200,
              "first_name": "Анна",
              "last_name": "Сидорова",
              "city": {"id": 2, "title": "Казань"},
              "counters": {"friends": 789}
            }
          ]
        }
        """;

    FriendsResponse response = gson.fromJson(json, FriendsResponse.class);

    assertEquals(1, response.count());
    assertEquals("Анна", response.items().get(0).firstName());
    assertEquals("Казань", response.items().get(0).city().title());
    assertEquals(789, response.items().get(0).counters().friends());
  }

  @Test
  void deserializesWallResponse() {
    String json =
        """
        {
          "count": 1,
          "items": [
            {
              "id": 300,
              "owner_id": 100,
              "text": "Текст поста",
              "post_type": "copy",
              "likes": {"count": 10},
              "reposts": {"count": 5},
              "comments": {"count": 2},
              "date": 1700000000
            }
          ]
        }
        """;

    WallResponse response = gson.fromJson(json, WallResponse.class);

    Post post = response.items().get(0);
    assertEquals(300, post.id());
    assertEquals(100, post.ownerId());
    assertEquals("copy", post.postType());
    assertEquals(10, post.likes().count());
    assertEquals(5, post.reposts().count());
    assertEquals(2, post.comments().count());
  }

  @Test
  void deserializesGroupsResponseWithNumericIsClosed() {
    String json =
        """
        {
          "count": 1,
          "items": [
            {
              "id": 10,
              "name": "Программисты",
              "screen_name": "prog",
              "members_count": 150000,
              "is_closed": 0
            }
          ]
        }
        """;

    GroupsResponse response = gson.fromJson(json, GroupsResponse.class);

    assertEquals(1, response.count());
    assertEquals("Программисты", response.items().get(0).name());
    assertEquals(150000, response.items().get(0).membersCount());
    assertEquals(0, response.items().get(0).isClosed());
  }
}
