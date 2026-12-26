package com.legacyminecraft.poseidon.version;

import com.google.common.base.Preconditions;

import java.util.Objects;
import java.util.ServiceLoader;

/**
 * Represents an API version of Poseidon in the format 'major.minor.patch'.
 */
public final class ApiVersion implements Comparable<ApiVersion> {

    private static final ApiVersionProvider PROVIDER = ServiceLoader.load(ApiVersionProvider.class).findFirst().orElseThrow();

    private final int major;
    private final int minor;
    private final int patch;

    /**
     * Creates a new API version object from the given version components.
     *
     * @param major the major version component
     * @param minor the minor version component
     * @param patch the patch version component
     * @throws IllegalArgumentException if any of the version components are
     *     negative
     */
    public ApiVersion(int major, int minor, int patch) {
        Preconditions.checkArgument(major >= 0, "major version component cannot be negative");
        Preconditions.checkArgument(minor >= 0, "minor version component cannot be negative");
        Preconditions.checkArgument(patch >= 0, "patch version component cannot be negative");
        this.major = major;
        this.minor = minor;
        this.patch = patch;
    }

    /**
     * Parses a given API version string in the format 'major.minor.patch' into
     * an API version object. All version components must be non-negative
     * integers.
     *
     * @param versionString the API version string
     * @return the created API version object
     * @throws IllegalArgumentException if the version string does not match the
     *     required format
     * @throws IllegalArgumentException if any of the version components are
     *     negative
     * @throws NumberFormatException if any of the version components are not an
     *     integer
     */
    public static ApiVersion parseString(String versionString) {
        Preconditions.checkArgument(versionString != null, "versionString cannot be null");
        String[] components = versionString.split("\\.", -1);
        Preconditions.checkArgument(components.length == 3,
                "API version string must be in the format 'major.minor.patch': got " + versionString);

        int major = Integer.parseInt(components[0]);
        int minor = Integer.parseInt(components[1]);
        int patch = Integer.parseInt(components[2]);
        return new ApiVersion(major, minor, patch);
    }

    /**
     * Returns the API version which the currently running server implements.
     *
     * @return the current API version
     */
    public static ApiVersion current() {
        return PROVIDER.getCurrentApiVersion();
    }

    /**
     * Returns the major version component of this API version.
     *
     * @return the major version component
     */
    public int getMajor() {
        return this.major;
    }

    /**
     * Returns the minor version component of this API version.
     *
     * @return the minor version component
     */
    public int getMinor() {
        return this.minor;
    }

    /**
     * Returns the patch version component of this API version.
     *
     * @return the patch version component
     */
    public int getPatch() {
        return this.patch;
    }

    /**
     * Returns if this API version is newer than the given API version.
     *
     * @param apiVersion the API version to compare against
     * @return {@code true} if this API version is newer than the given API
     *     version, {@code false} otherwise
     */
    public boolean isNewerThan(ApiVersion apiVersion) {
        return compareTo(apiVersion) > 0;
    }

    /**
     * Returns if this API version is older than the given API version.
     *
     * @param apiVersion the API version to compare against
     * @return {@code true} if this API version is older than the given API
     *     version, {@code false} otherwise
     */
    public boolean isOlderThan(ApiVersion apiVersion) {
        return compareTo(apiVersion) < 0;
    }

    /**
     * Returns if this API version is newer than or equal to the given API
     * version.
     *
     * @param apiVersion the API version to compare against
     * @return {@code true} if this API version is newer than or equal to the
     *     given API version, {@code false} otherwise
     */
    public boolean isNewerThanOrEqualTo(ApiVersion apiVersion) {
        return compareTo(apiVersion) >= 0;
    }

    /**
     * Returns if this API version is older than or equal to the given API
     * version.
     *
     * @param apiVersion the API version to compare against
     * @return {@code true} if this API version is older than or equal to the
     *     given API version, {@code false} otherwise
     */
    public boolean isOlderThanOrEqualTo(ApiVersion apiVersion) {
        return compareTo(apiVersion) <= 0;
    }

    /**
     * Returns if this API version has the same major version component as the
     * given API version.
     *
     * @param apiVersion the API version to compare against
     * @return {@code true} if the major version components are equal,
     *     {@code false} otherwise
     */
    public boolean hasSameMajorVersion(ApiVersion apiVersion) {
        return this.major == apiVersion.major;
    }

    /**
     * Returns if this API version is equal to the given API version.
     *
     * @param apiVersion the API version to compare against
     * @return {@code true} if this API version is equal to the given API
     *     version, {@code false} otherwise
     */
    public boolean isEqualTo(ApiVersion apiVersion) {
        return compareTo(apiVersion) == 0;
    }

    @Override
    public int compareTo(ApiVersion other) {
        int result = Integer.compare(this.major, other.major);

        if (result == 0) {
            result = Integer.compare(this.minor, other.minor);
        }

        if (result == 0) {
            result = Integer.compare(this.patch, other.patch);
        }

        return result;
    }

    @Override
    public String toString() {
        return this.major + "." + this.minor + "." + this.patch;
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof ApiVersion other && isEqualTo(other);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.major, this.minor, this.patch);
    }
}
