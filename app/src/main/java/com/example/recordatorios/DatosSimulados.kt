package com.example.recordatorios

import androidx.compose.ui.graphics.Color

object DatosSimulados {
    private val trabajo = Categoria(1, "Trabajo")
    private val salud = Categoria(2, "Salud")
    private val hogar = Categoria(3, "Hogar")
    private val estudio = Categoria(4, "Estudio")

    // Set: evita categorías repetidas (el duplicado se descarta)
    val categorias: Set<Categoria> = setOf(trabajo, salud, hogar, estudio, trabajo)

    // Map: asocia cada categoría con un color
    val colorPorCategoria: Map<Categoria, Color> = mapOf(
        trabajo to Color(0xFF1565C0),
        salud to Color(0xFF2E7D32),
        hogar to Color(0xFFEF6C00),
        estudio to Color(0xFF6A1B9A)
    )

    // List: recordatorios simulados (solo los válidos)
    val recordatorios: List<Recordatorio> = listOf(
        Recordatorio(
            1, "Entregar informe mensual", trabajo, Prioridad.ALTA,
            EstadoRecordatorio.EnProgreso(60), "Falta la sección de resultados", "2026-11-10"
        ),
        Recordatorio(2, "Control médico anual", salud, Prioridad.MEDIA, fechaLimite = "2026-11-20"),
        Recordatorio(
            3, "Pagar cuenta de gas", hogar, Prioridad.ALTA,
            EstadoRecordatorio.Completado("2026-11-03")
        ),
        Recordatorio(4, "Estudiar módulo de Kotlin", estudio, Prioridad.BAJA),
        Recordatorio(5, "Reunión con el equipo", trabajo, Prioridad.MEDIA, EstadoRecordatorio.Cancelado),
        Recordatorio(6, "Comprar medicamentos", salud, Prioridad.ALTA)
    ).filter { validar(it) is ResultadoValidacion.Valido }

    // Filtros
    fun porPrioridad(p: Prioridad): List<Recordatorio> =
        recordatorios.filter { it.prioridad == p }

    fun pendientes(): List<Recordatorio> =
        recordatorios.filter { it.estado is EstadoRecordatorio.Pendiente }

    // Agrupación por categoría
    fun agrupadosPorCategoria(): Map<Categoria, List<Recordatorio>> =
        recordatorios.groupBy { it.categoria }
}