package com.legacyminecraft.poseidon;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Indicates that the annotated element has been backported from a newer
 * version of the Bukkit, CraftBukkit or Paper API, and was not part of the
 * original CraftBukkit 1060 API.
 */
@Documented
@Retention(RetentionPolicy.CLASS)
@Target({ElementType.TYPE, ElementType.METHOD, ElementType.CONSTRUCTOR})
public @interface PoseidonBackport {
}
