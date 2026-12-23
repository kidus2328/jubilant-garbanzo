package t.mgr;
import android.app.*;
import android.content.Intent;
import android.media.*;
import android.net.wifi.*;
import android.os.*;
import java.util.Calendar;

public class WifiService extends Service {
  final Handler h=new Handler(Looper.getMainLooper());
  PowerManager.WakeLock lock;
  boolean was=false, running=false;

  final Runnable tick=new Runnable(){ public void run(){
    boolean work=inWork();
    if(work && !lock.isHeld()) lock.acquire(10*60*60*1000L);
    if(!work && lock.isHeld()) lock.release();
    WifiInfo i=((WifiManager)getApplicationContext().getSystemService(WIFI_SERVICE)).getConnectionInfo();
    String n=i.getSSID().replace("\"","");
    boolean linked=i.getSupplicantState()==SupplicantState.COMPLETED;
    if(!(linked && n.contains("unknown"))){
      boolean now=linked && n.equalsIgnoreCase("High tech");
      if(now && !was) MainActivity.set(WifiService.this,false);
      if(!now && was && work) alertUser();
      was=now;
    }
    h.postDelayed(this,5000);
  }};

  boolean inWork(){
    Calendar c=Calendar.getInstance();
    if(!MainActivity.p(this).getString("days","12345").contains(""+(c.get(Calendar.DAY_OF_WEEK)-1))) return false;
    int m=c.get(Calendar.HOUR_OF_DAY)*60+c.get(Calendar.MINUTE);
    String[] s=MainActivity.p(this).getString("sched","510,750,840,1050").split(",");
    return (m>=Integer.parseInt(s[0])&&m<Integer.parseInt(s[1]))||(m>=Integer.parseInt(s[2])&&m<Integer.parseInt(s[3]));
  }

  void alertUser(){
    Vibrator v=(Vibrator)getSystemService(VIBRATOR_SERVICE);
    AudioAttributes aa=new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build();
    v.vibrate(VibrationEffect.createWaveform(new long[]{0,800,200},0),aa);
    Ringtone r=RingtoneManager.getRingtone(this,RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM));
    if(r!=null){ r.setAudioAttributes(aa); r.play(); }
    h.postDelayed(()->{ v.cancel(); if(r!=null) r.stop(); },6000);
    getSystemService(NotificationManager.class).notify(2,note("High tech WiFi ተቋርጧል / disconnected"));
  }

  Notification note(String text){
    return new Notification.Builder(this,"t").setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
      .setContentTitle("Time mgr.").setContentText(text)
      .setContentIntent(PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE)).build();
  }

  @Override public int onStartCommand(Intent in,int f,int id){
    if(running) return START_STICKY;
    getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("t","Time mgr.",NotificationManager.IMPORTANCE_DEFAULT));
    startForeground(1,note("WiFi እየተከታተለ ነው / watching WiFi"));
    lock=((PowerManager)getSystemService(POWER_SERVICE)).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"t:w");
    lock.setReferenceCounted(false);
    running=true; h.post(tick);
    return START_STICKY;
  }
  @Override public IBinder onBind(Intent i){ return null; }
}
