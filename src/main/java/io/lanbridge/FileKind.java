package io.lanbridge;

import java.util.Locale;
/** Shared, deterministic file categories for preview eligibility and explorer icons. */
final class FileKind {
 enum Kind { FOLDER, IMAGE, VIDEO, AUDIO, PDF, DOCUMENT, SHEET, SLIDES, ARCHIVE, APP, CODE, TEXT, FILE }
 static Kind of(boolean directory,String name,String supplied){
  if(directory)return Kind.FOLDER;
  String ext=MimePolicy.extension(name==null?"":name);
  String mime=MimePolicy.type(name==null?"":name,supplied).toLowerCase(Locale.ROOT);
  if(mime.startsWith("image/"))return Kind.IMAGE;
  if(mime.startsWith("video/"))return Kind.VIDEO;
  if(mime.startsWith("audio/"))return Kind.AUDIO;
  switch(ext){
   case "pdf":return Kind.PDF;
   case "doc":case "docx":case "hwp":case "hwpx":case "odt":case "rtf":return Kind.DOCUMENT;
   case "xls":case "xlsx":case "ods":case "csv":case "tsv":return Kind.SHEET;
   case "ppt":case "pptx":case "odp":return Kind.SLIDES;
   case "zip":case "7z":case "rar":case "tar":case "gz":case "bz2":case "xz":case "tgz":return Kind.ARCHIVE;
   case "apk":case "apks":case "xapk":case "apkm":case "exe":case "msi":case "deb":case "rpm":return Kind.APP;
   case "java":case "kt":case "py":case "js":case "ts":case "tsx":case "jsx":case "cpp":case "c":case "h":case "hpp":case "cs":case "go":case "rs":case "sh":case "json":case "yaml":case "yml":case "xml":case "html":case "css":case "sql":return Kind.CODE;
   case "txt":case "md":case "log":case "ini":case "cfg":return Kind.TEXT;
  }
  if(mime.equals("application/pdf"))return Kind.PDF;
  if(mime.contains("spreadsheet")||mime.equals("application/vnd.ms-excel")||mime.equals("text/csv"))return Kind.SHEET;
  if(mime.contains("presentation")||mime.equals("application/vnd.ms-powerpoint"))return Kind.SLIDES;
  if(mime.contains("wordprocessing")||mime.equals("application/msword")||mime.contains("hancom"))return Kind.DOCUMENT;
  if(mime.startsWith("text/"))return Kind.TEXT;
  return Kind.FILE;
 }
 static boolean thumbnail(boolean dir,String name,String mime){Kind k=of(dir,name,mime);return k==Kind.IMAGE||k==Kind.VIDEO;}
 static String label(Kind k,String name){
  String ext=MimePolicy.extension(name==null?"":name).toUpperCase(Locale.ROOT);
  if(ext.matches("[A-Z0-9]{1,5}"))return ext;
  switch(k){case PDF:return "PDF";case DOCUMENT:return "DOC";case SHEET:return "XLS";case SLIDES:return "PPT";case ARCHIVE:return "ZIP";case APP:return "APP";case CODE:return "CODE";case TEXT:return "TXT";default:return "FILE";}
 }
}
