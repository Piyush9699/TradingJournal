package com.example.tradingjournal

import android.app.Activity
import android.os.Bundle
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.content.ContentValues
import android.graphics.Color
import android.view.Gravity
import android.widget.*
import java.text.SimpleDateFormat
import java.util.*

class DB(a:Activity):SQLiteOpenHelper(a,"journal.db",null,1){
 override fun onCreate(d:SQLiteDatabase){
  d.execSQL("CREATE TABLE trades(id INTEGER PRIMARY KEY AUTOINCREMENT,date TEXT,symbol TEXT,setup TEXT,qty REAL,buy REAL,sell REAL,fee REAL)")
  d.execSQL("CREATE TABLE goals(id INTEGER PRIMARY KEY AUTOINCREMENT,title TEXT,target REAL)")
  d.execSQL("CREATE TABLE notes(date TEXT PRIMARY KEY,feeling TEXT,reason TEXT,setup TEXT,note TEXT)")
 }
 override fun onUpgrade(d:SQLiteDatabase,o:Int,n:Int){}
 fun add(date:String,s:String,st:String,q:Double,b:Double,se:Double,f:Double){
  val v=ContentValues().apply{put("date",date);put("symbol",s);put("setup",st);put("qty",q);put("buy",b);put("sell",se);put("fee",f)}
  writableDatabase.insert("trades",null,v)
 }
 fun rows():MutableList<Array<String>>{
  val r=mutableListOf<Array<String>>()
  readableDatabase.rawQuery("SELECT id,date,symbol,setup,qty,buy,sell,fee FROM trades ORDER BY date DESC",null).use{c->
   while(c.moveToNext())r.add(Array(8){i->c.getString(i)})
  };return r
 }
 fun saveNote(d:String,a:String,b:String,c:String,e:String){
  val v=ContentValues().apply{put("date",d);put("feeling",a);put("reason",b);put("setup",c);put("note",e)}
  writableDatabase.insertWithOnConflict("notes",null,v,SQLiteDatabase.CONFLICT_REPLACE)
 }
 fun addGoal(t:String,n:Double){writableDatabase.insert("goals",null,ContentValues().apply{put("title",t);put("target",n)})}
}
class MainActivity:Activity(){
 lateinit var db:DB
 lateinit var box:LinearLayout
 fun field(h:String)=EditText(this).apply{hint=h;setSingleLine(true);textSize=16f}
 fun text(s:String,b:Boolean=false){box.addView(TextView(this).apply{text=s;textSize=16f;setTextColor(Color.DKGRAY);setPadding(0,10,0,10);if(b)setTypeface(null,1)})}
 fun btn(s:String,f:()->Unit){box.addView(Button(this).apply{text=s;setOnClickListener{f()}})}
 fun screen(t:String){
  box=LinearLayout(this).apply{orientation=1;setPadding(24,20,24,20);setBackgroundColor(Color.rgb(247,249,252))}
  box.addView(TextView(this).apply{text=t;textSize=25f;setTextColor(Color.BLACK);setTypeface(null,1);setPadding(0,0,0,18)})
  setContentView(ScrollView(this).apply{addView(box)})
 }
 override fun onCreate(b:Bundle?){super.onCreate(b);db=DB(this);home()}
 fun home(){
  screen("Trading Journal")
  val all=db.rows()
  val net=all.sumOf{(it[6].toDouble()-it[5].toDouble())*it[4].toDouble()-it[7].toDouble()}
  text("Total trades: ${all.size}   Net P/L: ₹${"%.2f".format(net)}",true)
  btn("Add New Trade"){addTrade()}
  btn("Trade History"){history()}
  btn("Reports & Setup Analysis"){report()}
  btn("Monthly Challenge"){challenge()}
  btn("2027 Annual Goals"){goals()}
  btn("Daily Reflection"){reflection()}
  text("Offline data is stored on this phone.")
 }
 fun addTrade(){
  screen("Add Trade")
  val d=field("Date YYYY-MM-DD").apply{setText(SimpleDateFormat("yyyy-MM-dd",Locale.US).format(Date()))}
  val s=field("Stock / Script");val st=field("Setup used");val q=field("Quantity")
  val b=field("Buy price");val se=field("Sell price");val f=field("Brokerage / charges (0 if none)")
  listOf(d,s,st,q,b,se,f).forEach{box.addView(it)}
  btn("Save Trade"){
   try{db.add(d.text.toString(),s.text.toString(),st.text.toString(),q.text.toString().toDouble(),b.text.toString().toDouble(),se.text.toString().toDouble(),f.text.toString().ifBlank{"0"}.toDouble());home()}
   catch(e:Exception){Toast.makeText(this,"Please enter valid numbers",Toast.LENGTH_LONG).show()}
  }
  btn("Back"){home()}
 }
 fun history(){
  screen("Trade History")
  db.rows().forEach{r->
   val pnl=(r[6].toDouble()-r[5].toDouble())*r[4].toDouble()-r[7].toDouble()
   text("${r[1]} | ${r[2]} | ${r[3]}",true)
   text("Qty ${r[4]} • Buy ₹${r[5]} • Sell ₹${r[6]} • Charges ₹${r[7]} • Net ₹${"%.2f".format(pnl)}")
  }
  btn("Home"){home()}
 }
 fun report(){
  screen("Reports")
  val rows=db.rows()
  val pnl=rows.map{(it[6].toDouble()-it[5].toDouble())*it[4].toDouble()-it[7].toDouble()}
  val w=pnl.count{it>0};val l=pnl.count{it<0}
  text("Trades: ${rows.size} | Wins: $w | Losses: $l | Breakeven: ${pnl.size-w-l}")
  text("Win rate: ${if(pnl.isEmpty())0 else w*100/pnl.size}%")
  text("Net P/L: ₹${"%.2f".format(pnl.sum())}",true)
  text("Setup-wise report",true)
  rows.groupBy{it[3]}.forEach{(s,rs)->
   val p=rs.sumOf{(it[6].toDouble()-it[5].toDouble())*it[4].toDouble()-it[7].toDouble()}
   text("$s : ${rs.size} trades | Net ₹${"%.2f".format(p)}")
  }
  btn("Home"){home()}
 }
 fun challenge(){
  screen("Monthly Challenge")
  val m=field("Month YYYY-MM");m.setText(SimpleDateFormat("yyyy-MM",Locale.US).format(Date()))
  val target=field("Daily net profit target ₹")
  box.addView(m);box.addView(target)
  btn("Show Challenge"){
   val t=target.text.toString().toDoubleOrNull()?:0.0
   val days=db.rows().filter{it[1].startsWith(m.text.toString())}.groupBy{it[1]}
   text("Days meeting target: ${days.values.count{day->day.sumOf{(it[6].toDouble()-it[5].toDouble())*it[4].toDouble()-it[7].toDouble()}>=t}}",true)
   days.forEach{(d,rs)->text("$d : ₹${"%.2f".format(rs.sumOf{(it[6].toDouble()-it[5].toDouble())*it[4].toDouble()-it[7].toDouble()})}")}
  }
  btn("Home"){home()}
 }
 fun goals(){
  screen("2027 Annual Goals")
  val title=field("Goal name");val amount=field("Target amount ₹")
  box.addView(title);box.addView(amount)
  btn("Save Goal"){val n=amount.text.toString().toDoubleOrNull();if(n!=null)db.addGoal(title.text.toString(),n);Toast.makeText(this,"Goal saved",Toast.LENGTH_SHORT).show()}
  val y=db.rows().filter{it[1].startsWith("2027")}.sumOf{(it[6].toDouble()-it[5].toDouble())*it[4].toDouble()-it[7].toDouble()}
  text("2027 net P/L: ₹${"%.2f".format(y)}",true)
  db.readableDatabase.rawQuery("SELECT title,target FROM goals",null).use{c->while(c.moveToNext())text("${c.getString(0)} • Target ₹${c.getDouble(1)} • Progress ${if(c.getDouble(1)>0)(y/c.getDouble(1)*100).toInt() else 0}%")}
  btn("Home"){home()}
 }
 fun reflection(){
  screen("Daily Reflection")
  val d=SimpleDateFormat("yyyy-MM-dd",Locale.US).format(Date())
  val a=field("How did you feel today?");val b=field("Reason for loss")
  val c=field("Setup that worked for profit");val e=EditText(this).apply{hint="Notes / lessons";minLines=4}
  listOf(a,b,c,e).forEach{box.addView(it)}
  btn("Save Reflection"){db.saveNote(d,a.text.toString(),b.text.toString(),c.text.toString(),e.text.toString());Toast.makeText(this,"Saved",Toast.LENGTH_SHORT).show();home()}
  btn("Home"){home()}
 }
}
