package com.armin.alumiapp.compras

import android.os.Bundle
import android.view.View
import android.widget.Button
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

class DetallePagoActivity : AppCompatActivity() {

    private lateinit var sharedPreferences: android.content.SharedPreferences

    // Views
    private lateinit var btnVolverAtras: Button
    private lateinit var tvCodigoDetalle: TextView
    private lateinit var tvCantidadDetalle: TextView
    private lateinit var tvSubtotalDetalle: TextView
    private lateinit var tvTotalDetalle: TextView
    private lateinit var recyclerDetalle: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var tvNoProductos: TextView

    // Datos
    private var idCompra: Int = 0
    private var codigoCompra: String = ""
    private lateinit var detalleAdapter: DetallePagoAdapter
    private val listaProductos = mutableListOf<ProductoDetalle>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detalle_pago)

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
        cargarDetalles()
        configurarBotones()
    }

    private fun initializeViews() {
        btnVolverAtras = findViewById(R.id.btnVolverAtras)
        tvCodigoDetalle = findViewById(R.id.tvCodigoDetalle)
        tvCantidadDetalle = findViewById(R.id.tvCantidadDetalle)
        tvSubtotalDetalle = findViewById(R.id.tvSubtotalDetalle)
        tvTotalDetalle = findViewById(R.id.tvTotalDetalle)
        recyclerDetalle = findViewById(R.id.recyclerDetalle)
        progressBar = findViewById(R.id.progressBar)
        tvNoProductos = findViewById(R.id.tvNoProductos)
    }

    private fun configurarRecyclerView() {
        detalleAdapter = DetallePagoAdapter(listaProductos)
        recyclerDetalle.apply {
            layoutManager = LinearLayoutManager(this@DetallePagoActivity)
            adapter = detalleAdapter
        }
    }

    private fun cargarDetalles() {
        progressBar.visibility = View.VISIBLE
        recyclerDetalle.visibility = View.GONE
        tvNoProductos.visibility = View.GONE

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
                                    // Información básica
                                    tvCodigoDetalle.text = compra.optString("codigo_compra", "")

                                    val totalProductos = compra.optInt("total_productos", 0)
                                    tvCantidadDetalle.text = "$totalProductos items"

                                    val total = compra.optDouble("total", 0.0)
                                    tvSubtotalDetalle.text = String.format("%.2f", total)
                                    tvTotalDetalle.text = String.format("%.2f", total)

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

                                    if (listaProductos.isEmpty()) {
                                        tvNoProductos.visibility = View.VISIBLE
                                        tvNoProductos.text = "No hay productos en esta compra"
                                    } else {
                                        detalleAdapter.notifyDataSetChanged()
                                        recyclerDetalle.visibility = View.VISIBLE
                                    }
                                }
                            } else {
                                tvNoProductos.visibility = View.VISIBLE
                                tvNoProductos.text = "No se pudo cargar el detalle"
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("DetallePago", "Error: ${e.message}")
                            tvNoProductos.visibility = View.VISIBLE
                            tvNoProductos.text = "Error al procesar datos"
                        }
                    } else {
                        tvNoProductos.visibility = View.VISIBLE
                        tvNoProductos.text = "Error de conexión"
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    progressBar.visibility = View.GONE
                    tvNoProductos.visibility = View.VISIBLE
                    tvNoProductos.text = "Error: ${e.message}"
                }
            }
        }
    }

    private fun configurarBotones() {
        btnVolverAtras.setOnClickListener {
            finish()
        }
    }
}