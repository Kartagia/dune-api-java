package com.kautiainen.antti.dune_api_java.format;

import java.util.Collections;
import java.util.Set;
import jakarta.annotation.Nonnull;

/**
 * A compound format field allows combining several format fields into a new format field.
 */
public class CompoundFormatField<E extends FormatField> extends FormatField {

    /**
     * The comparator of the formatted fields.
     */
    public static java.util.Comparator<FormatField> COMPARATOR = (a, b) -> {
        return a.getAttributeName().compareToIgnoreCase(b.getAttributeName());
    };

    /**
     * The collection of the member attributes.
     */
    private java.util.Set<E> members = new java.util.TreeSet<>(COMPARATOR);

    /**
     * Create a new compound field.
     * 
     * @param attributeName The attribute name.
     * @param members The member attributes.
     */
    public CompoundFormatField(@Nonnull String attributeName, @Nonnull Set<? extends E> members) {
        super(attributeName);
        if (members.stream().anyMatch(field -> attributeName.equals(field.getAttributeName())))
            throw new IllegalArgumentException(
                    "The compound attribute cannot containt itself as its member");
        this.members.addAll(members);
    }

    /**
     * Get the member fields.
     * 
     * @return The unmodifiable set containing the members of the compound field.
     */
    public @Nonnull Set<E> getMemberFields() {
        return Collections.unmodifiableSet(this.members);
    }
}
