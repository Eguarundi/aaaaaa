package com.example.pjv4

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.viewpager2.widget.ViewPager2
import java.io.File
import java.net.URLEncoder

// import com.bumptech.glide.Glide

class AppCardActivity : AppCompatActivity() {

    // --- ОБЪЯВЛЕНИЕ VIEW-КОМПОНЕНТОВ ---
    private lateinit var btnBack: ImageButton
    private lateinit var ivIcon: ImageView
    private lateinit var tvTitle: TextView
    private lateinit var tvCompany: TextView
    private lateinit var tvSize: TextView
    private lateinit var tvAge: TextView
    private lateinit var tvCategory: TextView
    private lateinit var btnInstall: Button
    private lateinit var viewPager: ViewPager2
    private lateinit var tvDescription: TextView

    // --- ПЕРЕМЕННЫЕ ДЛЯ ЛОГИКИ СКАЧИВАНИЯ ---
    private var currentApp: App? = null
    private var downloadId: Long = -1L

    private val requestInstallPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            if (canInstallPackages()) {
                downloadAndInstallApk()
            } else {
                Toast.makeText(this, "Разрешение на установку не предоставлено", Toast.LENGTH_SHORT).show()
            }
        }

    // --- ЖИЗНЕННЫЙ ЦИКЛ ACTIVITY ---
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_appcard)

        initViews()
        setupAppDetails()
        setupClickListeners()
    }

    override fun onDestroy() {
        super.onDestroy()
        // Отписываемся от BroadcastReceiver, чтобы избежать утечек памяти
        // try-catch на случай, если ресивер не был зарегистрирован
        try { unregisterReceiver(onDownloadComplete) } catch (e: Exception) {}
    }


    // --- ИНИЦИАЛИЗАЦИЯ И НАСТРОЙКА VIEW ---
    private fun initViews() {
        btnBack = findViewById(R.id.btnBack)
        ivIcon = findViewById(R.id.ivIcon)
        tvTitle = findViewById(R.id.tvTitle)
        tvCompany = findViewById(R.id.tvCompany)
        tvSize = findViewById(R.id.tvSize)
        tvAge = findViewById(R.id.tvAge)
        tvCategory = findViewById(R.id.tvCategory)
        btnInstall = findViewById(R.id.btnInstall)
        viewPager = findViewById(R.id.viewPager)
        tvDescription = findViewById(R.id.tvDescription)
    }

    private fun setupAppDetails() {
        // Получаем объект App и сохраняем его в переменную класса
        currentApp = intent.getSerializableExtra("app") as? App

        currentApp?.let { app ->
            // Glide.with(this).load(app.iconUrl).into(ivIcon)
            tvTitle.text = app.name ?: "Название неизвестно"
            tvCompany.text = app.developer ?: "Разработчик неизвестен"
            tvDescription.text = app.description ?: "Описание отсутствует."
            tvAge.text = app.ageRating?.toString() ?: "0"
            tvCategory.text = app.category ?: "Неизвестно"
            btnInstall.text = "Установить" // Начальный текст кнопки
        } ?: showErrorAndFinish()
    }

    private fun setupClickListeners() {
        btnBack.setOnClickListener {
            startActivity(Intent(this, SearchActivity::class.java))
        }

        // ✅ ГЛАВНОЕ ИЗМЕНЕНИЕ: Кнопка установки теперь запускает проверку разрешений и скачивание
        btnInstall.setOnClickListener {
            if (canInstallPackages()) {
                downloadAndInstallApk()
            } else {
                requestInstallPermission()
            }
        }
    }


    // --- ЛОГИКА СКАЧИВАНИЯ И УСТАНОВКИ ---
    private fun canInstallPackages(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            packageManager.canRequestPackageInstalls()
        } else {
            true // Для версий до Android 8.0 разрешение не требуется
        }
    }

    private fun requestInstallPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.parse("package:$packageName")
            }
            requestInstallPermissionLauncher.launch(intent)
        }
    }

    private fun downloadAndInstallApk() {
        val appToDownload = currentApp ?: run {
            Toast.makeText(this, "Ошибка: данные приложения отсутствуют", Toast.LENGTH_SHORT).show()
            return
        }

        val appTitle = appToDownload.name ?: "AppName"
        val encodedTitle = URLEncoder.encode(appTitle, "UTF-8")
        val downloadUrl = "https://abstractly-diverting-pelican.cloudpub.ru:443/api/v1/app/get_app_apk_stream?app_title=$encodedTitle"
        val fileName = "${appTitle.replace(" ", "_")}.apk"

        // Регистрация BroadcastReceiver для отслеживания завершения загрузки

        registerReceiver(onDownloadComplete, IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE), RECEIVER_NOT_EXPORTED)

        val request = DownloadManager.Request(Uri.parse(downloadUrl)).apply {
            setTitle("Скачивание $appTitle")
            setDescription("Загрузка файла установки")
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
            setAllowedOverMetered(true)
            setAllowedOverRoaming(true)
        }

        val downloadManager = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        downloadId = downloadManager.enqueue(request) // Сохраняем ID загрузки

        btnInstall.isEnabled = false
        btnInstall.text = "Скачивание..."
        Toast.makeText(this, "Начинается скачивание $appTitle...", Toast.LENGTH_SHORT).show()
    }

    private val onDownloadComplete = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val id = intent?.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1)
            if (id == downloadId) { // Проверяем, что это именно наша загрузка
                btnInstall.isEnabled = true
                btnInstall.text = "Установить"
                Toast.makeText(this@AppCardActivity, "Скачивание завершено", Toast.LENGTH_SHORT).show()

                val downloadManager = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                val fileUri: Uri? = downloadManager.getUriForDownloadedFile(downloadId)

                fileUri?.let {
                    installApk(it)
                } ?: Toast.makeText(this@AppCardActivity, "Не удалось найти скачанный файл", Toast.LENGTH_LONG).show()

                // Отписываемся от ресивера после выполнения
                try { unregisterReceiver(this) } catch (e: Exception) {}
            }
        }
    }

    private fun installApk(fileUri: Uri) {
        // Для Android 7.0 и выше требуется FileProvider
        val installUri: Uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            FileProvider.getUriForFile(
                this,
                "$packageName.provider", // Убедитесь, что authority совпадает с AndroidManifest.xml
                File(fileUri.path!!)
            )
        } else {
            fileUri
        }

        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(installUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        if (installIntent.resolveActivity(packageManager) != null) {
            startActivity(installIntent)
        } else {
            Toast.makeText(this, "Не найден установщик пакетов", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showErrorAndFinish() {
        Toast.makeText(this, "Ошибка: не удалось загрузить данные приложения", Toast.LENGTH_LONG).show()
        finish()
    }
}

