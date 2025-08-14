package com.example.proyecto_artemall

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import com.example.proyecto_artemall.databinding.ActivityAdminDashboardBinding
import com.google.android.material.navigation.NavigationView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException

class AdminDashboardActivity : AppCompatActivity(), NavigationView.OnNavigationItemSelectedListener {

    private lateinit var binding: ActivityAdminDashboardBinding
    private val client = OkHttpClient()
    private val API_BASE_URL = "http://10.0.2.2:3000/galeria/usuario"
    private val ADMIN_ROLE = "admin"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val toolbarMenuButton: ImageButton = binding.adminDashboardToolbar.menuButton
        toolbarMenuButton.setImageResource(R.drawable.ic_menu)
        toolbarMenuButton.setOnClickListener {
            binding.drawerLayoutAdminDashboard.openDrawer(GravityCompat.START)
        }

        val toolbarLogoText: TextView = binding.adminDashboardToolbar.logoText
        toolbarLogoText.text = "Dashboard Admin"

        binding.navViewAdminDashboard.setNavigationItemSelectedListener(this)

        fetchDashboardStats()
        updateMenuVisibility()
    }

    private fun fetchDashboardStats() {
        val sharedPref = getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
        val token = sharedPref.getString("jwt_token", null)

        if (token.isNullOrEmpty()) {
            Toast.makeText(this, "No autenticado. Inicia sesión como administrador.", Toast.LENGTH_LONG).show()
            val intent = Intent(this, Login::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
            return
        }

        val statsUrl = "$API_BASE_URL/stats"

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val request = Request.Builder()
                    .url(statsUrl)
                    .header("Authorization", "Bearer $token")
                    .get()
                    .build()

                val response = client.newCall(request).execute()

                runOnUiThread {
                    if (response.isSuccessful) {
                        val responseBody = response.body?.string()
                        val jsonResponse = responseBody?.let { JSONObject(it) }
                        val totalUsers = jsonResponse?.optInt("totalUsers", 0)
                        val totalArtists = jsonResponse?.optInt("totalArtists", 0)

                        binding.tvTotalUsers.text = totalUsers.toString()
                        binding.tvTotalArtists.text = totalArtists.toString()

                    } else {
                        val errorBody = response.body?.string()
                        val jsonError = errorBody?.let { JSONObject(it) }
                        val errorMessage = jsonError?.optString("message", "Error al obtener estadísticas.")
                        Toast.makeText(this@AdminDashboardActivity, "Error: $errorMessage (Código: ${response.code})", Toast.LENGTH_LONG).show()
                        if (response.code == 401 || response.code == 403) {
                            redirectToLogin()
                        }
                    }
                }
            } catch (e: IOException) {
                runOnUiThread {
                    Toast.makeText(this@AdminDashboardActivity, "Error de red: ${e.message}", Toast.LENGTH_LONG).show()
                    e.printStackTrace()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this@AdminDashboardActivity, "Error inesperado al obtener estadísticas: ${e.message}", Toast.LENGTH_LONG).show()
                    e.printStackTrace()
                }
            }
        }
    }

    private fun updateMenuVisibility() {
        val sharedPref = getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
        val token = sharedPref.getString("jwt_token", null)
        val userRole = sharedPref.getString("user_role", "user")

        val navMenu = binding.navViewAdminDashboard.menu
        val loginItem = navMenu.findItem(R.id.nav_iniciar_sesion)
        val logoutItem = navMenu.findItem(R.id.nav_logout)
        val articulosClientItem = navMenu.findItem(R.id.nav_articulos)
        val registroItem = navMenu.findItem(R.id.nav_registro)
        val misReservasItem = navMenu.findItem(R.id.nav_mis_reservas)

        val adminCrudArticulosItem = navMenu.findItem(R.id.nav_articulos_admin_crud)
        val adminDashboardItem = navMenu.findItem(R.id.nav_admin_dashboard)
        val adminUsersItem = navMenu.findItem(R.id.nav_admin_users)

        if (token.isNullOrEmpty()) {
            loginItem?.isVisible = true
            logoutItem?.isVisible = false
            articulosClientItem?.isVisible = false
            registroItem?.isVisible = true
            misReservasItem?.isVisible = false
            adminCrudArticulosItem?.isVisible = false
            adminDashboardItem?.isVisible = false
            adminUsersItem?.isVisible = false
        } else {
            loginItem?.isVisible = false
            logoutItem?.isVisible = true
            registroItem?.isVisible = false

            if (userRole == ADMIN_ROLE) {
                articulosClientItem?.isVisible = false
                misReservasItem?.isVisible = false
                adminCrudArticulosItem?.isVisible = true
                adminDashboardItem?.isVisible = true
                adminUsersItem?.isVisible = true
            } else {
                articulosClientItem?.isVisible = true
                misReservasItem?.isVisible = true
                adminCrudArticulosItem?.isVisible = false
                adminDashboardItem?.isVisible = false
                adminUsersItem?.isVisible = false
            }
        }
    }

    override fun onNavigationItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.nav_quienes_somos -> {
                val intent = Intent(this, MainActivity::class.java)
                intent.putExtra("show_about_us", true)
                startActivity(intent)
            }
            R.id.nav_articulos -> {
                val intent = Intent(this, Articulos::class.java)
                startActivity(intent)
            }
            R.id.nav_contacto -> {
                val intent = Intent(this, Contacto::class.java)
                startActivity(intent)
            }
            R.id.nav_iniciar_sesion -> {
                val intent = Intent(this, Login::class.java)
                startActivity(intent)
            }
            R.id.nav_registro -> {
                val intent = Intent(this, Registro::class.java)
                startActivity(intent)
            }
            R.id.nav_logout -> {
                performLogout()
            }
            R.id.nav_mis_reservas -> {
                val intent = Intent(this, ReservacionesActivity::class.java)
                startActivity(intent)
            }
            R.id.nav_articulos_admin_crud -> {
                val intent = Intent(this, AdminArticulosActivity::class.java)
                startActivity(intent)
            }
            R.id.nav_admin_dashboard -> {
                Toast.makeText(this, "Ya estás en Dashboard de Admin", Toast.LENGTH_SHORT).show()
                fetchDashboardStats()
            }
            R.id.nav_admin_users -> {
                // CORREGIDO: Se inicia la actividad de gestión de usuarios en lugar de mostrar un Toast.
                val intent = Intent(this, AdminUsersActivity::class.java)
                startActivity(intent)
            }
        }
        binding.drawerLayoutAdminDashboard.closeDrawer(GravityCompat.START)
        return true
    }

    private fun performLogout() {
        val sharedPref = getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
        with (sharedPref.edit()) {
            remove("jwt_token")
            remove("user_role")
            apply()
        }
        Toast.makeText(this, "Sesión cerrada.", Toast.LENGTH_SHORT).show()
        val intent = Intent(this, Login::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    private fun redirectToLogin() {
        val intent = Intent(this, Login::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    override fun onBackPressed() {
        if (binding.drawerLayoutAdminDashboard.isDrawerOpen(GravityCompat.START)) {
            binding.drawerLayoutAdminDashboard.closeDrawer(GravityCompat.START)
        } else {
            super.onBackPressed()
        }
    }

    override fun onResume() {
        super.onResume()
        fetchDashboardStats()
        updateMenuVisibility()
    }
}