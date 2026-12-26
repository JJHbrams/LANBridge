package io.lanbridge;
import java.net.URLDecoder;
import java.io.IOException;
import java.util.*;

final class ListQuery {
 final int page;
 final String kind,filter,sort,order;
 ListQuery(int p,String k,String f,String s,String o){page=p;kind=k;filter=f;sort=s;order=o;}
 static ListQuery parse(String raw)throws IOException{
  Map<String,String> map=new HashMap<>();
  if(raw!=null&&!raw.isEmpty())for(String term:raw.split("&",-1)){
   int eq=term.indexOf('=');if(eq<1)throw new IOException("Invalid list query");
   String k=term.substring(0,eq),v;
   try{v=URLDecoder.decode(term.substring(eq+1),"UTF-8");}catch(IllegalArgumentException e){throw new IOException("Invalid list query");}
   if(!Arrays.asList("page","kind","q","sort","order").contains(k)||map.put(k,v)!=null)throw new IOException("Invalid list query");
  }
  String p=map.getOrDefault("page","0"),k=map.getOrDefault("kind","all"),q=map.getOrDefault("q",""),s=map.getOrDefault("sort","name"),o=map.getOrDefault("order","asc");
  if(!p.matches("[0-9]{1,6}")||!(k.equals("all")||k.equals("dirs"))||q.length()>128||!Arrays.asList("name","modified","size","type").contains(s)||!(o.equals("asc")||o.equals("desc")))throw new IOException("Invalid list query");
  return new ListQuery(Integer.parseInt(p),k,q,s,o);
 }
 List<BridgeServer.Entry> apply(List<BridgeServer.Entry> items){
  List<BridgeServer.Entry> out=new ArrayList<>();String needle=filter.toLowerCase(Locale.ROOT);
  for(BridgeServer.Entry e:items)if((!kind.equals("dirs")||e.dir)&&e.name.toLowerCase(Locale.ROOT).contains(needle))out.add(e);
  Comparator<BridgeServer.Entry> cmp;
  switch(sort){
   case "size":cmp=Comparator.comparingLong(e->e.size);break;
   case "modified":cmp=Comparator.comparingLong(e->e.modified);break;
   case "type":cmp=Comparator.comparing(e->e.mime==null?"":e.mime,String.CASE_INSENSITIVE_ORDER);break;
   default:cmp=Comparator.comparing(e->e.name,String.CASE_INSENSITIVE_ORDER);
  }
  if(order.equals("desc"))cmp=cmp.reversed();
  out.sort(Comparator.comparing((BridgeServer.Entry e)->!e.dir).thenComparing(cmp).thenComparing(e->e.name,String.CASE_INSENSITIVE_ORDER).thenComparing(e->e.key));return out;
 }
}
