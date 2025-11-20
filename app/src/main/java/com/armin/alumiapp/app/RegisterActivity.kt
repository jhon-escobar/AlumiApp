package com.armin.alumiapp.app

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.armin.alumiapp.R
import com.armin.alumiapp.databinding.ActivityRegisterBinding
import java.util.concurrent.Executors

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private lateinit var progressBar: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        progressBar = binding.progressBar

        // Botón Registrar
        binding.registButton.setOnClickListener {
            registrarUsuario()
        }

        // Botón Volver al Login
        binding.btnVolverLogin.setOnClickListener {
            finish()
        }
    }

    private fun registrarUsuario() {
        val nombre = binding.registerUsername.text.toString().trim()
        val apellido = binding.registerLastName.text.toString().trim()
        val email = binding.registerEmail.text.toString().trim()
        val telefono = binding.registerPhone.text.toString().trim()
        val direccion = binding.registerAddress.text.toString().trim()
        val password = binding.registerPassword.text.toString()
        val passwordConfirm = binding.registerPasswordConfirm.text.toString()

        // Validaciones
        if (nombre.isEmpty()) {
            Toast.makeText(this, "Ingresa tu nombre", Toast.LENGTH_SHORT).show()
            return
        }

        if (apellido.isEmpty()) {
            Toast.makeText(this, "Ingresa tu apellido", Toast.LENGTH_SHORT).show()
            return
        }

        if (email.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "Ingresa un email válido", Toast.LENGTH_SHORT).show()
            return
        }

        if (telefono.isEmpty()) {
            Toast.makeText(this, "Ingresa tu teléfono", Toast.LENGTH_SHORT).show()
            return
        }

        if (direccion.isEmpty()) {
            Toast.makeText(this, "Ingresa tu dirección", Toast.LENGTH_SHORT).show()
            return
        }

        if (password.isEmpty() || password.length < 6) {
            Toast.makeText(this, "La contraseña debe tener al menos 6 caracteres", Toast.LENGTH_SHORT).show()
            return
        }

        if (password != passwordConfirm) {
            Toast.makeText(this, "Las contraseñas no coinciden", Toast.LENGTH_SHORT).show()
            return
        }

        // Mostrar barra de carga
        progressBar.visibility = View.VISIBLE
        binding.registButton.isEnabled = false

        // Ejecutar registro en thread separado
        Executors.newSingleThreadExecutor().execute {
            realizarRegistro(nombre, apellido, email, telefono, direccion, password)
        }
    }

    private fun realizarRegistro(
        nombre: String,
        apellido: String,
        email: String,
        telefono: String,
        direccion: String,
        password: String
    ) {
        try {
            // Username normalizado: solo nombre en minúsculas sin espacios
            val username = nombre.lowercase().replace(" ", "")

            val datos = mapOf(
                "username" to username,
                "email" to email,
                "password" to password,
                "nombre_completo" to "$nombre $apellido",
                "telefono" to telefono,
                "direccion" to direccion,
                "tipo_usuario" to "cliente_minorista"
            )

            val response = ApiHelper.realizarPeticionPOST("/api/auth/register", datos)

            runOnUiThread {
                progressBar.visibility = View.GONE
                binding.registButton.isEnabled = true

                if (response != null) {
                    val success = response.optBoolean("success", false)
                    val message = response.optString("message", "Error desconocido")

                    if (success) {
                        Toast.makeText(
                            this,
                            "¡Registro exitoso! Inicia sesión con tu nombre: $username",
                            Toast.LENGTH_LONG
                        ).show()

                        // Limpiar campos
                        binding.registerUsername.text.clear()
                        binding.registerLastName.text.clear()
                        binding.registerEmail.text.clear()
                        binding.registerPhone.text.clear()
                        binding.registerAddress.text.clear()
                        binding.registerPassword.text.clear()
                        binding.registerPasswordConfirm.text.clear()

                        // Volver al login después de 2 segundos
                        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                            finish()
                        }, 2000)
                    } else {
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
                progressBar.visibility = View.GONE
                binding.registButton.isEnabled = true
                Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
}