package io.lanbridge;
import android.content.*;
import android.content.res.AssetFileDescriptor;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.*;
import android.os.storage.StorageManager;
import android.provider.OpenableColumns;
import android.system.ErrnoException;
import android.system.OsConstants;
import java.io.*;
import java.util.*;

public final class RemoteFileProvider extends ContentProvider{
 static final String AUTHORITY="io.lanbridge.remote";
 private static final long TTL=24L*60*60*1000;
 private static final Map<String,Ticket> tickets=new LinkedHashMap<>();
 private static final class Ticket{
  final PeerClient peer;final PeerClient.Item item;final long length,created;final String mime;
  volatile boolean revoked;
  Ticket(PeerClient p,PeerClient.Item i,long length,String mime){peer=p;item=i;this.length=length;this.mime=mime;created=System.currentTimeMillis();}
 }
 static synchronized Uri issue(PeerClient p,PeerClient.Item item,long length,String mime){
  purge();if(tickets.size()>=64){Iterator<Ticket> i=tickets.values().iterator();i.next().revoked=true;i.remove();}
  String id=UUID.randomUUID().toString();tickets.put(id,new Ticket(p,item,length,mime));
  return new Uri.Builder().scheme("content").authority(AUTHORITY).appendPath("file").appendPath(id).appendPath(item.name).build();
 }
 static synchronized void revokePeer(String host){
  Iterator<Ticket> i=tickets.values().iterator();while(i.hasNext()){Ticket t=i.next();if(t.peer.host().equals(host)){t.revoked=true;i.remove();}}
 }
 private static void purge(){
  long now=System.currentTimeMillis();Iterator<Ticket> i=tickets.values().iterator();while(i.hasNext()){Ticket t=i.next();if(t.revoked||now-t.created>TTL){t.revoked=true;i.remove();}}
 }
 private static synchronized Ticket resolve(Uri u)throws FileNotFoundException{
  purge();if(u==null||!"content".equals(u.getScheme())||!AUTHORITY.equals(u.getAuthority()))throw new FileNotFoundException();
  List<String> parts=u.getPathSegments();if(parts.size()!=3||!"file".equals(parts.get(0)))throw new FileNotFoundException();
  Ticket t=tickets.get(parts.get(1));if(t==null||t.revoked||!t.item.name.equals(parts.get(2)))throw new FileNotFoundException("Remote file session expired");return t;
 }
 public boolean onCreate(){return true;}
 public String getType(Uri u){try{return resolve(u).mime;}catch(FileNotFoundException e){return null;}}
 public Cursor query(Uri u,String[] projection,String selection,String[] args,String sort){
  try{
   Ticket t=resolve(u);String[] cols=projection==null?new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE}:projection;
   MatrixCursor result=new MatrixCursor(cols);Object[] row=new Object[cols.length];
   for(int n=0;n<cols.length;n++){if(OpenableColumns.DISPLAY_NAME.equals(cols[n]))row[n]=t.item.name;else if(OpenableColumns.SIZE.equals(cols[n]))row[n]=t.length;}
   result.addRow(row);return result;
  }catch(FileNotFoundException e){return null;}
 }
 @Override public AssetFileDescriptor openAssetFile(Uri uri,String mode)throws FileNotFoundException{
  // This is the entire seekable proxy descriptor, not a bounded asset subrange.
  // ContentResolver.openFileDescriptor rejects an AssetFileDescriptor with a declared length
  // ("Not a whole file"). The proxy's onGetSize and query metadata retain the real length.
  return new AssetFileDescriptor(openFile(uri,mode),0,AssetFileDescriptor.UNKNOWN_LENGTH);
 }
 @Override public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{
  if(!"r".equals(mode))throw new FileNotFoundException("Read-only remote file");
  final Ticket t=resolve(uri);
  final HandlerThread thread=new HandlerThread("LANBridge-remote-file");thread.start();
  final RangeCache cache=new RangeCache(t.length,1024*1024,3,(offset,count)->t.peer.range(t.item,offset,count,t.length));
  StorageManager manager=getContext().getSystemService(StorageManager.class);
  try{return manager.openProxyFileDescriptor(ParcelFileDescriptor.MODE_READ_ONLY,new ProxyFileDescriptorCallback(){
    private void check()throws ErrnoException{if(t.revoked||System.currentTimeMillis()-t.created>TTL)throw new ErrnoException("remote session",OsConstants.EACCES);}
    @Override public long onGetSize()throws ErrnoException{check();return t.length;}
    @Override public int onRead(long offset,int count,byte[] data)throws ErrnoException{check();try{return cache.read(offset,count,data);}catch(IOException|RuntimeException e){throw new ErrnoException("remote range",OsConstants.EIO,e);}}
    @Override public void onRelease(){cache.close();thread.quitSafely();}
   },new Handler(thread.getLooper()));}
  catch(IOException|RuntimeException e){cache.close();thread.quitSafely();FileNotFoundException error=new FileNotFoundException("Cannot open remote descriptor");error.initCause(e);throw error;}
 }
 public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
 public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
 public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
}
