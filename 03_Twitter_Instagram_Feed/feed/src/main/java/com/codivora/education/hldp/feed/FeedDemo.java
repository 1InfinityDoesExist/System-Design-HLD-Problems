package com.codivora.education.hldp.feed;

import java.util.List;

public final class FeedDemo {
  private static final int PAGE = 5;

  private FeedDemo() {}

  public static void main(String[] args) {
    SocialGraph graph = new SocialGraph(3);
    PostStore posts = new PostStore();
    TimelineCache cache = new TimelineCache(500);
    FeedService feed = new FeedService(graph, posts, cache);

    graph.follow("bob", "alice");
    graph.follow("carol", "alice");

    fanOutOnWrite(feed);
    celebrityHybrid(graph, feed);
    deletePropagation(feed);
    cacheMissRebuild(cache, feed);
  }

  private static void fanOutOnWrite(FeedService feed) {
    System.out.println("=== A. Fan-out on WRITE (push): the default engine ===");
    feed.publish("alice", "a1: hello world");
    feed.publish("alice", "a2: second post");
    printFeed("bob's feed (1 cache read, no celebrities yet)", feed.readFeed("bob", PAGE));
  }

  private static void celebrityHybrid(SocialGraph graph, FeedService feed) {
    System.out.println("\n=== B. Celebrity HYBRID + k-way timeline merge ===");
    List.of("bob", "carol", "dave", "erin", "frank").forEach(f -> graph.follow(f, "celeb"));
    System.out.println(
        "    celeb now has "
            + graph.followerCount("celeb")
            + " followers (>= threshold 3) -> flagged celebrity");
    feed.publish("celeb", "c1: from a celebrity");
    feed.publish("alice", "a3: normal author again");
    feed.publish("celeb", "c2: celebrity again");
    feed.publish("alice", "a4: newest normal");
    printFeed(
        "bob's feed (push[alice] merged with pull[celeb] by time)", feed.readFeed("bob", PAGE));
  }

  private static void deletePropagation(FeedService feed) {
    System.out.println("\n=== C. Delete propagation via hydration (IDs not bodies) ===");
    feed.delete("p4");
    printFeed("bob's feed after a3 (p4) deleted", feed.readFeed("bob", PAGE));
  }

  private static void cacheMissRebuild(TimelineCache cache, FeedService feed) {
    System.out.println("\n=== D. Fan-out on READ (pull): cache-miss rebuild = the fallback ===");
    cache.evict("bob");
    printFeed("bob's feed rebuilt purely by pull", feed.readFeed("bob", PAGE));
    System.out.println(
        "    the feed cache is rebuildable state, not truth -> losing Redis is a latency incident");
  }

  private static void printFeed(String label, List<Post> page) {
    System.out.println("    " + label + ":");
    page.forEach(
        post ->
            System.out.println(
                "      score=" + post.score() + " @" + post.author() + " -> " + post.text()));
  }
}
