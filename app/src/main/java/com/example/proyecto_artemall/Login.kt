package com.example.proyecto_artemall

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.proyecto_artemall.databinding.ActivityLoginBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

class Login : AppCompatActivity() {
    private lateinit var binding: ActivityLoginBinding
    private val client = OkHttpClient()
    private val API_LOGIN_URL = "http://10.0.2.2:3000/galeria/usuario/login"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val toolbarMenuButton: ImageButton = binding.loginToolbar.menuButton
        toolbarMenuButton.setImageResource(R.drawable.ic_arrow_back)
        toolbarMenuButton.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        val toolbarLogoText: TextView = binding.loginToolbar.logoText
        toolbarLogoText.text = "Iniciar Sesión"

        binding.btnLogin.setOnClickListener {
            val correo = binding.etUsername.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()

            if (correo.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Por favor, ingresa tu correo y contraseña", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val jsonBody = JSONObject().apply {
                put("correo", correo)
                put("contraseña", password)
            }

            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val requestBody = jsonBody.toString().toRequestBody("application/json; charset=utf-8".toMediaTypeOrNull())
                    val request = Request.Builder()
                        .url(API_LOGIN_URL)
                        .post(requestBody)
                        .build()

                    val response = client.newCall(request).execute()

                    runOnUiThread {
                        if (response.isSuccessful) {
                            val responseBody = response.body?.string()
                            val jsonResponse = responseBody?.let { JSONObject(it) }
                            val message = jsonResponse?.optString("message", "Login exitoso.")
                            val token = jsonResponse?.optString("token")

                            // OBTENER EL OBJETO DE USUARIO DE LA CLAVE "registro"
                            val userObject = jsonResponse?.optJSONObject("registro")
                            // OBTENER EL ROL Y EL ID DEL OBJETO DE USUARIO
                            val userRole = userObject?.optString("rol", "usuario") // Valor por defecto 'usuario'
                            val userId = userObject?.optString("_id")

                            if (!token.isNullOrEmpty() && userRole != null) {
                                // Guardar el token, el rol y el ID del usuario en SharedPreferences
                                val sharedPref = getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
                                with (sharedPref.edit()) {
                                    putString("jwt_token", token)
                                    putString("user_role", userRole)
                                    putString("user_id", userId)
                                    apply()
                                }
                                Toast.makeText(this@Login, message, Toast.LENGTH_LONG).show()

                                // LÓGICA DE REDIRECCIÓN CORREGIDA:
                                // Ambos roles son redirigidos a MainActivity.
                                // MainActivity se encargará de mostrar el menú correcto.
                                val intent = Intent(this@Login, MainActivity::class.java)
                                startActivity(intent)
                                finish()
                            } else {
                                Toast.makeText(this@Login, "Login exitoso, pero no se recibió token o rol.", Toast.LENGTH_LONG).show()
                            }
                        } else {
                            val errorBody = response.body?.string()
                            val jsonError = errorBody?.let { JSONObject(it) }
                            val errorMessage = jsonError?.optString("message", "Credenciales inválidas o error desconocido.")
                            Toast.makeText(this@Login, "Error: $errorMessage (Código: ${response.code})", Toast.LENGTH_LONG).show()
                        }
                    }
                } catch (e: Exception) {
                    runOnUiThread {
                        Toast.makeText(this@Login, "Error de red: ${e.message}", Toast.LENGTH_LONG).show()
                        e.printStackTrace()
                    }
                }
            }
        }

        binding.tvRegister.setOnClickListener {
            val intent = Intent(this@Login, Registro::class.java)
            startActivity(intent)
        }
    }
}