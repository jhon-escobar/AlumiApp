package com.armin.alumiapp.reportes

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.armin.alumiapp.databinding.ItemReporteBinding
import com.armin.alumiapp.databinding.ItemTopProductosBinding

// ==================== ADAPTER PARA CATEGORÍAS ====================

class ReportesAdapter(
    private val listaCategorias: List<CategoriaReporte>,
    private val onVerDetalleClick: (CategoriaReporte) -> Unit
) : RecyclerView.Adapter<ReportesAdapter.CategoriaViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CategoriaViewHolder {
        val binding = ItemReporteBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return CategoriaViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CategoriaViewHolder, position: Int) {
        holder.bind(listaCategorias[position])
    }

    override fun getItemCount(): Int = listaCategorias.size

    inner class CategoriaViewHolder(private val binding: ItemReporteBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(categoria: CategoriaReporte) {
            with(binding) {
                // Nombre con emoji según categoría
                val emoji = when {
                    categoria.categoria.contains("Perfil", ignoreCase = true) -> "📐"
                    categoria.categoria.contains("Tubo", ignoreCase = true) -> "🔧"
                    categoria.categoria.contains("Ventana", ignoreCase = true) -> "🪟"
                    categoria.categoria.contains("Puerta", ignoreCase = true) -> "🚪"
                    else -> "📦"
                }
                tvNombreCategoria.text = "$emoji ${categoria.categoria}"

                // Porcentaje
                tvPorcentajeCategoria.text = String.format("%.1f%%", categoria.porcentaje)

                // Progress bar
                progressCategoria.progress = categoria.porcentaje.toInt().coerceIn(0, 100)

                // Ventas
                tvVentasCategoria.text = String.format("Bs. %.2f", categoria.totalVentas)

                // Cantidad de productos
                tvCantidadProductosCategoria.text = "${categoria.productosVendidos}"

                // Utilidad estimada (30% del total)
                val utilidad = categoria.totalVentas * 0.30
                tvUtilidadCategoria.text = String.format("Bs. %.2f", utilidad)

                // Botón de detalle
                btnVerDetalleCompra.setOnClickListener {
                    onVerDetalleClick(categoria)
                }
            }
        }
    }
}

// ==================== ADAPTER PARA TOP PRODUCTOS ====================

class TopProductosAdapter(
    private val listaProductos: List<ProductoTop>
) : RecyclerView.Adapter<TopProductosAdapter.ProductoTopViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductoTopViewHolder {
        val binding = ItemTopProductosBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ProductoTopViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ProductoTopViewHolder, position: Int) {
        holder.bind(listaProductos[position])
    }

    override fun getItemCount(): Int = listaProductos.size

    inner class ProductoTopViewHolder(private val binding: ItemTopProductosBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(producto: ProductoTop) {
            with(binding) {
                // Posición/Ranking con emoji
                val emojiMedalla = when (producto.posicion) {
                    1 -> "🥇"
                    2 -> "🥈"
                    3 -> "🥉"
                    else -> "${producto.posicion}"
                }
                tvPosicion.text = emojiMedalla

                // Información del producto
                tvNombreProducto.text = producto.nombreProducto
                tvCodigoProducto.text = producto.codigoPerfil

                // Cantidad vendida
                tvCantidadVendida.text = "${producto.totalVendido} unidades"

                // Total de ventas
                tvTotalVentasProducto.text = String.format("Bs. %.2f", producto.totalIngresos)

                // Porcentaje (calculado como progresivo - el #1 es 100%)
                val porcentaje = if (listaProductos.isNotEmpty()) {
                    val maxVentas = listaProductos.maxOf { it.totalIngresos }
                    if (maxVentas > 0) {
                        (producto.totalIngresos / maxVentas * 100)
                    } else {
                        0.0
                    }
                } else {
                    0.0
                }
                tvPorcentajeProducto.text = String.format("(%.1f%%)", porcentaje)
            }
        }
    }
}