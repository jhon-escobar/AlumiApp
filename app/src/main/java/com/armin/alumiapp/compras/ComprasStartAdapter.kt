package com.armin.alumiapp.compras

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.armin.alumiapp.R

class ComprasStartAdapter(
    private val listaCompras: MutableList<Any>,
    private val onVerDetallesClick: (Any) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        private const val VIEW_TYPE_HEADER = 0
        private const val VIEW_TYPE_ITEM = 1
    }

    override fun getItemViewType(position: Int): Int {
        return when (listaCompras[position]) {
            is FechaHeader -> VIEW_TYPE_HEADER
            is ItemCompra -> VIEW_TYPE_ITEM
            else -> VIEW_TYPE_ITEM
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return when (viewType) {
            VIEW_TYPE_HEADER -> {
                val view = LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_fecha_header, parent, false)
                FechaHeaderViewHolder(view)
            }
            else -> {
                val view = LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_compras_start, parent, false)
                CompraViewHolder(view)
            }
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (holder) {
            is FechaHeaderViewHolder -> {
                val header = listaCompras[position] as FechaHeader
                holder.bind(header)
            }
            is CompraViewHolder -> {
                val compra = listaCompras[position] as ItemCompra
                holder.bind(compra)
            }
        }
    }

    override fun getItemCount(): Int = listaCompras.size

    // ==================== VIEW HOLDERS ====================

    inner class FechaHeaderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvFechaHeader: TextView = itemView.findViewById(R.id.tvFechaHeader)
        private val tvCantidadProductosFecha: TextView = itemView.findViewById(R.id.tvCantidadProductosFecha)

        fun bind(header: FechaHeader) {
            tvFechaHeader.text = header.fecha
            tvCantidadProductosFecha.text = "${header.cantidadProductos} compras"
        }
    }

    inner class CompraViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvCodigoCompra: TextView = itemView.findViewById(R.id.tvCodigoCompraItem)
        private val tvFechaCompra: TextView = itemView.findViewById(R.id.tvFechaCompraItem)
        private val tvEstado: TextView = itemView.findViewById(R.id.tvEstadoCompraItem)
        private val layoutEstado: LinearLayout = itemView.findViewById(R.id.layoutEstadoCompra)
        private val tvCantidadProductos: TextView = itemView.findViewById(R.id.tvCantidadProductosItem)
        private val tvMetodoPago: TextView = itemView.findViewById(R.id.tvMetodoPagoItem)
        private val tvTotal: TextView = itemView.findViewById(R.id.tvTotalPagadoItem)
        private val btnVerDetalles: Button = itemView.findViewById(R.id.btnVerDetalles)

        fun bind(compra: ItemCompra) {
            // Código de compra
            tvCodigoCompra.text = compra.codigoCompra

            // Fecha
            tvFechaCompra.text = compra.fechaCompra

            // Estado
            tvEstado.text = compra.estadoPago

            // Color según estado
            when (compra.estadoPago.uppercase()) {
                "PENDIENTE" -> {
                    layoutEstado.setBackgroundResource(R.drawable.badge_descuento)
                    (layoutEstado.background as? android.graphics.drawable.GradientDrawable)?.setColor(
                        itemView.context.getColor(android.R.color.holo_orange_dark)
                    )
                }
                "PAGADO" -> {
                    layoutEstado.setBackgroundResource(R.drawable.badge_descuento)
                    (layoutEstado.background as? android.graphics.drawable.GradientDrawable)?.setColor(
                        itemView.context.getColor(android.R.color.holo_green_dark)
                    )
                }
                "CANCELADO" -> {
                    layoutEstado.setBackgroundResource(R.drawable.badge_descuento)
                    (layoutEstado.background as? android.graphics.drawable.GradientDrawable)?.setColor(
                        itemView.context.getColor(android.R.color.holo_red_dark)
                    )
                }
            }

            // Cantidad de productos
            tvCantidadProductos.text = "${compra.totalProductos} items"

            // Método de pago
            tvMetodoPago.text = compra.metodoPago

            // Total
            tvTotal.text = String.format("%.2f", compra.total)

            // Botón ver detalles
            btnVerDetalles.setOnClickListener {
                onVerDetallesClick(compra)
            }
        }
    }
}