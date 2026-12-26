package io.lanbridge;
import java.util.*;
final class WorkspaceState {
 final NavigationHistory history;
 final Set<String> expanded=new LinkedHashSet<>();
 String sort="name",order="asc",filter="";int page=0;boolean grid=false,tree=true;
 private WorkspaceState(){history=new NavigationHistory();expanded.add("");}
 private WorkspaceState(WorkspaceState s){history=new NavigationHistory(s.history);expanded.addAll(s.expanded);sort=s.sort;order=s.order;filter=s.filter;page=s.page;grid=s.grid;tree=s.tree;}
 private static final Map<String,WorkspaceState> states=new LinkedHashMap<>();
 static synchronized WorkspaceState load(String host,String cookie){WorkspaceState s=states.get(host+"|"+cookie);return s==null?new WorkspaceState():new WorkspaceState(s);}
 static synchronized void save(String host,String cookie,WorkspaceState s){if(cookie==null)return;states.put(host+"|"+cookie,new WorkspaceState(s));while(states.size()>32)states.remove(states.keySet().iterator().next());}
}
