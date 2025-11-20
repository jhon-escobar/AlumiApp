package com.armin.alumiapp.compras

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.armin.alumiapp.R
import com.armin.alumiapp.app.ApiHelper
import org.json.JSONObject
import java.util.concurrent.Executors

class PagoStartActivity : AppCompatActivity() {

    private lateinit var sharedPreferences: android.content.SharedPreferences

    // Views
    private lateinit var tvTituloQr: TextView
    private lateinit var tvCodigoCompra: TextView
    private lateinit var tvCantidadProductos: TextView
    private lateinit var tvMontoQr: TextView
    private lateinit var imgQrPago: ImageView
    private lateinit var btnDetallesCompra: Button
    private lateinit var btnGuardarQr: Button
    private lateinit var btnCompartirQr: Button
    private lateinit var btnConfirmarPago: Button
    private lateinit var btnPagoOtroQr: Button
    private lateinit var btnPagoCuentaBancaria: Button
    private lateinit var btnCancelar: Button
    private lateinit var progressBar: ProgressBar

    // Datos de la compra
    private var idCompra: Int = 0
    private var codigoCompra: String = ""
    private var totalCompra: Double = 0.0
    private var cantidadProductos: Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pago_start)

        sharedPreferences = getSharedPreferences("AluminApp", MODE_PRIVATE)

        initializeViews()
        crearCompraYCargarDatos()
        configurarBotones()
    }

    private fun initializeViews() {
        tvTituloQr = findViewById(R.id.tvTituloQr)
        tvCodigoCompra = findViewById(R.id.tvCodigoCompra)
        tvCantidadProductos = findViewById(R.id.tvCantidadProductos)
        tvMontoQr = findViewById(R.id.tvMontoQr)
        imgQrPago = findViewById(R.id.imgQrPago)
        btnDetallesCompra = findViewById(R.id.Detalles_compra)
        btnGuardarQr = findViewById(R.id.btnGuardarQrGenerado)
        btnCompartirQr = findViewById(R.id.btnCompartirQrGenerado)
        btnConfirmarPago = findViewById(R.id.btnConfirmarPago)
        btnPagoOtroQr = findViewById(R.id.btnPagoOtroQr)
        btnPagoCuentaBancaria = findViewById(R.id.btnPagoCuentaBancaria)
        btnCancelar = findViewById(R.id.btnCancelarQr)
        progressBar = findViewById(R.id.progressBar) ?: ProgressBar(this).apply {
            visibility = View.GONE
        }
    }

    private fun crearCompraYCargarDatos() {
        progressBar.visibility = View.VISIBLE

        Executors.newSingleThreadExecutor().execute {
            try {
                val token = sharedPreferences.getString("token", "") ?: ""

                // Crear compra desde el carrito
                val datos = mapOf("metodo_pago" to "QR Simple")

                val response = ApiHelper.realizarPeticionPOSTConToken(
                    "/api/compras/crear",
                    datos,
                    token
                )

                runOnUiThread {
                    progressBar.visibility = View.GONE

                    if (response != null && response.optBoolean("success", false)) {
                        val compra = response.optJSONObject("compra")

                        idCompra = compra?.optInt("id_compra", 0) ?: 0
                        codigoCompra = compra?.optString("codigo_compra", "") ?: ""
                        totalCompra = compra?.optDouble("total", 0.0) ?: 0.0

                        // Cargar detalles para obtener cantidad de productos
                        cargarDetallesCompra()

                        // Mostrar datos
                        tvCodigoCompra.text = codigoCompra
                        tvMontoQr.text = String.format("%.2f", totalCompra)

                        // Generar código QR (simulado por ahora)
                        // En producción, aquí generarías el QR real

                    } else {
                        val mensaje = response?.optString("message", "Error al crear compra")
                        Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show()
                        finish()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    progressBar.visibility = View.GONE
                    Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                    finish()
                }
            }
        }
    }

    private fun cargarDetallesCompra() {
        Executors.newSingleThreadExecutor().execute {
            try {
                val token = sharedPreferences.getString("token", "") ?: ""

                val response = ApiHelper.realizarPeticionGETConToken(
                    "/api/compras/detalle/$idCompra",
                    token
                )

                runOnUiThread {
                    if (response != null) {
                        val jsonResponse = JSONObject(response)
                        if (jsonResponse.optBoolean("success", false)) {
                            val compra = jsonResponse.optJSONObject("compra")
                            cantidadProductos = compra?.optInt("total_productos", 0) ?: 0

                            tvCantidadProductos.text = "$cantidadProductos items"
                        }
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("PagoActivity", "Error: ${e.message}")
            }
        }
    }

    private fun configurarBotones() {
        // Ver detalles de la compra
        btnDetallesCompra.setOnClickListener {
            val intent = Intent(this, DetallePagoActivity::class.java)
            intent.putExtra("id_compra", idCompra)
            intent.putExtra("codigo_compra", codigoCompra)
            startActivity(intent)
        }

        // Guardar QR (funcionalidad futura)
        btnGuardarQr.setOnClickListener {
            Toast.makeText(this, "Funcionalidad próximamente", Toast.LENGTH_SHORT).show()
        }

        // Compartir QR (funcionalidad futura)
        btnCompartirQr.setOnClickListener {
            Toast.makeText(this, "Funcionalidad próximamente", Toast.LENGTH_SHORT).show()
        }

        // Confirmar pago con QR
        btnConfirmarPago.setOnClickListener {
            mostrarDialogoConfirmarPagoQR()
        }

        // Pago en efectivo
        btnPagoOtroQr.setOnClickListener {
            mostrarDialogoPagoEfectivo()
        }

        // Pago cuenta bancaria
        btnPagoCuentaBancaria.setOnClickListener {
            mostrarDialogoPagoBancario()
        }

        // Cancelar
        btnCancelar.setOnClickListener {
            finish()
        }
    }

    // ==================== DIÁLOGOS DE PAGO ====================

    private fun mostrarDialogoConfirmarPagoQR() {
        val dialogView = layoutInflater.inflate(R.layout.item_confirmar_pago_qr, null)

        val dialog = AlertDialog.Builder(this).apply {
            setView(dialogView)
            setCancelable(false)
        }.create()

        // Referencias a las vistas del diálogo
        val tvCodigoDialog = dialogView.findViewById<TextView>(R.id.tvCodigoCompraDialog)
        val tvMontoDialog = dialogView.findViewById<TextView>(R.id.tvMontoTotalDialog)
        val btnCancelarDialog = dialogView.findViewById<Button>(R.id.btnCancelarConfirmQr)
        val btnConfirmarDialog = dialogView.findViewById<Button>(R.id.btnConfirmarQr)

        tvCodigoDialog.text = codigoCompra
        tvMontoDialog.text = String.format("%.2f", totalCompra)

        btnCancelarDialog.setOnClickListener {
            dialog.dismiss()
        }

        btnConfirmarDialog.setOnClickListener {
            dialog.dismiss()
            confirmarPago("QR Simple")
        }

        dialog.show()
    }

    private fun mostrarDialogoPagoEfectivo() {
        val dialogView = layoutInflater.inflate(R.layout.item_pago_efectivo, null)

        val dialog = AlertDialog.Builder(this).apply {
            setView(dialogView)
            setCancelable(false)
        }.create()

        val tvCodigoDialog = dialogView.findViewById<TextView>(R.id.tvCodigoCompraEfectivo)
        val tvMontoDialog = dialogView.findViewById<TextView>(R.id.tvMontoEfectivo)
        val btnCancelarDialog = dialogView.findViewById<Button>(R.id.btnCancelarEfectivo)
        val btnConfirmarDialog = dialogView.findViewById<Button>(R.id.btnConfirmarEfectivo)

        tvCodigoDialog.text = codigoCompra
        tvMontoDialog.text = String.format("%.2f", totalCompra)

        btnCancelarDialog.setOnClickListener {
            dialog.dismiss()
        }

        btnConfirmarDialog.setOnClickListener {
            dialog.dismiss()
            confirmarPago("Efectivo")
        }

        dialog.show()
    }

    private fun mostrarDialogoPagoBancario() {
        val dialogView = layoutInflater.inflate(R.layout.item_pago_bancario, null)

        val dialog = AlertDialog.Builder(this).apply {
            setView(dialogView)
            setCancelable(true)
        }.create()

        val btnCancelarDialog = dialogView.findViewById<Button>(R.id.btnCancelarBancario)
        val btnConfirmarDialog = dialogView.findViewById<Button>(R.id.btnConfirmarBancario)

        btnCancelarDialog.setOnClickListener {
            dialog.dismiss()
        }

        btnConfirmarDialog.setOnClickListener {
            // Aquí podrías recoger los datos del formulario
            dialog.dismiss()
            confirmarPago("Transferencia Bancaria")
        }

        dialog.show()
    }

    // ==================== CONFIRMAR PAGO ====================

    private fun confirmarPago(metodoPago: String) {
        progressBar.visibility = View.VISIBLE

        Executors.newSingleThreadExecutor().execute {
            try {
                val token = sharedPreferences.getString("token", "") ?: ""

                val datos = mapOf(
                    "id_compra" to idCompra.toString(),
                    "metodo_pago" to metodoPago
                )

                val response = ApiHelper.realizarPeticionPOSTConToken(
                    "/api/compras/confirmar-pago",
                    datos,
                    token
                )

                runOnUiThread {
                    progressBar.visibility = View.GONE

                    if (response != null && response.optBoolean("success", false)) {
                        mostrarDialogoPagoExitoso()
                    } else {
                        val mensaje = response?.optString("message", "Error al confirmar pago")
                        Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    progressBar.visibility = View.GONE
                    Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun mostrarDialogoPagoExitoso() {
        AlertDialog.Builder(this).apply {
            setTitle("✅ Pago Exitoso")
            setMessage("Tu compra ha sido registrada exitosamente.\n\nCódigo: $codigoCompra\nTotal: Bs. ${String.format("%.2f", totalCompra)}")
            setPositiveButton("Ver Mis Compras") { dialog, _ ->
                dialog.dismiss()
                irAMisCompras()
            }
            setNegativeButton("Cerrar") { dialog, _ ->
                dialog.dismiss()
                finish()
            }
            setCancelable(false)
            create()
            show()
        }
    }

    private fun irAMisCompras() {
        val intent = Intent(this, ComprasActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
        startActivity(intent)
        finish()
    }
}