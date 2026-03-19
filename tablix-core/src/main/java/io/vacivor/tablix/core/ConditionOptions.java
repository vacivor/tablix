package io.vacivor.tablix.core;

public final class ConditionOptions {
    private static final ConditionOptions DEFAULT = new ConditionOptions(false, true);
    private final boolean passIfMissing;
    private final boolean latestVersionsOnly;

    private ConditionOptions(boolean passIfMissing, boolean latestVersionsOnly) {
        this.passIfMissing = passIfMissing;
        this.latestVersionsOnly = latestVersionsOnly;
    }

    public static ConditionOptions defaults() {
        return DEFAULT;
    }

    public static ConditionOptions passIfMissing() {
        return new ConditionOptions(true, true);
    }

    public static ConditionOptions allVersions() {
        return new ConditionOptions(false, false);
    }

    public static ConditionOptions of(boolean passIfMissing, boolean latestVersionsOnly) {
        return new ConditionOptions(passIfMissing, latestVersionsOnly);
    }

    public ConditionOptions withPassIfMissing(boolean value) {
        return new ConditionOptions(value, latestVersionsOnly);
    }

    public ConditionOptions withLatestVersionsOnly(boolean value) {
        return new ConditionOptions(passIfMissing, value);
    }

    public boolean isPassIfMissing() {
        return passIfMissing;
    }

    public boolean isLatestVersionsOnly() {
        return latestVersionsOnly;
    }
}
