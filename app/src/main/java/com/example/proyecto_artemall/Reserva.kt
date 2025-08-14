package com.example.proyecto_artemall.models

import org.json.JSONObject

// Clase de datos para representar una reserva de obra.
data class Reserva(
    val nombreObra: String = "",
    val precio: Double = 0.0,
    val fechaReserva: String = "" // La fecha se representa como String en formato ISO 8601
) {
    companion object {
        fun fromJson(jsonObject: JSONObject): Reserva {
            return Reserva(
                nombreObra = jsonObject.optString("nombreObra", ""),
                // Usamos optDouble para obtener el precio de forma segura.
                precio = jsonObject.optDouble("precio", 0.0),
                fechaReserva = jsonObject.optString("fechaReserva", "")
            )
        }
    }
}