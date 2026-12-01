package com.dailyalarm.marketwatch

object Indicators {
 fun rsi(values: List<Double>, period: Int = 14): Double? {
  if (values.size <= period) return null
  var gain = 0.0; var loss = 0.0
  for (i in values.size-period until values.size) { val d=values[i]-values[i-1]; if(d>=0) gain+=d else loss-=d }
  val avgGain=gain/period; val avgLoss=loss/period
  if(avgLoss==0.0) return 100.0
  return 100.0-(100.0/(1.0+avgGain/avgLoss))
 }
 fun midpoint(highs: List<Double>, lows: List<Double>, period: Int): Double? {
  if(highs.size<period || lows.size<period) return null
  return (highs.takeLast(period).maxOrNull()!! + lows.takeLast(period).minOrNull()!!)/2.0
 }
 fun ichimoku(highs: List<Double>, lows: List<Double>): Triple<Double?,Double?,Double?> {
  val tenkan=midpoint(highs,lows,9); val kijun=midpoint(highs,lows,26)
  val spanA=if(tenkan!=null&&kijun!=null) (tenkan+kijun)/2 else null
  val spanB=midpoint(highs,lows,52)
  return Triple(tenkan,kijun, if(spanA!=null&&spanB!=null) (spanA+spanB)/2 else null)
 }
}
