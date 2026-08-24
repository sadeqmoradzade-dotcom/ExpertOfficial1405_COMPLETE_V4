package ir.expert.official1405

import android.app.*
import android.content.*
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.*
import java.text.NumberFormat
import java.util.*

class MainActivity : Activity() {
    private lateinit var db: DatabaseHelper
    private var currentCaseId: Long = -1
    private lateinit var content: LinearLayout
    private val navy = Color.rgb(23,50,77)
    private val bg = Color.rgb(244,246,248)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        db = DatabaseHelper(this)
        showSplash()
    }

    private fun root(title:String): LinearLayout {
        val root=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(18,18,18,18)
        }
        root.addView(TextView(this).apply {
            text=title; textSize=21f; setTextColor(navy); setPadding(0,0,0,16)
        })
        content=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
        val scroll=ScrollView(this).apply { addView(content) }
        root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        return root
    }

    private fun button(t:String, action:()->Unit)=Button(this).apply {
        text=t; isAllCaps=false; setOnClickListener{action()}
    }

    private fun showSplash() {
        val l=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;gravity=Gravity.CENTER;setBackgroundColor(bg)}
        l.addView(TextView(this).apply{text="⚖️";textSize=58f;gravity=Gravity.CENTER})
        l.addView(TextView(this).apply{text="دستیار کارشناس رسمی";textSize=27f;gravity=Gravity.CENTER;setTextColor(navy)})
        l.addView(TextView(this).apply{text="نسخه آزمایشی\n\nتوسعه داده شده توسط صادق مرادزاده\nمرکز کارشناسان رسمی دادگستری لرستان";gravity=Gravity.CENTER;textSize=15f;padding(24)})
        setContentView(l)
        android.os.Handler(mainLooper).postDelayed({home()},1200)
    }

    private fun TextView.padding(v:Int){setPadding(v,v,v,v)}

    private fun home() {
        val r=root("⚖️ دستیار کارشناس رسمی")
        content.addView(TextView(this).apply{text="صفحه اصلی";textSize=18f;setTextColor(navy)})
        content.addView(button("💰 محاسبه حق‌الزحمه"){calculator()})
        content.addView(button("📁 پرونده‌ها"){cases()})
        content.addView(TextView(this).apply{
            text="\nپرونده‌ها شامل مهلت‌ها، بازدید و مستندات، اسکن اسناد و نظریه کارشناسی هستند.\nمحاسبه حق‌الزحمه مستقل از پرونده‌هاست."
            textSize=14f
        })
        setContentView(r)
    }

    private fun calculator() {
        val web=WebView(this)
        web.settings.javaScriptEnabled=true
        web.settings.domStorageEnabled=true
        web.webViewClient=WebViewClient()
        web.loadUrl("file:///android_asset/calculator_reference.html")
        val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        root.addView(button("← بازگشت"){home()})
        root.addView(web,LinearLayout.LayoutParams(-1,0,1f))
        setContentView(root)
    }

    private fun cases() {
        val r=root("📁 پرونده‌ها")
        content.addView(button("＋ پرونده جدید"){newCaseDialog()})
        val rows=db.cases()
        if(rows.isEmpty()) content.addView(TextView(this).apply{text="هنوز پرونده‌ای ثبت نشده است.\nاز «پرونده جدید» شروع کنید.";textSize=16f})
        rows.forEach { c ->
            content.addView(button("📁 ${c.title}${if(c.caseNo.isNotBlank()) " — ${c.caseNo}" else ""}"){openCase(c.id)})
        }
        content.addView(button("← بازگشت"){home()})
        setContentView(r)
    }

    private fun confirmDeleteCase(id: Long, title: String) {
        AlertDialog.Builder(this)
            .setTitle("حذف پرونده")
            .setMessage("آیا پرونده «$title» و تمام مهلت‌ها، بازدیدها، اسناد و نظریه آن حذف شود؟")
            .setPositiveButton("حذف") { _, _ ->
                db.deleteCase(id)
                if (currentCaseId == id) currentCaseId = -1
                Toast.makeText(this, "پرونده حذف شد.", Toast.LENGTH_SHORT).show()
                cases()
            }
            .setNegativeButton("انصراف", null)
            .show()
    }

    private fun newCaseDialog() {
        val box=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(16,16,16,16)}
        val title=EditText(this).apply{hint="عنوان پرونده / نام طرفین"}
        val no=EditText(this).apply{hint="شماره پرونده"}
        val court=EditText(this).apply{hint="شعبه / مرجع ارجاع"}
        box.addView(title);box.addView(no);box.addView(court)
        AlertDialog.Builder(this).setTitle("پرونده جدید").setView(box)
            .setPositiveButton("ذخیره"){_,_->
                val id=db.addCase(title.text.toString().ifBlank{"پرونده جدید"},court.text.toString(),no.text.toString())
                if(id>0) openCase(id) else Toast.makeText(this,"خطا در ذخیره پرونده",Toast.LENGTH_LONG).show()
            }.setNegativeButton("انصراف",null).show()
    }

    private fun openCase(id:Long) {
        currentCaseId=id
        val c=db.getCase(id) ?: return cases()
        val r=root("📁 ${c.title}")
        content.addView(TextView(this).apply{
            text="شماره: ${c.caseNo.ifBlank{"—"}}\nمرجع: ${c.court.ifBlank{"—"}}"
            textSize=15f
        })
        content.addView(button("📅 مهلت‌ها و تقویم"){deadlines()})
        content.addView(button("📷 بازدید و مستندات"){visits()})
        content.addView(button("📄 اسکن اسناد"){startActivity(Intent(this,ScannerActivity::class.java).apply{putExtra("caseId",currentCaseId)})})
        content.addView(button("📑 اسناد ثبت‌شده"){documents()})
        content.addView(button("📝 نظریه کارشناسی"){theory()})
        content.addView(button("🗑 حذف این پرونده"){confirmDeleteCase(currentCaseId, c.title)})
        content.addView(button("← بازگشت به پرونده‌ها"){cases()})
        setContentView(r)
    }

    private fun deadlines() {
        val r=root("📅 مهلت‌ها و تقویم")
        content.addView(button("＋ ثبت مهلت"){deadlineDialog()})
        val rows=db.deadlines(currentCaseId)
        if(rows.isEmpty()) content.addView(TextView(this).apply{text="مهلتی ثبت نشده است."})
        rows.forEach { d ->
            content.addView(TextView(this).apply{
                text="📅 ${d.date}\n${d.title}${if(d.note.isNotBlank()) "\n${d.note}" else ""}"
                setPadding(8,14,8,14);textSize=16f
            })
        }
        content.addView(button("← بازگشت"){openCase(currentCaseId)})
        setContentView(r)
    }

    private fun deadlineDialog() {
        val box=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(16,16,16,16)}
        val title=EditText(this).apply{hint="عنوان مهلت"}
        val date=EditText(this).apply{hint="تاریخ (مثلاً ۱۴۰۵/۰۶/۳۰)"}
        val note=EditText(this).apply{hint="توضیحات"}
        box.addView(title);box.addView(date);box.addView(note)
        AlertDialog.Builder(this).setTitle("ثبت مهلت").setView(box)
            .setPositiveButton("ذخیره"){_,_->db.addDeadline(currentCaseId,title.text.toString(),date.text.toString(),note.text.toString());deadlines()}
            .setNegativeButton("انصراف",null).show()
    }

    private fun visits() {
        val r=root("📷 بازدید و مستندات")
        content.addView(button("＋ ثبت بازدید"){visitDialog()})
        val rows=db.visits(currentCaseId)
        if(rows.isEmpty()) content.addView(TextView(this).apply{text="بازدیدی ثبت نشده است."})
        rows.forEach { v ->
            content.addView(TextView(this).apply{
                text="📷 ${v.date}\n${v.note}"
                textSize=15f;setPadding(8,14,8,14)
            })
        }
        content.addView(button("← بازگشت"){openCase(currentCaseId)})
        setContentView(r)
    }

    private fun visitDialog() {
        val box=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(16,16,16,16)}
        val date=EditText(this).apply{hint="تاریخ بازدید"}
        val note=EditText(this).apply{hint="شرح بازدید و مستندات";minLines=5}
        box.addView(date);box.addView(note)
        AlertDialog.Builder(this).setTitle("ثبت بازدید").setView(box)
            .setPositiveButton("ذخیره"){_,_->db.addVisit(currentCaseId,date.text.toString(),note.text.toString(),null);visits()}
            .setNegativeButton("انصراف",null).show()
    }

    private fun documents() {
        val r=root("📑 اسناد پرونده")
        val rows=db.documents(currentCaseId)
        if(rows.isEmpty()) {
            content.addView(TextView(this).apply {
                text="هنوز سندی اسکن نشده است."
                textSize=16f
                setPadding(8,14,8,14)
            })
        }
        rows.forEach { d ->
            val row=LinearLayout(this).apply {
                orientation=LinearLayout.HORIZONTAL
                gravity=Gravity.CENTER_VERTICAL
            }
            val open=button("📄 ${d.title}") { openDocument(d.path) }
            row.addView(open, LinearLayout.LayoutParams(0,-2,1f))
            val info=TextView(this).apply {
                text="مشاهده"
                textSize=13f
                setPadding(8,8,8,8)
            }
            row.addView(info)
            content.addView(row)
        }
        content.addView(button("📄 اسکن سند جدید"){
            startActivity(Intent(this,ScannerActivity::class.java).apply{putExtra("caseId",currentCaseId)})
        })
        content.addView(button("← بازگشت"){openCase(currentCaseId)})
        setContentView(r)
    }

    private fun openDocument(path:String) {
        try {
            val file=java.io.File(path)
            if(!file.exists()) {
                Toast.makeText(this,"فایل سند پیدا نشد.",Toast.LENGTH_LONG).show()
                return
            }
            val uri=androidx.core.content.FileProvider.getUriForFile(
                this, "${packageName}.fileprovider", file
            )
            val intent=Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(intent)
        } catch(e:Exception) {
            Toast.makeText(this,"برنامه‌ای برای مشاهده PDF نصب نیست.",Toast.LENGTH_LONG).show()
        }
    }

    private fun theory() {
        val r=root("📝 نظریه کارشناسی")
        val body=EditText(this).apply{
            hint="متن نظریه کارشناسی..."
            gravity=Gravity.TOP
            minLines=16
            setText(db.theory(currentCaseId))
        }
        content.addView(body,LinearLayout.LayoutParams(-1,0,1f))
        content.addView(button("💾 ذخیره نظریه"){
            db.saveTheory(currentCaseId,body.text.toString())
            Toast.makeText(this,"نظریه در پرونده ذخیره شد.",Toast.LENGTH_SHORT).show()
        })
        content.addView(button("← بازگشت"){openCase(currentCaseId)})
        setContentView(r)
    }
}
