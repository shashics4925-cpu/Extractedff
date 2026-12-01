package com.dailyalarm.marketwatch
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
object Notifier {
 fun show(ctx:Context,id:Int,title:String,text:String){
  val manager=ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
  if(Build.VERSION.SDK_INT>=26) manager.createNotificationChannel(NotificationChannel("market_reports","Market reports",NotificationManager.IMPORTANCE_DEFAULT))
  val n=NotificationCompat.Builder(ctx,"market_reports").setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle(title).setStyle(NotificationCompat.BigTextStyle().bigText(text)).setContentText(text.take(160)).setAutoCancel(true).build()
  try { NotificationManagerCompat.from(ctx).notify(id,n) } catch(_:SecurityException) {}
 }
}
