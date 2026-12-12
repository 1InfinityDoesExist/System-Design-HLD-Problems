package com.codivora.education.hldp.feed;

import java.util.ArrayList;
import java.util.List;
import java.util.PriorityQueue;
import java.util.stream.IntStream;

final class TimelineMerger {
  private TimelineMerger() {}

  static List<Post> merge(List<List<Post>> sources, int limit) {
    PriorityQueue<int[]> heap =
        new PriorityQueue<>(
            (left, right) ->
                Long.compare(
                    sources.get(right[0]).get(right[1]).score(),
                    sources.get(left[0]).get(left[1]).score()));
    IntStream.range(0, sources.size())
        .filter(index -> !sources.get(index).isEmpty())
        .forEach(index -> heap.offer(new int[] {index, 0}));

    List<Post> merged = new ArrayList<>();
    while (!heap.isEmpty() && merged.size() < limit) {
      int[] head = heap.poll();
      List<Post> source = sources.get(head[0]);
      merged.add(source.get(head[1]));
      int nextPosition = head[1] + 1;
      if (nextPosition < source.size()) {
        heap.offer(new int[] {head[0], nextPosition});
      }
    }
    return merged;
  }
}
