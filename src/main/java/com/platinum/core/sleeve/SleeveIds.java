package com.platinum.core.sleeve;

import com.platinum.core.content.ContentId;

import java.util.List;

/**
 * Stable internal identifiers for the five canonical Sleeve positions.
 *
 * These identifiers are technical placeholders only. They do not define
 * canon names, powers, histories, colours, or visual designs.
 */
public final class SleeveIds {

    public static final String NAMESPACE = "the5sleeves";
    public static final ContentId SLEEVE_1 = new ContentId(NAMESPACE, "sleeve_01");
    public static final ContentId SLEEVE_2 = new ContentId(NAMESPACE, "sleeve_02");
    public static final ContentId SLEEVE_3 = new ContentId(NAMESPACE, "sleeve_03");
    public static final ContentId SLEEVE_4 = new ContentId(NAMESPACE, "sleeve_04");
    public static final ContentId SLEEVE_5 = new ContentId(NAMESPACE, "sleeve_05");

    private static final List<ContentId> ALL = List.of(
            SLEEVE_1, SLEEVE_2, SLEEVE_3, SLEEVE_4, SLEEVE_5
    );

    private SleeveIds() {
    }

    public static List<ContentId> all() {
        return ALL;
    }

    public static boolean isCanonicalSleeve(ContentId id) {
        return ALL.contains(id);
    }
}
