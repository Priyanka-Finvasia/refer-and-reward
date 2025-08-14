package com.finvasia.refer.reward.data.utils;

import com.finvasia.refer.reward.data.constants.Constants;
import com.finvasia.refer.reward.data.util.RandomNumberUtility;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(MockitoExtension.class)
class RandomNumberUtilityTest {

    @InjectMocks
    private RandomNumberUtility randomNumberUtility;

    @Test
    void testGetRandomNumberGenerate_LengthShouldBe12() {
        String result = randomNumberUtility.getRandomNumberGenerate();
        assertEquals(12, result.length());
    }

    @Test
    void testGetRandomNumberGenerate_ContainsOnlyValidCharacters() {
        String result = randomNumberUtility.getRandomNumberGenerate();
        assertTrue(result.matches(Constants.RegexpPattern.ALPHA_NUMERIC_PATTERN));
    }

    @Test
    void testGenerateReferralCode_WithLength8() {
        String result = randomNumberUtility.generateReferralCode(8);
        assertEquals(8, result.length());
    }

    @Test
    void testGenerateReferralCode_ZeroLength() {
        String result = randomNumberUtility.generateReferralCode(0);
        assertEquals("", result);
    }

    @Test
    void testGenerateReferralCode_ValidCharacters() {
        String result = randomNumberUtility.generateReferralCode(8);
        assertTrue(result.matches(Constants.RegexpPattern.ALPHA_NUMERIC_PATTERN));
    }

    @Test
    void testRandomnessOfGeneratedCodes() {
        String code1 = randomNumberUtility.generateReferralCode(8);
        String code2 = randomNumberUtility.generateReferralCode(8);
        assertNotEquals(code1, code2);
    }
}
