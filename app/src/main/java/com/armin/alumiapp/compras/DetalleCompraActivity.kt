package com.armin.alumiapp.compras

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.armin.alumiapp.R
import com.armin.alumiapp.app.ApiHelper
import org.json.JSONObject
import java.util.concurrent.Executors

class DetalleCompraActivity : AppCompatActivity() {

    private lateinit var sharedPreferences: android.content.SharedPreferences

    // Views
    private lateinit var btnVolver: Button
    private lateinit var btnVolverAtras: Button
    private lateinit var tvCodigoCompra: TextView
    private lateinit var tvFechaCompra: TextView
    private lateinit var tvEstado: TextView
    private lateinit var layoutEstado: LinearLayout
    private lateinit var tvMetodoPago: TextView
    private lateinit var tvCantidadProductos: TextView
    private lateinit var tvSubtotal: TextView
    private lateinit var tvDescuento: TextView
    private lateinit var tvTotalPagado: TextView
    private lateinit var layoutDescuento: LinearLayout
    private lateinit var recyclerProductos: RecyclerView
    private lateinit var progressBar: ProgressBar

    // Datos
    private var idCompra: Int = 0
    private var codigoCompra: String = ""
    private lateinit var detalleAdapter: DetalleCompraAdapter
    private val listaProductos = mutableListOf<ProductoDetalle>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detalle_compra)

        sharedPreferences = getSharedPreferences("AluminApp", MODE_PRIVATE)

        // Obtener datos del intent
        idCompra = intent.getIntExtra("id_compra", 0)
        codigoCompra = intent.getStringExtra("codigo_compra") ?: ""

        if (idCompra == 0) {
            Toast.makeText(this, "Error: ID de compra inválido", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        initializeViews()
        configurarRecyclerView()
        cargarDetalleCompra()
        configurarBotones()
    }

    private fun initializeViews() {
        btnVolver = findViewById(R.id.btnVolver)
        btnVolverAtras = findViewById(R.id.btnVolverAtras)
        tvCodigoCompra = findViewById(R.id.tvCodigoCompraDetalle)
        tvFechaCompra = findViewById(R.id.tvFechaCompraDetalle)
        tvEstado = findViewById(R.id.tvEstadoDetalle)
        layoutEstado = findViewById(R.id.layoutEstadoDetalle)
        tvMetodoPago = findViewById(R.id.tvMetodoPagoDetalle)
        tvCantidadProductos = findViewById(R.id.tvCantidadProductosDetalle)
        tvSubtotal = findViewById(R.id.tvSubtotalDetalle)
        tvDescuento = findViewById(R.id.tvDescuentoDetalle)
        tvTotalPagado = findViewById(R.id.tvTotalPagadoDetalle)
        layoutDescuento = findViewById(R.id.layoutDescuento)
        recyclerProductos = findViewById(R.id.recyclerProductosDetalle)
        progressBar = findViewById(R.id.progressBar) ?: ProgressBar(this)
    }

    private fun configurarRecyclerView() {
        detalleAdapter = DetalleCompraAdapter(listaProductos)
        recyclerProductos.apply {
            layoutManager = LinearLayoutManager(this@DetalleCompraActivity)
            adapter = detalleAdapter
        }
    }

    private fun cargarDetalleCompra() {
        progressBar.visibility = View.VISIBLE
        recyclerProductos.visibility = View.GONE

        Executors.newSingleThreadExecutor().execute {
            try {
                val token = sharedPreferences.getString("token", "") ?: ""

                val response = ApiHelper.realizarPeticionGETConToken(
                    "/api/compras/detalle/$idCompra",
                    token
                )

                runOnUiThread {
                    progressBar.visibility = View.GONE

                    if (response != null) {
                        try {
                            val jsonResponse = JSONObject(response)

                            if (jsonResponse.optBoolean("success", false)) {
                                val compra = jsonResponse.optJSONObject("compra")

                                if (compra != null) {
                                    // Información de la compra
                                    tvCodigoCompra.text = compra.optString("codigo_compra", "")
                                    tvFechaCompra.text = compra.optString("fecha_compra", "")
                                    tvMetodoPago.text = compra.optString("metodo_pago", "")

                                    val estadoPago = compra.optString("estado_pago", "PENDIENTE")
                                    tvEstado.text = estadoPago

                                    // Color según estado
                                    when (estadoPago.uppercase()) {
                                        "PENDIENTE" -> {
                                            layoutEstado.setBackgroundColor(getColor(android.R.color.holo_orange_dark))
                                        }
                                        "PAGADO" -> {
                                            layoutEstado.setBackgroundColor(getColor(android.R.color.holo_green_dark))
                                        }
                                        "CANCELADO" -> {
                                            layoutEstado.setBackgroundColor(getColor(android.R.color.holo_red_dark))
                                        }
                                    }

                                    val totalProductos = compra.optInt("total_productos", 0)
                                    tvCantidadProductos.text = "$totalProductos items"

                                    val total = compra.optDouble("total", 0.0)
                                    tvSubtotal.text = String.format("%.2f", total)
                                    tvTotalPagado.text = String.format("%.2f", total)

                                    // Productos
                                    val productosArray = compra.optJSONArray("productos")
                                    listaProductos.clear()

                                    if (productosArray != null) {
                                        for (i in 0 until productosArray.length()) {
                                            val prod = productosArray.getJSONObject(i)

                                            listaProductos.add(
                                                ProductoDetalle(
                                                    idProducto = prod.optInt("id_producto", 0),
                                                    nombreProducto = prod.optString("nombre_producto", ""),
                                                    codigoPerfil = prod.optString("codigo_perfil", ""),
                                                    categoria = prod.optString("categoria", ""),
                                                    ladoA = prod.optString("lado_a", ""),
                                                    ladoB = prod.optString("lado_b", ""),
                                                    ladoC = prod.optString("lado_c", ""),
                                                    ladoD = prod.optString("lado_d", ""),
                                                    cantidad = prod.optInt("cantidad", 1),
                                                    precioUnitario = prod.optDouble("precio_unitario", 0.0),
                                                    subtotal = prod.optDouble("subtotal", 0.0),
                                                    fotoProducto = prod.optString("foto_producto", null)
                                                )
                                            )
                                        }
                                    }

                                    detalleAdapter.notifyDataSetChanged()
                                    recyclerProductos.visibility = View.VISIBLE
                                }
                            } else {
                                Toast.makeText(
                                    this,
                                    "No se pudo cargar el detalle",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("DetalleCompra", "Error: ${e.message}")
                            Toast.makeText(this, "Error al procesar datos", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        Toast.makeText(this, "Error de conexión", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    progressBar.visibility = View.GONE
                    Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun configurarBotones() {
        btnVolver.setOnClickListener {
            finish()
        }

        btnVolverAtras.setOnClickListener {
            finish()
        }
    }
}

// ==================== DATA CLASS ====================
data class ProductoDetalle(
    val idProducto: Int,
    val nombreProducto: String,
    val codigoPerfil: String,
    val categoria: String,
    val ladoA: String,
    val ladoB: String,
    val ladoC: String,
    val ladoD: String,
    val cantidad: Int,
    val precioUnitario: Double,
    val subtotal: Double,
    val fotoProducto: String?
)