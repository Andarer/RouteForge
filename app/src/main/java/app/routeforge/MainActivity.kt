package app.routeforge
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import app.routeforge.core.Route
import app.routeforge.core.TimetableParser
class MainActivity : Activity() {
 private val routes=linkedMapOf<String,Route>(); private lateinit var content:LinearLayout
 private lateinit var prefs:android.content.SharedPreferences
 private var selectedRoute:Route?=null; private var selectedStop=0; private var favoritesOnly=false; private var query=""
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);prefs=getSharedPreferences("routeforge_native",MODE_PRIVATE);load();shell();home()}
 private fun load(){listOf("717-novomoskovsk-novoselivka.md","729-orlovshchyna-novomoskovsk.md").forEach{f->runCatching{assets.open("schedules/$f").bufferedReader(Charsets.UTF_8).use{it.readText()}}.getOrNull()?.let{TimetableParser.parse(it).route?.let{r->routes[r.id]=r}}};prefs.all.filterKeys{it.startsWith("markdown:")}.forEach{(_,v)->(v as? String)?.let{TimetableParser.parse(it).route?.let{r->routes[r.id]=r}}}}
 private fun shell(){val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setBackgroundColor(0xFFF3F4FA.toInt())};val head=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL;setPadding(dp(16),dp(12),dp(16),dp(12));setBackgroundColor(-1)};head.addView(TextView(this).apply{text="RouteForge";textSize=23f;setTextColor(0xFF29245A.toInt());setTypeface(null,Typeface.BOLD)},LinearLayout.LayoutParams(0,-2,1f));head.addView(Button(this).apply{text="Импорт";setOnClickListener{importFile()}});root.addView(head);val scroll=ScrollView(this);content=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(16),dp(14),dp(16),dp(20))};scroll.addView(content);root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f));val nav=LinearLayout(this).apply{gravity=Gravity.CENTER;setBackgroundColor(-1)};nav.addView(Button(this).apply{text="Маршруты";setOnClickListener{favoritesOnly=false;home()}},LinearLayout.LayoutParams(0,-2,1f));nav.addView(Button(this).apply{text="Избранное";setOnClickListener{favoritesOnly=true;home()}},LinearLayout.LayoutParams(0,-2,1f));nav.addView(Button(this).apply{text="Импорт";setOnClickListener{importFile()}},LinearLayout.LayoutParams(0,-2,1f));root.addView(nav);setContentView(root)}
 private fun home(){selectedRoute=null;content.removeAllViews();label(if(favoritesOnly)"Избранные маршруты" else "Ваши маршруты",25f,true);label("Офлайн-расписания · локальные данные",13f,false,0xFF68728D.toInt());val search=EditText(this).apply{hint="Найти маршрут или остановку";setSingleLine();setText(query);addTextChangedListener(SimpleTextWatcher{query=it;renderCards()})};content.addView(search,params(10,8));val list=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;tag="routes"};content.addView(list);renderCards()}
 private fun renderCards(){val list=content.findViewWithTag<LinearLayout>("routes")?:return;list.removeAllViews();val fav=prefs.getStringSet("favorites",emptySet())?:emptySet();val q=query.trim().lowercase();val items=routes.values.filter{(!favoritesOnly||it.id in fav)&&(q.isEmpty()||it.id.contains(q)||it.title.lowercase().contains(q)||it.stops.any{s->s.name.lowercase().contains(q)})};if(items.isEmpty()){addTo(list,if(favoritesOnly)"Нет избранных маршрутов." else "Ничего не найдено.",15f,false,0xFF68728D.toInt());return};items.forEach{r->val card=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(14),dp(12),dp(14),dp(12));setBackgroundColor(-1);elevation=dp(2).toFloat();setOnClickListener{routeScreen(r)}};addTo(card,"№"+r.id,27f,true,0xFF5548D9.toInt());addTo(card,r.title,16f,true,0xFF20243A.toInt());addTo(card,"${r.stops.size} остановок · ${r.stops.sumOf{it.departures.size}} отправлений",12f,false,0xFF68728D.toInt());addTo(card,"Источник: ${r.sourceUpdatedAt?: "дата не указана"}",11f,false,0xFF68728D.toInt());list.addView(card,params(6,6))}}
 private fun routeScreen(r:Route){selectedRoute=r;selectedStop=selectedStop.coerceIn(r.stops.indices);content.removeAllViews();val bar=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL};bar.addView(Button(this).apply{text="‹ Назад";setOnClickListener{home()}});addTo(bar,"Маршрут №${r.id}",20f,true,0xFF29245A.toInt());content.addView(bar);label(r.title,14f,false,0xFF68728D.toInt());label("Источник: ${r.sourceUpdatedAt?: "не указан"} · актуальность не подтверждена",12f,false,0xFF8A5B00.toInt());val sp=Spinner(this);sp.adapter=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,r.stops.map{it.name});sp.setSelection(selectedStop);sp.onItemSelectedListener=object:android.widget.AdapterView.OnItemSelectedListener{override fun onNothingSelected(p:android.widget.AdapterView<*>?){};override fun onItemSelected(p:android.widget.AdapterView<*>?,v:View?,pos:Int,id:Long){selectedStop=pos;departures(r)}};content.addView(sp,params(12,8));content.addView(LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;tag="departures"});departures(r);val set=(prefs.getStringSet("favorites",emptySet())?:emptySet()).toMutableSet();content.addView(Button(this).apply{text=if(r.id in set)"Убрать из избранного" else "В избранное";setOnClickListener{if(!set.add(r.id))set.remove(r.id);prefs.edit().putStringSet("favorites",set).apply();routeScreen(r)}},params(12))}
 private fun departures(r:Route){val list=content.findViewWithTag<LinearLayout>("departures")?:return;list.removeAllViews();val stop=r.stops.getOrNull(selectedStop)?:return;addTo(list,stop.name,18f,true,0xFF29245A.toInt());val now=java.text.SimpleDateFormat("HH:mm",java.util.Locale.ROOT).format(java.util.Date());if(stop.departures.none{it.time>=now})addTo(list,"Будущих отправлений на сегодня в таблице нет.",13f,false,0xFF68728D.toInt());stop.departures.forEach{d->val row=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL;setPadding(dp(10),dp(8),dp(10),dp(8));setBackgroundColor(-1)};addTo(row,d.time,21f,true,0xFF5548D9.toInt());listOfNotNull(d.serviceLabel?.let{"Рейс $it"},d.note).joinToString(" · ").takeIf{it.isNotBlank()}?.let{addTo(row,it,12f,false,0xFF68728D.toInt())};list.addView(row,params(3,3))};addTo(list,"Дни работы и фактическое выполнение не подтверждены.",11f,false,0xFF68728D.toInt())}
 private fun importFile(){val i=Intent(Intent.ACTION_OPEN_DOCUMENT).apply{addCategory(Intent.CATEGORY_OPENABLE);type="*/*";putExtra(Intent.EXTRA_MIME_TYPES,arrayOf("text/markdown","text/plain","text/*"))};@Suppress("DEPRECATION") startActivityForResult(i,4107)}
 @Deprecated("Required for Android 5 compatibility") override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){super.onActivityResult(requestCode,resultCode,data);if(requestCode!=4107||resultCode!=RESULT_OK)return;val uri:Uri=data?.data?:return;runCatching{readMarkdown(uri)}.onSuccess{md->val parsed=TimetableParser.parse(md);val r=parsed.route;if(!parsed.isSuccessful||r==null){AlertDialog.Builder(this).setTitle("Ошибка импорта").setMessage(parsed.diagnostics.joinToString("\n"){"Строка ${it.line}: ${it.message}"}).setPositiveButton("OK",null).show();return@onSuccess};prefs.edit().putString("markdown:${r.id}",md).apply();routes[r.id]=r;toast("Маршрут №${r.id} импортирован");home()}.onFailure{toast("Ошибка чтения: ${it.message}")}}
 private fun readMarkdown(uri:Uri):String {
  val input=contentResolver.openInputStream(uri)?:error("Не удалось открыть файл")
  val output=java.io.ByteArrayOutputStream()
  input.use { stream ->
   val buffer=ByteArray(8192); var total=0
   while(true){val count=stream.read(buffer);if(count<0)break;total+=count
    if(total>5*1024*1024)error("Файл превышает 5 МБ")
    output.write(buffer,0,count)
   }
  }
  return output.toString("UTF-8")
 }
 private fun toast(s:String){Toast.makeText(this,s,Toast.LENGTH_LONG).show()}
 private fun label(s:String,size:Float,b:Boolean,c:Int=0xFF20243A.toInt())=addTo(content,s,size,b,c)
 private fun addTo(p:LinearLayout,s:String,size:Float,b:Boolean,c:Int){p.addView(TextView(this).apply{text=s;textSize=size;setTextColor(c);if(b)setTypeface(null,Typeface.BOLD);setPadding(dp(2),dp(4),dp(2),dp(4))})}
 private fun params(t:Int=0,b:Int=0)=LinearLayout.LayoutParams(-1,-2).apply{setMargins(0,dp(t),0,dp(b))}
 private fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
}
