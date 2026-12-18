package tech.yasintake23.erneyslauncher;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.content.Intent;

public class ErneysNotifications extends NotificationListenerService {
    public static final String CHANGED="tech.yasintake23.erneyslauncher.NOTIFICATIONS_CHANGED";
    private static volatile ErneysNotifications current;
    @Override public void onListenerConnected(){current=this; changed();}
    @Override public void onListenerDisconnected(){if(current==this)current=null;changed();}
    @Override public void onNotificationPosted(StatusBarNotification sbn){changed();}
    @Override public void onNotificationRemoved(StatusBarNotification sbn){changed();}
    private void changed(){sendBroadcast(new Intent(CHANGED).setPackage(getPackageName()));}
    public static boolean connected(){return current!=null;}
    public static StatusBarNotification[] snapshot(){
        ErneysNotifications n=current;
        if(n!=null)try { StatusBarNotification[] a=n.getActiveNotifications(); if(a!=null)return a; } catch(RuntimeException ignored){}
        return new StatusBarNotification[0];
    }
    public static void dismiss(String key){ErneysNotifications n=current;if(n!=null)try{n.cancelNotification(key);}catch(RuntimeException ignored){}}
    public static void clear(){ErneysNotifications n=current;if(n!=null)try{n.cancelAllNotifications();}catch(RuntimeException ignored){}}
}
