package io.lanbridge;
import java.util.Locale;
final class MimePolicy {
 static String extension(String name){int at=name.lastIndexOf('.');return at<0?"":name.substring(at+1).toLowerCase(Locale.ROOT);}
 static boolean installable(String name){String e=extension(name);return e.equals("apk")||e.equals("apks")||e.equals("xapk")||e.equals("apkm");}
 static String type(String name,String supplied){
  String ext=extension(name);
  switch(ext){
   case "pdf":return "application/pdf";
   case "doc":return "application/msword";case "docx":return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
   case "xls":return "application/vnd.ms-excel";case "xlsx":return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
   case "ppt":return "application/vnd.ms-powerpoint";case "pptx":return "application/vnd.openxmlformats-officedocument.presentationml.presentation";
   case "hwp":return "application/x-hwp";case "hwpx":return "application/vnd.hancom.hwpx";
   case "txt":case "md":case "log":return "text/plain";case "csv":return "text/csv";
   case "zip":return "application/zip";case "7z":return "application/x-7z-compressed";case "rar":return "application/vnd.rar";
   case "epub":return "application/epub+zip";
   case "mp4":case "m4v":return "video/mp4";case "mkv":return "video/x-matroska";case "webm":return "video/webm";case "mov":return "video/quicktime";case "avi":return "video/x-msvideo";case "3gp":return "video/3gpp";case "ogv":return "video/ogg";case "mpeg":case "mpg":return "video/mpeg";case "mts":case "m2ts":return "video/mp2t";
   case "mp3":return "audio/mpeg";case "m4a":return "audio/mp4";case "wav":return "audio/wav";case "flac":return "audio/flac";case "ogg":return "audio/ogg";
   case "jpeg":case "jpg":return "image/jpeg";case "png":return "image/png";case "gif":return "image/gif";case "webp":return "image/webp";case "heic":return "image/heic";case "heif":return "image/heif";case "avif":return "image/avif";case "bmp":return "image/bmp";case "tif":case "tiff":return "image/tiff";
  }
  if(supplied!=null&&supplied.matches("[A-Za-z0-9.+_-]+/[A-Za-z0-9.+_-]+")&&!supplied.equals("application/octet-stream"))return supplied;
  return "application/octet-stream";
 }
}
