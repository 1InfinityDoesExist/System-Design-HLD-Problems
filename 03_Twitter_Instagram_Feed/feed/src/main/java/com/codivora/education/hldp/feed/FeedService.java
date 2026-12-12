package com.codivora.education.hldp.feed;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

final class FeedService {
  private final SocialGraph graph;
  private final PostStore posts;
  private final TimelineCache cache;
  private final AtomicLong clock = new AtomicLong();
  private final AtomicLong postCounter = new AtomicLong();

  FeedService(SocialGraph graph, PostStore posts, TimelineCache cache) {
    this.graph = graph;
    this.posts = posts;
    this.cache = cache;
  }

  Post publish(String author, String text) {
    Post post =
        new Post("p" + postCounter.incrementAndGet(), author, clock.incrementAndGet(), text, false);
    posts.save(post);
    if (graph.isCelebrity(author)) {
      System.out.println(
          "    [publish] "
              + author
              + " (celebrity, "
              + graph.followerCount(author)
              + " followers) -> SKIP fan-out, will be pulled at read");
      return post;
    }
    List<String> followers = graph.followersOf(author);
    followers.forEach(follower -> cache.push(follower, post.id()));
    System.out.println(
        "    [publish] "
            + author
            + " -> fan-out-on-write to "
            + followers.size()
            + " follower cache(s): "
            + followers);
    return post;
  }

  List<Post> readFeed(String user, int limit) {
    if (cache.isEmpty(user)) {
      System.out.println("    [read] " + user + " push feed MISS -> rebuild-by-pull fallback");
      return rebuildByPull(user, limit);
    }
    List<Post> pushed = posts.hydrate(cache.page(user, limit));
    List<String> celebrities = graph.followeesOf(user).stream().filter(graph::isCelebrity).toList();
    List<List<Post>> pullSources =
        celebrities.stream().map(celeb -> posts.recentByAuthor(celeb, limit)).toList();

    List<List<Post>> sources = new ArrayList<>();
    sources.add(pushed);
    sources.addAll(pullSources);
    List<Post> page = TimelineMerger.merge(sources, limit);
    System.out.println(
        "    [read] "
            + user
            + " hybrid: 1 cache read ("
            + pushed.size()
            + " pushed) + pull "
            + celebrities.size()
            + " celebrity(ies) "
            + celebrities
            + " -> k-way merge");
    return page;
  }

  private List<Post> rebuildByPull(String user, int limit) {
    List<List<Post>> sources =
        graph.followeesOf(user).stream()
            .map(followee -> posts.recentByAuthor(followee, limit))
            .toList();
    System.out.println(
        "    [read] "
            + user
            + " pure PULL from "
            + sources.size()
            + " followee(s) -> scatter-read + k-way merge");
    return TimelineMerger.merge(sources, limit);
  }

  void delete(String postId) {
    posts.delete(postId);
    System.out.println(
        "    [delete] tombstone " + postId + " (ids stay in caches, drop at hydration)");
  }
}
