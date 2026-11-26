package com.drdo.game.coordinnates;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class DmsParser {

    public enum Axis {
        LAT(90, "NS"), LON(180, "EW");

        final int max;
        final String letters;

        Axis(int max, String letters) {
            this.max = max;
            this.letters = letters;
        }
    }

    // Replace degree/minute/second marks (ASCII and unicode) and colons with spaces
    private static final Pattern SYMBOLS =
            Pattern.compile("[\u00B0\u00BA\u02DA\u2032\u2019\u2018'\u2033\u201D\u201C\":]");

    // [hemisphere] [sign] deg min sec [hemisphere]
    private static final Pattern DMS = Pattern.compile(
            "^(?:([NSEW])\\s*)?([+-])?\\s*(\\d{1,3})\\s+(\\d{1,2})\\s+(\\d{1,2}(?:\\.\\d+)?)(?:\\s*([NSEW]))?$");

    private static final BigDecimal SIXTY = BigDecimal.valueOf(60);

    private DmsParser() {}

    public static double parse(String raw, Axis axis) {
        if (raw == null || raw.isBlank()) {
            throw new InvalidCoordinateException(axis + " is required");
        }

        String s = SYMBOLS.matcher(raw.trim().toUpperCase(Locale.ROOT)).replaceAll(" ")
                .replaceAll("\\s+", " ").trim();

        Matcher m = DMS.matcher(s);
        if (!m.matches()) {
            throw new InvalidCoordinateException("Unrecognised " + axis + " format: '" + raw + "'");
        }

        String prefix = m.group(1);
        String sign = m.group(2);
        String suffix = m.group(6);

        if (prefix != null && suffix != null) {
            throw new InvalidCoordinateException("Hemisphere given twice in '" + raw + "'");
        }
        String hemi = prefix != null ? prefix : suffix;

        if (hemi != null && sign != null) {
            throw new InvalidCoordinateException("Use either a sign or a hemisphere letter, not both: '" + raw + "'");
        }
        if (hemi == null && sign == null) {
            throw new InvalidCoordinateException("Hemisphere (" + axis.letters + ") or sign is required: '" + raw + "'");
        }
        if (hemi != null && !axis.letters.contains(hemi)) {
            throw new InvalidCoordinateException("Hemisphere must be one of " + axis.letters + " for " + axis);
        }

        int deg = Integer.parseInt(m.group(3));
        int min = Integer.parseInt(m.group(4));
        BigDecimal sec = new BigDecimal(m.group(5));

        if (min >= 60 || sec.compareTo(SIXTY) >= 0) {
            throw new InvalidCoordinateException("Minutes/seconds out of range: '" + raw + "'");
        }

        double dd = deg + min / 60.0 + sec.doubleValue() / 3600.0;
        if (dd > axis.max) {
            throw new InvalidCoordinateException(axis + " exceeds " + axis.max + " degrees: '" + raw + "'");
        }

        boolean negative = "-".equals(sign) || "S".equals(hemi) || "W".equals(hemi);
        return negative ? -dd : dd;
    }
}
