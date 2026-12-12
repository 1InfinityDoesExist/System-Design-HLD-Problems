package com.codivora.education.hldp.pastebin;

import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public final class PastebinDemo {
  private PastebinDemo() {}

  public static void main(String[] args) {
    LogicalClock clock = new LogicalClock(1000);
    KeyGenerationService keys = new KeyGenerationService(1000, new Random(42));
    MetadataStore metadata = new MetadataStore();
    BlobStore blobs = new BlobStore();
    PasteService service = new PasteService(keys, metadata, blobs, clock, 32, 10_000);

    keyGeneration(keys);
    storageSplit(service, keys, blobs);
    ttlExpiry(service, blobs, metadata, clock);
    burnAfterRead(service);
    passwordGate(service);
  }

  private static void keyGeneration(KeyGenerationService keys) {
    System.out.println("=== A. Key generation: KGS pool, unguessable, never recycled ===");
    System.out.println("  pool available before minting: " + keys.available());
    String sample =
        IntStream.range(0, 5).mapToObj(i -> keys.next()).collect(Collectors.joining(", "));
    System.out.println("  minted 5 random base62 keys: " + sample);
    System.out.println(
        "  pool available after: "
            + keys.available()
            + "   (issued keys leave the pool for good -> never recycled)\n");
  }

  private static void storageSplit(
      PasteService service, KeyGenerationService keys, BlobStore blobs) {
    System.out.println("=== B. Storage split: small paste inlined, large paste in blob store ===");
    String smallKey =
        service.createPaste(CreatePasteRequest.unlisted("hello world", Optional.empty()));
    String bigContent = "STACKTRACE\n".repeat(60);
    String bigKey = service.createPaste(CreatePasteRequest.unlisted(bigContent, Optional.empty()));
    System.out.println(
        "  small paste "
            + smallKey
            + " inlined="
            + service.isInlined(smallKey)
            + "  (<=32 chars -> lives in the metadata row, one hop)");
    System.out.println(
        "  large paste "
            + bigKey
            + " inlined="
            + service.isInlined(bigKey)
            + "  (blob written FIRST, metadata row points at it -> never a link to missing bytes)");
    System.out.println(
        "  blob objects stored: "
            + blobs.objectCount()
            + "   (only the large paste; small one never touched the blob store)");
    System.out.println(
        "  read small -> ["
            + service.readPaste(smallKey, Optional.empty()).status()
            + "] read large -> ["
            + service.readPaste(bigKey, Optional.empty()).status()
            + "] read unknown 'zzzzzz' -> ["
            + service.readPaste("zzzzzz", Optional.empty()).status()
            + "]  (404 never-existed vs 410 gone)\n");
  }

  private static void ttlExpiry(
      PasteService service, BlobStore blobs, MetadataStore metadata, LogicalClock clock) {
    System.out.println("=== C. Expiry: lazy check (correctness) + sweeper (deletion) ===");
    String bigContent = "secret log ".repeat(50);
    String key = service.createPaste(CreatePasteRequest.unlisted(bigContent, Optional.of(10L)));
    System.out.println(
        "  created "
            + key
            + " ttl=10s; read now -> ["
            + service.readPaste(key, Optional.empty()).status()
            + "]");
    clock.advance(11);
    System.out.println(
        "  clock +11s -> read -> ["
            + service.readPaste(key, Optional.empty()).status()
            + "]  (lazy expiresAt check returns 410 even before the sweeper runs)");
    System.out.println(
        "  rows=" + metadata.rowCount() + " blobs=" + blobs.objectCount() + " before sweep");
    int swept = service.sweepExpired();
    System.out.println(
        "  sweeper deleted "
            + swept
            + " paste(s): blob-before-row (never orphan a blob), "
            + "key NOT recycled");
    System.out.println(
        "  rows=" + metadata.rowCount() + " blobs=" + blobs.objectCount() + " after sweep\n");
  }

  private static void burnAfterRead(PasteService service) {
    System.out.println("=== D. Burn-after-read: atomic compare-and-flip, exactly one winner ===");
    String key =
        service.createPaste(CreatePasteRequest.burnAfterRead("one-time password: hunter2"));
    Map<ReadStatus, Long> tally =
        IntStream.range(0, 8)
            .parallel()
            .mapToObj(i -> service.readPaste(key, Optional.empty()).status())
            .collect(Collectors.groupingBy(status -> status, Collectors.counting()));
    System.out.println("  8 concurrent readers race the burn flag -> " + tally);
    System.out.println(
        "  exactly one OK winner; the rest see 410 (read-then-delete would let two win)\n");
  }

  private static void passwordGate(PasteService service) {
    System.out.println(
        "=== E. Access control: password checked on metadata BEFORE any blob fetch ===");
    String bigContent = "confidential ".repeat(40);
    String key = service.createPaste(CreatePasteRequest.passwordProtected(bigContent, "s3cr3t"));
    System.out.println(
        "  wrong password -> ["
            + service.readPaste(key, Optional.of("guess")).status()
            + "]  (403 returned before the object store is ever called)");
    System.out.println(
        "  correct password -> [" + service.readPaste(key, Optional.of("s3cr3t")).status() + "]");
  }
}
