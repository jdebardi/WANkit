package com.oceanlink.wanprobe;

import android.security.keystore.*;
import android.util.Base64;
import java.security.*;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import static java.nio.charset.StandardCharsets.UTF_8;

final class Vault {
    private static final String NAME="pulse-wan-router";
    private static KeyStore store() throws Exception {
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        return ks;
    }
    static void clear(String key) throws Exception {store().deleteEntry(NAME+key);}
    static String save(String key,String pin,String password) throws Exception {
        KeyGenerator g=KeyGenerator.getInstance("AES","AndroidKeyStore");
        g.init(new KeyGenParameterSpec.Builder(NAME+key,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
                .setKeySize(256).setBlockModes("GCM").setEncryptionPaddings("NoPadding").build());
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE,g.generateKey());
        c.updateAAD(pin.getBytes(UTF_8));
        return Base64.encodeToString(c.getIV(),2)+"."+Base64.encodeToString(c.doFinal(password.getBytes(UTF_8)),2);
    }
    static String read(String key,String pin,String encrypted) throws Exception {
        String[] parts=encrypted.split("[.]");
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE,store().getKey(NAME+key,null),
                new GCMParameterSpec(128,Base64.decode(parts[0],2)));
        c.updateAAD(pin.getBytes(UTF_8));
        return new String(c.doFinal(Base64.decode(parts[1],2)),UTF_8);
    }
}
