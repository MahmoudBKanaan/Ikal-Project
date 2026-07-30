package com.ikal.ops.common.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * Jakarta Bean Validation implementation of {@link NoControlCharacters} (SKB §8.7).
 *
 * <p><strong>Add validation against control characters in request text fields where
 * appropriate.</strong>
 */
public class NoControlCharactersValidator implements ConstraintValidator<NoControlCharacters, CharSequence> {

    private boolean allowNewlines;
    private boolean allowTabs;

    @Override
    public void initialize(NoControlCharacters annotation) {
        this.allowNewlines = annotation.allowNewlines();
        this.allowTabs = annotation.allowTabs();
    }

    @Override
    public boolean isValid(CharSequence value, ConstraintValidatorContext context) {
        // Null handled by @NotNull / @NotBlank where required.
        if (value == null) {
            return true;
        }
        return TextControlCharacterRules.hasNoDisallowedControlCharacters(
                value, allowNewlines, allowTabs);
    }
}
