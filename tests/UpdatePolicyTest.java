package io.lanbridge;
import java.net.URI;
public class UpdatePolicyTest{
 static int n;
 static void check(boolean ok,String title){if(!ok)throw new AssertionError(title);System.out.println("PASS "+title);n++;}
 public static void main(String[] args){
  check(UpdatePolicy.compare("v0.1.10","0.1.9")>0,"numeric patch comparison");
  check(UpdatePolicy.compare("v1.0.0","0.99.99")>0,"numeric major comparison");
  check(UpdatePolicy.compare("0.1.2","v0.1.2")==0,"same release ignored");
  check(!UpdatePolicy.version("v0.1.2-evil"),"invalid tags ignored");
  check(UpdatePolicy.assetName("v0.1.2","LANBridge-0.1.2.apk")&&!UpdatePolicy.assetName("v0.1.2","other.apk"),"exact APK name");
  check(UpdatePolicy.digest("sha256:"+"a".repeat(64))&&!UpdatePolicy.digest("sha256:123"),"digest shape");
  check(UpdatePolicy.isApi(URI.create(UpdatePolicy.API+"/releases")),"fixed private repo API allowed");
  check(!UpdatePolicy.isApi(URI.create("https://api.github.com/repos/other/repo/releases")),"token not allowed for another repository");
  check(!UpdatePolicy.allowedDownload(URI.create("http://api.github.com/repos/JJHbrams/LANBridge/releases")),"plain HTTP blocked");
  check(!UpdatePolicy.allowedDownload(URI.create("https://api.github.com.evil.example/repos/JJHbrams/LANBridge/releases")),"spoofed host blocked");
  check(!UpdatePolicy.allowedDownload(URI.create("https://evil@release-assets.githubusercontent.com/a.apk")),"userinfo URLs blocked");
  check(UpdatePolicy.allowedDownload(URI.create("https://release-assets.githubusercontent.com/signed.apk"))&&!UpdatePolicy.isApi(URI.create("https://release-assets.githubusercontent.com/signed.apk")),"CDN accepted without token");
  System.out.println("TOTAL "+n+" passed");
 }
}
