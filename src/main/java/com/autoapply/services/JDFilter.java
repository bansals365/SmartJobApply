package com.autoapply.services;

import com.autoapply.util.Config;
import java.util.Locale;

public class JDFilter {
    private final Config cfg;

    public JDFilter(Config cfg) { this.cfg = cfg; }

    // Fast check on title only — run BEFORE opening the job tab
    public boolean titleAllowed(String title) {
        if (title == null) return false;
        String t = title.toLowerCase(Locale.ROOT);
        // Block if title has any exclude keyword
        boolean excluded = cfg.getFilters().getExclude_keywords().stream()
                .anyMatch(k -> t.contains(k.toLowerCase(Locale.ROOT)));
        return !excluded;
    }

    public boolean companyAllowed(String company) {
        if (company == null || company.isBlank()) return true;
        String c = company.toLowerCase(Locale.ROOT);
        return cfg.getFilters().getExclude_companies().stream()
                .noneMatch(k -> c.contains(k.toLowerCase(Locale.ROOT)));
    }

    public boolean titleHasInclude(String title) {
        if (title == null) return false;
        // Strip "javascript" / "java script" first so its "java" prefix isn't taken for Java
        String t = title.toLowerCase(Locale.ROOT).replaceAll("java[\\s-]*script", " ");
        return cfg.getFilters().getInclude_keywords().stream()
                .anyMatch(k -> t.contains(k.toLowerCase(Locale.ROOT)));
    }

    public boolean titleIsGeneric(String title) {
        if (title == null) return false;
        String t = title.toLowerCase(Locale.ROOT);
        return cfg.getFilters().getGeneric_titles().stream()
                .anyMatch(k -> t.contains(k.toLowerCase(Locale.ROOT)));
    }

    // Full check — exclude only on title. A title without an include keyword
    // passes only if it is a generic role ("Software Engineer", "Full Stack
    // Developer", ...) whose JD actually asks for Java/Spring. Niche titles
    // (Avaloq, Neo4j, KDB, ...) whose JD merely mentions java are rejected.
    public boolean shouldApply(String title, String jdText) {
        String t = (title == null ? "" : title).toLowerCase(Locale.ROOT);
        String jd = (jdText == null ? "" : jdText).toLowerCase(Locale.ROOT);

        // Exclude keywords checked on title only — avoids blocking Java jobs that mention ML in JD
        boolean titleExcluded = cfg.getFilters().getExclude_keywords().stream()
                .anyMatch(k -> t.contains(k.toLowerCase(Locale.ROOT)));
        if (titleExcluded) return false;
        if (titleHasInclude(title)) return true;

        // \bjava\b so "javascript" doesn't count
        return titleIsGeneric(title) && JAVA_IN_JD.matcher(jd).find();
    }

    private static final java.util.regex.Pattern JAVA_IN_JD =
            java.util.regex.Pattern.compile("\\b(java(?![\\s-]*script)|spring ?boot|j2ee)\\b");
}