package io.lanbridge;
import java.util.*;
/** Only commit once a server response succeeds. Refresh/page/filter never alter history. */
final class NavigationHistory {
 enum Action{NEW,BACK,FORWARD,KEEP}
 private final List<String> entries=new ArrayList<>();
 private int cursor;
 NavigationHistory(){entries.add("");}
 NavigationHistory(NavigationHistory h){entries.addAll(h.entries);cursor=h.cursor;}
 String current(){return entries.get(cursor);}
 boolean canBack(){return cursor>0;}
 boolean canForward(){return cursor+1<entries.size();}
 String target(Action action,String id){switch(action){case BACK:return canBack()?entries.get(cursor-1):current();case FORWARD:return canForward()?entries.get(cursor+1):current();case KEEP:return current();default:return id;}}
 void commit(Action a,String id){
  if(a==Action.BACK&&canBack()&&target(a,null).equals(id))cursor--;
  else if(a==Action.FORWARD&&canForward()&&target(a,null).equals(id))cursor++;
  else if(a==Action.NEW&&!current().equals(id)){entries.subList(cursor+1,entries.size()).clear();entries.add(id);cursor++;if(entries.size()>128){entries.remove(0);cursor--;}}
 }
}
