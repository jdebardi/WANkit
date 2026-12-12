package com.oceanlink.wanprobe;
import android.os.IBinder;
public class Helper {
 public static void main(String[] args) throws Exception {
  if(android.os.Process.myUid()!=0) throw new SecurityException("No root");
  IBinder binder=(IBinder)Class.forName("android.os.ServiceManager").getMethod("getService",String.class).invoke(null,"statusbar");
  String api="com.android.internal.statusbar.IStatusBarService",slot="pulse_wan_probe";
  Object bar=Class.forName(api+"$Stub").getMethod("asInterface",IBinder.class).invoke(null,binder);
  Class<?> c=Class.forName(api);
  try {
   for(int id:new int[]{R.drawable.cell,R.drawable.eth,R.drawable.wifi}){
    c.getMethod("setIcon",String.class,String.class,int.class,int.class,String.class).invoke(bar,slot,"com.oceanlink.wanprobe",id,0,"Pulse WAN test");
    System.out.println("Icon request accepted");
    Thread.sleep(5000);
   }
  } finally {
   c.getMethod("removeIcon",String.class).invoke(bar,slot);
   System.out.println("Test slot removed");
  }
 }
}
