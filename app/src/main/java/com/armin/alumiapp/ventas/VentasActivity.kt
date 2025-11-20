package com.armin.alumiapp.ventas

import android.content.SharedPreferences
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.armin.alumiapp.R
import com.armin.alumiapp.app.ApiHelper
import com.armin.alumiapp.app.Permisos
import com.armin.alumiapp.databinding.ActivityVentasBinding
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.Executors

class VentasActivity : AppCompatActivity() {

    private lateinit var binding: ActivityVentasBinding
    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var ventasAdapter: VentasAdapter

    private var miRol: String = ""
    private var listaVentasCompleta = mutableListOf<Venta>()
    private var listaVentasFiltrada = mutableListOf<Venta>()

    private var filtroFecha = "todos"
    private var filtroMetodoPago = "todos"

    private var totalHoy = 0.0
    private var totalMes = 0.0
    private var totalAnio = 0.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityVentasBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sharedPreferences = getSharedPreferences("AluminApp", MODE_PRIVATE)
        miRol = sharedPreferences.getString("nombre_rol", "")?.lowercase() ?: ""

        // Verificar acceso
        if (!Permisos.puedeVerVentas(miRol)) {
            Toast.makeText(this, "❌ No tienes acceso a esta sección", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        configurarRecyclerView()
        configurarBuscador()
        configurarFiltros()
        configurarBotones()
        cargarVentas()
    }

    private fun configurarRecyclerView() {
        ventasAdapter = VentasAdapter(
            listaVentas = listaVentasFiltrada,
            miRol = miRol,
            onVerDetallesClick = { venta -> verDetallesVenta(venta) },
            onGenerarComprobanteClick = { venta -> generarComprobante(venta) },
            onAprobarPagoClick = { venta -> aprobarPago(venta) },
            onRechazarPagoClick = { venta -> rechazarPago(venta) },
            onConfirmarPagoClick = { venta -> confirmarPagoRecibido(venta) }  // ✅ NUEVO
        )

        binding.recyclerVentas.apply {
            layoutManager = LinearLayoutManager(this@VentasActivity)
            adapter = ventasAdapter
        }
    }

    private fun configurarBuscador() {
        binding.etBuscar.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                filtrarVentas(s.toString())
            }
        })
    }

    private fun configurarFiltros() {
        // Filtros de fecha
        binding.btnFiltroTodos.setOnClickListener {
            aplicarFiltroFecha("todos")
            actualizarEstadoBotonesFecha("todos")
        }

        binding.btnFiltroHoy.setOnClickListener {
            aplicarFiltroFecha("hoy")
            actualizarEstadoBotonesFecha("hoy")
        }

        binding.btnFiltroMes.setOnClickListener {
            aplicarFiltroFecha("mes")
            actualizarEstadoBotonesFecha("mes")
        }

        binding.btnFiltroAnio.setOnClickListener {
            aplicarFiltroFecha("anio")
            actualizarEstadoBotonesFecha("anio")
        }

        // Filtros de método de pago
        binding.btnFiltroTodosPagos.setOnClickListener {
            aplicarFiltroMetodoPago("todos")
            actualizarEstadoBotonesMetodoPago("todos")
        }

        binding.btnFiltroEfectivo.setOnClickListener {
            aplicarFiltroMetodoPago("efectivo")
            actualizarEstadoBotonesMetodoPago("efectivo")
        }

        binding.btnFiltroTarjeta.setOnClickListener {
            aplicarFiltroMetodoPago("tarjeta")
            actualizarEstadoBotonesMetodoPago("tarjeta")
        }

        binding.btnFiltroQR.setOnClickListener {
            aplicarFiltroMetodoPago("qr")
            actualizarEstadoBotonesMetodoPago("qr")
        }
    }

    private fun actualizarEstadoBotonesFecha(filtroSeleccionado: String) {
        binding.btnFiltroTodos.backgroundTintList = getColorStateList(android.R.color.transparent)
        binding.btnFiltroHoy.backgroundTintList = getColorStateList(android.R.color.transparent)
        binding.btnFiltroMes.backgroundTintList = getColorStateList(android.R.color.transparent)
        binding.btnFiltroAnio.backgroundTintList = getColorStateList(android.R.color.transparent)

        when (filtroSeleccionado) {
            "todos" -> binding.btnFiltroTodos.backgroundTintList = getColorStateList(R.color.purple)
            "hoy" -> binding.btnFiltroHoy.backgroundTintList = getColorStateList(R.color.purple)
            "mes" -> binding.btnFiltroMes.backgroundTintList = getColorStateList(R.color.purple)
            "anio" -> binding.btnFiltroAnio.backgroundTintList = getColorStateList(R.color.purple)
        }
    }

    private fun actualizarEstadoBotonesMetodoPago(filtroSeleccionado: String) {
        binding.btnFiltroTodosPagos.backgroundTintList = getColorStateList(android.R.color.transparent)
        binding.btnFiltroEfectivo.backgroundTintList = getColorStateList(android.R.color.transparent)
        binding.btnFiltroTarjeta.backgroundTintList = getColorStateList(android.R.color.transparent)
        binding.btnFiltroQR.backgroundTintList = getColorStateList(android.R.color.transparent)

        when (filtroSeleccionado) {
            "todos" -> binding.btnFiltroTodosPagos.backgroundTintList = getColorStateList(R.color.purple)
            "efectivo" -> binding.btnFiltroEfectivo.backgroundTintList = getColorStateList(R.color.purple)
            "tarjeta" -> binding.btnFiltroTarjeta.backgroundTintList = getColorStateList(R.color.purple)
            "qr" -> binding.btnFiltroQR.backgroundTintList = getColorStateList(R.color.purple)
        }
    }

    private fun aplicarFiltroFecha(filtro: String) {
        filtroFecha = filtro
        aplicarFiltros()
    }

    private fun aplicarFiltroMetodoPago(filtro: String) {
        filtroMetodoPago = filtro
        aplicarFiltros()
    }

    private fun aplicarFiltros() {
        listaVentasFiltrada.clear()

        var listaTemp = when (filtroFecha) {
            "todos" -> listaVentasCompleta.toList()
            "hoy" -> listaVentasCompleta.filter { esHoy(it.fechaCompra) }
            "mes" -> listaVentasCompleta.filter { esMesActual(it.fechaCompra) }
            "anio" -> listaVentasCompleta.filter { esAnioActual(it.fechaCompra) }
            else -> listaVentasCompleta.toList()
        }

        listaTemp = when (filtroMetodoPago) {
            "todos" -> listaTemp
            "efectivo" -> listaTemp.filter { it.metodoPago.lowercase().contains("efectivo") }
            "tarjeta" -> listaTemp.filter { it.metodoPago.lowercase().contains("tarjeta") }
            "qr" -> listaTemp.filter { it.metodoPago.lowercase().contains("qr") }
            else -> listaTemp
        }

        listaVentasFiltrada.addAll(listaTemp)
        ventasAdapter.actualizarVentas(listaVentasFiltrada)

        actualizarContadores()
        mostrarOcultarVistas()

        Log.d("VentasActivity", "Filtros aplicados. Total: ${listaVentasFiltrada.size} ventas")
    }

    private fun filtrarVentas(query: String) {
        if (query.isEmpty()) {
            aplicarFiltros()
            return
        }

        val queryLower = query.lowercase()

        var listaTemp = when (filtroFecha) {
            "todos" -> listaVentasCompleta.toList()
            "hoy" -> listaVentasCompleta.filter { esHoy(it.fechaCompra) }
            "mes" -> listaVentasCompleta.filter { esMesActual(it.fechaCompra) }
            "anio" -> listaVentasCompleta.filter { esAnioActual(it.fechaCompra) }
            else -> listaVentasCompleta.toList()
        }

        listaTemp = when (filtroMetodoPago) {
            "todos" -> listaTemp
            "efectivo" -> listaTemp.filter { it.metodoPago.lowercase().contains("efectivo") }
            "tarjeta" -> listaTemp.filter { it.metodoPago.lowercase().contains("tarjeta") }
            "qr" -> listaTemp.filter { it.metodoPago.lowercase().contains("qr") }
            else -> listaTemp
        }

        listaVentasFiltrada.clear()
        listaVentasFiltrada.addAll(
            listaTemp.filter {
                it.codigoCompra.lowercase().contains(queryLower) ||
                        it.nombreCliente.lowercase().contains(queryLower) ||
                        it.fechaCompra.lowercase().contains(queryLower)
            }
        )

        ventasAdapter.actualizarVentas(listaVentasFiltrada)
        actualizarContadores()
        mostrarOcultarVistas()
    }

    private fun configurarBotones() {
        binding.btnRecargar.setOnClickListener {
            cargarVentas()
        }

        binding.btnVolver.setOnClickListener {
            finish()
        }
    }

    private fun cargarVentas() {
        binding.progressBar.visibility = View.VISIBLE
        binding.recyclerVentas.visibility = View.GONE
        binding.tvNoVentas.visibility = View.GONE

        Executors.newSingleThreadExecutor().execute {
            try {
                val token = sharedPreferences.getString("token", "") ?: ""
                val response = ApiHelper.realizarPeticionGETConToken(
                    "/api/compras/todas",
                    token
                )

                runOnUiThread {
                    binding.progressBar.visibility = View.GONE

                    if (response != null) {
                        try {
                            val jsonResponse = JSONObject(response)
                            val success = jsonResponse.optBoolean("success", false)

                            if (success) {
                                val comprasArray = jsonResponse.optJSONArray("compras") ?: JSONArray()
                                listaVentasCompleta.clear()

                                Log.d("VentasActivity", "Total ventas recibidas: ${comprasArray.length()}")

                                for (i in 0 until comprasArray.length()) {
                                    val compra = comprasArray.getJSONObject(i)

                                    listaVentasCompleta.add(
                                        Venta(
                                            idCompra = compra.optInt("id_compra", 0),
                                            codigoCompra = compra.optString("codigo_compra", ""),
                                            fechaCompra = compra.optString("fecha_compra", ""),
                                            totalProductos = compra.optInt("total_productos", 0),
                                            cantidadTotal = compra.optInt("cantidad_total", 0),
                                            total = compra.optDouble("total", 0.0),
                                            metodoPago = compra.optString("metodo_pago", ""),
                                            estadoPago = compra.optString("estado_pago", "PENDIENTE"),
                                            nombreCliente = compra.optString("nombre_cliente", "Cliente General")
                                        )
                                    )
                                }

                                calcularTotales()
                                aplicarFiltros()

                                Toast.makeText(this, "✅ ${listaVentasCompleta.size} ventas cargadas", Toast.LENGTH_SHORT).show()
                            } else {
                                val message = jsonResponse.optString("message", "Error desconocido")
                                Toast.makeText(this, "⚠️ $message", Toast.LENGTH_SHORT).show()
                            }
                        } catch (e: Exception) {
                            Log.e("VentasActivity", "Error al procesar: ${e.message}", e)
                            Toast.makeText(this, "❌ Error al procesar datos: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        Toast.makeText(this, "❌ Error de conexión", Toast.LENGTH_SHORT).show()
                    }

                    mostrarOcultarVistas()
                }
            } catch (e: Exception) {
                Log.e("VentasActivity", "Error en la petición: ${e.message}", e)
                runOnUiThread {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(this, "❌ Error: ${e.message}", Toast.LENGTH_SHORT).show()
                    mostrarOcultarVistas()
                }
            }
        }
    }

    private fun calcularTotales() {
        // ✅ SOLO CONTAR VENTAS PAGADAS
        totalHoy = listaVentasCompleta
            .filter { esHoy(it.fechaCompra) && it.estadoPago.uppercase() == "PAGADO" }
            .sumOf { it.total }

        totalMes = listaVentasCompleta
            .filter { esMesActual(it.fechaCompra) && it.estadoPago.uppercase() == "PAGADO" }
            .sumOf { it.total }

        totalAnio = listaVentasCompleta
            .filter { esAnioActual(it.fechaCompra) && it.estadoPago.uppercase() == "PAGADO" }
            .sumOf { it.total }

        binding.tvVentasHoy.text = "Bs. ${String.format("%.2f", totalHoy)}"
        binding.tvVentasMes.text = "Bs. ${String.format("%.2f", totalMes)}"
        binding.tvVentasAnio.text = "Bs. ${String.format("%.2f", totalAnio)}"
    }

    private fun mostrarOcultarVistas() {
        if (listaVentasFiltrada.isEmpty()) {
            binding.recyclerVentas.visibility = View.GONE
            binding.tvNoVentas.visibility = View.VISIBLE
            Log.d("VentasActivity", "No hay ventas para mostrar")
        } else {
            binding.recyclerVentas.visibility = View.VISIBLE
            binding.tvNoVentas.visibility = View.GONE
            Log.d("VentasActivity", "Mostrando ${listaVentasFiltrada.size} ventas")
        }
    }

    private fun actualizarContadores() {
        val total = listaVentasCompleta.size
        val mostrados = listaVentasFiltrada.size
        binding.tvContador.text = "$mostrados de $total ventas"

        // ✅ SOLO SUMAR VENTAS PAGADAS
        val totalFiltrado = listaVentasFiltrada
            .filter { it.estadoPago.uppercase() == "PAGADO" }
            .sumOf { it.total }

        binding.tvTotalFiltrado.text = "Bs. ${String.format("%.2f", totalFiltrado)}"
    }

    // ✅ NUEVA FUNCIÓN: CONFIRMAR PAGO RECIBIDO
    private fun confirmarPagoRecibido(venta: Venta) {
        if (!Permisos.puedeAprobarPagos(miRol)) {
            Toast.makeText(this, "❌ No tienes permiso para confirmar pagos", Toast.LENGTH_SHORT).show()
            return
        }

        AlertDialog.Builder(this).apply {
            setTitle("✅ Confirmar Pago Recibido")
            setMessage("¿Confirmar que se ha recibido el pago de:\n\n${venta.codigoCompra}\nTotal: Bs. ${
                String.format("%.2f", venta.total)
            }\n\n⚠️ Esta acción marcará la venta como PAGADA y aparecerá en los reportes.")
            setPositiveButton("Confirmar") { dialog, _ ->
                realizarConfirmacionPago(venta.idCompra)
                dialog.dismiss()
            }
            setNegativeButton("Cancelar") { dialog, _ -> dialog.dismiss() }
            create()
            show()
        }
    }

    private fun realizarConfirmacionPago(idCompra: Int) {
        binding.progressBar.visibility = View.VISIBLE

        Executors.newSingleThreadExecutor().execute {
            try {
                val token = sharedPreferences.getString("token", "") ?: ""
                val datos = mapOf("estado_pago" to "PAGADO")

                val response = ApiHelper.realizarPeticionPUTConToken(
                    "/api/compras/actualizar-estado/$idCompra",
                    datos,
                    token
                )

                runOnUiThread {
                    binding.progressBar.visibility = View.GONE

                    if (response != null && response.optBoolean("success", false)) {
                        Toast.makeText(this, "✅ Pago confirmado y registrado exitosamente", Toast.LENGTH_SHORT).show()
                        cargarVentas()
                    } else {
                        val message = response?.optString("message", "Error desconocido") ?: "Error de conexión"
                        Toast.makeText(this, "❌ $message", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(this, "❌ Error: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun verDetallesVenta(venta: Venta) {
        binding.progressBar.visibility = View.VISIBLE

        Executors.newSingleThreadExecutor().execute {
            try {
                val token = sharedPreferences.getString("token", "") ?: ""
                val response = ApiHelper.realizarPeticionGETConToken(
                    "/api/compras/detalle/${venta.idCompra}",
                    token
                )

                runOnUiThread {
                    binding.progressBar.visibility = View.GONE

                    if (response != null) {
                        try {
                            val jsonResponse = JSONObject(response)
                            val success = jsonResponse.optBoolean("success", false)

                            if (success) {
                                val compra = jsonResponse.getJSONObject("compra")
                                val productosArray = compra.getJSONArray("productos")

                                val mensaje = buildString {
                                    append("📦 DETALLES DE LA VENTA\n\n")
                                    append("🔢 Código: ${venta.codigoCompra}\n")
                                    append("📅 Fecha: ${venta.fechaCompra}\n")
                                    append("👤 Cliente: ${venta.nombreCliente}\n")
                                    append("💳 Método: ${venta.metodoPago}\n")
                                    append("📊 Estado: ${venta.estadoPago}\n\n")
                                    append("🛒 PRODUCTOS:\n")
                                    append("-".repeat(40) + "\n")

                                    for (i in 0 until productosArray.length()) {
                                        val prod = productosArray.getJSONObject(i)
                                        append("\n${i + 1}. ${prod.getString("nombre_producto")}\n")
                                        append("   Código: ${prod.getString("codigo_perfil")}\n")
                                        append("   Cantidad: ${prod.getInt("cantidad")} x Bs. ${
                                            String.format("%.2f", prod.getDouble("precio_unitario"))
                                        }\n")
                                        append("   Subtotal: Bs. ${
                                            String.format("%.2f", prod.getDouble("subtotal"))
                                        }\n")
                                    }

                                    append("\n" + "-".repeat(40) + "\n")
                                    append("💰 TOTAL: Bs. ${String.format("%.2f", venta.total)}")
                                }

                                AlertDialog.Builder(this).apply {
                                    setTitle("📦 Detalles de Venta")
                                    setMessage(mensaje)
                                    setPositiveButton("Aceptar") { dialog, _ -> dialog.dismiss() }
                                    create()
                                    show()
                                }
                            }
                        } catch (e: Exception) {
                            Toast.makeText(this, "❌ Error al cargar detalles", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(this, "❌ Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun generarComprobante(venta: Venta) {
        Toast.makeText(this, "📄 Generando comprobante...", Toast.LENGTH_SHORT).show()
    }

    private fun aprobarPago(venta: Venta) {
        if (!Permisos.puedeAprobarPagos(miRol)) {
            Toast.makeText(this, "❌ No tienes permiso para aprobar pagos", Toast.LENGTH_SHORT).show()
            return
        }

        AlertDialog.Builder(this).apply {
            setTitle("✅ Aprobar Pago")
            setMessage("¿Confirmar que se recibió el pago de:\n\n${venta.codigoCompra}\nTotal: Bs. ${
                String.format("%.2f", venta.total)
            }")
            setPositiveButton("Aprobar") { dialog, _ ->
                realizarAprobacionPago(venta.idCompra)
                dialog.dismiss()
            }
            setNegativeButton("Cancelar") { dialog, _ -> dialog.dismiss() }
            create()
            show()
        }
    }

    private fun rechazarPago(venta: Venta) {
        if (!Permisos.puedeAprobarPagos(miRol)) {
            Toast.makeText(this, "❌ No tienes permiso para rechazar pagos", Toast.LENGTH_SHORT).show()
            return
        }

        val input = android.widget.EditText(this)
        input.hint = "Motivo del rechazo"

        AlertDialog.Builder(this).apply {
            setTitle("❌ Rechazar Pago")
            setMessage("Venta: ${venta.codigoCompra}\n\nIndica el motivo:")
            setView(input)
            setPositiveButton("Rechazar") { dialog, _ ->
                val motivo = input.text.toString().trim()
                if (motivo.isNotEmpty()) {
                    realizarRechazoPago(venta.idCompra, motivo)
                } else {
                    Toast.makeText(this@VentasActivity, "⚠️ Debes indicar un motivo", Toast.LENGTH_SHORT).show()
                }
                dialog.dismiss()
            }
            setNegativeButton("Cancelar") { dialog, _ -> dialog.dismiss() }
            create()
            show()
        }
    }

    private fun realizarAprobacionPago(idCompra: Int) {
        binding.progressBar.visibility = View.VISIBLE

        Executors.newSingleThreadExecutor().execute {
            try {
                val token = sharedPreferences.getString("token", "") ?: ""
                val datos = mapOf("estado_pago" to "PAGADO")

                val response = ApiHelper.realizarPeticionPUTConToken(
                    "/api/compras/actualizar-estado/$idCompra",
                    datos,
                    token
                )

                runOnUiThread {
                    binding.progressBar.visibility = View.GONE

                    if (response != null && response.optBoolean("success", false)) {
                        Toast.makeText(this, "✅ Pago aprobado exitosamente", Toast.LENGTH_SHORT).show()
                        cargarVentas()
                    } else {
                        val message = response?.optString("message", "Error desconocido") ?: "Error de conexión"
                        Toast.makeText(this, "❌ $message", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(this, "❌ Error: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun realizarRechazoPago(idCompra: Int, motivo: String) {
        binding.progressBar.visibility = View.VISIBLE

        Executors.newSingleThreadExecutor().execute {
            try {
                val token = sharedPreferences.getString("token", "") ?: ""
                val datos = mapOf(
                    "estado_pago" to "CANCELADO",
                    "motivo_rechazo" to motivo
                )

                val response = ApiHelper.realizarPeticionPUTConToken(
                    "/api/compras/actualizar-estado/$idCompra",
                    datos,
                    token
                )

                runOnUiThread {
                    binding.progressBar.visibility = View.GONE

                    if (response != null && response.optBoolean("success", false)) {
                        Toast.makeText(this, "❌ Pago rechazado", Toast.LENGTH_SHORT).show()
                        cargarVentas()
                    } else {
                        val message = response?.optString("message", "Error desconocido") ?: "Error de conexión"
                        Toast.makeText(this, "❌ $message", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(this, "❌ Error: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun esHoy(fechaStr: String): Boolean {
        return try {
            val formato = SimpleDateFormat("dd/MM/yyyy - HH:mm", Locale.getDefault())
            val fecha = formato.parse(fechaStr)
            val hoy = Calendar.getInstance()
            val fechaCal = Calendar.getInstance()
            fechaCal.time = fecha

            hoy.get(Calendar.YEAR) == fechaCal.get(Calendar.YEAR) &&
                    hoy.get(Calendar.DAY_OF_YEAR) == fechaCal.get(Calendar.DAY_OF_YEAR)
        } catch (e: Exception) {
            false
        }
    }

    private fun esMesActual(fechaStr: String): Boolean {
        return try {
            val formato = SimpleDateFormat("dd/MM/yyyy - HH:mm", Locale.getDefault())
            val fecha = formato.parse(fechaStr)
            val hoy = Calendar.getInstance()
            val fechaCal = Calendar.getInstance()
            fechaCal.time = fecha

            hoy.get(Calendar.YEAR) == fechaCal.get(Calendar.YEAR) &&
                    hoy.get(Calendar.MONTH) == fechaCal.get(Calendar.MONTH)
        } catch (e: Exception) {
            false
        }
    }

    private fun esAnioActual(fechaStr: String): Boolean {
        return try {
            val formato = SimpleDateFormat("dd/MM/yyyy - HH:mm", Locale.getDefault())
            val fecha = formato.parse(fechaStr)
            val hoy = Calendar.getInstance()
            val fechaCal = Calendar.getInstance()
            fechaCal.time = fecha

            hoy.get(Calendar.YEAR) == fechaCal.get(Calendar.YEAR)
        } catch (e: Exception) {
            false
        }
    }

    override fun onResume() {
        super.onResume()
        cargarVentas()
    }

    override fun onBackPressed() {
        super.onBackPressed()
        finish()
    }
}

data class Venta(
    val idCompra: Int,
    val codigoCompra: String,
    val fechaCompra: String,
    val totalProductos: Int,
    val cantidadTotal: Int,
    val total: Double,
    val metodoPago: String,
    val estadoPago: String,
    val nombreCliente: String
)