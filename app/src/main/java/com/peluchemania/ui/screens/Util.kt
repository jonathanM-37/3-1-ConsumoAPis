package com.peluchemania.ui.screens

import java.util.Locale

fun Double.mxn(): String = "$" + String.format(Locale.US, "%.2f", this) + " MXN"

fun String.estadoLegible(): String = when (this) {
    "pendiente" -> "Pendiente"
    "en_preparacion" -> "En preparación"
    "enviado" -> "Enviado"
    "entregado" -> "Entregado"
    else -> this
}

fun String.metodoLegible(): String = when (this) {
    "contra_entrega" -> "Pago contra entrega"
    "transferencia" -> "Transferencia"
    else -> this
}
