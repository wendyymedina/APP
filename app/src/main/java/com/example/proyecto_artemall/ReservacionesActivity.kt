package com.example.proyecto_artemall

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.View
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import com.example.proyecto_artemall.databinding.ActivityReservacionesBinding
import com.google.android.material.navigation.NavigationView
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.util.Locale

class ReservacionesActivity : AppCompatActivity(), NavigationView.OnNavigationItemSelectedListener {
    private lateinit var binding: ActivityReservacionesBinding
    private val client = OkHttpClient() // OkHttp client for network requests
    // Las URL de las API son las mismas.
    private val API_GET_RESERVAS_URL = "http://10.0.2.2:3000/galeria/usuario/reservas"
    private val API_CLEAR_RESERVAS_URL = "http://10.0.2.2:3000/galeria/usuario/reservas"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReservacionesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Configuración del Toolbar
        val toolbarMenuButton: ImageButton = binding.reservacionesToolbar.menuButton
        toolbarMenuButton.setImageResource(R.drawable.ic_menu)
        toolbarMenuButton.setOnClickListener {
            binding.drawerLayoutReservaciones.openDrawer(GravityCompat.START)
        }

        val toolbarLogoText: TextView = binding.reservacionesToolbar.logoText
        toolbarLogoText.text = "Mis Reservas"

        // Configuración del NavigationView
        binding.navViewReservaciones.setNavigationItemSelectedListener(this)
        updateMenuVisibility()

        // Cargar las reservas al iniciar la actividad
        fetchUserReservations()

        // Configuración de los botones de pago
        binding.btnPayPaypal.setOnClickListener {
            showPayPalPaymentDialog()
        }

        binding.btnPayCard.setOnClickListener {
            showCardPaymentDialog()
        }
    }

    // Corregida: Manejo mejorado de la respuesta de la API
    private fun fetchUserReservations() {
        val sharedPref = getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
        val token = sharedPref.getString("jwt_token", null)

        if (token.isNullOrEmpty()) {
            Toast.makeText(this, "Debes iniciar sesión para ver tus reservas.", Toast.LENGTH_SHORT).show()
            val intent = Intent(this, Login::class.java)
            startActivity(intent)
            finish()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val request = Request.Builder()
                    .url(API_GET_RESERVAS_URL)
                    .header("Authorization", "Bearer $token")
                    .get()
                    .build()

                val response = client.newCall(request).execute()

                runOnUiThread {
                    when (response.code) {
                        // Respuesta exitosa (ej. 200 OK)
                        in 200..299 -> {
                            val responseBody = response.body?.string()
                            if (!responseBody.isNullOrEmpty()) {
                                try {
                                    val jsonResponse = JSONObject(responseBody)
                                    val reservasArray = jsonResponse.optJSONArray("reservas")
                                    val finalReservasArray = reservasArray ?: JSONArray()
                                    displayReservations(finalReservasArray)
                                } catch (e: Exception) {
                                    // Manejo de error si el JSON es inválido
                                    Toast.makeText(this@ReservacionesActivity, "Error al procesar los datos de la API.", Toast.LENGTH_LONG).show()
                                    e.printStackTrace()
                                    displayReservations(JSONArray())
                                }
                            } else {
                                // Cuerpo de respuesta exitoso pero vacío (ej. 204 No Content)
                                Toast.makeText(this@ReservacionesActivity, "No tienes reservas aún.", Toast.LENGTH_LONG).show()
                                displayReservations(JSONArray())
                            }
                        }
                        // La ruta de la API no existe
                        404 -> {
                            Toast.makeText(this@ReservacionesActivity, "La funcionalidad de reservas no está disponible.", Toast.LENGTH_LONG).show()
                            displayReservations(JSONArray())
                        }
                        // Problema de autenticación
                        401 -> {
                            Toast.makeText(this@ReservacionesActivity, "Sesión expirada. Por favor, inicia sesión de nuevo.", Toast.LENGTH_LONG).show()
                            performLogout()
                        }
                        // Otros errores de la API
                        else -> {
                            val errorBody = response.body?.string()
                            val jsonError = if (!errorBody.isNullOrEmpty()) JSONObject(errorBody) else null
                            val errorMessage = jsonError?.optString("message", "Error desconocido al obtener reservas.")
                            Toast.makeText(this@ReservacionesActivity, "Error: $errorMessage (Código: ${response.code})", Toast.LENGTH_LONG).show()
                            displayReservations(JSONArray())
                        }
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this@ReservacionesActivity, "Error de red: No se pudo conectar con el servidor.", Toast.LENGTH_LONG).show()
                    e.printStackTrace()
                    displayReservations(JSONArray())
                }
            }
        }
    }

    // Lógica para mostrar las reservas (sin cambios, ya era correcta)
    private fun displayReservations(reservasArray: JSONArray?) {
        val container = binding.reservasListContainer
        container.removeAllViews()

        var total = 0.0
        val formatter = NumberFormat.getCurrencyInstance(Locale("es", "MX"))

        if (reservasArray != null && reservasArray.length() > 0) {
            binding.tvTotalReservas.visibility = View.VISIBLE
            binding.btnPayPaypal.visibility = View.VISIBLE
            binding.btnPayCard.visibility = View.VISIBLE

            for (i in 0 until reservasArray.length()) {
                val reserva = reservasArray.getJSONObject(i)
                val nombreObra = reserva.optString("nombreObra", "Obra Desconocida")
                val precio = reserva.optDouble("precio", 0.0)

                total += precio

                val reservaTextView = TextView(this).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply {
                        topMargin = resources.getDimensionPixelSize(R.dimen.small_margin)
                    }
                    text = "${nombreObra}: ${formatter.format(precio)}"
                    textSize = 16f
                    setTextColor(resources.getColor(android.R.color.black, theme))
                }
                container.addView(reservaTextView)
            }
            binding.tvTotalReservas.text = "Total: ${formatter.format(total)}"
        } else {
            binding.tvTotalReservas.visibility = View.GONE
            binding.btnPayPaypal.visibility = View.GONE
            binding.btnPayCard.visibility = View.GONE

            val noReservasTextView = TextView(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                text = "No tienes obras reservadas. ¡Explora el arte y haz una reserva!"
                textSize = 16f
                setTextColor(resources.getColor(android.R.color.black, theme))
                gravity = View.TEXT_ALIGNMENT_CENTER
                setPadding(0, 50, 0, 50)
            }
            container.addView(noReservasTextView)
        }
    }

    // Funciones para diálogos de pago (sin cambios)
    private fun showPayPalPaymentDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_paypal_payment, null)
        val etPaypalEmail = dialogView.findViewById<TextInputEditText>(R.id.et_paypal_email)
        val etPaypalPassword = dialogView.findViewById<TextInputEditText>(R.id.et_paypal_password)
        val btnConfirmPayment = dialogView.findViewById<android.widget.Button>(R.id.btn_confirm_paypal_payment)

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        btnConfirmPayment.setOnClickListener {
            val email = etPaypalEmail.text.toString().trim()
            val password = etPaypalPassword.text.toString().trim()

            if (email.isNotEmpty() && password.isNotEmpty()) {
                Toast.makeText(this, "Procesando pago con PayPal para: $email", Toast.LENGTH_LONG).show()
                dialog.dismiss()
                clearUserReservations()
            } else {
                Toast.makeText(this, "Por favor, ingresa tu correo y contraseña de PayPal.", Toast.LENGTH_SHORT).show()
            }
        }
        dialog.show()
    }

    private fun showCardPaymentDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_card_payment, null)
        val etCardNumber = dialogView.findViewById<TextInputEditText>(R.id.et_card_number)
        val etCardHolderName = dialogView.findViewById<TextInputEditText>(R.id.et_card_holder_name)
        val etExpiryDate = dialogView.findViewById<TextInputEditText>(R.id.et_expiry_date)
        val etCvv = dialogView.findViewById<TextInputEditText>(R.id.et_cvv)
        val btnConfirmPayment = dialogView.findViewById<android.widget.Button>(R.id.btn_confirm_card_payment)

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        btnConfirmPayment.setOnClickListener {
            val cardNumber = etCardNumber.text.toString().trim()
            val cardHolderName = etCardHolderName.text.toString().trim()
            val expiryDate = etExpiryDate.text.toString().trim()
            val cvv = etCvv.text.toString().trim()

            if (cardNumber.isNotEmpty() && cardHolderName.isNotEmpty() && expiryDate.isNotEmpty() && cvv.isNotEmpty()) {
                Toast.makeText(this, "Procesando pago con tarjeta: $cardHolderName", Toast.LENGTH_LONG).show()
                dialog.dismiss()
                clearUserReservations()
            } else {
                Toast.makeText(this, "Por favor, completa todos los detalles de la tarjeta.", Toast.LENGTH_SHORT).show()
            }
        }
        dialog.show()
    }

    // Lógica para borrar las reservas (sin cambios)
    private fun clearUserReservations() {
        val sharedPref = getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
        val token = sharedPref.getString("jwt_token", null)

        if (token.isNullOrEmpty()) {
            Toast.makeText(this, "No estás logueado. No se pueden borrar las reservas.", Toast.LENGTH_SHORT).show()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val request = Request.Builder()
                    .url(API_CLEAR_RESERVAS_URL)
                    .header("Authorization", "Bearer $token")
                    .delete()
                    .build()

                val response = client.newCall(request).execute()

                runOnUiThread {
                    if (response.isSuccessful) {
                        Toast.makeText(this@ReservacionesActivity, "Pago exitoso. Reservas borradas.", Toast.LENGTH_LONG).show()
                        fetchUserReservations()
                    } else {
                        val errorBody = response.body?.string()
                        val jsonError = errorBody?.let { JSONObject(it) }
                        val errorMessage = jsonError?.optString("message", "Error desconocido al borrar reservas.")
                        Toast.makeText(this@ReservacionesActivity, "Error al borrar reservas: $errorMessage (Código: ${response.code})", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this@ReservacionesActivity, "Error de red al borrar reservas: ${e.message}", Toast.LENGTH_LONG).show()
                    e.printStackTrace()
                }
            }
        }
    }

    // Funciones del menú y navegación (sin cambios)
    private fun updateMenuVisibility() {
        val sharedPref = getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
        val token = sharedPref.getString("jwt_token", null)

        val navMenu = binding.navViewReservaciones.menu
        val loginItem = navMenu.findItem(R.id.nav_iniciar_sesion)
        val logoutItem = navMenu.findItem(R.id.nav_logout)
        val articulosItem = navMenu.findItem(R.id.nav_articulos)
        val registroItem = navMenu.findItem(R.id.nav_registro)
        val reservasItem = navMenu.findItem(R.id.nav_mis_reservas)

        if (token.isNullOrEmpty()) {
            loginItem?.isVisible = true
            logoutItem?.isVisible = false
            articulosItem?.isVisible = false
            registroItem?.isVisible = true
            reservasItem?.isVisible = false
        } else {
            loginItem?.isVisible = false
            logoutItem?.isVisible = true
            articulosItem?.isVisible = true
            registroItem?.isVisible = false
            reservasItem?.isVisible = true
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
                Toast.makeText(this, "Ya estás en Mis Reservas", Toast.LENGTH_SHORT).show()
            }
        }
        binding.drawerLayoutReservaciones.closeDrawer(GravityCompat.START)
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
        if (binding.drawerLayoutReservaciones.isDrawerOpen(GravityCompat.START)) {
            binding.drawerLayoutReservaciones.closeDrawer(GravityCompat.START)
        } else {
            super.onBackPressed()
        }
    }

    override fun onResume() {
        super.onResume()
        updateMenuVisibility()
        fetchUserReservations()
    }
}