package com.example.proyecto_artemall

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.ImageButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import com.example.proyecto_artemall.databinding.ActivityMainBinding
import com.google.android.material.navigation.NavigationView
import androidx.appcompat.app.AlertDialog

class MainActivity : AppCompatActivity(), NavigationView.OnNavigationItemSelectedListener {

    private lateinit var binding: ActivityMainBinding

    // Constante para el rol de administrador
    private val ADMIN_ROLE = "admin"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val menuButton: ImageButton = binding.mainToolbar.menuButton
        menuButton.setOnClickListener {
            binding.drawerLayout.openDrawer(GravityCompat.START)
        }

        // Se carga el menú según el rol de usuario
        val sharedPref = getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
        val userRole = sharedPref.getString("user_role", "user")

        val navMenu: Menu = binding.navView.menu
        navMenu.clear()

        if (userRole == ADMIN_ROLE) {
            binding.navView.inflateMenu(R.menu.admin_drawer_menu)
        } else {
            binding.navView.inflateMenu(R.menu.drawer_menu)
        }

        binding.navView.setNavigationItemSelectedListener(this)

        checkLoginStatus()

        if (intent.getBooleanExtra("show_about_us", false)) {
            showAboutUsDialog()
        }

        updateMenuVisibility()
    }

    private fun updateMenuVisibility() {
        val sharedPref = getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
        val token = sharedPref.getString("jwt_token", null)
        val userRole = sharedPref.getString("user_role", "user")

        val navMenu = binding.navView.menu
        val loginItem = navMenu.findItem(R.id.nav_iniciar_sesion)
        val logoutItem = navMenu.findItem(R.id.nav_logout)
        val articulosClientItem = navMenu.findItem(R.id.nav_articulos)
        val registroItem = navMenu.findItem(R.id.nav_registro)
        val misReservasItem = navMenu.findItem(R.id.nav_mis_reservas)
        val contactoItem = navMenu.findItem(R.id.nav_contacto) // Asegurarse de que el item de contacto también se maneje

        val adminCrudArticulosItem = navMenu.findItem(R.id.nav_articulos_admin_crud)
        val adminDashboardItem = navMenu.findItem(R.id.nav_admin_dashboard)
        val adminUsersItem = navMenu.findItem(R.id.nav_admin_users)

        if (token.isNullOrEmpty()) {
            loginItem?.isVisible = true
            logoutItem?.isVisible = false
            articulosClientItem?.isVisible = false
            registroItem?.isVisible = true
            misReservasItem?.isVisible = false
            contactoItem?.isVisible = false

            adminCrudArticulosItem?.isVisible = false
            adminDashboardItem?.isVisible = false
            adminUsersItem?.isVisible = false
        } else {
            loginItem?.isVisible = false
            logoutItem?.isVisible = true
            registroItem?.isVisible = false

            if (userRole == ADMIN_ROLE) {
                adminCrudArticulosItem?.isVisible = true
                adminDashboardItem?.isVisible = true
                adminUsersItem?.isVisible = true

                // Asegurarse de que los ítems de usuario normal estén ocultos para el admin
                articulosClientItem?.isVisible = false
                misReservasItem?.isVisible = false
                contactoItem?.isVisible = false
            } else {
                articulosClientItem?.isVisible = true
                misReservasItem?.isVisible = true
                contactoItem?.isVisible = true // Mostrar el item de contacto para el usuario normal

                adminCrudArticulosItem?.isVisible = false
                adminDashboardItem?.isVisible = false
                adminUsersItem?.isVisible = false
            }
        }
    }

    private fun checkLoginStatus() {
        val sharedPref = getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
        val token = sharedPref.getString("jwt_token", null)

        if (token.isNullOrEmpty()) {
            val intent = Intent(this, Login::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }

    override fun onNavigationItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.nav_quienes_somos -> {
                showAboutUsDialog()
            }
            R.id.nav_articulos -> {
                val sharedPref = getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
                val token = sharedPref.getString("jwt_token", null)
                if (token.isNullOrEmpty()) {
                    Toast.makeText(this, "Debes iniciar sesión para acceder a los artículos.", Toast.LENGTH_SHORT).show()
                } else {
                    val intent = Intent(this, Articulos::class.java)
                    startActivity(intent)
                }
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
                val sharedPref = getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
                val token = sharedPref.getString("jwt_token", null)
                if (token.isNullOrEmpty()) {
                    Toast.makeText(this, "Debes iniciar sesión para ver tus reservas.", Toast.LENGTH_SHORT).show()
                } else {
                    val intent = Intent(this, ReservacionesActivity::class.java)
                    startActivity(intent)
                }
            }
            // Lógica para ítems de admin sin mensajes de "próximamente"
            R.id.nav_articulos_admin_crud -> {
                val intent = Intent(this, AdminArticulosActivity::class.java)
                startActivity(intent)
            }
            R.id.nav_admin_dashboard -> {
                val intent = Intent(this, AdminDashboardActivity::class.java)
                startActivity(intent)
            }
            R.id.nav_admin_users -> {
                val intent = Intent(this, AdminUsersActivity::class.java)
                startActivity(intent)
            }
        }
        binding.drawerLayout.closeDrawer(GravityCompat.START)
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

    private fun showAboutUsDialog() {
        AlertDialog.Builder(this)
            .setTitle("¿Quiénes Somos?")
            .setMessage("Somos ARTEMALL, tu destino favorito para explorar, descubrir y adquirir obras de arte únicas. Nos dedicamos a conectar a artistas emergentes y establecidos con amantes del arte, ofreciendo una plataforma diversa y accesible para todos. ¡Nuestra pasión es el arte, y queremos compartirla contigo!")
            .setPositiveButton("Cerrar") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    override fun onBackPressed() {
        if (binding.drawerLayout.isDrawerOpen(GravityCompat.START)) {
            binding.drawerLayout.closeDrawer(GravityCompat.START)
        } else {
            super.onBackPressed()
        }
    }

    override fun onResume() {
        super.onResume()
        updateMenuVisibility()
    }
}
