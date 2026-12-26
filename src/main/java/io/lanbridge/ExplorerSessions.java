package io.lanbridge;
import java.util.*;

/** Per-peer navigation stacks kept separately from both connections and activities. */
final class ExplorerSessions {
 static final class Position{
  final String id;final int page;
  Position(String id,int page){if(id==null||(!id.isEmpty()&&!id.matches("[a-f0-9]{24}"))||page<0)throw new IllegalArgumentException();this.id=id;this.page=page;}
 }
 private static final class State{final String cookie;final List<Position> stack;State(String c,List<Position> s){cookie=c;stack=new ArrayList<>(s);}}
 private static final Map<String,State> states=new LinkedHashMap<>();
 static synchronized void save(String host,String cookie,List<Position> stackTopFirst){
  if(cookie==null||stackTopFirst.isEmpty())return;states.remove(host);states.put(host,new State(cookie,stackTopFirst));
  while(states.size()>32)states.remove(states.keySet().iterator().next());
 }
 static synchronized List<Position> load(String host,String cookie){
  State s=states.get(host);if(s==null||cookie==null||!cookie.equals(s.cookie))return Collections.singletonList(new Position("",0));return new ArrayList<>(s.stack);
 }
 static synchronized void remove(String host){states.remove(host);}
}
