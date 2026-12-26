package io.lanbridge;
import android.content.Context;
import android.os.Environment;
import android.os.storage.StorageManager;
import android.os.storage.StorageVolume;
import java.io.*;
import java.util.*;
final class AndroidVolumes {
 static FileStore open(Context context)throws IOException{
  if(!Environment.isExternalStorageManager())throw new IOException("모든 파일 접근 권한이 필요합니다.");
  List<FileStore.Volume> volumes=new ArrayList<>();
  StorageManager manager=context.getSystemService(StorageManager.class);
  for(StorageVolume v:manager.getStorageVolumes()){
   File f=v.getDirectory();String state=v.getState();
   if(f==null||!f.isDirectory()||!f.canRead()||(!Environment.MEDIA_MOUNTED.equals(state)&&!Environment.MEDIA_MOUNTED_READ_ONLY.equals(state)))continue;
   volumes.add(new FileStore.Volume(f,v.isPrimary()?"내부 공유 저장소":v.getDescription(context)));
  }
  if(volumes.isEmpty())throw new IOException("읽을 수 있는 공용 저장소가 없습니다.");
  return new FileStore(volumes);
 }
}
