package com.example.proyecto_artemall

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.proyecto_artemall.databinding.ActivityContactoBinding
import com.google.android.material.navigation.NavigationView

class Contacto : AppCompatActivity(), NavigationView.OnNavigationItemSelectedListener {
    private lateinit var binding: ActivityContactoBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityContactoBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Configure the Toolbar for this activity
        val toolbarMenuButton: ImageButton = binding.contactoToolbar.menuButton
        toolbarMenuButton.setImageResource(R.drawable.ic_menu)
        toolbarMenuButton.setOnClickListener {
            binding.drawerLayoutContacto.openDrawer(GravityCompat.START)
        }

        // Change the "ARTEMALL" logo text in the toolbar to "Contacto"
        val toolbarLogoText: TextView = binding.contactoToolbar.logoText
        toolbarLogoText.text = "Contacto"

        // Configure the listener for the Navigation View
        binding.navViewContacto.setNavigationItemSelectedListener(this)

        // Update menu visibility when the activity is created
        updateMenuVisibility()

        binding.buttonSendMessage.setOnClickListener {
            val name = binding.editTextName.text.toString().trim()
            val message = binding.editTextMessage.text.toString().trim()

            if (name.isNotEmpty() && message.isNotEmpty()) {
                Toast.makeText(this, "Mensaje enviado por $name: $message", Toast.LENGTH_SHORT).show()
                // TODO: Add logic to send message to API or email service
            } else {
                Toast.makeText(this, "Por favor, completa tu nombre y mensaje.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Method to update menu item visibility
    private fun updateMenuVisibility() {
        val sharedPref = getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
        val token = sharedPref.getString("jwt_token", null)

        val navMenu = binding.navViewContacto.menu
        val loginItem = navMenu.findItem(R.id.nav_iniciar_sesion)
        val logoutItem = navMenu.findItem(R.id.nav_logout)
        val articulosItem = navMenu.findItem(R.id.nav_articulos)
        val registroItem = navMenu.findItem(R.id.nav_registro)
        val misReservasItem = navMenu.findItem(R.id.nav_mis_reservas) // Get "Mis Reservas" item

        if (token.isNullOrEmpty()) {
            loginItem?.isVisible = true
            logoutItem?.isVisible = false
            articulosItem?.isVisible = false
            registroItem?.isVisible = true
            misReservasItem?.isVisible = false // Hide "Mis Reservas" if not logged in
        } else {
            loginItem?.isVisible = false
            logoutItem?.isVisible = true
            articulosItem?.isVisible = true
            registroItem?.isVisible = false
            misReservasItem?.isVisible = true // Show "Mis Reservas" if logged in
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
                Toast.makeText(this, "Ya estás en Contacto", Toast.LENGTH_SHORT).show()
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
            R.id.nav_mis_reservas -> { // Handle "Mis Reservas" navigation
                val sharedPref = getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
                val token = sharedPref.getString("jwt_token", null)
                if (token.isNullOrEmpty()) {
                    Toast.makeText(this, "Debes iniciar sesión para ver tus reservas.", Toast.LENGTH_SHORT).show()
                } else {
                    val intent = Intent(this, ReservacionesActivity::class.java)
                    startActivity(intent)
                }
            }
        }
        binding.drawerLayoutContacto.closeDrawer(GravityCompat.START)
        return true
    }

    private fun performLogout() {
        val sharedPref = getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
        with (sharedPref.edit()) {
            remove("jwt_token")
            apply()
        }

        Toast.makeText(this, "Sesión cerrada.", Toast.LENGTH_SHORT).show()

        val intent = Intent(this, Login::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    override fun onBackPressed() {
        if (binding.drawerLayoutContacto.isDrawerOpen(GravityCompat.START)) {
            binding.drawerLayoutContacto.closeDrawer(GravityCompat.START)
        } else {
            super.onBackPressed()
        }
    }

    override fun onResume() {
        super.onResume()
        updateMenuVisibility()
    }
}