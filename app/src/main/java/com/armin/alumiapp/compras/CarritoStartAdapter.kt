package com.armin.alumiapp.compras

import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.armin.alumiapp.R
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.Executors

class CarritoStartAdapter(
    private var listaCarrito: MutableList<Any>, // Cambiar a var
    private val onEliminarClick: (Any) -> Unit,
    private val onCantidadChange: (Any, Int) -> Unit,
    private val onAgregarCompraClick: (Any) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        private const val VIEW_TYPE_HEADER = 0
        private const val VIEW_TYPE_ITEM = 1
    }

    private val itemsConHeaders = mutableListOf<Any>()

    init {
        organizarPorFecha()
    }

    /**
     * ✅ NUEVO: Método para actualizar la lista y reorganizar
     */
    fun actualizarCarrito(nuevosItems: List<ItemCarrito>) {
        // Extraer solo ItemCarrito de la lista actual
        val itemsActuales = listaCarrito.filterIsInstance<ItemCarrito>()

        // Actualizar con nuevos items
        listaCarrito.clear()
        listaCarrito.addAll(nuevosItems)

        // Reorganizar por fecha
        organizarPorFecha()
        notifyDataSetChanged()
    }

    /**
     * ✅ ORGANIZACION POR FECHA (igual que VentasAdapter)
     */
    private fun organizarPorFecha() {
        itemsConHeaders.clear()

        // Extraer solo ItemCarrito (filtrar headers)
        val soloItems = listaCarrito.filterIsInstance<ItemCarrito>()

        if (soloItems.isEmpty()) {
            return
        }

        // Agrupar por fecha
        val itemsPorFecha = soloItems.groupBy { obtenerFechaSola(it.fechaAgregado) }

        // Ordenar fechas (más reciente primero)
        val fechasOrdenadas = itemsPorFecha.keys.sortedByDescending { fecha ->
            try {
                val formato = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                formato.parse(fecha)?.time ?: 0L
            } catch (e: Exception) {
                0L
            }
        }

        // Agregar headers y items
        fechasOrdenadas.forEach { fecha ->
            val itemsDelDia = itemsPorFecha[fecha] ?: emptyList()
            val cantidadItems = itemsDelDia.size

            // Agregar header
            itemsConHeaders.add(FechaHeader(fecha, cantidadItems))

            // Agregar items ordenados por hora (más reciente primero)
            val itemsOrdenados = itemsDelDia.sortedByDescending { item ->
                try {
                    val formato = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())
                    formato.parse(item.fechaAgregado)?.time ?: 0L
                } catch (e: Exception) {
                    0L
                }
            }

            itemsConHeaders.addAll(itemsOrdenados)
        }
    }

    override fun getItemViewType(position: Int): Int {
        return when (itemsConHeaders[position]) {
            is FechaHeader -> VIEW_TYPE_HEADER
            is ItemCarrito -> VIEW_TYPE_ITEM
            else -> VIEW_TYPE_ITEM
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == VIEW_TYPE_HEADER) {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_fecha_header, parent, false)
            FechaHeaderViewHolder(view)
        } else {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_carrito_start, parent, false)
            CarritoViewHolder(view)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (holder) {
            is FechaHeaderViewHolder -> {
                val header = itemsConHeaders[position] as FechaHeader
                holder.bind(header)
            }
            is CarritoViewHolder -> {
                val item = itemsConHeaders[position] as ItemCarrito
                holder.bind(item)
            }
        }
    }

    override fun getItemCount(): Int = itemsConHeaders.size

    // ==================== VIEW HOLDERS ====================

    inner class FechaHeaderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvFechaHeader: TextView = itemView.findViewById(R.id.tvFechaHeader)
        private val tvCantidadProductosFecha: TextView = itemView.findViewById(R.id.tvCantidadProductosFecha)

        fun bind(header: FechaHeader) {
            val fechaFormateada = formatearFecha(header.fecha)
            tvFechaHeader.text = fechaFormateada
            tvCantidadProductosFecha.text = "${header.cantidadProductos} items"
        }
    }

    inner class CarritoViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val imgProducto: ImageView = itemView.findViewById(R.id.imgCompraProducto)
        private val tvNombre: TextView = itemView.findViewById(R.id.tvNombreCompraProducto)
        private val tvCodigo: TextView = itemView.findViewById(R.id.tvCodigoCompra)
        private val tvCategoria: TextView = itemView.findViewById(R.id.tvCategoriaCompra)
        private val tvMedidas: TextView = itemView.findViewById(R.id.tvMedidasCompra)
        private val tvFecha: TextView = itemView.findViewById(R.id.tvFechaCompra)
        private val tvCantidadBadge: TextView = itemView.findViewById(R.id.tvCantidadCompra)
        private val tvPrecioUnitario: TextView = itemView.findViewById(R.id.tvPrecioUnitario)
        private val tvPrecioTotal: TextView = itemView.findViewById(R.id.tvPrecioTotal)
        private val tvCantidadCarrito: TextView = itemView.findViewById(R.id.tvCantidadCarrito)
        private val btnDisminuir: Button = itemView.findViewById(R.id.btnDisminuirCantidad)
        private val btnAumentar: Button = itemView.findViewById(R.id.btnAumentarCantidad)
        private val btnEliminar: Button = itemView.findViewById(R.id.btnEliminarCarrito)
        private val btnComprar: Button = itemView.findViewById(R.id.btnAgregarCompra)

        fun bind(item: ItemCarrito) {
            tvNombre.text = item.nombreProducto
            tvCodigo.text = "🏷️ ${item.codigoPerfil}"
            tvCategoria.text = "📂 ${item.categoria}"

            val medidas = buildString {
                append("${item.ladoA}×${item.ladoB}")
                if (item.ladoC.isNotEmpty()) append("×${item.ladoC}")
                if (item.ladoD.isNotEmpty()) append("×${item.ladoD}")
                append("mm")
            }
            tvMedidas.text = "📏 $medidas"

            // Mostrar solo hora
            tvFecha.text = "🕐 ${obtenerHoraFormateada(item.fechaAgregado)}"

            tvCantidadBadge.text = item.cantidad.toString()
            tvCantidadCarrito.text = item.cantidad.toString()

            tvPrecioUnitario.text = String.format("%.2f", item.precioUnitario)
            val total = item.precioUnitario * item.cantidad
            tvPrecioTotal.text = String.format("%.2f", total)

            if (!item.fotoProducto.isNullOrEmpty()) {
                cargarImagen(item.fotoProducto, imgProducto)
            } else {
                imgProducto.setImageResource(R.drawable.combined_background)
            }

            btnDisminuir.setOnClickListener {
                if (item.cantidad > 1) {
                    onCantidadChange(item, item.cantidad - 1)
                }
            }

            btnAumentar.setOnClickListener {
                if (item.cantidad < item.stockDisponible) {
                    onCantidadChange(item, item.cantidad + 1)
                }
            }

            btnEliminar.setOnClickListener {
                onEliminarClick(item)
            }

            btnComprar.visibility = View.GONE
        }

        private fun cargarImagen(url: String, imageView: ImageView) {
            imageView.setImageResource(R.drawable.combined_background)

            Executors.newSingleThreadExecutor().execute {
                try {
                    val imageUrl = URL(url)
                    val connection = imageUrl.openConnection()
                    connection.connectTimeout = 5000
                    connection.readTimeout = 5000
                    connection.connect()

                    val inputStream = connection.getInputStream()
                    val bitmap = BitmapFactory.decodeStream(inputStream)
                    inputStream.close()

                    Handler(Looper.getMainLooper()).post {
                        if (bitmap != null) {
                            imageView.setImageBitmap(bitmap)
                            imageView.scaleType = ImageView.ScaleType.CENTER_CROP
                        }
                    }
                } catch (e: Exception) {
                    android.util.Log.e("CarritoAdapter", "Error al cargar imagen: ${e.message}")
                }
            }
        }
    }

    // ==================== FUNCIONES AUXILIARES ====================

    private fun obtenerFechaSola(fechaCompleta: String): String {
        return try {
            // Formato esperado: "2025-11-09 18:30:37" o "01/11/2024 - 14:30"
            if (fechaCompleta.contains("-") && fechaCompleta.length > 10) {
                // Formato: 2025-11-09 18:30:37
                val partes = fechaCompleta.split(" ")
                val fecha = partes[0].split("-")
                "${fecha[2]}/${fecha[1]}/${fecha[0]}"
            } else {
                // Formato: 01/11/2024 - 14:30
                fechaCompleta.split(" - ")[0].trim()
            }
        } catch (e: Exception) {
            fechaCompleta
        }
    }

    private fun obtenerHoraFormateada(fechaCompleta: String): String {
        return try {
            if (fechaCompleta.contains("-") && fechaCompleta.length > 10) {
                // Formato: 2025-11-09 18:30:37
                val partes = fechaCompleta.split(" ")
                if (partes.size >= 2) partes[1].substring(0, 5) else ""
            } else {
                // Formato: 01/11/2024 - 14:30
                val partes = fechaCompleta.split(" - ")
                if (partes.size >= 2) partes[1].trim() else ""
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
}

// Data class para headers (igual que en VentasAdapter)
data class FechaHeader(
    val fecha: String,
    val cantidadProductos: Int
)