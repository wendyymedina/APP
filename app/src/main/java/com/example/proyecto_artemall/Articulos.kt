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
import com.example.proyecto_artemall.databinding.ActivityArticulosBinding
import com.google.android.material.navigation.NavigationView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

class Articulos : AppCompatActivity(), NavigationView.OnNavigationItemSelectedListener {
    private lateinit var binding: ActivityArticulosBinding
    private val client = OkHttpClient() // OkHttp client for network requests
    private val API_RESERVAS_URL = "http://10.0.2.2:3000/galeria/usuario/reservas" // API endpoint for reservations

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityArticulosBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Configure the Toolbar for this activity
        val toolbarMenuButton: ImageButton = binding.articulosToolbar.menuButton
        toolbarMenuButton.setImageResource(R.drawable.ic_menu) // Set menu icon for drawer
        toolbarMenuButton.setOnClickListener {
            binding.drawerLayoutArticulos.openDrawer(GravityCompat.START) // Open the drawer
        }

        // Change the "ARTEMALL" logo text in the toolbar to "Artículos"
        val toolbarLogoText: TextView = binding.articulosToolbar.logoText
        toolbarLogoText.text = "Artículos"

        // Configure the listener for the Navigation View
        binding.navViewArticulos.setNavigationItemSelectedListener(this)

        // Update menu visibility when the activity is created
        updateMenuVisibility()

        // Configure "Comprar" buttons to send reservation to API
        setupReservationButtons()
    }

    private fun setupReservationButtons() {
        // Helper function to handle a reservation
        fun handleReservation(nombreObra: String, precio: Double) {
            val sharedPref = getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
            val token = sharedPref.getString("jwt_token", null)

            if (token.isNullOrEmpty()) {
                Toast.makeText(this, "Debes iniciar sesión para realizar una reserva.", Toast.LENGTH_SHORT).show()
                val intent = Intent(this, Login::class.java)
                startActivity(intent)
                return
            }

            val jsonBody = JSONObject().apply {
                put("nombreObra", nombreObra)
                put("precio", precio)
            }

            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val requestBody = jsonBody.toString().toRequestBody("application/json; charset=utf-8".toMediaTypeOrNull())
                    val request = Request.Builder()
                        .url(API_RESERVAS_URL)
                        .post(requestBody)
                        .header("Authorization", "Bearer $token") // Add JWT token for authentication
                        .build()

                    val response = client.newCall(request).execute()

                    runOnUiThread {
                        if (response.isSuccessful) {
                            val responseBody = response.body?.string()
                            val jsonResponse = responseBody?.let { JSONObject(it) }
                            val message = jsonResponse?.optString("message", "Reserva realizada exitosamente.")
                            Toast.makeText(this@Articulos, message, Toast.LENGTH_LONG).show()
                            // Optionally, you could redirect to a "My Reservations" screen here
                        } else {
                            val errorBody = response.body?.string()
                            val jsonError = errorBody?.let { JSONObject(it) }
                            val errorMessage = jsonError?.optString("message", "Error desconocido al realizar la reserva.")
                            Toast.makeText(this@Articulos, "Error: $errorMessage (Código: ${response.code})", Toast.LENGTH_LONG).show()
                        }
                    }
                } catch (e: Exception) {
                    runOnUiThread {
                        Toast.makeText(this@Articulos, "Error de red al realizar la reserva: ${e.message}", Toast.LENGTH_LONG).show()
                        e.printStackTrace()
                    }
                }
            }
        }

        // Assign click listeners to each "Comprar" button
        binding.btnReservarVasarely.setOnClickListener {
            handleReservation("Victor Vasarely", 12200.0)
        }
        binding.btnPiccasso.setOnClickListener {
            handleReservation("Jackson Pollock", 50900.0)
        }
        binding.btnReservarVangoth.setOnClickListener {
            handleReservation("VANGOTH", 34900.0)
        }
        binding.btnReservarIndependiente.setOnClickListener {
            handleReservation("Artista Independiente", 100900.0)
        }
        binding.btnReservarVanpersie.setOnClickListener {
            handleReservation("PIERO VANPERSIE", 70000.0)
        }
        binding.btnReservarTakashi.setOnClickListener {
            handleReservation("HIDEO TAKASHI", 90000.0)
        }
    }

    // Method to update menu item visibility
    private fun updateMenuVisibility() {
        val sharedPref = getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
        val token = sharedPref.getString("jwt_token", null)

        val navMenu = binding.navViewArticulos.menu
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
                Toast.makeText(this, "Ya estás en Artículos", Toast.LENGTH_SHORT).show()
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
        binding.drawerLayoutArticulos.closeDrawer(GravityCompat.START)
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
        if (binding.drawerLayoutArticulos.isDrawerOpen(GravityCompat.START)) {
            binding.drawerLayoutArticulos.closeDrawer(GravityCompat.START)
        } else {
            super.onBackPressed()
        }
    }

    override fun onResume() {
        super.onResume()
        updateMenuVisibility()
    }
}