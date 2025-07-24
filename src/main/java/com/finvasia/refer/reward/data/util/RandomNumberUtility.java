package com.finvasia.refer.reward.data.util;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

@Component
public class RandomNumberUtility {

    // Define the characters to be used in the random string
    private static final String CHARACTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";

    private static final String REFERRAL_CODE_ALLOWED_CHARACTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";

    // Create a SecureRandom instance for generating random numbers
    private static final SecureRandom RANDOM = new SecureRandom();

    private static final int LENGTH = 12;

    private RandomNumberUtility() {
    }

    /**
     * Generates a random string of the specified length.
     *
     * @return the generated random string
     */
    public String getRandomNumberGenerate() {
        StringBuilder sb = new StringBuilder(LENGTH);

        for (int i = 0; i < LENGTH; i++) {
            // Generate a random index from 0 to CHARACTERS.length() - 1
            int index = RANDOM.nextInt(CHARACTERS.length());
            // Append the character at the random index to the StringBuilder
            sb.append(CHARACTERS.charAt(index));
        }

        return sb.toString();
    }

    public String generateReferralCode(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(REFERRAL_CODE_ALLOWED_CHARACTERS.charAt(RANDOM.nextInt(REFERRAL_CODE_ALLOWED_CHARACTERS.length())));
        }
        return sb.toString();
    }
}
