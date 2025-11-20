package com.armin.alumiapp.ventas

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.armin.alumiapp.R
import com.armin.alumiapp.app.Permisos
import com.armin.alumiapp.databinding.ItemFechaHeaderBinding
import com.armin.alumiapp.databinding.ItemVentaBinding
import java.text.SimpleDateFormat
import java.util.*

class VentasAdapter(
    private var listaVentas: List<Venta>,
    private val miRol: String,
    private val onVerDetallesClick: (Venta) -> Unit,
    private val onGenerarComprobanteClick: (Venta) -> Unit,
    private val onAprobarPagoClick: (Venta) -> Unit,
    private val onRechazarPagoClick: (Venta) -> Unit,
    private val onConfirmarPagoClick: (Venta) -> Unit  // ✅ NUEVO CALLBACK
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        private const val TYPE_HEADER = 0
        private const val TYPE_VENTA = 1
    }

    private val itemsConHeaders = mutableListOf<Any>()

    init {
        organizarPorFecha()
    }

    /**
     * Método para actualizar la lista de ventas y reorganizar
     */
    fun actualizarVentas(nuevasVentas: List<Venta>) {
        listaVentas = nuevasVentas
        organizarPorFecha()
        notifyDataSetChanged()
    }

    private fun organizarPorFecha() {
        itemsConHeaders.clear()

        if (listaVentas.isEmpty()) {
            return
        }

        // Agrupar ventas por fecha
        val ventasPorFecha = listaVentas.groupBy { obtenerFechaSola(it.fechaCompra) }

        // Ordenar las fechas (más reciente primero)
        val fechasOrdenadas = ventasPorFecha.keys.sortedByDescending { fecha ->
            try {
                val formato = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                formato.parse(fecha)?.time ?: 0L
            } catch (e: Exception) {
                0L
            }
        }

        // Agregar headers y ventas
        fechasOrdenadas.forEach { fecha ->
            val ventasDelDia = ventasPorFecha[fecha] ?: emptyList()
            val cantidadVentas = ventasDelDia.size

            // Agregar header
            itemsConHeaders.add(FechaHeader(fecha, cantidadVentas))

            // Agregar ventas ordenadas por hora (más reciente primero)
            val ventasOrdenadas = ventasDelDia.sortedByDescending { venta ->
                try {
                    val formato = SimpleDateFormat("dd/MM/yyyy - HH:mm", Locale.getDefault())
                    formato.parse(venta.fechaCompra)?.time ?: 0L
                } catch (e: Exception) {
                    0L
                }
            }

            itemsConHeaders.addAll(ventasOrdenadas)
        }
    }

    override fun getItemViewType(position: Int): Int {
        return when (itemsConHeaders[position]) {
            is FechaHeader -> TYPE_HEADER
            is Venta -> TYPE_VENTA
            else -> TYPE_VENTA
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == TYPE_HEADER) {
            val binding = ItemFechaHeaderBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
            HeaderViewHolder(binding)
        } else {
            val binding = ItemVentaBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
            VentaViewHolder(binding)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (holder) {
            is HeaderViewHolder -> {
                val header = itemsConHeaders[position] as FechaHeader
                holder.bind(header)
            }
            is VentaViewHolder -> {
                val venta = itemsConHeaders[position] as Venta
                holder.bind(venta)
            }
        }
    }

    override fun getItemCount(): Int = itemsConHeaders.size

    // ViewHolder para el header de fecha
    inner class HeaderViewHolder(private val binding: ItemFechaHeaderBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(header: FechaHeader) {
            val fechaFormateada = formatearFecha(header.fecha)
            binding.tvFechaHeader.text = fechaFormateada

            val cantidadTexto = "${header.cantidadVentas} venta${if (header.cantidadVentas != 1) "s" else ""}"
            binding.tvCantidadProductosFecha.text = cantidadTexto
        }
    }

    // ViewHolder para items de venta
    inner class VentaViewHolder(private val binding: ItemVentaBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(venta: Venta) {
            with(binding) {
                // Información básica
                tvCodigoVentaItem.text = venta.codigoCompra
                tvFechaVentaItem.text = venta.fechaCompra
                tvHoraVentaItem.text = obtenerHoraFormateada(venta.fechaCompra)
                tvClienteItem.text = venta.nombreCliente

                // Resumen
                val cantidadTexto = "${venta.cantidadTotal} items (${venta.totalProductos} producto${if (venta.totalProductos != 1) "s" else ""})"
                tvCantidadProductosItem.text = cantidadTexto

                // Método de pago con icono
                val iconoPago = when {
                    venta.metodoPago.lowercase().contains("efectivo") -> "💵"
                    venta.metodoPago.lowercase().contains("tarjeta") -> "💳"
                    venta.metodoPago.lowercase().contains("qr") -> "📱"
                    else -> "💳"
                }
                tvMetodoPagoItem.text = "$iconoPago ${venta.metodoPago}"

                // Estado del pago
                val estadoPagoTexto = when (venta.estadoPago.uppercase()) {
                    "PAGADO" -> "✅ Pagado"
                    "PENDIENTE" -> "⏳ Pendiente de aprobación"
                    "COMPLETADO" -> "📦 Completado - Pendiente de pago"
                    "CANCELADO" -> "❌ Cancelado"
                    else -> venta.estadoPago
                }
                tvEstadoPagoItem.text = estadoPagoTexto

                // Color del estado del pago
                val colorEstadoPago = when (venta.estadoPago.uppercase()) {
                    "PAGADO" -> ContextCompat.getColor(root.context, android.R.color.holo_green_dark)
                    "PENDIENTE" -> ContextCompat.getColor(root.context, android.R.color.holo_orange_dark)
                    "COMPLETADO" -> ContextCompat.getColor(root.context, android.R.color.holo_blue_dark)
                    "CANCELADO" -> ContextCompat.getColor(root.context, android.R.color.holo_red_dark)
                    else -> ContextCompat.getColor(root.context, R.color.teal_200)
                }
                tvEstadoPagoItem.setTextColor(colorEstadoPago)

                // Badge de estado
                val estadoVentaTexto = when (venta.estadoPago.uppercase()) {
                    "PAGADO" -> "✅ PAGADO"
                    "PENDIENTE" -> "⏳ PENDIENTE"
                    "COMPLETADO" -> "📦 COMPLETADO"
                    "CANCELADO" -> "❌ CANCELADO"
                    else -> venta.estadoPago.uppercase()
                }
                tvEstadoVentaItem.text = estadoVentaTexto

                // Color del badge
                val colorBadge = when (venta.estadoPago.uppercase()) {
                    "PAGADO" -> ContextCompat.getColor(root.context, android.R.color.holo_green_dark)
                    "PENDIENTE" -> ContextCompat.getColor(root.context, android.R.color.holo_orange_dark)
                    "COMPLETADO" -> ContextCompat.getColor(root.context, android.R.color.holo_blue_dark)
                    "CANCELADO" -> ContextCompat.getColor(root.context, android.R.color.holo_red_dark)
                    else -> ContextCompat.getColor(root.context, R.color.purple)
                }
                layoutEstadoVenta.setBackgroundColor(colorBadge)

                // Total
                tvTotalVentaItem.text = String.format("%.2f", venta.total)

                // ✅ LÓGICA DE BOTONES SEGÚN ESTADO
                val puedeAprobar = Permisos.puedeAprobarPagos(miRol)

                // Botón de CONFIRMAR PAGO (solo para estado COMPLETADO con permiso)
                val esCompletado = venta.estadoPago.uppercase() == "COMPLETADO"
                btnConfirmarPago.visibility = if (esCompletado && puedeAprobar) {
                    View.VISIBLE
                } else {
                    View.GONE
                }

                // Botones de APROBAR/RECHAZAR (solo para estado PENDIENTE con permiso)
                val esPendiente = venta.estadoPago.uppercase() == "PENDIENTE"
                layoutBotonesAprobacion.visibility = if (esPendiente && puedeAprobar) {
                    View.VISIBLE
                } else {
                    View.GONE
                }

                // ✅ LISTENERS DE BOTONES
                btnConfirmarPago.setOnClickListener {
                    onConfirmarPagoClick(venta)
                }

                btnAprobarPago.setOnClickListener {
                    onAprobarPagoClick(venta)
                }

                btnRechazarPago.setOnClickListener {
                    onRechazarPagoClick(venta)
                }

                // Botones de acción
                btnVerDetalles.setOnClickListener {
                    onVerDetallesClick(venta)
                }

                btnGenerarComprobante.setOnClickListener {
                    onGenerarComprobanteClick(venta)
                }
            }
        }
    }

    // Funciones auxiliares
    private fun obtenerFechaSola(fechaCompleta: String): String {
        return try {
            fechaCompleta.split(" - ")[0].trim()
        } catch (e: Exception) {
            fechaCompleta
        }
    }

    private fun obtenerHoraFormateada(fechaCompleta: String): String {
        return try {
            val partes = fechaCompleta.split(" - ")
            if (partes.size >= 2) {
                partes[1].trim()
            } else {
                ""
            }
        } catch (e: Exception) {
            ""
        }
    }

    private fun formatearFecha(fecha: String): String {
        return try {
            val formato = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            val fechaParsed = formato.parse(fecha)
            val hoy = Calendar.getInstance()
            val ayer = Calendar.getInstance()
            ayer.add(Calendar.DAY_OF_YEAR, -1)

            val fechaCal = Calendar.getInstance()
            fechaParsed?.let { fechaCal.time = it }

            when {
                esLaMismaFecha(hoy, fechaCal) -> "📅 Hoy - $fecha"
                esLaMismaFecha(ayer, fechaCal) -> "📅 Ayer - $fecha"
                else -> {
                    val formatoLargo = SimpleDateFormat("EEEE, dd 'de' MMMM yyyy", Locale("es", "ES"))
                    "📅 ${formatoLargo.format(fechaCal.time)}"
                }
            }
        } catch (e: Exception) {
            "📅 $fecha"
        }
    }

    private fun esLaMismaFecha(cal1: Calendar, cal2: Calendar): Boolean {
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
    }

    fun actualizarLista() {
        organizarPorFecha()
        notifyDataSetChanged()
    }
}

// Data class para los headers de fecha
data class FechaHeader(
    val fecha: String,
    val cantidadVentas: Int
)