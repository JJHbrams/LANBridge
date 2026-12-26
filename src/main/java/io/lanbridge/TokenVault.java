package io.lanbridge;
import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.security.KeyStore;
import java.nio.charset.StandardCharsets;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;

final class TokenVault {
 private static final String ALIAS="lanbridge-github-read",PREF="lanbridge_private_update";
 private final SharedPreferences prefs;
 TokenVault(Context context){prefs=context.getSharedPreferences(PREF,Context.MODE_PRIVATE);}
 private SecretKey key(boolean create)throws Exception{
  KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
  if(ks.containsAlias(ALIAS))return (SecretKey)ks.getKey(ALIAS,null);
  if(!create)throw new IllegalStateException("Token key unavailable");
  KeyGenerator gen=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
  gen.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
   .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build());
  return gen.generateKey();
 }
 boolean has(){return prefs.contains("cipher")&&prefs.contains("iv");}
 void save(String token)throws Exception{
  if(token==null||!token.matches("github_pat_[A-Za-z0-9_]{30,300}"))throw new IllegalArgumentException("fine-grained PAT required");
  Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key(true));byte[] ciphertext=c.doFinal(token.getBytes(StandardCharsets.UTF_8));
  if(!prefs.edit().putString("cipher",Base64.encodeToString(ciphertext,Base64.NO_WRAP)).putString("iv",Base64.encodeToString(c.getIV(),Base64.NO_WRAP)).commit())throw new IllegalStateException("Storage failed");
 }
 String read()throws Exception{
  if(!has())return null;
  Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
  c.init(Cipher.DECRYPT_MODE,key(false),new GCMParameterSpec(128,Base64.decode(prefs.getString("iv",""),Base64.NO_WRAP)));
  return new String(c.doFinal(Base64.decode(prefs.getString("cipher",""),Base64.NO_WRAP)),StandardCharsets.UTF_8);
 }
 void clear()throws Exception{
  prefs.edit().clear().commit();
  KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);if(ks.containsAlias(ALIAS))ks.deleteEntry(ALIAS);
 }
}
