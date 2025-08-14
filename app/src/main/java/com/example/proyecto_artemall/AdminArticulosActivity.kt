package com.example.proyecto_artemall

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MenuItem
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.proyecto_artemall.adapters.AdminArticleAdapter
import com.example.proyecto_artemall.adapters.OnArticleActionListener
import com.example.proyecto_artemall.databinding.ActivityAdminArticulosBinding
import com.example.proyecto_artemall.models.Article
import com.google.android.material.navigation.NavigationView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException

class AdminArticulosActivity : AppCompatActivity(), NavigationView.OnNavigationItemSelectedListener, OnArticleActionListener {

    private lateinit var binding: ActivityAdminArticulosBinding
    private lateinit var articleAdapter: AdminArticleAdapter
    private val articlesList = mutableListOf<Article>()
    private val client = OkHttpClient()
    private val API_ARTICLES_URL = "http://10.0.2.2:3000/api/articulos"
    private val ADMIN_ROLE = "admin"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminArticulosBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupNavigationView()
        setupRecyclerView()
        setupFab()
        setupOnBackPressed()

        fetchArticles()
        updateMenuVisibility()
    }

    private fun setupOnBackPressed() {
        val callback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (binding.drawerLayoutAdminArticulos.isDrawerOpen(GravityCompat.START)) {
                    binding.drawerLayoutAdminArticulos.closeDrawer(GravityCompat.START)
                } else {
                    finish()
                }
            }
        }
        onBackPressedDispatcher.addCallback(this, callback)
    }

    private fun setupToolbar() {
        val toolbarMenuButton: ImageButton = binding.adminArticulosToolbar.menuButton
        toolbarMenuButton.setImageResource(R.drawable.ic_menu)
        toolbarMenuButton.setOnClickListener {
            binding.drawerLayoutAdminArticulos.openDrawer(GravityCompat.START)
        }
        val toolbarLogoText: TextView = binding.adminArticulosToolbar.logoText
        toolbarLogoText.text = "Gestión de Artículos"
    }

    private fun setupNavigationView() {
        binding.navViewAdminArticulos.setNavigationItemSelectedListener(this)
    }

    private fun setupRecyclerView() {
        articleAdapter = AdminArticleAdapter(articlesList, this)
        binding.recyclerViewAdminArticulos.apply {
            layoutManager = LinearLayoutManager(this@AdminArticulosActivity)
            adapter = articleAdapter
        }
    }

    private fun setupFab() {
        binding.fabAddArticle.setOnClickListener {
            showAddEditArticleDialog(null)
        }
    }

    override fun onEditClick(article: Article) {
        showAddEditArticleDialog(article)
    }

    override fun onDeleteClick(article: Article) {
        showDeleteConfirmationDialog(article)
    }

    // --- Lógica de Comunicación con la API ---

    private fun fetchArticles() {
        val token = getAuthToken()
        if (token.isNullOrEmpty()) {
            showToast("No autenticado. Inicia sesión como administrador.")
            redirectToLogin()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val request = Request.Builder()
                    .url(API_ARTICLES_URL)
                    .header("Authorization", "Bearer $token")
                    .get()
                    .build()

                val response = client.newCall(request).execute()

                runOnUiThread {
                    if (response.isSuccessful) {
                        val responseBody = response.body?.string()
                        val jsonResponse = responseBody?.let { JSONObject(it) }
                        val articlesArray = jsonResponse?.optJSONArray("articulos")

                        val fetchedArticles = mutableListOf<Article>()
                        articlesArray?.let {
                            for (i in 0 until it.length()) {
                                val articleJson = it.optJSONObject(i)
                                articleJson?.let { json ->
                                    fetchedArticles.add(Article.fromJson(json))
                                }
                            }
                        }
                        articleAdapter.updateArticles(fetchedArticles)
                        if (fetchedArticles.isEmpty()) {
                            showToast("No hay artículos para mostrar.")
                        }
                    } else if (response.code == 204) {
                        articleAdapter.updateArticles(emptyList())
                        showToast("No hay artículos disponibles.")
                    } else {
                        handleApiError(response.code, response.body?.string())
                    }
                }
            } catch (e: Exception) {
                handleNetworkError(e)
            }
        }
    }

    private fun addArticle(article: Article) {
        val token = getAuthToken()
        if (token.isNullOrEmpty()) {
            showToast("No autenticado. Inicia sesión como administrador.")
            redirectToLogin()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val jsonBody = article.toJsonObject().toString().toRequestBody("application/json; charset=utf-8".toMediaTypeOrNull())
                val request = Request.Builder()
                    .url(API_ARTICLES_URL)
                    .header("Authorization", "Bearer $token")
                    .post(jsonBody)
                    .build()

                val response = client.newCall(request).execute()

                runOnUiThread {
                    if (response.isSuccessful) {
                        val responseBody = response.body?.string()
                        val jsonResponse = responseBody?.let { JSONObject(it) }
                        val newArticleJson = jsonResponse?.optJSONObject("articulo")
                        newArticleJson?.let {
                            val newArticle = Article.fromJson(it)
                            articleAdapter.addArticle(newArticle)
                            showToast("Artículo '${newArticle.nombre}' añadido exitosamente.")
                        }
                    } else {
                        handleApiError(response.code, response.body?.string())
                    }
                }
            } catch (e: Exception) {
                handleNetworkError(e)
            }
        }
    }

    private fun updateArticle(article: Article) {
        val token = getAuthToken()
        if (token.isNullOrEmpty() || article.id.isEmpty()) {
            showToast("Error: No se pudo actualizar el artículo. No autenticado o ID inválido.")
            if (token.isNullOrEmpty()) redirectToLogin()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val jsonBody = article.toJsonObject().toString().toRequestBody("application/json; charset=utf-8".toMediaTypeOrNull())
                val request = Request.Builder()
                    .url("$API_ARTICLES_URL/${article.id}")
                    .header("Authorization", "Bearer $token")
                    .put(jsonBody)
                    .build()

                val response = client.newCall(request).execute()

                runOnUiThread {
                    if (response.isSuccessful) {
                        val responseBody = response.body?.string()
                        val jsonResponse = responseBody?.let { JSONObject(it) }
                        val updatedArticleJson = jsonResponse?.optJSONObject("articulo")
                        updatedArticleJson?.let {
                            val updatedArticle = Article.fromJson(it)
                            articleAdapter.updateArticle(updatedArticle)
                            showToast("Artículo '${updatedArticle.nombre}' actualizado exitosamente.")
                        }
                    } else {
                        handleApiError(response.code, response.body?.string())
                    }
                }
            } catch (e: Exception) {
                handleNetworkError(e)
            }
        }
    }

    private fun deleteArticle(article: Article) {
        val token = getAuthToken()
        if (token.isNullOrEmpty()) {
            showToast("No autenticado. Inicia sesión como administrador.")
            redirectToLogin()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val request = Request.Builder()
                    .url("$API_ARTICLES_URL/${article.id}")
                    .header("Authorization", "Bearer $token")
                    .delete()
                    .build()

                val response = client.newCall(request).execute()

                runOnUiThread {
                    if (response.isSuccessful) {
                        articleAdapter.removeArticle(article)
                        showToast("Artículo '${article.nombre}' eliminado exitosamente.")
                    } else {
                        handleApiError(response.code, response.body?.string())
                    }
                }
            } catch (e: Exception) {
                handleNetworkError(e)
            }
        }
    }

    // --- Funciones Auxiliares ---
    private fun getAuthToken(): String? {
        val sharedPref = getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
        return sharedPref.getString("jwt_token", null)
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun handleApiError(code: Int, errorBody: String?) {
        val errorMessage = try {
            val jsonError = errorBody?.let { JSONObject(it) }
            jsonError?.optString("message", "Error desconocido.")
        } catch (e: Exception) {
            "Error desconocido."
        }
        showToast("Error: $errorMessage (Código: $code)")
        if (code == 401 || code == 403) {
            redirectToLogin()
        }
    }

    private fun handleNetworkError(e: Exception) {
        runOnUiThread {
            showToast("Error de red: ${e.message}")
            e.printStackTrace()
        }
    }

    // --- Diálogos para Añadir/Editar y Confirmar Eliminación ---

    private fun showAddEditArticleDialog(article: Article?) {
        val isEditing = article != null
        val dialogTitle = if (isEditing) "Editar Artículo" else "Añadir Nuevo Artículo"
        val positiveButtonText = if (isEditing) "Guardar Cambios" else "Añadir"

        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_edit_article, null)
        val etNombre = dialogView.findViewById<EditText>(R.id.et_article_name)
        val etArtista = dialogView.findViewById<EditText>(R.id.et_article_artist)
        val etPrecio = dialogView.findViewById<EditText>(R.id.et_article_price)
        val etDescripcion = dialogView.findViewById<EditText>(R.id.et_article_description)
        val etImagenUrl = dialogView.findViewById<EditText>(R.id.et_article_image_url)

        if (isEditing) {
            etNombre.setText(article?.nombre)
            etArtista.setText(article?.artista)
            etPrecio.setText(article?.precio.toString())
            etDescripcion.setText(article?.descripcion)
            etImagenUrl.setText(article?.imagenUrl)
        }

        AlertDialog.Builder(this)
            .setTitle(dialogTitle)
            .setView(dialogView)
            .setPositiveButton(positiveButtonText) { dialog, _ ->
                val nombre = etNombre.text.toString().trim()
                val artista = etArtista.text.toString().trim()
                val precioStr = etPrecio.text.toString().trim()
                val descripcion = etDescripcion.text.toString().trim()
                val imagenUrl = etImagenUrl.text.toString().trim()

                if (nombre.isEmpty() || artista.isEmpty() || precioStr.isEmpty() || descripcion.isEmpty()) {
                    showToast("Todos los campos obligatorios deben ser rellenados.")
                    return@setPositiveButton
                }

                val precio = precioStr.toDoubleOrNull()
                if (precio == null || precio < 0) {
                    showToast("El precio debe ser un número válido y no negativo.")
                    return@setPositiveButton
                }

                val newOrUpdatedArticle = Article(
                    id = article?.id ?: "",
                    nombre = nombre,
                    artista = artista,
                    precio = precio,
                    descripcion = descripcion,
                    imagenUrl = if (imagenUrl.isEmpty()) null else imagenUrl,
                    fechaCreacion = article?.fechaCreacion ?: ""
                )

                if (isEditing) {
                    updateArticle(newOrUpdatedArticle)
                } else {
                    addArticle(newOrUpdatedArticle)
                }
                dialog.dismiss()
            }
            .setNegativeButton("Cancelar") { dialog, _ ->
                dialog.cancel()
            }
            .show()
    }

    private fun showDeleteConfirmationDialog(article: Article) {
        AlertDialog.Builder(this)
            .setTitle("Confirmar Eliminación")
            .setMessage("¿Estás seguro de que quieres eliminar el artículo '${article.nombre}'?")
            .setPositiveButton("Eliminar") { dialog, _ ->
                deleteArticle(article)
                dialog.dismiss()
            }
            .setNegativeButton("Cancelar") { dialog, _ ->
                dialog.cancel()
            }
            .show()
    }

    // --- Lógica de Navegación del Drawer ---

    private fun updateMenuVisibility() {
        val sharedPref = getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
        val token = sharedPref.getString("jwt_token", null)
        val userRole = sharedPref.getString("user_role", "user")

        val navMenu = binding.navViewAdminArticulos.menu
        navMenu.findItem(R.id.nav_iniciar_sesion)?.isVisible = token.isNullOrEmpty()
        navMenu.findItem(R.id.nav_logout)?.isVisible = !token.isNullOrEmpty()
        navMenu.findItem(R.id.nav_registro)?.isVisible = token.isNullOrEmpty()

        val isAdmin = userRole == ADMIN_ROLE
        navMenu.findItem(R.id.nav_articulos)?.isVisible = !isAdmin
        navMenu.findItem(R.id.nav_mis_reservas)?.isVisible = !isAdmin
        navMenu.findItem(R.id.nav_articulos_admin_crud)?.isVisible = isAdmin
        navMenu.findItem(R.id.nav_admin_dashboard)?.isVisible = isAdmin
        navMenu.findItem(R.id.nav_admin_users)?.isVisible = isAdmin
    }

    override fun onNavigationItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.nav_quienes_somos -> {
                val intent = Intent(this, MainActivity::class.java)
                intent.putExtra("show_about_us", true)
                startActivity(intent)
            }
            R.id.nav_articulos -> startActivity(Intent(this, Articulos::class.java))
            R.id.nav_contacto -> startActivity(Intent(this, Contacto::class.java))
            R.id.nav_iniciar_sesion -> startActivity(Intent(this, Login::class.java))
            R.id.nav_registro -> startActivity(Intent(this, Registro::class.java))
            R.id.nav_logout -> performLogout()
            R.id.nav_mis_reservas -> startActivity(Intent(this, ReservacionesActivity::class.java))
            R.id.nav_articulos_admin_crud -> showToast("Ya estás en Gestión de Artículos (Admin)")
            R.id.nav_admin_dashboard -> startActivity(Intent(this, AdminDashboardActivity::class.java))
            R.id.nav_admin_users -> {
                // CORREGIDO: Se inicia la actividad de gestión de usuarios en lugar de mostrar un Toast.
                val intent = Intent(this, AdminUsersActivity::class.java)
                startActivity(intent)
            }
        }
        binding.drawerLayoutAdminArticulos.closeDrawer(GravityCompat.START)
        return true
    }

    private fun performLogout() {
        val sharedPref = getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
        with (sharedPref.edit()) {
            remove("jwt_token")
            remove("user_role")
            apply()
        }
        showToast("Sesión cerrada.")
        redirectToLogin()
    }

    private fun redirectToLogin() {
        val intent = Intent(this, Login::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    override fun onResume() {
        super.onResume()
        fetchArticles()
        updateMenuVisibility()
    }
}
