package com.armin.alumiapp.reportes

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.armin.alumiapp.databinding.ItemReporteXProductoBinding

class DetalleReporteAdapter(
    private val listaProductos: List<ProductoDetalle>
) : RecyclerView.Adapter<DetalleReporteAdapter.ProductoDetalleViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductoDetalleViewHolder {
        val binding = ItemReporteXProductoBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ProductoDetalleViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ProductoDetalleViewHolder, position: Int) {
        holder.bind(listaProductos[position])
    }

    override fun getItemCount(): Int = listaProductos.size

    inner class ProductoDetalleViewHolder(private val binding: ItemReporteXProductoBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(producto: ProductoDetalle) {
            with(binding) {
                // Nombre del producto
                tvNombreProductoDetalle.text = producto.nombreProducto

                // Estado (siempre ACTIVO si está vendiendo)
                tvEstadoProductoDetalle.text = "ACTIVO"

                // Código
                tvCodigoProductoDetalle.text = producto.codigoPerfil

                // Categoría
                tvCategoriaProductoDetalle.text = producto.categoria.uppercase()

                // Estadísticas
                tvTotalVendidoDetalle.text = "${producto.totalVendido}"
                tvIngresosDetalle.text = String.format("%.2f", producto.totalIngresos)

                // Utilidad (30% estimado)
                val utilidad = producto.totalIngresos * 0.30
                tvUtilidadDetalle.text = String.format("%.2f", utilidad)

                // Precio promedio
                tvPrecioPromedioDetalle.text = String.format("Bs. %.2f", producto.precioPromedio)

                // Stock actual
                tvStockActualDetalle.text = "${producto.stock} unid."

                // Última venta
                tvUltimaVentaDetalle.text = if (producto.ultimaVenta.isNotEmpty()) {
                    producto.ultimaVenta
                } else {
                    "No disponible"
                }

                // Ventas este mes (usar número de ventas)
                tvVentasMesDetalle.text = "${producto.totalVendido} unidades"

                // Tendencia (simplificado - calcular basado en posición)
                val tendencia = if (adapterPosition < listaProductos.size / 2) {
                    "▲ Popular"
                } else {
                    "▼ Moderado"
                }
                tvTendenciaDetalle.text = tendencia
            }
        }
    }
}