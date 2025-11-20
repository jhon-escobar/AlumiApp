package com.armin.alumiapp.app

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.armin.alumiapp.R
import com.armin.alumiapp.clientes.RegistrarClienteActivity
import com.armin.alumiapp.databinding.ActivityLoginBinding
import org.json.JSONArray
import java.util.concurrent.Executors

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var progressBar: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        sharedPreferences = getSharedPreferences("AluminApp", MODE_PRIVATE)

        // Verificar si ya hay sesión activa
        val token = sharedPreferences.getString("token", null)
        if (token != null && token.isNotEmpty()) {
            android.util.Log.d("LoginActivity", "Sesión activa detectada, redirigiendo...")
            irAlPanel()
            return
        }

        // Crear ProgressBar de forma programática
        progressBar = ProgressBar(this).apply {
            layoutParams = android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = android.view.Gravity.CENTER
                topMargin = 20
                bottomMargin = 20
            }
            visibility = View.GONE
        }

        // Botón Login
        binding.loginButton.setOnClickListener {
            realizarLogin()
        }

        // Botón Olvidé contraseña
        binding.olvidadoButton.setOnClickListener {
            mostrarDialogoRecuperacion()
        }

        // Botón Registrarse (registro público de clientes)
        binding.registerButton.setOnClickListener {
            irARegistroPublico()
        }
    }

    private fun realizarLogin() {
        // Obtener el texto ingresado
        val usernameInput = binding.username.text.toString().trim()
        val password = binding.password.text.toString()

        // Normalizar username: eliminar espacios y convertir a minúsculas
        val username = usernameInput.lowercase().replace(" ", "")

        if (username.isEmpty()) {
            Toast.makeText(this, "Ingresa tu nombre de usuario", Toast.LENGTH_SHORT).show()
            return
        }

        if (password.isEmpty()) {
            Toast.makeText(this, "Ingresa tu contraseña", Toast.LENGTH_SHORT).show()
            return
        }

        binding.loginButton.isEnabled = false

        // Ejecutar login en thread separado
        Executors.newSingleThreadExecutor().execute {
            realizarLoginEnBackend(username, password)
        }
    }

    private fun realizarLoginEnBackend(username: String, password: String) {
        try {
            val datos = mapOf(
                "username" to username,
                "password" to password
            )

            android.util.Log.d("LoginActivity", "Intentando login con username: $username")

            val response = ApiHelper.realizarPeticionPOST("/api/auth/login", datos)

            runOnUiThread {
                binding.loginButton.isEnabled = true

                if (response != null) {
                    val success = response.optBoolean("success", false)

                    android.util.Log.d("LoginActivity", "Respuesta login - Success: $success")

                    if (success) {
                        // Obtener token y datos del usuario
                        val token = response.optString("token", "")
                        val usuarioObj = response.optJSONObject("usuario")

                        if (usuarioObj != null && token.isNotEmpty()) {
                            // Guardar token y datos en SharedPreferences
                            val editor = sharedPreferences.edit()
                            editor.putString("token", token)
                            editor.putInt("id_usuario", usuarioObj.optInt("id_usuario", -1))
                            editor.putString("username", usuarioObj.optString("username", ""))
                            editor.putString("nombre_completo", usuarioObj.optString("nombre_completo", ""))
                            editor.putString("email", usuarioObj.optString("email", ""))
                            editor.putString("telefono", usuarioObj.optString("telefono", ""))
                            editor.putString("direccion", usuarioObj.optString("direccion", ""))
                            editor.putInt("id_rol", usuarioObj.optInt("id_rol", -1))
                            editor.putString("nombre_rol", usuarioObj.optString("nombre_rol", ""))
                            editor.putString("foto_perfil", usuarioObj.optString("foto_perfil", null))
                            // Guardar permisos como JSON
                            val permisos = usuarioObj.optJSONArray("permisos")
                            editor.putString("permisos", permisos?.toString() ?: "[]")
                            editor.apply()

                            android.util.Log.d("LoginActivity", "Datos guardados - ID: ${usuarioObj.optInt("id_usuario")}, Rol: ${usuarioObj.optString("nombre_rol")}")

                            Toast.makeText(
                                this,
                                "¡Bienvenido ${usuarioObj.optString("nombre_completo", "")}!",
                                Toast.LENGTH_SHORT
                            ).show()

                            irAlPanel()
                        }
                    } else {
                        val message = response.optString("message", "Error al iniciar sesión")
                        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
                    }
                } else {
                    Toast.makeText(
                        this,
                        "Error de conexión. Verifica tu conexión a internet",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        } catch (e: Exception) {
            runOnUiThread {
                binding.loginButton.isEnabled = true
                Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                android.util.Log.e("LoginActivity", "Error en login", e)
            }
        }
    }

    private fun mostrarDialogoRecuperacion() {
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Recuperar Contraseña")
        builder.setMessage("Para recuperar tu contraseña, contacta al administrador de AluminNova.\n\nEmail: admin@aluminnova.com\nTeléfono: +XX XXX XXXX")
        builder.setPositiveButton("Entendido") { dialog, _ ->
            dialog.dismiss()
        }
        builder.setNegativeButton("Crear Cuenta Nueva") { dialog, _ ->
            dialog.dismiss()
            irARegistroPublico()
        }
        builder.create().show()
    }

    private fun irARegistroPublico() {
        val intent = Intent(this, RegistrarClienteActivity::class.java)
        // IMPORTANTE: Indicar que es registro público
        intent.putExtra(RegistrarClienteActivity.EXTRA_REGISTRO_PUBLICO, true)
        startActivity(intent)
    }

    private fun irAlPanel() {
        // Obtener el rol del usuario desde SharedPreferences
        val nombreRol = sharedPreferences.getString("nombre_rol", "")

        android.util.Log.d("LoginActivity", "Redirigiendo - Rol: $nombreRol")

        // Si es cliente (mayorista o minorista), ir a StartActivity
        // Si es empleado (gerente, admin, ventas, almacén, repartidor), ir a PanelActivity
        val esCliente = nombreRol?.contains("cliente", ignoreCase = true) == true

        val intent = if (esCliente) {
            Intent(this, StartActivity::class.java)
        } else {
            Intent(this, PanelActivity::class.java)
        }

        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    override fun onBackPressed() {
        super.onBackPressed()
    }
}