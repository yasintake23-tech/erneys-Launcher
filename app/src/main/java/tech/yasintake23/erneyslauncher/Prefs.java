package tech.yasintake23.erneyslauncher;
import android.content.Context;
import android.content.SharedPreferences;
import java.util.HashSet;
import java.util.Set;
final class Prefs {
 final SharedPreferences p;
 Prefs(Context c){p=c.getSharedPreferences("erneys_v2",Context.MODE_PRIVATE);}
 boolean b(String k,boolean d){return p.getBoolean(k,d);}
 int i(String k,int d){return p.getInt(k,d);}
 String s(String k,String d){return p.getString(k,d);}
 Set<String> set(String k){return new HashSet<>(p.getStringSet(k,new HashSet<>()));}
 void put(String k,boolean v){p.edit().putBoolean(k,v).apply();}
 void put(String k,int v){p.edit().putInt(k,v).apply();}
 void put(String k,String v){p.edit().putString(k,v).apply();}
 void toggle(String k,String v){Set<String> a=set(k);if(!a.add(v))a.remove(v);p.edit().putStringSet(k,a).apply();}
 void used(String id){p.edit().putInt("count:"+id,i("count:"+id,0)+1).putLong("last:"+id,System.currentTimeMillis()).apply();}
 long last(String id){return p.getLong("last:"+id,0);}
 void reset(){p.edit().clear().apply();}
}
