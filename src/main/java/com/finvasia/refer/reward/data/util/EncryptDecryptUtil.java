package com.finvasia.refer.reward.data.util;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.logging.LoggerUtils;
import jakarta.xml.bind.DatatypeConverter;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.apache.commons.codec.binary.Base64;
import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.stereotype.Component;

@Component
public class EncryptDecryptUtil {

    private static final String ENCRYPTION_ALGORITHM = "AES";
    private static final String TRANSFORMATION = "AES/CBC/PKCS5Padding";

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


}
