import br.com.hapvida.wvhotelaria.R
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.os.Environment
import android.view.Menu
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import java.io.File

class SelectFileFormatActivity : AppCompatActivity() {

    private var mButtonOK: Button? = null
    private var mRadioGroup: RadioGroup? = null
    private var mRadioBitmap: RadioButton? = null
    private var mRadioWSQ: RadioButton? = null
    private var mEditFileName: EditText? = null
    private var mMessage: TextView? = null
    private var mFileFormat = "BITMAP"
    private var mFileName: String? = null

    val isImageFolder: Boolean
        get() {
            val extStorageDirectory = Environment.getExternalStorageDirectory()
            mDir = File(extStorageDirectory, "Android//FtrScanDemo")
            if (mDir!!.exists()) {
                if (!mDir!!.isDirectory) {
                    mMessage!!.text = "Can not create image folder " + mDir!!.absolutePath + ". File with the same name already exist."
                    return false
                }
            } else {
                try {
                    mDir!!.mkdirs()
                } catch (e: SecurityException) {
                    mMessage!!.text = "Can not create image folder " + mDir!!.absolutePath + ". Access denied."
                    return false
                }
            }
            return true
        }

    public override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_select_file_format)
        mButtonOK = findViewById<View>(R.id.buttonOK) as Button
        mRadioGroup = findViewById<View>(R.id.radioGroup1) as RadioGroup
        mRadioBitmap = findViewById<View>(R.id.radioBitmap) as RadioButton
        mRadioWSQ = findViewById<View>(R.id.radioWSQ) as RadioButton
        mEditFileName = findViewById<View>(R.id.editFileName) as EditText
        mMessage = findViewById<View>(R.id.textMessage) as TextView

        setResult(Activity.RESULT_CANCELED)

        mRadioGroup!!.setOnCheckedChangeListener { group, checkedId ->
            if (checkedId == mRadioBitmap!!.id)
                mFileFormat = "BITMAP"
            else if (checkedId == mRadioWSQ!!.id)
                mFileFormat = "WSQ"
        }

        mButtonOK!!.setOnClickListener(View.OnClickListener {
            mFileName = mEditFileName!!.text.toString()
            if (mFileName!!.trim { it <= ' ' }.isEmpty()) {
                ShowAlertDialog()
                return@OnClickListener
            }
            if (!isImageFolder)
                return@OnClickListener

            if (mFileFormat.compareTo("BITMAP") == 0)
                mFileName = mFileName!! + ".bmp"
            else
                mFileName = mFileName!! + ".wsq"

            CheckFileName()
        })
    }

    private fun ShowAlertDialog() {
        AlertDialog.Builder(this)
            .setTitle("File name")
            .setMessage("File name can not be empty!")
            .setPositiveButton("OK") { dialog, whichButton -> }
            .setCancelable(false)
            .show()
    }

    private fun SetFileName() {
        val extraString = arrayOfNulls<String>(2)
        extraString[0] = mFileFormat
        extraString[1] = mDir!!.absolutePath + "/" + mFileName
        val intent = Intent()
        intent.putExtra(EXTRA_FILE_FORMAT, extraString)
        // Set result and finish this Activity
        setResult(Activity.RESULT_OK, intent)
        finish()
    }

    private fun CheckFileName() {
        val f = File(mDir, mFileName!!)
        if (f.exists()) {
            AlertDialog.Builder(this)
                .setTitle("File name")
                .setMessage("File already exists. Do you want replace it?")
                .setPositiveButton("Yes") { dialog, whichButton -> SetFileName() }
                .setNegativeButton("No") { dialog, whichButton -> mMessage!!.text = "Cancel" }
                .setCancelable(false)
                .show()
        } else
            SetFileName()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.activity_select_file_format, menu)
        return true
    }

    companion object {
        private var mDir: File? = null
        // Return Intent extra
        var EXTRA_FILE_FORMAT = "file_format"
    }
}