package com.maruf.ai
import android.app.Activity
import android.content.*
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import okhttp3.*
import org.json.*
import java.io.ByteArrayOutputStream
import java.util.Locale
import kotlin.concurrent.thread

class MainActivity: ComponentActivity(), TextToSpeech.OnInitListener {
 private lateinit var status:TextView; private lateinit var answer:TextView
 private lateinit var url:EditText; private lateinit var key:EditText; private lateinit var model:EditText
 private var tts:TextToSpeech?=null; private var shot:ByteArray?=null
 private val http=OkHttpClient()
 private val screen=registerForActivityResult(ActivityResultContracts.StartActivityForResult()){ r->
  if(r.resultCode==Activity.RESULT_OK && r.data!=null){
   val mgr=getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
   val mp=mgr.getMediaProjection(r.resultCode,r.data!!)
   val dm=resources.displayMetrics
   val reader=android.media.ImageReader.newInstance(dm.widthPixels,dm.heightPixels,android.graphics.PixelFormat.RGBA_8888,2)
   val vd=mp.createVirtualDisplay("MARUF",dm.widthPixels,dm.heightPixels,dm.densityDpi,android.hardware.display.DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,reader.surface,null,null)
   status.text="স্ক্রিন নেওয়া হচ্ছে…"
   reader.setOnImageAvailableListener({ir->
    val im=ir.acquireLatestImage()?:return@setOnImageAvailableListener
    val p=im.planes[0]; val buf=p.buffer; val stride=p.pixelStride; val row=p.rowStride
    val bmp=android.graphics.Bitmap.createBitmap(dm.widthPixels+(row-stride*dm.widthPixels)/stride,dm.heightPixels,android.graphics.Bitmap.Config.ARGB_8888)
    bmp.copyPixelsFromBuffer(buf); im.close()
    val crop=android.graphics.Bitmap.createBitmap(bmp,0,0,dm.widthPixels,dm.heightPixels); bmp.recycle()
    val out=ByteArrayOutputStream(); crop.compress(android.graphics.Bitmap.CompressFormat.JPEG,72,out); shot=out.toByteArray(); crop.recycle()
    vd.release(); reader.close(); mp.stop()
    runOnUiThread{status.text="স্ক্রিনশট নেওয়া হয়েছে। এখন বিশ্লেষণ চাপুন।"}
   },android.os.Handler(mainLooper))
  } else status.text="স্ক্রিন অনুমতি দেওয়া হয়নি।"
 }
 private val voice=registerForActivityResult(ActivityResultContracts.StartActivityForResult()){r->
  val s=r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
  if(!s.isNullOrBlank()) analyze(s)
 }
 override fun onCreate(saved:Bundle?){super.onCreate(saved);tts=TextToSpeech(this,this)
  val l=LinearLayout(this).apply{orientation=1;setPadding(22,22,22,22)}
  l.addView(TextView(this).apply{text="MARUF AI";textSize=28f})
  l.addView(TextView(this).apply{text="বাংলা চার্ট বিশ্লেষণ • নিজে ট্রেড করে না"})
  url=EditText(this).apply{hint="Vision API URL";setText("https://api.openai.com/v1/chat/completions")}
  key=EditText(this).apply{hint="নিজের API key দিন";inputType=129}
  model=EditText(this).apply{hint="Vision model";setText("gpt-4o-mini")}
  l.addView(url);l.addView(key);l.addView(model)
  l.addView(Button(this).apply{text="স্ক্রিন দেখার অনুমতি দিন";setOnClickListener{screen.launch((getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager).createScreenCaptureIntent())}})
  l.addView(Button(this).apply{text="ভয়েসে নির্দেশ দিন";setOnClickListener{val i=Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_LANGUAGE,"bn-BD");try{voice.launch(i)}catch(e:Exception){status.text="ভয়েস সুবিধা পাওয়া যায়নি"}}})
  l.addView(Button(this).apply{text="চার্ট বিশ্লেষণ করুন";setOnClickListener{analyze("এই চার্ট বিশ্লেষণ করুন। বাংলায় সংক্ষেপে UP, DOWN অথবা NO TRADE বলুন। অনিশ্চিত হলে NO TRADE বলুন।")}})
  status=TextView(this).apply{text="প্রথমে স্ক্রিন দেখার অনুমতি দিন"};answer=TextView(this).apply{textSize=19f}
  l.addView(status);l.addView(answer);setContentView(ScrollView(this).apply{addView(l)})
 }
 private fun analyze(prompt:String){val image=shot;if(image==null){status.text="আগে স্ক্রিন ক্যাপচার করুন";return};if(key.text.isBlank()){status.text="Vision API key দিন";return}
  status.text="বিশ্লেষণ চলছে…";thread{try{
   val b64=android.util.Base64.encodeToString(image,android.util.Base64.NO_WRAP)
   val parts=JSONArray().put(JSONObject().put("type","text").put("text","বাংলায় উত্তর দিন। চার্ট অস্পষ্ট হলে NO TRADE বলুন। এটি নিশ্চিত ভবিষ্যদ্বাণী নয়। $prompt"))
    .put(JSONObject().put("type","image_url").put("image_url",JSONObject().put("url","data:image/jpeg;base64,$b64")))
   val body=JSONObject().put("model",model.text.toString()).put("messages",JSONArray().put(JSONObject().put("role","user").put("content",parts))).put("max_tokens",250)
   val req=Request.Builder().url(url.text.toString().trim()).addHeader("Authorization","Bearer "+key.text.toString().trim()).post(body.toString().toRequestBody("application/json".toMediaType())).build()
   http.newCall(req).execute().use{res->val raw=res.body?.string().orEmpty();if(!res.isSuccessful)error("API ${res.code}: ${raw.take(200)}")
    val txt=JSONObject(raw).getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
    runOnUiThread{answer.text=txt;status.text="বিশ্লেষণ শেষ";tts?.speak(txt,TextToSpeech.QUEUE_FLUSH,null,"maruf")}
   }
  }catch(e:Exception){runOnUiThread{status.text="সমস্যা: ${e.message}"}}}
 }
 override fun onInit(s:Int){tts?.language=Locale("bn","BD")}
 override fun onDestroy(){tts?.shutdown();super.onDestroy()}
}
