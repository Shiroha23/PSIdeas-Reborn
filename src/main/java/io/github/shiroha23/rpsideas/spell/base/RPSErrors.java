package io.github.shiroha23.rpsideas.spell.base;

/** Translation keys for spell compilation and runtime errors added by this mod. */
public final class RPSErrors {

    private static final String PREFIX = "rpsideas.spellerror.";

    // Runtime
    public static final String OUT_OF_BOUNDS = PREFIX + "outofbounds";
    public static final String NULL_LIST = PREFIX + "nulllist";
    public static final String ENTITY_NOT_LIVING = PREFIX + "notliving";
    public static final String NAN = PREFIX + "nan";
    public static final String NULL_STRING = PREFIX + "null_string";
    public static final String TARGET_SELF = PREFIX + "target_self";
    public static final String TEXT = PREFIX + "text";
    public static final String NO_MESSAGE = PREFIX + "no_message";
    public static final String NO_DIGIT = PREFIX + "nodigit";

    // Compilation
    public static final String NAN_COMMENT = PREFIX + "nan_comment";
    public static final String VOLUME = PREFIX + "volume";
    public static final String RADIUS = PREFIX + "radius";

    private RPSErrors() {}
}
