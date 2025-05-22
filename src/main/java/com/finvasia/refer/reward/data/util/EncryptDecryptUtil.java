package com.finvasia.refer.reward.data.util;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.refer.reward.data.constants.Constants.StringConstants;
import jakarta.xml.bind.DatatypeConverter;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.apache.commons.codec.binary.Base64;
import org.apache.commons.codec.digest.DigestUtils;
import org.bouncycastle.crypto.CipherParameters;
import org.bouncycastle.crypto.engines.AESFastEngine;
import org.bouncycastle.crypto.modes.GCMBlockCipher;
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

    public EncryptDecryptUtil(LoggerUtils loggerUtils) {
        super();
        this.loggerUtils = loggerUtils;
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

    public String encryptAESGCM(String plaintext, byte[] key) {
        try {
            byte[] iv = new byte[IV_SIZE_BYTES];
            SecureRandom random = new SecureRandom();
            random.nextBytes(iv);

            byte[] plainBytes = plaintext.getBytes(StandardCharsets.UTF_8);

            GCMBlockCipher cipher = new GCMBlockCipher(new AESFastEngine());
            CipherParameters parameters = new AEADParameters(new KeyParameter(key), TAG_SIZE_BITS, iv);
            cipher.init(true, parameters);

            byte[] cipherText = new byte[cipher.getOutputSize(plainBytes.length)];
            int outputLength = cipher.processBytes(plainBytes, 0, plainBytes.length, cipherText, 0);
            cipher.doFinal(cipherText, outputLength);

            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            outputStream.write(iv);
            outputStream.write(cipherText);

            String encoded = Base64.encodeBase64String(outputStream.toByteArray());

            loggerUtils.printLogStatement(LogLevelEnum.DEBUG, "Encrypted text {}", encoded);
            return encoded;
        } catch (Exception ex) {
            loggerUtils.printLogStatement(LogLevelEnum.ERROR, "Encryption error {}", ex);
            return null;
        }
    }

    public String decryptAESGCM(String encryptedText, byte[] key) {
        try {
            byte[] encryptedBytes = Base64.decodeBase64(encryptedText);

            byte[] iv = Arrays.copyOfRange(encryptedBytes, 0, IV_SIZE_BYTES);
            byte[] cipherText = Arrays.copyOfRange(encryptedBytes, IV_SIZE_BYTES, encryptedBytes.length);

            Cipher cipher = Cipher.getInstance(StringConstants.AES_GCM_NO_PADDING);
            GCMParameterSpec gcmSpec = new GCMParameterSpec(TAG_SIZE_BITS, iv);
            SecretKeySpec keySpec = new SecretKeySpec(key, StringConstants.AES);

            cipher.init(Cipher.DECRYPT_MODE, keySpec, gcmSpec);

            byte[] plainBytes = cipher.doFinal(cipherText);
            String decryptedText = new String(plainBytes, StandardCharsets.UTF_8).trim();

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Decryption successful {}", decryptedText);
            return decryptedText;

        } catch (Exception ex) {
            loggerUtils.printLogStatement(LogLevelEnum.ERROR, "Decryption error  {}", ex);
            return null;
        }
    }

}
