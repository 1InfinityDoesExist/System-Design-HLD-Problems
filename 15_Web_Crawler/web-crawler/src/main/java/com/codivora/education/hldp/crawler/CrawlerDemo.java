package com.codivora.education.hldp.crawler;

import java.util.List;
import java.util.Map;

public final class CrawlerDemo {
  private CrawlerDemo() {}

  public static void main(String[] args) {
    WebGraph web = new WebGraph(fakeInternet());
    Robots robots =
        new Robots(
            Map.of(
                "news.local", new Robots.Rules(List.of(), 3),
                "shop.local", new Robots.Rules(List.of("/cart"), 1)),
            1);
    BloomFilter urlSeen = new BloomFilter(1 << 16, 4);
    WebCrawler crawler = new WebCrawler(web, robots, urlSeen, 3, 6);

    System.out.println(
        "=== Web crawler: BFS frontier + Bloom seen-set + per-host politeness + robots ===");
    System.out.println(
        "  (t = logical seconds; per-host crawl-delay paces one in-flight request per host)\n");
    List.of("http://news.local/", "http://blog.local/", "http://shop.local/")
        .forEach(crawler::seed);

    CrawlReport report = crawler.crawl();
    report.trace().forEach(System.out::println);

    System.out.println("\n  SUMMARY");
    System.out.println("  pages stored      = " + report.pagesStored());
    System.out.println(
        "  URL dup skips     = " + report.urlDupSkips() + "  (Bloom seen-set + normalization)");
    System.out.println(
        "  content dups      = " + report.contentDups() + "  (same body at a new URL -> alias)");
    System.out.println(
        "  robots drops      = " + report.robotsDrops() + "  (disallowed path never fetched)");
    System.out.println(
        "  trap drops        = "
            + report.trapDrops()
            + "  (depth/host-budget caps stop infinite spaces)");
  }

  private static Map<String, Page> fakeInternet() {
    return Map.ofEntries(
        Map.entry(
            "http://news.local/",
            new Page(
                "News home",
                List.of(
                    "http://news.local/article",
                    "http://news.local/article?ref=twitter",
                    "http://news.local/sports",
                    "http://NEWS.local/#top",
                    "http://trap.local/cal?month=1"))),
        Map.entry(
            "http://news.local/article",
            new Page("Breaking story", List.of("http://news.local/sports"))),
        Map.entry(
            "http://news.local/article?ref=twitter",
            new Page("Breaking story", List.of("http://news.local/sports"))),
        Map.entry("http://news.local/sports", new Page("Sports section", List.of())),
        Map.entry(
            "http://blog.local/",
            new Page(
                "Blog home",
                List.of(
                    "http://blog.local/post1",
                    "http://blog.local/post1#comments",
                    "http://Blog.local:80/post2"))),
        Map.entry("http://blog.local/post1", new Page("Post one", List.of())),
        Map.entry("http://blog.local/post2", new Page("Post two", List.of())),
        Map.entry(
            "http://shop.local/",
            new Page("Shop home", List.of("http://shop.local/item", "http://shop.local/cart"))),
        Map.entry("http://shop.local/item", new Page("Item page", List.of())));
  }
}
