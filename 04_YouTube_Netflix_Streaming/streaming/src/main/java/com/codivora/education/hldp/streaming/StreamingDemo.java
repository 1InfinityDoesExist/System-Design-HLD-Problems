package com.codivora.education.hldp.streaming;

import java.util.List;

public final class StreamingDemo {
  private static final List<Rendition> LADDER =
      List.of(
          new Rendition("240p", 240, 0.3),
          new Rendition("360p", 360, 0.7),
          new Rendition("480p", 480, 1.2),
          new Rendition("720p", 720, 2.5),
          new Rendition("1080p", 1080, 5.0),
          new Rendition("4K", 2160, 16.0));

  private StreamingDemo() {}

  public static void main(String[] args) {
    Manifest manifest = new Manifest("v1", LADDER, 10, 4.0);
    manifestModel(manifest);
    adaptiveBitrate(manifest);
    cdnPick();
  }

  private static void manifestModel(Manifest manifest) {
    System.out.println("=== A. Chunk + manifest model (rendition ladder) ===");
    System.out.println(
        "    video="
            + manifest.videoId()
            + " segments="
            + manifest.segmentCount()
            + " x "
            + manifest.segmentSeconds()
            + "s (keyframe-aligned)");
    manifest
        .ladder()
        .forEach(
            rendition ->
                System.out.printf(
                    "    %-6s %4dp @ %5.1f Mbps -> segment %s%n",
                    rendition.name(),
                    rendition.height(),
                    rendition.bitrateMbps(),
                    manifest.segmentKey(rendition, 0)));
  }

  private static void adaptiveBitrate(Manifest manifest) {
    System.out.println("\n=== B. Adaptive bitrate: start low, measure, switch per segment ===");
    List<Double> networkTrace = List.of(1.2, 3.0, 6.0, 14.0, 20.0, 9.0, 1.0, 0.4, 5.0, 12.0);
    AbrSelector abr = new AbrSelector(manifest.ladder(), 0.9, 4.0);
    List<SegmentStat> stats = new PlaybackSimulator(manifest, abr).play(networkTrace);

    System.out.println("    seg  rendition  network   download  buffer   stall");
    stats.forEach(
        stat ->
            System.out.printf(
                "    %2d   %-8s %5.1fMbps  %5.2fs   %5.2fs  %s%n",
                stat.index(),
                stat.rendition(),
                stat.networkMbps(),
                stat.downloadSeconds(),
                stat.bufferAfter(),
                stat.stallSeconds() > 0
                    ? String.format("REBUFFER %.2fs", stat.stallSeconds())
                    : "-"));
    double startup = stats.get(0).downloadSeconds();
    double totalStall = stats.stream().mapToDouble(SegmentStat::stallSeconds).sum();
    System.out.printf(
        "    startup=%.2fs (started at %s for fast first frame), total rebuffer=%.2fs%n",
        startup, stats.get(0).rendition(), totalStall);
    System.out.println(
        "    -> quality climbs with bandwidth, drops to avoid stalls when the network collapses");
  }

  private static void cdnPick() {
    System.out.println("\n=== C. CDN pick: nearest edge, shield, origin, coalescing ===");
    Cdn cdn =
        new Cdn(
            List.of(
                new CdnEdge("jakarta", 10), new CdnEdge("berlin", 12), new CdnEdge("tokyo", 11)),
            40,
            120);

    CdnEdge edge = cdn.nearest("jakarta");
    String key = "v1/720p/seg1";
    System.out.println("    viewer in jakarta -> nearest edge = " + edge.city());
    print("first view (cold)", cdn.fetch(edge, key));
    print("second view (same city, same segment)", cdn.fetch(edge, key));

    System.out.println("    viral drop: 10000 concurrent misses for a fresh segment");
    int coalesced = cdn.coalesce(edge, "v1/1080p/seg1", 10000);
    System.out.println(
        "    -> request coalescing collapsed them into 1 origin fetch ("
            + coalesced
            + " waited for the fill)");

    System.out.println(
        "    Netflix-style PUSH: pre-position the known catalog into the berlin edge");
    CdnEdge berlin = cdn.nearest("berlin");
    cdn.prewarm(berlin, List.of("v1/1080p/seg0"));
    print("berlin first view (pre-warmed)", cdn.fetch(berlin, "v1/1080p/seg0"));
    System.out.println("    total origin fetches across the session = " + cdn.originFetches());
    System.out.println(
        "    -> Netflix pre-pushes a known catalog; YouTube pull-caches an infinite tail");
  }

  private static void print(String label, Cdn.FetchResult result) {
    System.out.printf("    %-42s -> %-32s %3dms%n", label, result.servedBy(), result.latencyMs());
  }
}
