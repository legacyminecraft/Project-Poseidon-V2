package com.legacyminecraft.poseidon.version;

import com.legacyminecraft.poseidon.Poseidon;
import org.jspecify.annotations.Nullable;

public final class ApiVersionProviderImpl implements ApiVersionProvider {

    private static @Nullable ApiVersion current;

    @Override
    public synchronized ApiVersion getCurrentApiVersion() {
        if (current == null) {
            current = ApiVersion.parseString(Poseidon.getBuildInformation().specVersion());
        }
        return current;
    }
}
