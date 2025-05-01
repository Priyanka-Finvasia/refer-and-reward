package com.finvasia.refer.reward.data.util;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants.StringConstants;
import jakarta.xml.bind.DatatypeConverter;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.apache.commons.codec.binary.Base64;
import org.apache.commons.codec.digest.DigestUtils;
import org.bouncycastle.crypto.CipherParameters;
import org.bouncycastle.crypto.engines.AESEngine;
import org.bouncycastle.crypto.engines.AESFastEngine;
import org.bouncycastle.crypto.modes.GCMBlockCipher;
import org.bouncycastle.crypto.modes.GCMModeCipher;
import org.bouncycastle.crypto.params.AEADParameters;
import org.bouncycastle.crypto.params.KeyParameter;
import org.springframework.stereotype.Component;

@Component
public class EncryptDecryptUtil {

    private static final String ENCRYPTION_ALGORITHM = "AES";
    private static final String TRANSFORMATION = "AES/CBC/PKCS5Padding";
    private static final int IV_SIZE_BITS = 256;
    private static final int IV_SIZE_BYTES = IV_SIZE_BITS / 8;
    private static final int TAG_SIZE_BITS = 128;
    private final LoggerUtils loggerUtils;
    private  final PropertiesConfig propertiesConfig;

    public EncryptDecryptUtil(LoggerUtils loggerUtils, PropertiesConfig propertiesConfig) {
        super();
        this.loggerUtils = loggerUtils;
        this.propertiesConfig = propertiesConfig;
    }

    public String encryption(String data, String iv, String key) {
        try {
            byte[] iv16bit = convertValuesInto16Bit(iv);
            byte[] password32bit = convertValuesInto32Bit(key);

            IvParameterSpec ivSpec = new IvParameterSpec(iv16bit);
            SecretKeySpec secretKey = new SecretKeySpec(password32bit, ENCRYPTION_ALGORITHM);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, ivSpec);

            return new Base64().encodeToString(
                cipher.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                "ERROR: unable to encryption data due to {}", e);
        }
        return null;
    }

    public String decryption(String strToDecrypt, String iv, String key) {
        try {
            byte[] iv16bit = convertValuesInto16Bit(iv);
            byte[] password32bit = convertValuesInto32Bit(key);

            IvParameterSpec ivSpec = new IvParameterSpec(iv16bit);
            SecretKeySpec secretKey = new SecretKeySpec(password32bit, ENCRYPTION_ALGORITHM);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, ivSpec);
            return new String(cipher.doFinal(new Base64().decode(strToDecrypt)));
        } catch (Exception e) {
            loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                "ERROR: unable to decrypt data due to {}", e);
        }
        return null;
    }

    public byte[] convertValuesInto16Bit(String value) {
        value = hash(value);
        byte[] byteValues = hexStringToByteArray(value);
        return Arrays.copyOfRange(byteValues, 0, 16);
    }

    public byte[] convertValuesInto32Bit(String value) {
        value = hash(value);
        byte[] byteValues = hexStringToByteArray(value);
        return Arrays.copyOfRange(byteValues, 0, 32);
    }

    public byte[] hexStringToByteArray(String s) {
        return DatatypeConverter.parseHexBinary(s);
    }

    public String hash(String s) {
        return DigestUtils.sha256Hex(s);
    }

    /**
     * Decrypts the given encrypted text using the provided key.
     *
     * @param encryptedText The encrypted text to decrypt.
     * @param key           The key used for decryption.
     * @return The decrypted text.
     */
    public String decryptionSsoResponse(String encryptedText, byte[] key) {
        try {
            // Decode the base64 encoded string
            byte[] encryptedBytes = Base64.decodeBase64(encryptedText);

            // Extract the initialization vector (IV) from the encrypted bytes
            byte[] iv = Arrays.copyOfRange(encryptedBytes, 0, IV_SIZE_BYTES);

            // Initialize the cipher in decryption mode
            Cipher cipher = Cipher.getInstance(StringConstants.AES_GCM_NO_PADDING);
            GCMParameterSpec gcmSpec = new GCMParameterSpec(TAG_SIZE_BITS, iv);
            SecretKeySpec keySpec = new SecretKeySpec(key, StringConstants.AES);
            cipher.init(Cipher.DECRYPT_MODE, keySpec, gcmSpec);

            // Extract the actual cipher text from the encrypted bytes
            byte[] cipherText = Arrays.copyOfRange(encryptedBytes, IV_SIZE_BYTES,
                encryptedBytes.length);

            // Decrypt the cipher text
            byte[] plainBytes = cipher.doFinal(cipherText);
            String decryptedResponse = new String(plainBytes, StandardCharsets.UTF_8).trim();

            loggerUtils.printLogStatement(LogLevelEnum.INFO,
                "Decryption completed successfully: " + decryptedResponse);

            return decryptedResponse;
        } catch (Exception ex) {
            loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                "ERROR: unable to decrypt data due to " + ex);
            return null;
        }
    }

    /**
     * Encrypts the given plaintext using the provided key.
     *
     * @param plaintext The plaintext to encrypt.
     * @param key       The key used for encryption.
     * @return The encrypted text encoded in Base64.
     */
    public String encryptionSsoRequest(String plaintext, byte[] key) {
        try {
            // Generate a random IV
            byte[] iv = new byte[IV_SIZE_BYTES];
            SecureRandom secureRandom = new SecureRandom();
            secureRandom.nextBytes(iv);

            // Convert plaintext to byte array
            byte[] plainByte = plaintext.getBytes(StandardCharsets.UTF_8);

            // Initialize the cipher in encryption mode
            GCMModeCipher cipher = GCMBlockCipher.newInstance(AESEngine.newInstance());
            CipherParameters parameters = new AEADParameters(new KeyParameter(key), TAG_SIZE_BITS,
                iv);
            cipher.init(true, parameters);

            // Encrypt the plaintext
            byte[] encryptedBytes = new byte[cipher.getOutputSize(plainByte.length)];
            int retlen = cipher.processBytes(plainByte, 0, plainByte.length, encryptedBytes, 0);
            cipher.doFinal(encryptedBytes, retlen);
            // Combine IV and encrypted bytes
            ByteArrayOutputStream str = new ByteArrayOutputStream();
            str.write(iv);
            str.write(encryptedBytes);

            // Encode the combined bytes to Base64
            String encodedResult = Base64.encodeBase64String(str.toByteArray());
            loggerUtils.printLogStatement(LogLevelEnum.DEBUG, "Encrypted text (Base64): {}",
                encodedResult);

            return encodedResult;

        } catch (Exception ex) {
            loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                "ERROR: unable to encrypt data due to {}", ex);
            return null;
        }
    }


    public String encryptForCoinBurn(String plainText) {
        String encryptedstring = null;
        try {

            byte[] key = propertiesConfig.getBurnApiEncryptionKey().getBytes(StandardCharsets.UTF_8); // 32-byte key

            // Generate a random IV (nonce)
            byte[] iv = new byte[IV_SIZE_BYTES];
            SecureRandom random = new SecureRandom();
            random.nextBytes(iv);

            // Initialize the cipher in encryption mode
            GCMBlockCipher cipher = new GCMBlockCipher(new AESFastEngine());
            CipherParameters parameters = new AEADParameters(new KeyParameter(key), TAG_SIZE_BITS, iv);
            cipher.init(true, parameters);

            // Convert plaintext to bytes
            byte[] plainBytes = plainText.getBytes(StandardCharsets.UTF_8);

            // Encrypt the data
            byte[] cipherText = new byte[cipher.getOutputSize(plainBytes.length)];
            int len = cipher.processBytes(plainBytes, 0, plainBytes.length, cipherText, 0);
            cipher.doFinal(cipherText, len);

            // Concatenate IV and cipherText
            byte[] encryptedBytes = new byte[IV_SIZE_BYTES + cipherText.length];
            System.arraycopy(iv, 0, encryptedBytes, 0, IV_SIZE_BYTES);
            System.arraycopy(cipherText, 0, encryptedBytes, IV_SIZE_BYTES, cipherText.length);

            // Encode to Base64
            encryptedstring= java.util.Base64.getEncoder().encodeToString(encryptedBytes);

        } catch (Exception ex) {
            loggerUtils.printLogStatement(LogLevelEnum.ERROR,"Error during decryption: {}", ex);
        }
        return encryptedstring;
    }

    public  String decryptForCoinBurn(String encryptedText, byte[] key) {
        String decryptedString = null;
        try {
            // Decode the base64 encoded string
            byte[] encryptedBytes = java.util.Base64.getDecoder().decode(encryptedText);

            // Extract the initialization vector (IV) from the encrypted bytes
            byte[] iv = Arrays.copyOfRange(encryptedBytes, 0, IV_SIZE_BYTES);

            // Initialize the cipher in decryption mode
            GCMBlockCipher cipher = new GCMBlockCipher(new AESFastEngine());
            CipherParameters parameters = new AEADParameters(new KeyParameter(key), TAG_SIZE_BITS,
                iv);
            cipher.init(false, parameters);
            // Extract the actual cipher text from the encrypted bytes
            byte[] cipherText = Arrays.copyOfRange(encryptedBytes, IV_SIZE_BYTES,
                encryptedBytes.length);
            // Decrypt the cipher text
            byte[] plainBytes = new byte[cipher.getOutputSize(cipherText.length)];
            int retLen = cipher.processBytes(cipherText, 0, cipherText.length, plainBytes, 0);
            cipher.doFinal(plainBytes, retLen);
            // Convert the decrypted bytes to a string
            decryptedString = new String(plainBytes, StandardCharsets.UTF_8).trim();

        } catch (Exception ex) {
           loggerUtils.printLogStatement(LogLevelEnum.ERROR,"Error during decryption: {}", ex);
        }
        return decryptedString;
    }

    public String getHashPayload(String hashPayloadString) throws NoSuchAlgorithmException {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hash = digest.digest(hashPayloadString.getBytes(StandardCharsets.UTF_8));
        return java.util.Base64.getEncoder().encodeToString(hash);
    }
}
