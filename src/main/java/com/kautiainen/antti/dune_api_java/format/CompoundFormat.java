package com.kautiainen.antti.dune_api_java.format;

import java.text.FieldPosition;
import java.text.Format;
import java.text.ParseException;
import java.text.ParsePosition;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import jakarta.annotation.Nonnull;

/**
 * An abstract class implementing formatting of a compound format.
 * 
 * @param <E> The format field of the compound format.
 */
public abstract class CompoundFormat<V, E extends FormatField> extends Format {

    private final Class<? extends V> type;

    private final List<E> memberFields = new ArrayList<>();

    private final @Nonnull Map<E, Format> fieldFormatting =
            new TreeMap<>(CompoundFormatField.COMPARATOR);


    /**
     * The format field of the compound format.
     */
    private final CompoundFormatField<E> field;

    /**
     * Create a new compound format formatting a compound field.
     * 
     * @param field The formatted field.
     * @param type The type of the formatted value. If null, all values are accepted, and typing is
     *        performed by class cast.
     * @param memberFields The member fields in the order they are formatted, and parsed.
     * @param memberFormats The member formats by the formatted fields.
     */
    public CompoundFormat(@Nonnull CompoundFormatField<E> field, Class<? extends V> type,
            @Nonnull Collection<? extends E> memberFields, @Nonnull Map<E, Format> memberFormats) {
        this.type = type;
        if (!memberFields.stream().allMatch(memberFormats::containsKey)) {
            throw new IllegalArgumentException("Missing format for a member field");
        }
        this.field = field;
        this.memberFields.addAll(memberFields);
        this.fieldFormatting.putAll(memberFormats);
    }

    /**
     * Create a new compound format formatting a compound field.
     * 
     * @param field The formatted field.
     * @param memberFields The member fields in the order they are formatted, and parsed.
     * @param memberFormats The member formats by the formatted fields.
     */
    public CompoundFormat(@Nonnull CompoundFormatField<E> field,
            @Nonnull Collection<? extends E> memberFields, @Nonnull Map<E, Format> memberFormats) {
        this(field, null, memberFields, memberFormats);
    }

    /**
     * Does the formatting support formatting a null values.
     * @return True, if and only if the formatting allows formatting null values, and parsing to a null value.
     */
    public boolean canFormatNulls() {
        return false;
    }

    /**
     * Can the format format given object.
     * 
     * @param obj The formatted object.
     * @return True, if and only if the format can format given object.
     */
    @SuppressWarnings("unchecked")
    public boolean canFormat(Object obj) {
        if (obj == null) return canFormatNulls();
        if (type == null) {
            try {
                V value = (V)obj;
                return (value != null);
            } catch(ClassCastException cce) {
                return false;
            }
        } else {
            return type.isInstance(obj);
        }
    }

    /**
     * Cna teh format format given object with as given field position.
     * 
     * @param obj The formatted object.
     * @param pos The field position.
     * @return True, if and only if the formatting supports given object.
     */
    public boolean canFormat(Object obj, FieldPosition pos) {
        if (this.field.equals(pos.getFieldAttribute()) || this.field.isEquivalent(pos.getField())) {
            return canFormat(obj);
        } else {
            return Optional.ofNullable(this.fieldFormatting.get(pos.getFieldAttribute()))
                    .isPresent();
        }
    }

    /**
     * Get the value of a member.
     * 
     * @param member The member of the formatted value.
     * @param source The source from which the value is acquired.
     * @return The value of the member.
     * @throws IllegalArgumentException The source value is invalid.
     */
    public abstract Object getMemberValue(E member, Object source) throws IllegalArgumentException;

    /**
     * Get the value of a member.
     * 
     * @param member The member of the formatted value.
     * @param source The source from which the value is acquired.
     * @return The value of the member.
     * @throws IllegalArgumentException The source value is invalid.
     */
    public Object getMemberValue(Format.Field field, Object source)
            throws IllegalArgumentException {
        return this.memberFields.stream().filter(cursor -> cursor.isEquivalent(field.toString()))
                .findFirst().map(member -> getMemberValue(member, source)).orElseThrow(
                        () -> new IllegalArgumentException("The value does not have a format"));
    }

    /**
     * Create a new compound format formatting a compound field.
     * 
     * @param field The formatted field.
     */
    public CompoundFormat(@Nonnull CompoundFormatField<E> field,
            @Nonnull Map<E, Format> memberFormats) {
        this(field, field.getMemberFields(), memberFormats);
    }

    @Override
    public StringBuffer format(Object obj, StringBuffer toAppendTo, FieldPosition pos) {
        Format.Field field = pos.getFieldAttribute();
        if (field.equals(this.field)) {
            // The format is the full format.
            if (canFormat(obj)) {
                int start = toAppendTo.length();
                for (E member : memberFields) {
                    FieldPosition memberPosition = new FieldPosition(member);
                    toAppendTo = format(getMemberValue(member, obj), toAppendTo, memberPosition);
                }
                if (pos.getEndIndex() < 0) {
                    pos.setBeginIndex(start);
                    pos.setEndIndex(toAppendTo.length());
                }
            }
        } else if (this.memberFields.contains(field)) {
            // Formatting a member field.
            if (canFormat(obj, pos)) {
                return format(getMemberValue(field, obj), toAppendTo, pos);
            }
        }
        return toAppendTo;
    }

    /**
     * Format the object.
     * 
     * @param obj The formatted object.
     * @param toAppendTo The stream into which the value is formatted.
     */
    public StringBuffer format(Object obj, StringBuffer toAppendTo) {
        FieldPosition fieldPos = new FieldPosition(this.field);
        return this.format(obj, toAppendTo, fieldPos);
    }

    /**
     * Parse the parsed member values into the parsed value.
     * 
     * @param memberValues The member values.
     * @return The parsed value from the member values.
     * @throws ParseException The parse failed. The index is the index of the member value causing
     *         the error.
     */
    public abstract V parseValue(@Nonnull List<Object> memberValues) throws ParseException;

    /**
     * Parse the value of the formatted object.
     * 
     * @param source The source string.
     * @param pos The parse position within the source.
     * @return The parse result. A null is returned, if the parse error index is set.
     */
    @Override
    @SuppressWarnings("unchecked")
    public V parseObject(String source, ParsePosition pos) {
        if (pos.getErrorIndex() >= 0)
            return null;
        int start = pos.getIndex();
        FieldPosition fieldPos = new FieldPosition(field);
        Object result = parseField(source, pos, fieldPos);
        if (pos.getErrorIndex() >= 0) {
            return null;
        } else {
            try {
                if (canFormat(result))
                    return (V) result;
                else {
                    // The type of the parsed value is not valid - setting the parse position
                    // to the original position and setting the original position as the error
                    // index.
                    pos.setIndex(start);
                    pos.setErrorIndex(start);
                    return null;
                }
            } catch (ClassCastException cce) {
                // The type of the parsed value is not valid - setting the parse position
                // to the original position and setting the original position as the error index.
                pos.setIndex(start);
                pos.setErrorIndex(start);
                return null;
            }
        }
    }

    /**
     * Parse a field from the source string.
     * 
     * @param source The source string.
     * @param pos The current parse position.
     * @param fieldPos The field position of the parsed field.
     * @return The parsed value.
     */
    public Object parseField(String source, ParsePosition pos, FieldPosition fieldPos) {
        Format.Field field = fieldPos.getFieldAttribute();
        if (this.field.equals(field)) {
            // Parsing the whole value.
            List<Object> memberValues = new ArrayList<>(this.memberFields.size());
            //
            ParsePosition memberPosition = new ParsePosition(pos.getIndex());
            List<FieldPosition> memberFieldPositions = new ArrayList<>();
            for (E member : this.memberFields) {
                int memberStart = memberPosition.getIndex();
                FieldPosition fieldPosition = new FieldPosition(member);
                Object parsed =
                        this.fieldFormatting.get(member).parseObject(source, memberPosition);
                if (memberPosition.getErrorIndex() >= 0) {
                    pos.setErrorIndex(memberPosition.getErrorIndex());
                    return null;
                } else {
                    fieldPosition.setBeginIndex(memberStart);
                    fieldPosition.setEndIndex(memberPosition.getIndex());
                    memberValues.add(parsed);
                }
                memberFieldPositions.add(fieldPosition);
            }
            try {
                // Parsing the value to ensure the member parsing forms a valid parse.
                V result = parseValue(memberValues);
                // The parse succeeded. This indicates the parse succeeded.
                // - Updating field position, and the parse position.
                if (fieldPos.getEndIndex() < 0) {
                    fieldPos.setBeginIndex(pos.getIndex());
                    fieldPos.setEndIndex(memberPosition.getIndex());
                }
                pos.setIndex(memberPosition.getIndex());
                return result;
            } catch (ParseException parseException) {
                // The parse exception contains the index of the invalid value.
                pos.setErrorIndex(
                        memberFieldPositions.get(parseException.getErrorOffset()).getBeginIndex());
                return null;
            }
        }

        // Parsing a member field.
        Optional<E> member =
                this.memberFields.stream().filter(cursor -> cursor.equals(field)).findFirst();
        if (member.isPresent()) {
            int start = pos.getIndex();
            Object result = this.fieldFormatting.get(member.get()).parseObject(source, pos);
            if (pos.getErrorIndex() >= 0) {
                return null;
            } else if (fieldPos.getEndIndex() < 0) {
                fieldPos.setBeginIndex(start);
                fieldPos.setEndIndex(pos.getIndex());
            }
            return result;
        } else {
            // Parse error.
            pos.setErrorIndex(pos.getIndex());
            return null;
        }
    }

}
