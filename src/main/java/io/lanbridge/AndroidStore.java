package io.lanbridge;

import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;
import java.io.*;
import java.util.*;

final class AndroidStore implements BridgeServer.Store {
 static final String AUTHORITY="com.android.externalstorage.documents";
 private final ContentResolver resolver; private final Uri tree;
 AndroidStore(ContentResolver resolver,Uri tree){
  if(!AUTHORITY.equals(tree.getAuthority())||!DocumentsContract.isTreeUri(tree))throw new IllegalArgumentException("Choose a local device folder");
  this.resolver=resolver;this.tree=tree;
 }
 Uri uri(String key){return DocumentsContract.buildDocumentUriUsingTree(tree,key);}
 private static final String[] FIELDS={Document.COLUMN_DOCUMENT_ID,Document.COLUMN_DISPLAY_NAME,Document.COLUMN_MIME_TYPE,Document.COLUMN_SIZE,Document.COLUMN_LAST_MODIFIED};
 private static BridgeServer.Entry row(Cursor c){
  String mime=c.getString(2);
  return new BridgeServer.Entry(c.getString(0),c.getString(1),mime,Document.MIME_TYPE_DIR.equals(mime),c.isNull(3)?-1:c.getLong(3),c.isNull(4)?-1:c.getLong(4));
 }
 public BridgeServer.Entry root() throws IOException {
  try(Cursor c=resolver.query(uri(DocumentsContract.getTreeDocumentId(tree)),FIELDS,null,null,null)){
   if(c!=null&&c.moveToFirst())return row(c);
  }catch(SecurityException e){throw new FileNotFoundException("Folder permission revoked");}
  throw new FileNotFoundException("Folder not found");
 }
 public List<BridgeServer.Entry> list(BridgeServer.Entry e)throws IOException{
  List<BridgeServer.Entry> result=new ArrayList<>();
  Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(tree,e.key);
  try(Cursor c=resolver.query(children,FIELDS,null,null,null)){
   if(c==null)throw new FileNotFoundException();
   while(c.moveToNext()){result.add(row(c));}
  }catch(SecurityException ex){throw new FileNotFoundException("Folder permission revoked");}
  return result;
 }
 ParcelFileDescriptor descriptor(BridgeServer.Entry e)throws IOException{
  if(e.dir)throw new FileNotFoundException();
  ParcelFileDescriptor fd=resolver.openFileDescriptor(uri(e.key),"r");
  if(fd==null)throw new FileNotFoundException();return fd;
 }
 ContentResolver resolver(){return resolver;}
 public BridgeServer.FileHandle open(BridgeServer.Entry e)throws IOException{
  ParcelFileDescriptor fd=descriptor(e);
  if(fd==null)throw new FileNotFoundException();
  final long size=fd.getStatSize();
  final FileInputStream stream=new ParcelFileDescriptor.AutoCloseInputStream(fd);
  return new BridgeServer.FileHandle(){
   public long length()throws IOException{return size>=0?size:stream.getChannel().size();}
   public void seek(long offset)throws IOException{stream.getChannel().position(offset);}
   public int read(byte[] b,int o,int n)throws IOException{return stream.read(b,o,n);}
   public void close()throws IOException{stream.close();}
  };
 }
}
