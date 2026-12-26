package io.lanbridge;

import android.content.*;
import android.security.keystore.*;
import android.util.Base64;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import java.util.*;
import org.json.*;

/** Connections are independent from explorer activities. Persist only session cookies, never PINs. */
final class PeerSessions {
 private static final String ALIAS="lanbridge-remote-peers",PREF="lanbridge_peer_sessions";
 private static final long TTL=24L*60*60*1000;
 static final class Session{
  final String host,name,cookie;final long time;
  Session(String h,String n,String c,long t){host=h;name=n;cookie=c;time=t;}
  String url(){return "http://"+host+":8765/";}
 }
 private final SharedPreferences prefs;
 private static Map<String,Session> memory;
 PeerSessions(Context c){prefs=c.getApplicationContext().getSharedPreferences(PREF,Context.MODE_PRIVATE);}
 private SecretKey key(boolean create)throws Exception{
  KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
  if(ks.containsAlias(ALIAS))return (SecretKey)ks.getKey(ALIAS,null);
  if(!create)throw new IllegalStateException();
  KeyGenerator gen=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
  gen.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build());
  return gen.generateKey();
 }
 private Map<String,Session> data(){
  if(memory==null){memory=new LinkedHashMap<>();
   try{String enc=prefs.getString("cipher",null),iv=prefs.getString("iv",null);if(enc!=null&&iv!=null){
    Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,key(false),new GCMParameterSpec(128,Base64.decode(iv,Base64.NO_WRAP)));
    JSONArray list=new JSONArray(new String(c.doFinal(Base64.decode(enc,Base64.NO_WRAP)),StandardCharsets.UTF_8));
    for(int i=0;i<list.length();i++){JSONObject o=list.getJSONObject(i);String h=o.getString("host"),name=o.getString("name"),cookie=o.getString("cookie");
      if(Discovery.parseIpv4(h)!=null&&cookie.matches("lb=[a-f0-9]{48}"))memory.put(h,new Session(h,name,cookie,o.getLong("time")));}
   }}catch(Exception ignored){prefs.edit().clear().apply();}
  }
  long now=System.currentTimeMillis();boolean changed=memory.values().removeIf(s->now-s.time>TTL||s.time>now+60000);if(changed)persist();
  return memory;
 }
 private void persist(){
  try{JSONArray list=new JSONArray();for(Session s:memory.values())list.put(new JSONObject().put("host",s.host).put("name",s.name).put("cookie",s.cookie).put("time",s.time));
   Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key(true));byte[] encrypted=c.doFinal(list.toString().getBytes(StandardCharsets.UTF_8));
   prefs.edit().putString("cipher",Base64.encodeToString(encrypted,Base64.NO_WRAP)).putString("iv",Base64.encodeToString(c.getIV(),Base64.NO_WRAP)).apply();
  }catch(Exception ignored){prefs.edit().clear().apply();/* keep current process session, never store plaintext */}
 }
 Session get(String host){synchronized(PeerSessions.class){return data().get(host);}}
 List<Session> all(){synchronized(PeerSessions.class){return new ArrayList<>(data().values());}}
 void put(PeerClient p,String name){
  String cookie=p.sessionCookie();if(cookie==null||!cookie.matches("lb=[a-f0-9]{48}"))return;
  synchronized(PeerSessions.class){Map<String,Session> d=data();d.remove(p.host());d.put(p.host(),new Session(p.host(),name==null||name.isEmpty()?p.host():name,cookie,System.currentTimeMillis()));
   while(d.size()>32)d.remove(d.keySet().iterator().next());persist();}
 }
 void remove(String host){synchronized(PeerSessions.class){data().remove(host);persist();}ExplorerSessions.remove(host);RemoteFileProvider.revokePeer(host);}
}
