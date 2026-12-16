package org.bukkit.persistence;

record PrimitiveTypeImpl<T>(Class<T> typeClass) implements PrimitiveType<T> {
}
