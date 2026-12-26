package io.lane.testviewer;
import android.app.Activity;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.system.Os;
import android.system.OsConstants;
import android.widget.TextView;
import java.io.*;
import java.nio.charset.StandardCharsets;
public class Reader extends Activity {
 public void onCreate(Bundle b){super.onCreate(b);TextView t=new TextView(this);t.setText("Checking content URI…");t.setTextSize(24);setContentView(t);
  new Thread(()->{
   String result;
   try(ParcelFileDescriptor fd=getContentResolver().openFileDescriptor(getIntent().getData(),"r")){
    if(fd==null)throw new IOException("no descriptor");
    Os.lseek(fd.getFileDescriptor(),2,OsConstants.SEEK_SET);byte[] bytes=new byte[4];int n=Os.read(fd.getFileDescriptor(),bytes,0,bytes.length);
    if(n!=4||!new String(bytes,StandardCharsets.UTF_8).equals("mple"))throw new IOException("bad bytes");
    boolean writable=false;try(ParcelFileDescriptor write=getContentResolver().openFileDescriptor(getIntent().getData(),"rw")){writable=write!=null;}catch(Exception expected){}
    if(writable)throw new IOException("provider granted write");
    result="PASS: read-only seekable URI";
   }catch(Exception e){result="FAIL: "+e;}
   android.util.Log.i("LANE_TEST_READER",result);final String text=result;runOnUiThread(()->t.setText(text));
  }).start();
 }
}
