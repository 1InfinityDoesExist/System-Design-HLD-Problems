package com.codivora.education.hldp.pastebin;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

final class BlobStore {
  private final Map<String, String> objects = new HashMap<>();

  String put(String key, String content) {
    String ref = ref(key);
    objects.put(ref, content);
    return ref;
  }

  Optional<String> get(String ref) {
    return Optional.ofNullable(objects.get(ref));
  }

  void delete(String ref) {
    objects.remove(ref);
  }

  int objectCount() {
    return objects.size();
  }

  private static String ref(String key) {
    return "s3://pastes/" + key.substring(0, 2) + "/" + key + "/blob";
  }
}
