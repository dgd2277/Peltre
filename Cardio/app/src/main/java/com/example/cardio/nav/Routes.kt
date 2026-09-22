package com.example.cardio.nav

object Routes {
    const val HOME = "home"

    // Patrón (route) que se registra en el grafo
    const val SESSION = "session/{type}"

    // Ruta concreta a la que navegas
    fun sessionOf(type: String) = "session/$type"
}
