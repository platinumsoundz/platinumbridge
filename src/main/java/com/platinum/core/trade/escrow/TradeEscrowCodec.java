package com.platinum.core.trade.escrow;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;

/**
 * Schema-versioned, checksummed one-line record format ({@code PB-TESC/1})
 * for trade escrow records: the persistence adapter's record definition,
 * before any file/database wiring. Decode fails closed on tamper,
 * truncation, oversize, multi-line input or unknown schema; the record
 * constructor re-validates every field bound and state consistency.
 *
 * <p>Pure Java, no I/O, no Bukkit/Paper types, no 5 Sleeves coupling.
 */
public final class TradeEscrowCodec {

    public static final String SCHEMA = "PB-TESC/1";
    public static final int MAX_LINE_CHARS = 2_048;

    private TradeEscrowCodec() { }

    public static String encode(TradeEscrowRecord record) {
        if (record == null) {
            throw new IllegalArgumentException("record must be present");
        }
        String body = String.join("|", SCHEMA,
                record.tradeId().toString(), record.playerA().toString(),
                record.playerB().toString(), Long.toString(record.offerVersion()),
                record.offerAHash(), Integer.toString(record.offerAStacks()),
                record.offerBHash(), Integer.toString(record.offerBStacks()),
                Long.toString(record.confirmedVersionA()),
                Long.toString(record.confirmedVersionB()),
                Long.toString(record.currencyMinorUnits()), record.state().name(),
                bit(record.deliveredToA()), bit(record.deliveredToB()),
                bit(record.returnedToA()), bit(record.returnedToB()),
                Long.toString(record.createdAtMillis()),
                Long.toString(record.updatedAtMillis()));
        return body + "|" + checksum(body);
    }

    public static TradeEscrowRecord decode(String line) {
        if (line == null || line.length() > MAX_LINE_CHARS
                || line.contains("\n") || line.contains("\r")) {
            throw new IllegalArgumentException("escrow line missing or oversized");
        }
        int cut = line.lastIndexOf('|');
        if (cut <= 0) {
            throw new IllegalArgumentException("escrow line has no checksum");
        }
        String body = line.substring(0, cut);
        if (!checksum(body).equals(line.substring(cut + 1))) {
            throw new IllegalArgumentException("escrow checksum mismatch");
        }
        String[] f = body.split("\\|", -1);
        if (f.length != 19 || !SCHEMA.equals(f[0])) {
            throw new IllegalArgumentException("unknown escrow schema or field count");
        }
        try {
            return new TradeEscrowRecord(
                    UUID.fromString(f[1]), UUID.fromString(f[2]), UUID.fromString(f[3]),
                    Long.parseLong(f[4]), f[5], Integer.parseInt(f[6]),
                    f[7], Integer.parseInt(f[8]),
                    Long.parseLong(f[9]), Long.parseLong(f[10]), Long.parseLong(f[11]),
                    TradeEscrowState.valueOf(f[12]),
                    parseBit(f[13]), parseBit(f[14]), parseBit(f[15]), parseBit(f[16]),
                    Long.parseLong(f[17]), Long.parseLong(f[18]));
        } catch (IllegalArgumentException invalid) {
            throw new IllegalArgumentException("malformed escrow record", invalid);
        }
    }

    private static String bit(boolean value) {
        return value ? "1" : "0";
    }

    private static boolean parseBit(String value) {
        if ("1".equals(value)) {
            return true;
        }
        if ("0".equals(value)) {
            return false;
        }
        throw new IllegalArgumentException("boolean field must be 0 or 1");
    }

    private static String checksum(String body) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(
                    digest.digest(body.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 unavailable", impossible);
        }
    }
}
