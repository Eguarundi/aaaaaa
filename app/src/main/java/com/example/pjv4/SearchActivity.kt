package com.example.pjv4

import android.content.Intent
import android.os.Bundle
import android.view.inputmethod.EditorInfo
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import android.view.View
import android.view.ViewGroup
import android.view.LayoutInflater
import android.util.Log
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import okhttp3.*
import java.io.IOException
import java.io.Serializable
import com.google.gson.annotations.SerializedName
import kotlin.toString

class SearchActivity : AppCompatActivity() {
    private val BASE_URL = "https://abstractly-diverting-pelican.cloudpub.ru:443/api/v1"

    private lateinit var searchInput: EditText
    private lateinit var searchButton: ImageButton
    private lateinit var appsRecyclerView: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var errorText: TextView
    private lateinit var btnHome: ImageButton
    private lateinit var btnSearch: ImageButton
    private lateinit var btnAccount: ImageButton

    private val appAdapter = AppAdapter { app -> openAppDetails(app) }
    private val client = OkHttpClient()
    private val gson = Gson()
//==========================
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_search)

        initViews()
        setupRecyclerView()
        setupClickListeners()
        loadPopularApps()

//        testServerResponse()
    }
//////////////////////////// snesti
//    private fun testServerResponse() {
//        val testUrl = "$BASE_URL/app/get_by_params?title=whatsapp"
//        val request = Request.Builder().url(testUrl).build()
//
//        client.newCall(request).enqueue(object : Callback {
//            override fun onFailure(call: Call, e: IOException) {
//                Log.e("DEBUG", "Ошибка: ${e.message}")
//            }
//
//            override fun onResponse(call: Call, response: Response) {
//                val json = response.body?.string()
//                Log.d("DEBUG", "Статус: ${response.code}")
//                Log.d("DEBUG", "Ответ: $json")
//            }
//        })
//    }

//    ////////////////////////////
    private fun initViews() {
        searchInput = findViewById(R.id.searchInput)
        searchButton = findViewById(R.id.searchButton)
        appsRecyclerView = findViewById(R.id.appsRecyclerView)
        progressBar = findViewById(R.id.progressBar)
        errorText = findViewById(R.id.errorText)
        btnHome = findViewById(R.id.btnHome)
        btnSearch = findViewById(R.id.btnSearch)
        btnAccount = findViewById(R.id.btnAccount)
    }

    private fun setupRecyclerView() {
        appsRecyclerView.layoutManager = LinearLayoutManager(this)
        appsRecyclerView.adapter = appAdapter
    }

    private fun setupClickListeners() {
        searchInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                performSearch()
                true
            } else false
        }

        searchButton.setOnClickListener { performSearch() }

        btnHome.setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java))
        }

        btnAccount.setOnClickListener {
            startActivity(Intent(this, AccountActivity::class.java))
        }
    }

    private fun performSearch() {
        val query = searchInput.text.toString().trim()
        if (query.isNotEmpty()) {
            showLoading(true)
            hideError()
            searchAppOnServer(query)
        } else {
            Toast.makeText(this, "Введите название приложения", Toast.LENGTH_SHORT).show()
        }
    }

    private fun searchAppOnServer(query: String) {
        val url = "$BASE_URL/app/get_by_params?title=${query.encodeURL()}"

        val request = Request.Builder()
            .url(url)
            .get()
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                runOnUiThread {
                    showLoading(false)
                    showError("Ошибка сети: ${e.message}")
                }
            }

            override fun onResponse(call: Call, response: Response) {
                runOnUiThread { showLoading(false) }

                try {
                    if (!response.isSuccessful) {
                        runOnUiThread {
                            showError("Ошибка сервера: ${response.code}")
                        }
                        return
                    }

                    val json = response.body?.string()
                    if (json.isNullOrEmpty()) {
                        runOnUiThread {
                            showError("Приложение \"$query\" не найдено")
                        }
                        return
                    }

                    // 👇 ДОБАВЬ ЛОГИРОВАНИЕ ДЛЯ ОТЛАДКИ
                    Log.d("SearchActivity", "Получен JSON: $json")

                    // Попробуем разные варианты парсинга
                    try {
                        // ВСЕГДА ПЫТАЕМСЯ ПАРСИТЬ КАК СПИСОК
//                        val listType = object : TypeToken<List<App>>() {}.type
//                        val apps: List<App> = gson.fromJson(json, listType)
                        val app = gson.fromJson(json, App::class.java)
                        runOnUiThread { openAppDetails(app) }

//
//                        if (apps.isNotEmpty()) {
//                            // Если в списке что-то есть, открываем детали первого элемента
//                            runOnUiThread { openAppDetails(apps[0]) }
//                        } else {
//                            // Если список пуст
//                            runOnUiThread { showError("Приложение \"$query\" не найдено") }
//                        }
                    } catch (e: Exception) {
                        // Если JSON пришел в неверном формате и не парсится как список
                        Log.e("SearchActivity", "Ошибка парсинга JSON как списка", e)
                        runOnUiThread { showError("Ошибка обработки ответа сервера") }
                    }
//                    val app = try {
//                        // Вариант 1: Парсим как объект App
//                        gson.fromJson(json, App::class.java)
//                    } catch (e: Exception) {
//                        Log.e("SearchActivity", "Ошибка парсинга как объект: ${e.message}")
//                        null
//                    }
//
//                    // Если не получилось как объект, пробуем как список
//                    if (app == null) {
//                        try {
//                            val listType = object : TypeToken<List<App>>() {}.type
//                            val apps: List<App> = gson.fromJson(json, listType)
//                            if (apps.isNotEmpty()) {
//                                runOnUiThread { openAppDetails(apps[0]) }
//                                return
//                            }
//                        } catch (e: Exception) {
//                            Log.e("SearchActivity", "Ошибка парсинга как список: ${e.message}")
//                        }
//                    } else {
//                        runOnUiThread { openAppDetails(app) }
//                        return
//                    }
//
//                    // Если ничего не сработало
//                    runOnUiThread {
//                        showError("Приложение \"$query\" не найдено")
//                    }
//
                } catch (e: Exception) {
                    runOnUiThread {
                        showError("Ошибка обработки ответа: ${e.message}")
                        Log.e("SearchActivity", "Общая ошибка", e)
                    }
                }

            }
        })
    }

    // Функция для кодирования URL
    private fun String.encodeURL(): String {
        return java.net.URLEncoder.encode(this, "UTF-8")
    }

    private fun loadPopularApps() {
        showLoading(true)

        val url = "$BASE_URL/app/get_top_category_apps/-1?quantity=10"

        val request = Request.Builder()
            .url(url)
            .get()
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                runOnUiThread {
                    showLoading(false)
                    showError("Ошибка загрузки популярных приложений: ${e.message}")
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val body = response.body?.string()
                runOnUiThread { showLoading(false) }

                if (!response.isSuccessful || body == null) {
                    runOnUiThread { showError("Не удалось загрузить популярные приложения") }
                    return
                }

                val listType = object : TypeToken<List<App>>() {}.type
                val apps: List<App> = gson.fromJson(body, listType)

                runOnUiThread { appAdapter.submitList(apps) }
            }
        })
    }

    private fun openAppDetails(app: App) {
        val intent = Intent(this, AppCardActivity::class.java).apply {
            putExtra("app", app)
        }
        startActivity(intent)
    }

    private fun showLoading(show: Boolean) {
        progressBar.visibility = if (show) View.VISIBLE else View.GONE
        if (show) {
            appsRecyclerView.visibility = View.GONE
            errorText.visibility = View.GONE
        } else {
            appsRecyclerView.visibility = View.VISIBLE
        }
    }

    private fun showError(message: String) {
        errorText.text = message
        errorText.visibility = View.VISIBLE
        appsRecyclerView.visibility = View.GONE
    }

    private fun hideError() {
        errorText.visibility = View.GONE
        appsRecyclerView.visibility = View.VISIBLE
    }

    // Временные mock данные (замените на реальные API вызовы)
//    private fun getMockPopularApps(): List<App> {
//        return listOf(
//            App("1", "WhatsApp", "WhatsApp Inc", "Социальные", "12+",
//                "https://example.com/icon1.jpg", listOf(), "Мессенджер", 4.5f, 5000000000),
//            App("2", "Instagram", "Meta", "Социальные", "16+",
//                "https://example.com/icon2.jpg", listOf(), "Фото и видео", 4.3f, 4000000000),
//            App("3", "Telegram", "Telegram FZ-LLC", "Социальные", "12+",
//                "https://example.com/icon3.jpg", listOf(), "Мессенджер", 4.7f, 1000000000),
//            App("3", "Telegram", "Telegram FZ-LLC", "Социальные", "12+",
//                "https://example.com/icon3.jpg", listOf(), "Мессенджер", 4.7f, 1000000000),
//            App("3", "Telegram", "Telegram FZ-LLC", "Социальные", "12+",
//                "https://example.com/icon3.jpg", listOf(), "Мессенджер", 4.7f, 1000000000),
//            App("3", "Telegram", "Telegram FZ-LLC", "Социальные", "12+",
//                "https://example.com/icon3.jpg", listOf(), "Мессенджер", 4.7f, 1000000000),
//            App("3", "Telegram", "Telegram FZ-LLC", "Социальные", "12+",
//                "https://example.com/icon3.jpg", listOf(), "Мессенджер", 4.7f, 1000000000)
//        )
//    }
//
//    private fun mockSearch(query: String): App? {
//        val popularApps = getMockPopularApps()
//        return popularApps.find { it.name.equals(query, ignoreCase = true) }
//    }
}

// Адаптер для RecyclerView
class AppAdapter(private val onItemClick: (App) -> Unit) :
    RecyclerView.Adapter<AppAdapter.AppViewHolder>() {

    private var apps: List<App> = emptyList()

    inner class AppViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val appIcon: ImageView = itemView.findViewById(R.id.appIcon)
        private val appName: TextView = itemView.findViewById(R.id.appName)
        private val appDeveloper: TextView = itemView.findViewById(R.id.appDeveloper)
        private val appCategory: TextView = itemView.findViewById(R.id.appCategory)
        private val appAgeRating: TextView = itemView.findViewById(R.id.appAgeRating)


        fun bind(app: App) {
            appName.text = app.name ?: "Без названия" // Добавляем проверки на null для надежности
            appDeveloper.text = app.developer ?: "Неизвестный разработчик"
            appCategory.text = app.category ?: "Без категории"

            // Преобразуем числовой рейтинг в строку "12+"
            appAgeRating.text = app.ageRating?.toString()?.plus("+") ?: "0+"


            // Здесь нужно добавить загрузку иконки по URL, например, с помощью библиотеки Glide или Picasso
            // appIcon.load(app.iconUrl)

            itemView.setOnClickListener {
                onItemClick(app)
            }
        }
    }

    //    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppViewHolder {
//        val view = LayoutInflater.from(parent.context)
//            .inflate(R.layout.activity_appcard, parent, false)
//        return AppViewHolder(view)
//    }
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_app, parent, false)  // ✅ ПРАВИЛЬНО!
        return AppViewHolder(view)
    }

    override fun onBindViewHolder(holder: AppViewHolder, position: Int) {
        holder.bind(apps[position])
    }

    override fun getItemCount(): Int = apps.size

    fun submitList(newApps: List<App>) {
        apps = newApps
        notifyDataSetChanged()
    }
}

// Модель данных
data class App(
    // Используем аннотацию @SerializedName, чтобы связать поля JSON с полями в Kotlin.
    // Это лучший подход, так как позволяет использовать привычный camelCase в коде.

    @SerializedName("id") // Связываем "id" из JSON с полем id
    val id: Int? = null,

    @SerializedName("title") // "title" из JSON -> поле name
    val name: String? = null,

    @SerializedName("developer_company_name") // "developer_company_name" -> поле developer
    val developer: String? = null,

    @SerializedName("category_name") // "category_name" -> поле category
    val category: String? = null,

    @SerializedName("age_rule") // "age_rule" -> поле ageRating
    val ageRating: Int? = null,

    @SerializedName("icon_url") // "icon_url" -> поле iconUrl
    val iconUrl: String? = null,

    @SerializedName("description")
    val description: String? = null,

    // Поля ниже в вашем JSON-ответе отсутствуют, но мы их оставим,
    // чтобы не переписывать остальной код. Gson просто присвоит им null.
    val rating: Float? = null,
    val screenshots: List<String>? = null,
    val downloadCount: Long? = null

) : Serializable
