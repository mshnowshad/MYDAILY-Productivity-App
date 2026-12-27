package com.example

import com.example.R
import com.example.screens.tools.tasbih.CustomTargetValidationResult
import com.example.screens.tools.tasbih.CustomTargetValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for Tasbih custom target validation (Rule 11):
 * - Reject 0, negative, empty, decimals, non-numeric, and values > 100,000.
 * - Accept whole numbers from 1 to 100,000.
 */
class TasbihTargetValidatorTest {

    @Test
    fun validate_acceptsBoundaryAndValidWholeNumbers() {
        assertEquals(CustomTargetValidationResult.Valid(1), CustomTargetValidator.validate("1"))
        assertEquals(CustomTargetValidationResult.Valid(33), CustomTargetValidator.validate("33"))
        assertEquals(CustomTargetValidationResult.Valid(100), CustomTargetValidator.validate("100"))
        assertEquals(CustomTargetValidationResult.Valid(42), CustomTargetValidator.validate(" 42 "))
        assertEquals(CustomTargetValidationResult.Valid(100_000), CustomTargetValidator.validate("100000"))
    }

    @Test
    fun validate_rejectsEmptyAndBlank() {
        assertInvalid(R.string.tasbih_target_error_empty, CustomTargetValidator.validate(""))
        assertInvalid(R.string.tasbih_target_error_empty, CustomTargetValidator.validate("   "))
    }

    @Test
    fun validate_rejectsZeroAndNegatives() {
        assertInvalid(R.string.tasbih_target_error_min, CustomTargetValidator.validate("0"))
        assertInvalid(R.string.tasbih_target_error_positive_only, CustomTargetValidator.validate("-1"))
        assertInvalid(R.string.tasbih_target_error_positive_only, CustomTargetValidator.validate("-33"))
    }

    @Test
    fun validate_rejectsDecimalsAndNonNumericInputs() {
        assertInvalid(R.string.tasbih_target_error_whole_number, CustomTargetValidator.validate("3.5"))
        assertInvalid(R.string.tasbih_target_error_whole_number, CustomTargetValidator.validate("1,000"))
        assertInvalid(R.string.tasbih_target_error_whole_number, CustomTargetValidator.validate("abc"))
        assertInvalid(R.string.tasbih_target_error_whole_number, CustomTargetValidator.validate("-abc"))
        assertInvalid(R.string.tasbih_target_error_whole_number, CustomTargetValidator.validate("+5"))
        assertInvalid(R.string.tasbih_target_error_whole_number, CustomTargetValidator.validate("33a"))
    }

    @Test
    fun validate_rejectsAboveMaximumAndOverflow() {
        assertInvalid(R.string.tasbih_target_error_max, CustomTargetValidator.validate("100001"))
        assertInvalid(
            R.string.tasbih_target_error_max,
            CustomTargetValidator.validate("9999999999999999999999999")
        )
    }

    private fun assertInvalid(expectedRes: Int, actual: CustomTargetValidationResult) {
        assertTrue("Expected Invalid($expectedRes) but got $actual", actual is CustomTargetValidationResult.Invalid)
        assertEquals(expectedRes, (actual as CustomTargetValidationResult.Invalid).errorRes)
    }
}
