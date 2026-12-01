package com.dailyalarm.marketwatch

import android.Manifest
import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.content.pm.PackageManager
import android.widget.*
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import java.util.concurrent.TimeUnit

class MainActivity:Activity(){
 private lateinit var prefs:android.content.SharedPreferences
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState); prefs=getSharedPreferences("marketwatch",MODE_PRIVATE); scheduleWorker(); if(Build.VERSION.SDK_INT>=33&&ContextCompat.checkSelfPermission(this,Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED) ActivityCompat.requestPermissions(this,arrayOf(Manifest.permission.POST_NOTIFICATIONS),9); render() }
 private fun scheduleWorker(){ val req=PeriodicWorkRequestBuilder<MarketWorker>(15,TimeUnit.MINUTES).build(); WorkManager.getInstance(this).enqueueUniquePeriodicWork("market_watch_schedule",ExistingPeriodicWorkPolicy.UPDATE,req) }
 private fun render(){ val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(28,24,28,24)}
 root.addView(TextView(this).apply{text="Daily AI Alarm + Market Watch";textSize=24f})
 root.addView(TextView(this).apply{text="Reports: 9:15 AM & 1:15 PM IST on weekdays. Uses Yahoo Finance chart endpoint; availability and accuracy may vary.";textSize=14f})
 root.addView(TextView(this).apply{text="Daily Clock alarm automation: NOT ACTIVE";textSize=18f})
 root.addView(TextView(this).apply{text="The app cannot yet turn on an existing alarm in Android Clock. This status is informational and will not change your alarms."})
 val closing=Switch(this).apply{text="Enable optional 3:30 PM closing report";isChecked=prefs.getBoolean("closing_enabled",true);setOnCheckedChangeListener{_,v->prefs.edit().putBoolean("closing_enabled",v).apply()}};root.addView(closing)
 root.addView(TextView(this).apply{text="Custom watchlist (up to 5 Yahoo symbols; examples: RELIANCE.NS, TCS.NS)";textSize=16f})
 (1..5).forEach{ i-> val e=EditText(this).apply{hint="Stock slot $i (e.g. INFY.NS)";setSingleLine();setText(prefs.getString("stock$i","") ?: "" )};root.addView(e); val save=Button(this).apply{text="Save slot $i";setOnClickListener{prefs.edit().putString("stock$i",e.text.toString().trim().uppercase()).apply();Toast.makeText(this@MainActivity,"Slot saved",Toast.LENGTH_SHORT).show()}};root.addView(save) }
 root.addView(Button(this).apply{text="Send test notification";setOnClickListener{Notifier.show(this@MainActivity,103,"Market Watch test","Notifications are enabled. Real report will run at scheduled check windows.")}})
 root.addView(TextView(this).apply{text="Default markets: NIFTY, BANKNIFTY, Financial Services, Alpha 50, India VIX, Sensex, BTC/USD.\nTicker mapping may be provider-specific; feed errors will be shown in reports."})
 setContentView(ScrollView(this).apply{addView(root)}) }
}
