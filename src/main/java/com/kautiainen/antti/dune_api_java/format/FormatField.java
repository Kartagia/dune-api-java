package com.kautiainen.antti.dune_api_java.format;

import java.io.InvalidObjectException;
import java.text.Format;
import java.util.Optional;
import java.util.function.Predicate;
import jakarta.annotation.Nonnull;

/**
 * A format field is a Field with visible attribute name and field identifier.
 */
public class FormatField extends Format.Field {

    /**
     * A format wrapper wrapping a format value. 
     * This class main functionality is to allow redefining some methods of the format field. 
     * 
     * @param <E> The type of the wrapped object.
     */
    public static abstract class FormatFieldWrapper<E extends FormatField> extends FormatField {
        /**
         * The wrapped value. 
         */
        private final E source; 

        /**
         * Create a new format wrapper. 
         * @param wrapped The wrapped object.
         */
        public FormatFieldWrapper(@Nonnull E wrapped) {
            super(wrapped.getAttributeName(), wrapped.getFieldId());
            this.source = wrapped;
        }

        @Override
        public boolean allowNullValues() {
            return source.allowNullValues();
        }

        @Override
        public String getAttributeName() {
            return source.getAttributeName();
        }

        @Override
        public Optional<Integer> getFieldId() {
            return source.getFieldId();
        }

        @Override
        public boolean isEquivalent(String attributeName) {
            return source.isEquivalent(attributeName);
        }

        @Override
        public boolean isEquivalent(int fieldId) {
            return source.isEquivalent(fieldId);
        }

        @Override
        public boolean isValidValue(Object obj) {
            return source.isValidValue(obj);
        }

        @Override
        protected String getName() {
            return source.getName();
        }

        @Override
        protected Object readResolve() throws InvalidObjectException {
            return source.readResolve();
        }

        @Override
        public String toString() {
            return source.toString();
        }

        @Override
        protected Object clone() throws CloneNotSupportedException {
            return source.clone();
        }
        
    }

    /**
     * A wrapper adding a guard for testing of a valid value. 
     * 
     * @param <E> The type of the wrapped value. 
     */
    public static class GuardedFormatField<E extends FormatField> extends FormatFieldWrapper<E> {

        private final Predicate<Object> guard; 

        /**
         * Create a guarded field. 
         * @param source
         * @param check
         */
        public GuardedFormatField(E source, @Nonnull Predicate<Object> check) {
            super(source);
            this.guard = check; 
        }

        @Override
        public boolean isValidValue(Object obj) {
            return this.guard.test(obj) && super.isValidValue(obj);
        }

    }

    /**
     * A typed is a formatted field only accepting typed values. 
     */
    public static class TypedFormatField<T> extends FormatField {

        /**
         * The type of the typed format field.
         */
        private final @Nonnull Class<? extends T> type;

        /**
         * Does the type allow a null value.
         */
        private boolean allowsNulls = false;

        public TypedFormatField(@Nonnull String fieldName, @Nonnull Class<? extends T> type) {
            super(fieldName);
            this.type = type;
        }
        public TypedFormatField(@Nonnull String fieldName, int fieldId, @Nonnull Class<? extends T> type) {
            super(fieldName, fieldId);
            this.type = type;
        }

        /**
         * Get the type of the formatted values.
         * @return The type of the values the format may format.
         */
        public Class<?> getType() {
            return this.type;
        }

        public boolean isValidValue(Object obj) {
            if (obj == null) return allowNullValues();
            else return getType().isInstance(obj);
        }

        @Override
        public boolean allowNullValues(){
            return allowsNulls;
        }
    }

    /**
     * Create a format field from a field.
     * @param field The format field.
     * @return The format field of the given field.
     */
    public static FormatField from(@Nonnull Format.Field field) {
        return new FormatField(field.toString());
    }

    /**
     * Does the field allow null values.
     * @return Ture, if and only if the field allwos null values.
     */
    public boolean allowNullValues() {
        return false;
    }

    /**
     * The optional field identifier for fields supporting deprecated field id.
     */
    private @Nonnull final Optional<Integer> fieldId;

    /**
     * Create a new format field with name.
     */
    public FormatField(@Nonnull String attributeName) {
        super(attributeName);
        this.fieldId = Optional.empty();
    }

    /**
     * Create a new format field with name and field identifier.
     * 
     * @param attributeName The name of the field attribute.
     * @param fieldId The field identifier of the field.
     */
    public FormatField(@Nonnull String attributeName, int fieldId) {
        super(attributeName);
        this.fieldId = Optional.of(fieldId);
    }

    /**
     * Create a new format field with name and field identifier.
     * 
     * @param attributeName The name of the field attribute.
     * @param fieldId The optional field identifier of the field.
     */
    public FormatField(@Nonnull String attributeName, @Nonnull Optional<Integer> fieldId) {
        super(attributeName);
        this.fieldId = fieldId;
    }

    /**
     * The field identifier of the field.
     * 
     * @return The field identifier of the field. An empty value indicates the field identifier is
     *         not available.
     */
    @Nonnull
    public Optional<Integer> getFieldId() {
        return fieldId;
    }

    /**
     * Is the value a valid value for the format field.
     * @param obj The formatted object. 
     * @return True, if and only if the format field 
     */
    public boolean isValidValue(Object obj) {
        return obj != null || allowNullValues();
    }

    /**
     * Get the attribute name of the field.
     * 
     * @return The attribute name of the field.
     */
    @Nonnull
    public String getAttributeName() {
        return super.getName();
    }

    /**
     * Is the field equivalent with a field name or an attribute name.
     * 
     * @param attributeName The tested field or attribute name.
     * @return True, if and only if the field has same name.
     */
    public boolean isEquivalent(@Nonnull String attributeName) {
        return getAttributeName().equals(attributeName);
    }

    /**
     * Is the field equivalent wiht a field identifier.
     * 
     * @param fieldId The tested field identifier.
     * @return True, if and only if the field has given field identifier.
     */
    public boolean isEquivalent(int fieldId) {
        return getFieldId().map(cursor -> cursor == fieldId).orElse(false);
    }
}
