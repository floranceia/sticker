package com.kamka.stickermaker

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.kamka.stickermaker.databinding.ActivityMainBinding
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val authority = "com.kamka.stickermaker.stickercontentprovider"

    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri ?: return@registerForActivityResult
        contentResolver.openInputStream(uri)?.use { input ->
            val bmp = BitmapFactory.decodeStream(input)
            if (bmp != null) {
                binding.cropView.setImage(bmp)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        updateStickerCount()

        binding.btnPick.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        binding.btnClearPath.setOnClickListener {
            binding.cropView.clearPath()
        }

        binding.btnSaveSticker.setOnClickListener {
            val caption = binding.etCaption.text.toString().trim()
            val stickerBmp = binding.cropView.exportSharpSticker(caption, addWhiteBorder = true)
            if (stickerBmp == null) {
                Toast.makeText(this, "Önce foto seçip etrafını keskin çiz!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val packDir = getPackDir()
            val count = getStickerFiles(packDir).size
            if (count >= 30) {
                Toast.makeText(this, "Bir pakette en fazla 30 sticker olabilir.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val fileName = "sticker_${System.currentTimeMillis()}.webp"
            saveWebp(stickerBmp, File(packDir, fileName))

            // Paket ikonu (tray.webp) yoksa ilk sticker'dan 96x96 ikon oluştur
            val trayFile = File(packDir, "tray.webp")
            if (!trayFile.exists()) {
                val trayBmp = Bitmap.createScaledBitmap(stickerBmp, 96, 96, true)
                saveWebp(trayBmp, trayFile)
            }

            binding.etCaption.text.clear()
            binding.cropView.clearPath()
            updateStickerCount()
            Toast.makeText(this, "Keskin sticker kaydedildi!", Toast.LENGTH_SHORT).show()
        }

        binding.btnAddToWp.setOnClickListener {
            val packDir = getPackDir()
            val stickers = getStickerFiles(packDir)
            if (stickers.size < 3) {
                Toast.makeText(this, "WhatsApp için en az 3 sticker kaydetmelisin.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val packName = binding.etPackName.text.toString().trim().ifEmpty { "Benim Paketim" }
            val intent = Intent("com.whatsapp.intent.action.ENABLE_STICKER_PACK").apply {
                putExtra("sticker_pack_id", "pack_1")
                putExtra("sticker_pack_authority", authority)
                putExtra("sticker_pack_name", packName)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            try {
                startActivityForResult(intent, 200)
            } catch (e: Exception) {
                Toast.makeText(this, "WhatsApp açılamadı: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun saveWebp(bitmap: Bitmap, outFile: File) {
        var quality = 90
        val stream = ByteArrayOutputStream()
        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }

        do {
            stream.reset()
            bitmap.compress(format, quality, stream)
            quality -= 10
        } while (stream.size() > 95 * 1024 && quality >= 20)

        FileOutputStream(outFile).use { fos ->
            fos.write(stream.toByteArray())
        }
    }

    private fun getPackDir(): File {
        val dir = File(filesDir, "stickers/pack_1")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun getStickerFiles(dir: File): List<File> {
        return dir.listFiles { f -> f.name.endsWith(".webp") && f.name != "tray.webp" }?.toList()
            ?: emptyList()
    }

    private fun updateStickerCount() {
        val count = getStickerFiles(getPackDir()).size
        binding.tvStatus.text = "Sticker Sayısı: $count / 30 (En az 3 önerilir)"
    }
}
