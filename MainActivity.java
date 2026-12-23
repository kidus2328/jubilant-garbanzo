package t.mgr;
import android.Manifest;
import android.app.Activity;
import android.content.*;
import android.os.*;
import android.webkit.*;
import org.json.*;

public class MainActivity extends Activity {
  WebView web;
  static SharedPreferences p(Context c){ return c.getSharedPreferences("t",0); }

  static synchronized void set(Context c, boolean off){
    try{
      JSONArray a = new JSONArray(p(c).getString("off","[]"));
      JSONArray last = a.length()>0 ? a.getJSONArray(a.length()-1) : null;
      boolean open = last!=null && last.getLong(1)==0;
      long now = System.currentTimeMillis();
      if(off && !open) a.put(new JSONArray().put(now).put(0));
      else if(!off && open) last.put(1,now);
      p(c).edit().putString("off",a.toString()).apply();
    }catch(JSONException e){}
  }

  public class Bridge {
    @JavascriptInterface public String get(){
      SharedPreferences s=p(MainActivity.this);
      try{
        return new JSONObject().put("sched",s.getString("sched","510,750,840,1050"))
          .put("days",s.getString("days","12345")).put("lang",s.getString("lang","am"))
          .put("first",s.getLong("first",0)).put("off",new JSONArray(s.getString("off","[]"))).toString();
      }catch(JSONException e){ return "{}"; }
    }
    @JavascriptInterface public void off(boolean v){ set(MainActivity.this,v); }
    @JavascriptInterface public void save(String sched,String days,String lang){
      p(MainActivity.this).edit().putString("sched",sched).putString("days",days).putString("lang",lang).apply();
    }
  }

  @Override protected void onCreate(Bundle b){
    super.onCreate(b);
    if(p(this).getLong("first",0)==0) p(this).edit().putLong("first",System.currentTimeMillis()).apply();
    web=new WebView(this);
    web.getSettings().setJavaScriptEnabled(true);
    web.setWebChromeClient(new WebChromeClient());
    web.addJavascriptInterface(new Bridge(),"App");
    web.loadUrl("file:///android_asset/index.html");
    setContentView(web);
    if(!granted()) requestPermissions(Build.VERSION.SDK_INT>=33
      ? new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION,Manifest.permission.POST_NOTIFICATIONS}
      : new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},1);
    else start();
  }
  boolean granted(){ return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==0; }
  void start(){ startForegroundService(new Intent(this,WifiService.class)); }
  @Override public void onRequestPermissionsResult(int r,String[] a,int[] g){ if(granted()) start(); }
}
