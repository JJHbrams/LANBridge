package io.lanbridge;
import java.util.*;
public class ExplorerTest {
 static int count;
 static void check(boolean val,String test){if(!val)throw new AssertionError(test);count++;System.out.println("PASS "+test);}
 public static void main(String[] args)throws Exception{
  NavigationHistory h=new NavigationHistory();check(h.current().equals("")&&!h.canBack(),"initial home");
  h.commit(NavigationHistory.Action.NEW,"a");h.commit(NavigationHistory.Action.NEW,"b");check(h.current().equals("b")&&h.canBack(),"nested navigation");
  h.commit(NavigationHistory.Action.BACK,h.target(NavigationHistory.Action.BACK,null));check(h.current().equals("a")&&h.canForward(),"back retains forward");
  h.commit(NavigationHistory.Action.KEEP,"a");check(h.canForward(),"refresh retains history");
  h.commit(NavigationHistory.Action.FORWARD,h.target(NavigationHistory.Action.FORWARD,null));check(h.current().equals("b"),"forward");
  h.commit(NavigationHistory.Action.BACK,"a");h.commit(NavigationHistory.Action.NEW,"c");check(!h.canForward()&&h.current().equals("c"),"branch truncates only forward");
  WorkspaceState w=WorkspaceState.load("peer1","cookie");w.history.commit(NavigationHistory.Action.NEW,"a");w.filter="test";w.grid=true;WorkspaceState.save("peer1","cookie",w);
  WorkspaceState restored=WorkspaceState.load("peer1","cookie");check(restored.history.current().equals("a")&&restored.filter.equals("test")&&restored.grid,"workspace restore");
  check(WorkspaceState.load("peer2","cookie").history.current().isEmpty(),"peer isolation");check(WorkspaceState.load("peer1","other").history.current().isEmpty(),"session isolation");
  List<BridgeServer.Entry> items=new ArrayList<>();for(int i=0;i<215;i++)items.add(new BridgeServer.Entry("f"+i,String.format("report-%03d.txt",i),"text/plain",false,i,i));
  items.add(new BridgeServer.Entry("d","Folder","dir",true,0));
  List<BridgeServer.Entry> sorted=ListQuery.parse("sort=size&order=desc").apply(items);check(sorted.get(0).dir&&sorted.get(1).size==214,"folder-first size sort globally");
  check(ListQuery.parse("q=report-214").apply(items).size()==1,"filter matches beyond first page");
  check(ListQuery.parse("kind=dirs").apply(items).size()==1,"folders only");
  try{ListQuery.parse("sort=evil");throw new AssertionError("invalid sort");}catch(java.io.IOException good){check(true,"invalid query rejected");}
  try{ListQuery.parse("page=1&page=2");throw new AssertionError("duplicate");}catch(java.io.IOException good){check(true,"duplicate query rejected");}
  check(UpdatePolicy.releaseAssetUrl(UpdatePolicy.RELEASES+"/download/v0.2.0/LANBridge-0.2.0.apk","v0.2.0"),"public release URL valid");
  check(!UpdatePolicy.releaseAssetUrl("https://github.com/other/LANBridge/releases/download/v0.2.0/LANBridge-0.2.0.apk","v0.2.0"),"other repository rejected");
  System.out.println("TOTAL "+count+" passed");
 }
}
