package io.lanbridge;
import android.content.*;
import android.net.Uri;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.*;

public final class UpdateApkProvider extends ContentProvider{
 static final Uri URI=Uri.parse("content://io.lanbridge.update/verified.apk");
 private File file(Uri uri)throws FileNotFoundException{
  if(!URI.equals(uri)||getContext()==null)throw new FileNotFoundException();
  File f=new File(getContext().getCacheDir(),Updater.FILE);if(!f.isFile())throw new FileNotFoundException();return f;
 }
 public boolean onCreate(){return true;}
 public String getType(Uri uri){return URI.equals(uri)?"application/vnd.android.package-archive":null;}
 public Cursor query(Uri uri,String[] projection,String sel,String[] args,String sort){
  try{File f=file(uri);String[] columns=projection==null?new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE}:projection;
   MatrixCursor cursor=new MatrixCursor(columns);MatrixCursor.RowBuilder row=cursor.newRow();for(String c:columns)row.add(OpenableColumns.DISPLAY_NAME.equals(c)?"LANBridge-update.apk":OpenableColumns.SIZE.equals(c)?f.length():null);return cursor;
  }catch(FileNotFoundException e){return null;}
 }
 public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{
  if(!"r".equals(mode))throw new FileNotFoundException();return ParcelFileDescriptor.open(file(uri),ParcelFileDescriptor.MODE_READ_ONLY);
 }
 public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
 public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
 public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
}
