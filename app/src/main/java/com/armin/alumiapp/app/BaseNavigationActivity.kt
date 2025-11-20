package com.armin.alumiapp.app

import android.content.Intent
import android.content.SharedPreferences
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import com.armin.alumiapp.R

/**
 * ✅ CLASE BASE PARA TODAS LAS ACTIVITIES CON NAVEGACIÓN
 *
 * Esta clase contiene:
 * - Header con perfil y login
 * - Barra de navegación inferior (Inicio, Productos, Compras)
 * - Lógica compartida de navegación
 *
 * CÓMO USAR:
 * 1. Hereda de BaseNavigationActivity en lugar de AppCompatActivity
 * 2. Llama a setupNavigation() en onCreate()
 * 3. Pasa el botón que debe estar activo
 */
abstract class BaseNavigationActivity : AppCompatActivity() {

    protected lateinit var sharedPreferences: SharedPreferences

    // ===== Views del header =====
    private lateinit var layoutLogin: LinearLayout
    private lateinit var layoutUserOptions: LinearLayout
    private lateinit var btnLogin: Button
    private lateinit var btnEditarPerfil: Button
    private lateinit var btnCerrarSesion: Button
    private lateinit var cardProfile: CardView

    // ===== Botones de navegación =====
    private lateinit var btnInicio: LinearLayout
    private lateinit var btnProductos: LinearLayout
    private lateinit var btnCompras: LinearLayout

    /**
     * ✅ FUNCIÓN PARA CONFIGURAR LA NAVEGACIÓN
     * @param botonActivo: "INICIO", "PRODUCTOS" o "COMPRAS"
     */
    protected fun setupNavigation(botonActivo: String) {
        sharedPreferences = getSharedPreferences("AluminApp", MODE_PRIVATE)

        initializeNavigationViews()
        setupNavigationListeners()
        checkLoginStatus()
        resaltarBotonSegunPantalla(botonActivo)
    }

    private fun initializeNavigationViews() {
        // ===== Header =====
        layoutLogin = findViewById(R.id.layoutLogin)
        layoutUserOptions = findViewById(R.id.layoutUserOptions)
        btnLogin = findViewById(R.id.btnLogin)
        btnEditarPerfil = findViewById(R.id.btnEditarPerfil)
        btnCerrarSesion = findViewById(R.id.btnCerrarSesion)
        cardProfile = findViewById(R.id.cardProfile)

        // ===== Navegación inferior =====
        btnInicio = findViewById(R.id.btnInicio)
        btnProductos = findViewById(R.id.btnProductos)
        btnCompras = findViewById(R.id.btnCompras)
    }

    private fun setupNavigationListeners() {
        // ===== Click listeners del perfil =====
        btnLogin.setOnClickListener {
            irALogin()
        }

        btnEditarPerfil.setOnClickListener {
            abrirEditarPerfil()
        }

        btnCerrarSesion.setOnClickListener {
            mostrarDialogoCerrarSesion()
        }

        cardProfile.setOnClickListener {
            if (isUserLoggedIn()) {
                abrirEditarPerfil()
            } else {
                irALogin()
            }
        }

        // ===== Click listeners de navegación =====
        btnInicio.setOnClickListener {
            navegarA("INICIO")
        }

        btnProductos.setOnClickListener {
            navegarA("PRODUCTOS")
        }

        btnCompras.setOnClickListener {
            navegarA("COMPRAS")
        }
    }

    /**
     * ✅ NAVEGAR ENTRE PANTALLAS
     */
    private fun navegarA(destino: String) {
        when (destino) {
            "INICIO" -> {
                if (this !is StartActivity) {
                    val intent = Intent(this, StartActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                    startActivity(intent)
                    overridePendingTransition(0, 0)
                    finish()
                }
            }
            "PRODUCTOS" -> {
                if (this::class.java.simpleName != "ProductoStartActivity") {
                    val intent = Intent(this, com.armin.alumiapp.productostart.ProductoStartActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                    startActivity(intent)
                    overridePendingTransition(0, 0)
                    finish()
                }
            }
            "COMPRAS" -> {
                if (isUserLoggedIn()) {
                    if (this::class.java.simpleName != "ComprasActivity") {
                        val intent = Intent(this, com.armin.alumiapp.compras.ComprasActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                        startActivity(intent)
                        overridePendingTransition(0, 0)
                        finish()
                    }
                } else {
                    Toast.makeText(this, "Debes iniciar sesión para ver tus compras", Toast.LENGTH_SHORT).show()
                    irALogin()
                }
            }
        }
    }

    /**
     * ✅ RESALTAR BOTÓN ACTIVO
     */
    private fun resaltarBotonSegunPantalla(pantalla: String) {
        btnInicio.alpha = 0.5f
        btnProductos.alpha = 0.5f
        btnCompras.alpha = 0.5f

        when (pantalla) {
            "INICIO" -> btnInicio.alpha = 1.0f
            "PRODUCTOS" -> btnProductos.alpha = 1.0f
            "COMPRAS" -> btnCompras.alpha = 1.0f
        }
    }

    /**
     * ✅ VERIFICAR LOGIN
     */
    protected fun checkLoginStatus() {
        if (isUserLoggedIn()) {
            mostrarOpcionesUsuario()
        } else {
            mostrarBotonLogin()
        }
    }

    protected fun isUserLoggedIn(): Boolean {
        val token = sharedPreferences.getString("token", null)
        val idUsuario = sharedPreferences.getInt("id_usuario", -1)
        return !token.isNullOrEmpty() && idUsuario != -1
    }

    private fun mostrarOpcionesUsuario() {
        layoutLogin.visibility = android.view.View.GONE
        layoutUserOptions.visibility = android.view.View.VISIBLE
    }

    private fun mostrarBotonLogin() {
        layoutLogin.visibility = android.view.View.VISIBLE
        layoutUserOptions.visibility = android.view.View.GONE
    }

    /**
     * ✅ IR A LOGIN
     */
    private fun irALogin() {
        val intent = Intent(this, LoginActivity::class.java)
        startActivity(intent)
    }

    /**
     * ✅ ABRIR EDITAR PERFIL
     */
    private fun abrirEditarPerfil() {
        if (!isUserLoggedIn()) {
            Toast.makeText(this, "Debes iniciar sesión primero", Toast.LENGTH_SHORT).show()
            irALogin()
            return
        }

        val idUsuario = sharedPreferences.getInt("id_usuario", 0)
        val nombreCompleto = sharedPreferences.getString("nombre_completo", "") ?: ""
        val email = sharedPreferences.getString("email", "") ?: ""
        val telefono = sharedPreferences.getString("telefono", "") ?: ""
        val direccion = sharedPreferences.getString("direccion", "") ?: ""
        val tipoUsuario = sharedPreferences.getString("nombre_rol", "") ?: ""
        val fotoPerfil = sharedPreferences.getString("foto_perfil", null)

        if (idUsuario == 0) {
            Toast.makeText(this, "Error: No se pudo obtener información del usuario", Toast.LENGTH_SHORT).show()
            return
        }

        val intent = Intent(this, com.armin.alumiapp.clientes.EditarClienteActivity::class.java).apply {
            putExtra("cliente_id", idUsuario)
            putExtra("cliente_nombre", nombreCompleto)
            putExtra("cliente_email", email)
            putExtra("cliente_telefono", telefono)
            putExtra("cliente_direccion", direccion)
            putExtra("cliente_tipo", tipoUsuario)
            putExtra("cliente_foto", fotoPerfil)
        }
        startActivity(intent)
    }

    /**
     * ✅ CERRAR SESIÓN
     */
    private fun mostrarDialogoCerrarSesion() {
        AlertDialog.Builder(this)
            .setTitle("Cerrar Sesión")
            .setMessage("¿Estás seguro de que deseas cerrar sesión?")
            .setPositiveButton("Sí") { dialog, _ ->
                cerrarSesion()
                dialog.dismiss()
            }
            .setNegativeButton("No") { dialog, _ ->
                dialog.dismiss()
            }
            .create()
            .show()
    }

    private fun cerrarSesion() {
        val editor = sharedPreferences.edit()
        editor.clear()
        editor.apply()

        Toast.makeText(this, "Sesión cerrada exitosamente", Toast.LENGTH_SHORT).show()
        mostrarBotonLogin()
    }
}