package ir.expert.official1405

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.Environment
import android.widget.Button
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.io.File
import java.io.FileOutputStream

class ScannerActivity:ComponentActivity(){
    private lateinit var capture:ImageCapture
    private lateinit var preview:PreviewView
    private val db by lazy { DatabaseHelper(this) }
    private var caseId:Long=-1

    override fun onCreate(b:Bundle?){
        super.onCreate(b)
        setContentView(R.layout.activity_scanner)
        caseId=intent.getLongExtra("caseId",-1)
        preview=findViewById(R.id.previewView)
        findViewById<Button>(R.id.captureButton).setOnClickListener{scan()}
        if(ContextCompat.checkSelfPermission(this,Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED)
            ActivityCompat.requestPermissions(this,arrayOf(Manifest.permission.CAMERA),10)
        else start()
    }

    private fun start(){
        val f=ProcessCameraProvider.getInstance(this)
        f.addListener({
            val p=f.get()
            val pre=Preview.Builder().build().also{it.surfaceProvider=preview.surfaceProvider}
            capture=ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build()
            p.unbindAll()
            p.bindToLifecycle(this,CameraSelector.DEFAULT_BACK_CAMERA,pre,capture)
        },ContextCompat.getMainExecutor(this))
    }

    private fun scan(){
        val dir=File(getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS),"scans")
        dir.mkdirs()
        val image=File(dir,"scan_${System.currentTimeMillis()}.jpg")
        val o=ImageCapture.OutputFileOptions.Builder(image).build()
        capture.takePicture(o,ContextCompat.getMainExecutor(this),object:ImageCapture.OnImageSavedCallback{
            override fun onError(e:ImageCaptureException){
                Toast.makeText(this@ScannerActivity,"خطا در اسکن: ${e.message}",Toast.LENGTH_LONG).show()
            }
            override fun onImageSaved(r:ImageCapture.OutputFileResults){
                val bm=BitmapFactory.decodeFile(image.path)
                val pdf=File(dir,image.nameWithoutExtension+".pdf")
                val doc=PdfDocument()
                val pg=doc.startPage(PdfDocument.PageInfo.Builder(bm.width,bm.height,1).create())
                pg.canvas.drawBitmap(bm,0f,0f,null);doc.finishPage(pg)
                FileOutputStream(pdf).use{doc.writeTo(it)}
                doc.close();bm.recycle()
                if(caseId>0) db.addDocument(caseId,"اسکن سند",pdf.absolutePath)
                Toast.makeText(this@ScannerActivity,"سند ذخیره شد.",Toast.LENGTH_SHORT).show()
                setResult(Activity.RESULT_OK);finish()
            }
        })
    }
}
