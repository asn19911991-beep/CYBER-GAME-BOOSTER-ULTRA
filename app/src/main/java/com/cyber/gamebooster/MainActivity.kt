package com.cyber.gamebooster

import android.app.Activity
import android.os.Bundle
import android.os.Build as AndroidBuild
import android.os.Environment
import android.os.StatFs
import android.os.BatteryManager
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.*
import java.io.File
import java.net.InetAddress
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private val bg = Color.rgb(9,14,19)
    private val panel = Color.rgb(19,29,35)
    private val accent = Color.rgb(65,235,174)
    private lateinit var body: LinearLayout
    private var monitor = false
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    private var total0 = 0L
    private var idle0 = 0L
    private var web: WebView? = null
    private fun text(s:String,n:Int=14,c:Int=Color.WHITE,b:Boolean=false)=TextView(this).apply {
        text=s; textSize=n.toFloat(); setTextColor(c); if(b)setTypeface(null,android.graphics.Typeface.BOLD); setPadding(5,7,5,7)
    }
    private fun base(title:String,sub:String) {
        val root=LinearLayout(this).apply { orientation=1; setPadding(16,16,16,16); setBackgroundColor(bg) }
        val scroll=ScrollView(this); body=LinearLayout(this).apply { orientation=1 }; scroll.addView(body)
        root.addView(text("CYBER GAME BOOSTER ULTRA",12,accent,true))
        root.addView(text(title,24,Color.WHITE,true)); root.addView(text(sub,12,Color.LTGRAY))
        root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f)); setContentView(root)
    }
    private fun card(t:String,d:String) {
        val box=LinearLayout(this).apply { orientation=1; setPadding(12,8,12,8); setBackgroundColor(panel) }
        box.addView(text(t,16,accent,true)); box.addView(text(d))
        body.addView(box,LinearLayout.LayoutParams(-1,-2).apply { setMargins(0,6,0,6) })
    }
    private fun btn(s:String,f:()->Unit) { body.addView(Button(this).apply { text=s; isAllCaps=false; setOnClickListener{f()} }) }
    override fun onCreate(savedInstanceState:Bundle?) { super.onCreate(savedInstanceState); window.statusBarColor=bg; window.navigationBarColor=bg; home() }
    private fun home() {
        stopMonitor(); base("Performans merkezi","Android 9+ • Root gerektirmez • ARMv7 hedefi")
        card("Sistem monitörü","CPU, RAM, depolama, pil sıcaklığı ve ekran yenileme bilgileri")
        btn("Canlı sistem monitörü"){system()}
        card("Oyun kütüphanesi","Yüklü başlatılabilir uygulamaları bul ve aç")
        btn("Oyunları / uygulamaları listele"){apps()}
        card("Web oyun teşhisi","WebAssembly, WebGL, SharedArrayBuffer ve cross-origin isolation")
        btn("Web oyun testi"){browser()}
        card("Ağ teşhisi","Bağlantı türü ve DNS kontrolü")
        btn("Ağ testi"){network()}
        card("Güvenli optimizasyon","Oyun öncesi kontrol listesi; root ve overclock gerektirmez")
        btn("Optimizasyon önerileri"){tips()}
        card("Dürüst sınırlar","Root olmadan CPU/GPU overclock veya sistem çapında güvenilir FPS ölçümü yapılamaz. COOP/COEP sunucu tarafında düzeltilir.")
    }
    private fun cpu():Pair<Long,Long>?=try {
        val v=File("/proc/stat").readLines()[0].trim().split(Regex("\\s+")).drop(1).map{it.toLong()}
        Pair(v.sum(),v.getOrElse(3){0L}+v.getOrElse(4){0L})
    } catch(_:Exception){null}
    private fun cpuUse():String {
        val x=cpu()?:return "Erişim kısıtlı"; val dt=x.first-total0; val di=x.second-idle0; total0=x.first; idle0=x.second
        return if(dt<=0)"Ölçülüyor…" else "${(((dt-di).toDouble()/dt)*100).toInt()}%"
    }
    private fun metrics():String {
        val am=getSystemService(ACTIVITY_SERVICE) as android.app.ActivityManager
        val mi=android.app.ActivityManager.MemoryInfo(); am.getMemoryInfo(mi)
        val st=StatFs(Environment.getDataDirectory().path)
        val bat=(getSystemService(BATTERY_SERVICE) as BatteryManager).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val bi=registerReceiver(null,IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val temp=bi?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,-1)?:-1
        val hz=try{windowManager.defaultDisplay.refreshRate}catch(_:Exception){0f}
        return "CPU kullanımı: ${cpuUse()}\nRAM boş: ${mi.availMem/1048576} MB\nDepolama boş: ${st.availableBytes/1048576} MB\nPil: %$bat\nPil sıcaklığı: ${if(temp<0)"Yok" else "${temp/10.0} °C"}\nEkran: ${"%.1f".format(hz)} Hz"
    }
    private val task=object:Runnable{override fun run(){if(monitor){live?.text=metrics(); handler.postDelayed(this,2000)}}}
    private var live:TextView?=null
    private fun stopMonitor(){monitor=false;handler.removeCallbacks(task)}
    private fun system(){
        stopMonitor(); base("Canlı sistem monitörü","Yaklaşık 2 saniyede bir güncellenir")
        live=text("Ölçümler hazırlanıyor…",16); body.addView(live)
        btn("İzlemeyi başlat"){cpu()?.let{total0=it.first;idle0=it.second};monitor=true;handler.post(task)}
        btn("İzlemeyi durdur"){stopMonitor()}
        card("Cihaz","$AndroidBuild.MANUFACTURER $AndroidBuild.MODEL\nAndroid ${AndroidBuild.VERSION.RELEASE} • API ${AndroidBuild.VERSION.SDK_INT}\nABI: ${AndroidBuild.SUPPORTED_ABIS.joinToString()}")
        card("Not","Pil sıcaklığı işlemci sıcaklığı değildir. Bazı CPU sensörleri Android tarafından engellenebilir.")
        btn("Geri"){home()}
    }
    private fun apps(){
        base("Oyun / uygulama kütüphanesi","Yüklü başlatılabilir uygulamalar")
        val i=Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val list=packageManager.queryIntentActivities(i,PackageManager.MATCH_ALL).distinctBy{it.activityInfo.packageName}.sortedBy{it.loadLabel(packageManager).toString()}
        card("Bulunan", "${list.size} uygulama")
        list.forEach{a->btn(a.loadLabel(packageManager).toString()){packageManager.getLaunchIntentForPackage(a.activityInfo.packageName)?.let{startActivity(it)}}}
        btn("Geri"){home()}
    }
    private fun browser(){
        base("Web oyun uyumluluğu","HTTPS web oyun adresini WebView içinde test eder")
        val input=EditText(this).apply{setText("https://bigpicture.playtab.fun");setTextColor(Color.WHITE);setSingleLine(true)}
        body.addView(input); val out=text("Henüz test edilmedi.");body.addView(out)
        val w=WebView(this); w.settings.javaScriptEnabled=true;w.settings.domStorageEnabled=true
        w.webViewClient=object:WebViewClient(){override fun onPageFinished(v:WebView?,u:String?){v?.evaluateJavascript("(function(){let c=document.createElement('canvas');return 'WebAssembly: '+(typeof WebAssembly!=='undefined')+'\\nSharedArrayBuffer: '+(typeof SharedArrayBuffer!=='undefined')+'\\nWebGL: '+!!(c.getContext('webgl'))+'\\nCross-origin isolated: '+(window.crossOriginIsolated===true)+'\\nCOOP/COEP sunucu başlıklarıdır; uygulama sunucuyu değiştiremez.'})()"){r->out.text=r?.trim('"')?.replace("\\\\n","\n")?: "Sonuç yok"}}}
        web=w; body.addView(w,LinearLayout.LayoutParams(-1,1))
        btn("Sayfayı test et"){var u=input.text.toString().trim();if(!u.startsWith("https://"))u="https://$u";w.loadUrl(u)}
        btn("Chrome'da aç"){var u=input.text.toString().trim();if(!u.startsWith("http"))u="https://$u";startActivity(Intent(Intent.ACTION_VIEW,android.net.Uri.parse(u)))}
        btn("Geri"){w.destroy();web=null;home()}
    }
    private fun network(){
        base("Ağ testi","Bağlantı türü ve DNS erişimi")
        val cm=getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
        val cap=cm.getNetworkCapabilities(cm.activeNetwork)
        val kind=when{cap?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)==true->"Wi-Fi";cap?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)==true->"Mobil veri";else->"Bilinmiyor / bağlı değil"}
        card("Bağlantı",kind);val out=text("Test bekliyor…");body.addView(out)
        btn("DNS testini başlat"){out.text="Test ediliyor…";thread{val s=System.currentTimeMillis();val r=try{"DNS başarılı: ${InetAddress.getByName("example.com").hostAddress}\nSüre: ${System.currentTimeMillis()-s} ms"}catch(e:Exception){"DNS başarısız: ${e.javaClass.simpleName}"};runOnUiThread{out.text=r}}}
        btn("Geri"){home()}
    }
    private fun tips(){
        base("Güvenli optimizasyon","Kontrol listesi")
        listOf("Pil tasarrufunu oyun sırasında kapat.","Oyun grafiklerini cihazın kaldırabileceği seviyeye ayarla.","Telefonun aşırı ısınmasını önle.","Depolamada boş alan bırak.","Oyunları resmi mağazadan güncelle.","Arka plandaki gereksiz uygulamaları kapat.").forEach{val c=CheckBox(this).apply{text=it;setTextColor(Color.WHITE)};body.addView(c)}
        card("Uyarı","RAM temizleyiciler her zaman hız kazandırmaz. CPU/GPU frekansı veya termal koruma zorla değiştirilmez.")
        btn("Geri"){home()}
    }
    override fun onDestroy(){stopMonitor();web?.destroy();super.onDestroy()}
}
