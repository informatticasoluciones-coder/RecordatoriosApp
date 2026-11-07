package com.example.recordatorios

enum class Prioridad(val etiqueta: String) {
    BAJA("Baja"), MEDIA("Media"), ALTA("Alta")
}

data class Categoria(val id: Int, val nombre: String)

sealed class EstadoRecordatorio {
    data object Pendiente : EstadoRecordatorio()
    data class EnProgreso(val avance: Int) : EstadoRecordatorio()
    data class Completado(val fechaCompletado: String) : EstadoRecordatorio()
    data object Cancelado : EstadoRecordatorio()
}

data class Recordatorio(
    val id: Int,
    val titulo: String,
    val categoria: Categoria,
    val prioridad: Prioridad,
    val estado: EstadoRecordatorio = EstadoRecordatorio.Pendiente,
    val descripcion: String? = null,
    val fechaLimite: String? = null
)

sealed class ResultadoValidacion {
    data object Valido : ResultadoValidacion()
    data class Invalido(val motivos: List<String>) : ResultadoValidacion()
}

fun validar(r: Recordatorio): ResultadoValidacion {
    val motivos = mutableListOf<String>()
    if (r.titulo.isBlank()) motivos += "El título no puede estar vacío"
    if (r.titulo.length > 80) motivos += "El título no puede superar 80 caracteres"
    val estado = r.estado
    if (estado is EstadoRecordatorio.EnProgreso && estado.avance !in 0..100)
        motivos += "El avance debe estar entre 0 y 100"
    if (r.fechaLimite != null && !Regex("""\d{4}-\d{2}-\d{2}""").matches(r.fechaLimite))
        motivos += "La fecha límite debe tener formato AAAA-MM-DD"
    return if (motivos.isEmpty()) ResultadoValidacion.Valido
    else ResultadoValidacion.Invalido(motivos)
}

fun EstadoRecordatorio.texto(): String = when (this) {
    is EstadoRecordatorio.Pendiente -> "Pendiente"
    is EstadoRecordatorio.EnProgreso -> "En progreso ($avance%)"
    is EstadoRecordatorio.Completado -> "Completado el $fechaCompletado"
    is EstadoRecordatorio.Cancelado -> "Cancelado"
}