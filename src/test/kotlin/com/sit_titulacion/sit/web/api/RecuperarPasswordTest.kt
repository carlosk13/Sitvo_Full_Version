package com.sit_titulacion.sit.web.api

import com.sit_titulacion.sit.domain.Usuario
import com.sit_titulacion.sit.repository.EgresadoRepository
import com.sit_titulacion.sit.repository.UsuarioRepository
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.password.PasswordEncoder
import kotlin.test.assertEquals

@SpringBootTest
class RecuperarPasswordTest {

    @Autowired lateinit var authController: AuthController
    @Autowired lateinit var usuarioRepository: UsuarioRepository
    @Autowired lateinit var egresadoRepository: EgresadoRepository
    @Autowired lateinit var passwordEncoder: PasswordEncoder

    @BeforeEach
    fun limpiar() {
        usuarioRepository.findAll()
            .filter { it.username.startsWith("test-rec-") }
            .forEach { usuarioRepository.delete(it) }
    }

    @Test
    fun `numero de control inexistente devuelve 200 con respuesta generica`() {
        val respuesta = authController.recuperarPassword(RecuperarPasswordRequest("NO_EXISTE_99999"))
        assertEquals(HttpStatus.OK, respuesta.statusCode)
        val body = respuesta.body as Map<*, *>
        assertEquals(true, body["ok"])
    }

    @Test
    fun `numero de control existente con correo devuelve 200 con misma respuesta generica`() {
        usuarioRepository.save(
            Usuario(
                username = "test-rec-001",
                passwordHash = passwordEncoder.encode("pass").toString(),
                rol = "egresado",
                correoElectronico = "test@prueba.com",
                activo = true,
            )
        )
        val respuesta = authController.recuperarPassword(RecuperarPasswordRequest("test-rec-001"))
        assertEquals(HttpStatus.OK, respuesta.statusCode)
        val body = respuesta.body as Map<*, *>
        assertEquals(true, body["ok"])
    }

    @Test
    fun `la contrasena cambia realmente cuando usuario tiene correo`() {
        val hashOriginal = passwordEncoder.encode("contrasena-conocida").toString()
        val guardado = usuarioRepository.save(
            Usuario(
                username = "test-rec-002",
                passwordHash = hashOriginal,
                rol = "egresado",
                correoElectronico = "cambia@prueba.com",
                activo = true,
            )
        )

        authController.recuperarPassword(RecuperarPasswordRequest("test-rec-002"))

        val actualizado = usuarioRepository.findById(guardado.id!!).orElseThrow()
        assertNotEquals(hashOriginal, actualizado.passwordHash)
        assertFalse(passwordEncoder.matches("contrasena-conocida", actualizado.passwordHash))
    }

    @Test
    fun `usuario inactivo no cambia su contrasena`() {
        val hashOriginal = passwordEncoder.encode("contrasena-inactivo").toString()
        val guardado = usuarioRepository.save(
            Usuario(
                username = "test-rec-003",
                passwordHash = hashOriginal,
                rol = "egresado",
                correoElectronico = "inactivo@prueba.com",
                activo = false,
            )
        )

        authController.recuperarPassword(RecuperarPasswordRequest("test-rec-003"))

        val sinCambio = usuarioRepository.findById(guardado.id!!).orElseThrow()
        assert(passwordEncoder.matches("contrasena-inactivo", sinCambio.passwordHash))
    }

    @Test
    fun `numero de control vacio devuelve 400`() {
        val respuesta = authController.recuperarPassword(RecuperarPasswordRequest(""))
        assertEquals(HttpStatus.BAD_REQUEST, respuesta.statusCode)
    }

    @Test
    fun `la respuesta es identica sin importar si el usuario existe`() {
        val sinUsuario = authController.recuperarPassword(RecuperarPasswordRequest("USUARIO_QUE_NO_EXISTE_XYZ"))
        val bodyA = (sinUsuario.body as Map<*, *>)["ok"]

        usuarioRepository.save(
            Usuario(
                username = "test-rec-visible",
                passwordHash = passwordEncoder.encode("x").toString(),
                rol = "egresado",
                correoElectronico = "visible@prueba.com",
                activo = true,
            )
        )

        val conUsuario = authController.recuperarPassword(RecuperarPasswordRequest("test-rec-visible"))
        val bodyB = (conUsuario.body as Map<*, *>)["ok"]

        assertEquals(bodyA, bodyB)
        assertEquals(sinUsuario.statusCode, conUsuario.statusCode)
    }
}
