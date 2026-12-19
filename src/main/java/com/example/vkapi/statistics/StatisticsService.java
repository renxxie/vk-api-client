package com.example.vkapi.statistics;

import com.example.vkapi.dto.Friend;
import com.example.vkapi.dto.Group;
import com.example.vkapi.dto.Post;
import com.example.vkapi.dto.UserSearchResult;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class StatisticsService {

  public UserSearchResult selectUserWithMostFriends(List<UserSearchResult> users) {
    return users.stream()
        .filter(user -> !Boolean.TRUE.equals(user.isClosed()))
        .filter(user -> user.counters() != null && user.counters().friends() != null)
        .max(Comparator.comparingInt(user -> user.counters().friends()))
        .orElseThrow(() ->
            new IllegalStateException("No open user profile with available friends count found"));
  }

  public UserStatistics calculateStatistics(
      List<Friend> friends, List<Group> groups, List<Post> posts) {
    return new UserStatistics(
        calculateFriendsStatistics(friends),
        calculateGroupsStatistics(groups),
        calculatePostsStatistics(posts));
  }

  public FriendsStatistics calculateFriendsStatistics(List<Friend> friends) {
    int total = friends.size();

    Map<String, Long> cityCounts =
        friends.stream()
            .filter(friend -> friend.city() != null && friend.city().title() != null)
            .collect(Collectors.groupingBy(friend -> friend.city().title(), Collectors.counting()));

    List<CityCount> topCities =
        cityCounts.entrySet().stream()
            .sorted(
                Map.Entry.<String, Long>comparingByValue()
                    .reversed()
                    .thenComparing(Map.Entry.comparingByKey()))
            .limit(5)
            .map(entry ->
                new CityCount(
                    entry.getKey(), entry.getValue().intValue(), percent(entry.getValue(), total)))
            .toList();

    long closedCount =
        friends.stream().filter(friend -> Boolean.TRUE.equals(friend.isClosed())).count();
    double closedProfilesPercent = percent(closedCount, total);

    double averageFriendsFirst50 =
        round1(
            friends.stream()
                .limit(50)
                .filter(friend -> !Boolean.TRUE.equals(friend.isClosed()))
                .filter(friend -> friend.counters() != null && friend.counters().friends() != null)
                .mapToInt(this::friendCount)
                .average()
                .orElse(0.0));

    return new FriendsStatistics(total, topCities, closedProfilesPercent, averageFriendsFirst50);
  }

  public GroupsStatistics calculateGroupsStatistics(List<Group> groups) {
    int total = groups.size();

    List<GroupInfo> top10Groups =
        groups.stream()
            .sorted(Comparator.comparingInt(this::membersCount).reversed())
            .limit(10)
            .map(this::toGroupInfo)
            .toList();

    double averageSize = round1(groups.stream().mapToInt(this::membersCount).average().orElse(0.0));

    GroupInfo smallestGroup =
        groups.stream()
            .min(Comparator.comparingInt(this::membersCount))
            .map(this::toGroupInfo)
            .orElse(null);

    GroupInfo largestGroup =
        groups.stream()
            .max(Comparator.comparingInt(this::membersCount))
            .map(this::toGroupInfo)
            .orElse(null);

    return new GroupsStatistics(total, top10Groups, averageSize, smallestGroup, largestGroup);
  }

  public PostsStatistics calculatePostsStatistics(List<Post> posts) {
    int total = posts.size();

    double averageActivity =
        round1(posts.stream().mapToInt(this::postActivity).average().orElse(0.0));

    List<PostInfo> top3Posts =
        posts.stream()
            .sorted(Comparator.comparingInt(this::postActivity).reversed())
            .limit(3)
            .map(this::toPostInfo)
            .toList();

    double averageTextLength =
        round1(
            posts.stream()
                .mapToInt(post -> post.text() == null ? 0 : post.text().length())
                .average()
                .orElse(0.0));

    Map<String, Long> postTypes =
        posts.stream()
            .collect(
                Collectors.groupingBy(
                    post -> post.postType() == null ? "post" : post.postType(),
                    Collectors.counting()));

    return new PostsStatistics(total, averageActivity, top3Posts, averageTextLength, postTypes);
  }

  private int friendCount(Friend friend) {
    if (friend.counters() == null || friend.counters().friends() == null) {
      return 0;
    }
    return friend.counters().friends();
  }

  private int membersCount(Group group) {
    return group.membersCount() == null ? 0 : group.membersCount();
  }

  private int postActivity(Post post) {
    return likesCount(post) + repostsCount(post) + commentsCount(post);
  }

  private int likesCount(Post post) {
    return post.likes() == null || post.likes().count() == null ? 0 : post.likes().count();
  }

  private int repostsCount(Post post) {
    return post.reposts() == null || post.reposts().count() == null ? 0 : post.reposts().count();
  }

  private int commentsCount(Post post) {
    return post.comments() == null || post.comments().count() == null ? 0 : post.comments().count();
  }

  private GroupInfo toGroupInfo(Group group) {
    return new GroupInfo(group.id(), group.name(), membersCount(group));
  }

  private PostInfo toPostInfo(Post post) {
    return new PostInfo(
        post.id(),
        post.text() == null ? "" : post.text(),
        likesCount(post),
        repostsCount(post),
        commentsCount(post),
        postActivity(post));
  }

  private double percent(long part, int total) {
    if (total == 0) {
      return 0.0;
    }
    return round1(part * 100.0 / total);
  }

  private double round1(double value) {
    return Math.round(value * 10.0) / 10.0;
  }
}
