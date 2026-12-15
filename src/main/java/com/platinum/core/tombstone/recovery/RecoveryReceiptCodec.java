package com.platinum.core.tombstone.recovery;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;
import java.util.UUID;

/**
 * Schema-versioned, checksummed text encoding for one
 * {@link RecoveryMailboxReceipt}: the persistence adapter's record
 * format, defined before any file/database wiring exists.
 *
 * <p>Standalone PlatinumBridge (Platinum Survival) model: no
 * Bukkit/Paper types, no I/O, no 5 Sleeves coupling. The adapter
 * owns where records live (atomic replace + backup, same pattern as
 * the tombstone repository/journal); this codec owns what a record
 * is and refuses anything malformed, so a torn or hand-edited line
 * fails closed instead of resurrecting a delivery.
 *
 * <p>Format v1, one line, pipe-separated, no free text anywhere
 * (every field is a UUID, hex, a bounded number or an enum name,
 * so no escaping rules are needed):
 * <pre>
 * PB-RCPT/1|operationId|tombstoneId|ownerId|payloadSha256|payloadBytes|
 *           createdAtMillis|state|stateChangedAtMillis|recordSha256
 * </pre>
 * {@code recordSha256} is SHA-256 over everything before the final
 * separator. It detects truncation/tampering; it is not a signature
 * and grants nothing by itself. Unknown schema versions are
 * rejected, never best-effort parsed, so a future v2 cannot be
 * silently misread by this build.
 */
public final class RecoveryReceiptCodec {

    public static final String SCHEMA_PREFIX = "PB-RCPT/";
    public static final int SCHEMA_VERSION = 1;
    /** Hard bound so a corrupt/huge line is rejected before parsing. */
    public static final int MAX_RECORD_CHARS = 512;

    private RecoveryReceiptCodec() { }

    public static String encode(RecoveryMailboxReceipt receipt) {
        Objects.requireNonNull(receipt, "receipt");
        String body = SCHEMA_PREFIX + SCHEMA_VERSION
                + "|" + receipt.operationId()
                + "|" + receipt.tombstoneId()
                + "|" + receipt.ownerId()
                + "|" + receipt.payloadSha256()
                + "|" + receipt.payloadBytes()
                + "|" + receipt.createdAtMillis()
                + "|" + receipt.state().name()
                + "|" + receipt.stateChangedAtMillis();
        return body + "|" + sha256Hex(body);
    }

    /**
     * Decode one record, or throw {@link IllegalArgumentException}
     * for anything that is not exactly a well-formed v1 record with
     * a matching checksum. Never returns a partially-filled receipt.
     */
    public static RecoveryMailboxReceipt decode(String record) {
        if (record == null || record.isEmpty() || record.length() > MAX_RECORD_CHARS) {
            throw new IllegalArgumentException("receipt record missing or oversize");
        }
        if (record.indexOf('\n') >= 0 || record.indexOf('\r') >= 0) {
            throw new IllegalArgumentException("receipt record must be one line");
        }
        int lastSep = record.lastIndexOf('|');
        if (lastSep <= 0) {
            throw new IllegalArgumentException("receipt record has no checksum field");
        }
        String body = record.substring(0, lastSep);
        String checksum = record.substring(lastSep + 1);
        // Constant-time compare: checksum is not a secret, but there
        // is no reason to leak a prefix oracle either.
        if (!MessageDigest.isEqual(
                sha256Hex(body).getBytes(StandardCharsets.US_ASCII),
                checksum.getBytes(StandardCharsets.US_ASCII))) {
            throw new IllegalArgumentException("receipt record checksum mismatch");
        }
        String[] f = body.split("\\|", -1);
        if (f.length != 9) {
            throw new IllegalArgumentException("receipt record field count: " + f.length);
        }
        if (!f[0].equals(SCHEMA_PREFIX + SCHEMA_VERSION)) {
            throw new IllegalArgumentException("unsupported receipt schema: " + f[0]);
        }
        try {
            // Receipt constructor re-validates hash shape, payload
            // bounds and timestamp order; codec adds no weaker path.
            return new RecoveryMailboxReceipt(
                    UUID.fromString(f[1]),
                    UUID.fromString(f[2]),
                    UUID.fromString(f[3]),
                    f[4],
                    Integer.parseInt(f[5]),
                    Long.parseLong(f[6]),
                    RecoveryDeliveryState.valueOf(f[7]),
                    Long.parseLong(f[8]));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("malformed receipt record: " + e.getMessage(), e);
        }
    }

    private static String sha256Hex(String body) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(body.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 is mandatory on every JVM; absence is fatal, not
            // a reason to emit an unchecked record.
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
